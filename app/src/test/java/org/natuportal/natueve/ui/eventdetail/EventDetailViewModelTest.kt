package org.natuportal.natueve.ui.eventdetail

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.natuportal.natueve.domain.event.ApplyButtonState
import org.natuportal.natueve.domain.event.EventCapacity
import org.natuportal.natueve.domain.event.EventDetail
import org.natuportal.natueve.domain.event.EventDetailResult
import org.natuportal.natueve.domain.event.EventDetailTab
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.domain.event.EventFetchError
import org.natuportal.natueve.domain.event.EventFetchException
import org.natuportal.natueve.domain.event.EventHost
import org.natuportal.natueve.domain.event.EventListQuery
import org.natuportal.natueve.domain.event.EventPage
import org.natuportal.natueve.domain.event.EventReport
import org.natuportal.natueve.domain.event.EventReportResult
import org.natuportal.natueve.domain.event.EventRepository
import org.natuportal.natueve.domain.event.Tag
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class EventDetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeEventRepository()
    private val savedState = SavedStateHandle()

    // 2026-06-22 12:00 JST から、テストの仮想の時間と一緒に進む
    private val start = Instant.parse("2026-06-22T03:00:00Z")
    private var sleep = 0.seconds
    private val clock = object : Clock {
        override fun now(): Instant = start + dispatcher.scheduler.currentTime.milliseconds + sleep
    }

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private fun createViewModel(handle: SavedStateHandle = savedState) =
        EventDetailViewModel("e1", "https://web.example", repository, handle, clock)

    private fun EventDetailViewModel.content() = uiState.value.content

    private fun EventDetailViewModel.loaded() = assertIs<EventDetailContent.Loaded>(content())

    @Test
    fun `詳細とレポートがそろってから表示する`() = runTest(dispatcher) {
        val pending = CompletableDeferred<EventReportResult>()
        repository.report = { pending.await() }
        val viewModel = createViewModel()
        runCurrent()
        assertEquals(EventDetailContent.Loading, viewModel.content())

        pending.complete(EventReportResult.NotPosted)
        runCurrent()

        val loaded = viewModel.loaded()
        assertEquals(EventDisplayStatus.FEW_LEFT, loaded.status)
        assertEquals(ReportUiState.NotPosted, loaded.report)
        assertEquals(EventDetailTab.DETAIL, viewModel.uiState.value.selectedTab)
        assertEquals(listOf("e1", "e1"), repository.requestedIds)
    }

    @Test
    fun `申し込みで同じイベントのWebのページか外部サイトを開く`() = runTest(dispatcher) {
        val web = createViewModel()
        runCurrent()
        assertEquals("https://web.example/event/e1", web.loaded().applyUrl)

        repository.detail = { EventDetailResult.Found(EVENT.copy(externalUrl = "https://example.com/apply")) }
        val external = createViewModel()
        runCurrent()
        assertEquals(ApplyButtonState.APPLY_EXTERNAL, external.loaded().applyButton)
        assertEquals("https://example.com/apply", external.loaded().applyUrl)

        repository.detail = { EventDetailResult.Found(EVENT.copy(capacity = EventCapacity(total = 5, current = 5))) }
        val full = createViewModel()
        runCurrent()
        assertEquals(ApplyButtonState.FULL, full.loaded().applyButton)
        assertNull(full.loaded().applyUrl)
    }

    @Test
    fun `主催者のページはIDがあるときだけ開ける`() = runTest(dispatcher) {
        fun event(profileId: String) =
            EVENT.copy(host = EventHost(profileId = profileId, displayName = null, avatarUrl = null))
        repository.detail = { EventDetailResult.Found(event("p1")) }
        val withId = createViewModel()
        runCurrent()
        assertEquals("https://web.example/users/p1", withId.loaded().hostUrl)

        repository.detail = { EventDetailResult.Found(event("")) }
        val withoutId = createViewModel()
        runCurrent()
        assertNull(withoutId.loaded().hostUrl)

        repository.detail = { EventDetailResult.Found(EVENT.copy(host = null)) }
        val withoutHost = createViewModel()
        runCurrent()
        assertNull(withoutHost.loaded().hostUrl)
    }

    @Test
    fun `開催終了でレポートがあれば活動レポートを最初に開く`() = runTest(dispatcher) {
        sleep = 1000.hours
        repository.report = { EventReportResult.Found(REPORT) }
        val viewModel = createViewModel()
        runCurrent()
        assertEquals(EventDetailTab.REPORT, viewModel.uiState.value.selectedTab)
        assertEquals(ReportUiState.Posted(REPORT), viewModel.loaded().report)
    }

    @Test
    fun `選んだタブは作り直しても残る`() = runTest(dispatcher) {
        sleep = 1000.hours
        repository.report = { EventReportResult.Found(REPORT) }
        val viewModel = createViewModel()
        runCurrent()
        viewModel.onTabSelect(EventDetailTab.DETAIL)
        assertEquals(EventDetailTab.DETAIL, viewModel.uiState.value.selectedTab)
        // 保存するのは画面の状態だけで、イベントの内容は残さない
        assertEquals(setOf("tab"), savedState.keys())

        val recreated = createViewModel(SavedStateHandle(mapOf("tab" to savedState.get<String>("tab"))))
        runCurrent()
        assertEquals(EventDetailTab.DETAIL, recreated.uiState.value.selectedTab)
    }

    @Test
    fun `404と410はそれぞれの表示にし、レポートを待たない`() = runTest(dispatcher) {
        repository.report = { CompletableDeferred<EventReportResult>().await() }
        repository.detail = { EventDetailResult.NotFound }
        val notFound = createViewModel()
        advanceUntilIdle()
        assertEquals(EventDetailContent.NotFound, notFound.content())

        repository.detail = { EventDetailResult.Cancelled }
        val cancelled = createViewModel()
        advanceUntilIdle()
        assertEquals(EventDetailContent.Cancelled, cancelled.content())
    }

    @Test
    fun `失敗したら理由を出し、再試行の結果が成功にも404にも410にも変わる`() = runTest(dispatcher) {
        listOf(
            EventDetailResult.NotFound to EventDetailContent.NotFound,
            EventDetailResult.Cancelled to EventDetailContent.Cancelled,
        ).forEach { (result, expected) ->
            repository.detail = { throw EventFetchException(EventFetchError.RATE_LIMITED) }
            val viewModel = createViewModel()
            advanceUntilIdle()
            assertEquals(EventDetailContent.Error(EventFetchError.RATE_LIMITED), viewModel.content())

            repository.detail = { result }
            viewModel.onRetry()
            assertEquals(EventDetailContent.Loading, viewModel.content())
            advanceUntilIdle()
            assertEquals(expected, viewModel.content())
        }

        repository.detail = { throw EventFetchException(EventFetchError.NETWORK) }
        val viewModel = createViewModel()
        advanceUntilIdle()
        repository.detail = { EventDetailResult.Found(EVENT) }
        viewModel.onRetry()
        runCurrent()
        assertEquals(EVENT, viewModel.loaded().event)
    }

    @Test
    fun `レポートだけ失敗したら詳細は出したまま、レポートを再試行できる`() = runTest(dispatcher) {
        repository.report = { throw EventFetchException(EventFetchError.SERVER) }
        val viewModel = createViewModel()
        runCurrent()
        assertEquals(ReportUiState.Error(EventFetchError.SERVER), viewModel.loaded().report)

        viewModel.onTabSelect(EventDetailTab.REPORT)
        repository.report = { EventReportResult.NotPosted }
        viewModel.onReportRetry()
        assertEquals(ReportUiState.Loading, viewModel.loaded().report)
        runCurrent()
        assertEquals(ReportUiState.NotPosted, viewModel.loaded().report)
        assertEquals(EventDetailTab.REPORT, viewModel.uiState.value.selectedTab)
    }

    @Test
    fun `レポートの410は、イベントの取りやめとして扱う`() = runTest(dispatcher) {
        repository.report = { throw EventFetchException(EventFetchError.SERVER) }
        val viewModel = createViewModel()
        runCurrent()
        repository.report = { EventReportResult.EventCancelled }
        viewModel.onReportRetry()
        advanceUntilIdle()
        assertEquals(EventDetailContent.Cancelled, viewModel.content())

        val reopened = createViewModel()
        advanceUntilIdle()
        assertEquals(EventDetailContent.Cancelled, reopened.content())
    }

    @Test
    fun `期限と開始と終了をまたいだら表示を変え、開いているタブは変えない`() = runTest(dispatcher) {
        repository.report = { EventReportResult.Found(REPORT) }
        val viewModel = createViewModel()
        runCurrent()
        assertEquals(ApplyButtonState.APPLY, viewModel.loaded().applyButton)

        advanceTimeBy(1.hours + 2.seconds)
        assertEquals(EventDisplayStatus.ENDED_REGISTRATION, viewModel.loaded().status)
        assertEquals(ApplyButtonState.CLOSED, viewModel.loaded().applyButton)
        assertNull(viewModel.loaded().applyUrl)

        advanceTimeBy(1.hours)
        assertEquals(EventDisplayStatus.ONGOING, viewModel.loaded().status)

        advanceTimeBy(1.hours)
        assertEquals(EventDisplayStatus.CLOSED, viewModel.loaded().status)
        assertEquals(EventDetailTab.DETAIL, viewModel.uiState.value.selectedTab)
    }

    @Test
    fun `端末が眠っていてタイマーが進まなくても、戻ってきたら表示を変える`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        runCurrent()
        assertEquals(EventDisplayStatus.FEW_LEFT, viewModel.loaded().status)
        sleep = 1.hours + 1.seconds
        viewModel.onResume()
        assertEquals(EventDisplayStatus.ENDED_REGISTRATION, viewModel.loaded().status)
    }

    private class FakeEventRepository : EventRepository {
        var detail: suspend () -> EventDetailResult = { EventDetailResult.Found(EVENT) }
        var report: suspend () -> EventReportResult = { EventReportResult.NotPosted }
        val requestedIds = mutableListOf<String>()

        override suspend fun fetchEventDetail(eventId: String): EventDetailResult {
            requestedIds += eventId
            return detail()
        }

        override suspend fun fetchEventReport(eventId: String): EventReportResult {
            requestedIds += eventId
            return report()
        }

        override suspend fun fetchEvents(query: EventListQuery, offset: Int, limit: Int): EventPage = error("詳細では使わない")

        override suspend fun fetchTags(): List<Tag> = notUsed()

        private fun notUsed(): Nothing = error("詳細では使わない")
    }

    private companion object {
        // 開始時刻の 1 時間後に締め切り、2 時間後に始まり、3 時間後に終わる
        val EVENT = EventDetail(
            id = "e1",
            title = "サクラ観察会",
            description = "",
            location = "東京都新宿御苑",
            eventDate = Instant.parse("2026-06-22T05:00:00Z"),
            endDate = Instant.parse("2026-06-22T06:00:00Z"),
            applicationDeadline = Instant.parse("2026-06-22T04:00:00Z"),
            host = null,
            tags = emptyList(),
            costs = emptyList(),
            items = emptyList(),
            capacity = null,
            participantCount = 0,
            imageUrl = null,
            attachments = emptyList(),
            externalUrl = null,
        )
        val REPORT = EventReport(
            content = "138匹でした。",
            createdAt = null,
            imageUrls = emptyList(),
            attachments = emptyList(),
            externalUrl = null,
        )
    }
}
