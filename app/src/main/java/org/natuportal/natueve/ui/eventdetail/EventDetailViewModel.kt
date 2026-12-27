package org.natuportal.natueve.ui.eventdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.natuportal.natueve.domain.event.ApplyButtonState
import org.natuportal.natueve.domain.event.EventDetail
import org.natuportal.natueve.domain.event.EventDetailResult
import org.natuportal.natueve.domain.event.EventDetailTab
import org.natuportal.natueve.domain.event.EventFetchException
import org.natuportal.natueve.domain.event.EventReportResult
import org.natuportal.natueve.domain.event.EventRepository
import org.natuportal.natueve.domain.event.nextStatusChangeAt
import org.natuportal.natueve.domain.event.resolveApplyButtonState
import org.natuportal.natueve.domain.event.resolveEventStatus
import org.natuportal.natueve.domain.event.resolveInitialTab
import org.natuportal.natueve.domain.webEventPageUrl
import org.natuportal.natueve.domain.webUserPageUrl
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/**
 * イベント詳細画面の ViewModel。
 *
 * [savedStateHandle] に残すのは利用者が選んだタブだけ。イベントの内容は端末に残さず、作り直されたら取り直す。
 */
@Suppress("TooManyFunctions")
class EventDetailViewModel(
    private val eventId: String,
    private val webBaseUrl: String,
    private val repository: EventRepository,
    private val savedStateHandle: SavedStateHandle,
    private val clock: Clock = Clock.System,
) : ViewModel(),
    EventDetailActions {
    private val _uiState = MutableStateFlow(EventDetailUiState())
    val uiState: StateFlow<EventDetailUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var statusJob: Job? = null

    init {
        load()
    }

    override fun onTabSelect(tab: EventDetailTab) {
        savedStateHandle[KEY_TAB] = tab.name
        _uiState.update { it.copy(selectedTab = tab) }
    }

    override fun onRetry() = load()

    /** レポートだけを取り直す。詳細は表示したままにする。 */
    override fun onReportRetry() {
        val loaded = _uiState.value.content as? EventDetailContent.Loaded ?: return
        if (loadJob?.isActive == true) return
        _uiState.update { it.copy(content = loaded.copy(report = ReportUiState.Loading)) }
        loadJob = viewModelScope.launch {
            // 待っている間に開催状況が変わることがあるので、表示中の状態に当てはめる
            val report = fetchReport()
            _uiState.update {
                val current = it.content as? EventDetailContent.Loaded ?: return@update it
                it.copy(
                    content = if (report == null) EventDetailContent.Cancelled else current.copy(report = report),
                )
            }
        }
    }

    // 端末が眠っている間はタイマーが進まないので、戻ってきたときにも時刻を見直す
    override fun onResume() = refreshStatus()

    private fun load() {
        loadJob?.cancel()
        statusJob?.cancel()
        _uiState.update { it.copy(content = EventDetailContent.Loading) }
        loadJob = viewModelScope.launch {
            val content = fetchContent()
            _uiState.update { it.copy(content = content, selectedTab = resolveTab(content)) }
            scheduleStatusRefresh()
        }
    }

    // 最初に開くタブはレポートの有無で決まるので、詳細とレポートがそろってから表示する（Web と同じ）
    private suspend fun fetchContent(): EventDetailContent = coroutineScope {
        val report = async { fetchReport() }
        val content = try {
            when (val result = repository.fetchEventDetail(eventId)) {
                EventDetailResult.NotFound -> EventDetailContent.NotFound

                EventDetailResult.Cancelled -> EventDetailContent.Cancelled

                is EventDetailResult.Found ->
                    report.await()?.let { loadedContent(result.event, it) } ?: EventDetailContent.Cancelled
            }
        } catch (e: EventFetchException) {
            EventDetailContent.Error(e.error)
        }
        report.cancel()
        content
    }

    // null はイベントが取りやめ済み
    private suspend fun fetchReport(): ReportUiState? = try {
        when (val result = repository.fetchEventReport(eventId)) {
            EventReportResult.EventCancelled -> null
            EventReportResult.NotPosted -> ReportUiState.NotPosted
            is EventReportResult.Found -> ReportUiState.Posted(result.report)
        }
    } catch (e: EventFetchException) {
        ReportUiState.Error(e.error)
    }

    private fun resolveTab(content: EventDetailContent): EventDetailTab {
        val chosen = savedStateHandle.get<String>(KEY_TAB)
            ?.let { name -> EventDetailTab.entries.firstOrNull { it.name == name } }
        return when {
            chosen != null -> chosen

            content is EventDetailContent.Loaded ->
                resolveInitialTab(content.status, hasReport = content.report is ReportUiState.Posted)

            else -> EventDetailTab.DETAIL
        }
    }

    private fun loadedContent(event: EventDetail, report: ReportUiState): EventDetailContent.Loaded {
        val status = resolveEventStatus(event, clock.now())
        val applyButton = resolveApplyButtonState(event, status)
        return EventDetailContent.Loaded(
            event = event,
            status = status,
            applyButton = applyButton,
            applyUrl = when (applyButton) {
                ApplyButtonState.APPLY -> webEventPageUrl(webBaseUrl, event.id)
                ApplyButtonState.APPLY_EXTERNAL -> event.externalUrl
                ApplyButtonState.FULL, ApplyButtonState.CLOSED -> null
            },
            hostUrl = webUserPageUrl(webBaseUrl, event.host?.profileId),
            report = report,
        )
    }

    // 期限や開始・終了をまたいだときの表示の更新。開いているタブは変えない
    private fun refreshStatus() {
        _uiState.update {
            val loaded = it.content as? EventDetailContent.Loaded ?: return@update it
            it.copy(content = loadedContent(loaded.event, loaded.report))
        }
        scheduleStatusRefresh()
    }

    private fun scheduleStatusRefresh() {
        statusJob?.cancel()
        val event = (_uiState.value.content as? EventDetailContent.Loaded)?.event ?: return
        val now = clock.now()
        val next = event.nextStatusChangeAt(now) ?: return
        statusJob = viewModelScope.launch {
            // ちょうどの時刻ではまだ切り替わらない判定があるので、少し過ぎてから見直す
            delay(next - now + STATUS_REFRESH_MARGIN)
            refreshStatus()
        }
    }

    private companion object {
        const val KEY_TAB = "tab"
        val STATUS_REFRESH_MARGIN = 1.seconds
    }
}
