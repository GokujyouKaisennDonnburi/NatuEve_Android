package org.natuportal.natueve.ui.eventlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.natuportal.natueve.domain.event.EVENT_LIST_PAGE_SIZE
import org.natuportal.natueve.domain.event.EventConditionFilter
import org.natuportal.natueve.domain.event.EventFetchException
import org.natuportal.natueve.domain.event.EventListPaging
import org.natuportal.natueve.domain.event.EventListQuery
import org.natuportal.natueve.domain.event.EventRepository
import org.natuportal.natueve.domain.event.EventSort
import org.natuportal.natueve.domain.event.EventStatusFilter
import org.natuportal.natueve.domain.event.EventSummary
import org.natuportal.natueve.domain.event.Tag
import org.natuportal.natueve.domain.event.TagNameNormalizer
import org.natuportal.natueve.domain.event.eventLocalDate
import org.natuportal.natueve.domain.event.frequentTags
import org.natuportal.natueve.domain.event.label
import org.natuportal.natueve.domain.event.parseSearchKeywords
import org.natuportal.natueve.domain.event.resolveEventStatus
import org.natuportal.natueve.domain.event.searchTags
import org.natuportal.natueve.domain.event.shouldShowReportLabel
import org.natuportal.natueve.domain.region.RegionSelection
import org.natuportal.natueve.domain.region.Regions
import org.natuportal.natueve.domain.region.buildLocationFilters
import org.natuportal.natueve.domain.region.cityStatus
import org.natuportal.natueve.domain.region.label
import org.natuportal.natueve.domain.region.prefectureStatus
import org.natuportal.natueve.domain.region.regionStatus
import org.natuportal.natueve.domain.region.toggleCity
import org.natuportal.natueve.domain.region.togglePrefecture
import org.natuportal.natueve.domain.region.toggleRegion
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * イベント一覧画面の ViewModel。
 *
 * 絞り込みは Web と同じく「選んでいる途中（ドラフト）」と「適用済み」の 2 段階で持つ。
 * ドラフトはシートを閉じても残り、「絞り込み」を押したときに適用済みへ移して一覧を読み直す。
 */
@Suppress("TooManyFunctions")
class EventListViewModel(
    webBaseUrl: String,
    private val repository: EventRepository,
    private val tagNameNormalizer: TagNameNormalizer,
    private val clock: Clock = Clock.System,
) : ViewModel(),
    EventListActions {
    private val _uiState = MutableStateFlow(EventListUiState(webBaseUrl = webBaseUrl))
    val uiState: StateFlow<EventListUiState> = _uiState.asStateFlow()

    // 適用済みの条件
    private var appliedKeywords: List<String> = emptyList()
    private var appliedRegions = RegionSelection()
    private var appliedConditions = EventConditionFilter()

    // 選んでいる途中の条件（シートを閉じても残す）
    private var regionDraft = RegionSelection()
    private var expandedRegions: Set<String> = emptySet()
    private var expandedPrefectures: Set<String> = emptySet()
    private var conditionDraft = EventConditionFilter()
    private var tagQuery = ""

    private var tags: List<Tag> = emptyList()
    private var paging = EventListPaging()
    private var firstPageJob: Job? = null
    private var loadMoreJob: Job? = null
    private var tagsJob: Job? = null

    init {
        loadTags()
        reload(FirstPageMode.INITIAL)
    }

    // ---- 検索・並び替え・活動レポートあり ----

    override fun onSearchTextChange(text: String) {
        _uiState.update { it.copy(searchText = text) }
    }

    /** 検索ボタン（またはキーボードの検索）を押したとき。前後の空白を除いた文字列で検索する。 */
    override fun onSearch() {
        val text = _uiState.value.searchText.trim()
        _uiState.update { it.copy(searchText = text) }
        val keywords = parseSearchKeywords(text)
        if (keywords == appliedKeywords) return
        appliedKeywords = keywords
        reload(FirstPageMode.INITIAL)
    }

    override fun onSortChange(sort: EventSort) {
        if (sort == _uiState.value.sort) return
        _uiState.update { it.copy(sort = sort) }
        reload(FirstPageMode.INITIAL)
    }

    override fun onHasReportToggle() {
        _uiState.update { it.copy(hasReport = !it.hasReport) }
        reload(FirstPageMode.INITIAL)
    }

    // ---- 地域 ----

    override fun onRegionFilterClick() = publishRegionSheet()

    override fun onRegionSheetDismiss() {
        _uiState.update { it.copy(regionSheet = null) }
    }

    override fun onRegionToggle(regionName: String) {
        regionDraft = regionDraft.toggleRegion(regionName)
        publishRegionSheet()
    }

    override fun onPrefectureToggle(prefectureName: String) {
        regionDraft = regionDraft.togglePrefecture(prefectureName)
        publishRegionSheet()
    }

    override fun onCityToggle(prefectureName: String, cityName: String) {
        regionDraft = regionDraft.toggleCity(prefectureName, cityName)
        publishRegionSheet()
    }

    override fun onRegionExpandToggle(regionName: String) {
        expandedRegions = expandedRegions.toggle(regionName)
        publishRegionSheet()
    }

    override fun onPrefectureExpandToggle(prefectureName: String) {
        expandedPrefectures = expandedPrefectures.toggle(prefectureName)
        publishRegionSheet()
    }

    /** 「絞り込み」: ドラフトを適用済みへ移して閉じる。内容が変わらなければ読み直さない。 */
    override fun onRegionApply() {
        _uiState.update { it.copy(regionSheet = null) }
        if (regionDraft == appliedRegions) return
        appliedRegions = regionDraft
        publishFilterLabels()
        reload(FirstPageMode.INITIAL)
    }

    /** 「クリア」: ドラフトと適用済みをどちらも空にする。シートは閉じない（Web と同じ）。 */
    override fun onRegionClear() {
        regionDraft = RegionSelection()
        expandedRegions = emptySet()
        expandedPrefectures = emptySet()
        publishRegionSheet()
        if (appliedRegions.isEmpty) return
        appliedRegions = RegionSelection()
        publishFilterLabels()
        reload(FirstPageMode.INITIAL)
    }

    // ---- 絞り込み（タグ・開催状況） ----

    override fun onConditionFilterClick() {
        if (tags.isEmpty()) loadTags()
        publishConditionSheet()
    }

    override fun onConditionSheetDismiss() {
        _uiState.update { it.copy(conditionSheet = null) }
    }

    override fun onTagQueryChange(text: String) {
        tagQuery = text
        publishConditionSheet()
    }

    override fun onTagToggle(tagId: String) {
        conditionDraft = conditionDraft.toggleTag(tagId)
        publishConditionSheet()
    }

    override fun onStatusToggle(status: EventStatusFilter) {
        conditionDraft = conditionDraft.toggleStatus(status)
        publishConditionSheet()
    }

    /** 「絞り込み」: ドラフトを適用済みへ移して閉じる。内容が変わらなければ読み直さない。 */
    override fun onConditionApply() {
        _uiState.update { it.copy(conditionSheet = null) }
        if (conditionDraft == appliedConditions) return
        appliedConditions = conditionDraft
        publishFilterLabels()
        reload(FirstPageMode.INITIAL)
    }

    /** 「クリア」: ドラフトと適用済みをどちらも空にする。シートは閉じない（Web と同じ）。 */
    override fun onConditionClear() {
        conditionDraft = EventConditionFilter()
        publishConditionSheet()
        if (appliedConditions.count == 0) return
        appliedConditions = EventConditionFilter()
        publishFilterLabels()
        reload(FirstPageMode.INITIAL)
    }

    // ---- 読み込み ----

    /** 引っぱって更新。表示中の一覧は残したまま、最初のページから読み直す。 */
    override fun onRefresh() = reload(FirstPageMode.REFRESH)

    /** 最初の読み込みに失敗したときの再試行。 */
    override fun onRetry() = reload(FirstPageMode.INITIAL)

    override fun onRefreshErrorShown() {
        _uiState.update { it.copy(refreshError = null) }
    }

    /** 一覧の終わり近くまでスクロールしたとき、または続きの読み込みの再試行。 */
    override fun onLoadMore() {
        val state = _uiState.value
        val canLoad = state.content is EventListContent.Loaded &&
            !state.isRefreshing &&
            firstPageJob?.isActive != true &&
            loadMoreJob?.isActive != true &&
            paging.hasMore
        if (!canLoad) return
        val query = currentQuery()
        val offset = paging.nextOffset
        _uiState.update { it.copy(loadMore = LoadMoreState.Loading) }
        loadMoreJob = viewModelScope.launch {
            try {
                val page = repository.fetchEvents(query, offset, EVENT_LIST_PAGE_SIZE)
                paging = paging.append(page)
                publishEvents()
            } catch (e: EventFetchException) {
                _uiState.update { it.copy(loadMore = LoadMoreState.Error(e.error)) }
            }
        }
    }

    private enum class FirstPageMode { INITIAL, REFRESH }

    private fun reload(mode: FirstPageMode) {
        firstPageJob?.cancel()
        loadMoreJob?.cancel()
        val query = currentQuery()
        _uiState.update {
            when (mode) {
                FirstPageMode.INITIAL -> it.copy(
                    content = EventListContent.Loading,
                    isRefreshing = false,
                    loadMore = LoadMoreState.Idle,
                    totalCount = 0,
                )

                // 続きの読み込みを取り消したので、Loading のまま残さない（更新に失敗しても続きを読めるように）
                FirstPageMode.REFRESH -> it.copy(
                    isRefreshing = true,
                    loadMore = if (paging.hasMore) LoadMoreState.Idle else LoadMoreState.End,
                )
            }
        }
        if (mode == FirstPageMode.INITIAL) paging = EventListPaging()
        firstPageJob = viewModelScope.launch {
            try {
                val page = repository.fetchEvents(query, offset = 0, limit = EVENT_LIST_PAGE_SIZE)
                paging = EventListPaging.first(page)
                publishEvents()
            } catch (e: EventFetchException) {
                _uiState.update {
                    // 表示中の一覧があれば残し、更新の失敗だけを知らせる
                    if (mode == FirstPageMode.REFRESH && it.content is EventListContent.Loaded) {
                        it.copy(isRefreshing = false, refreshError = e.error)
                    } else {
                        it.copy(isRefreshing = false, content = EventListContent.Error(e.error))
                    }
                }
            }
        }
    }

    private fun loadTags() {
        if (tagsJob?.isActive == true) return
        tagsJob = viewModelScope.launch {
            // タグが読めなくても一覧は使えるので、失敗は黙って次の機会に読み直す
            tags = try {
                repository.fetchTags()
            } catch (_: EventFetchException) {
                return@launch
            }
            publishFilterLabels()
            if (_uiState.value.conditionSheet != null) publishConditionSheet()
        }
    }

    private fun currentQuery(): EventListQuery {
        val state = _uiState.value
        return EventListQuery(
            keywords = appliedKeywords,
            tagIds = appliedConditions.tagIds,
            statuses = appliedConditions.statuses,
            locations = appliedRegions.buildLocationFilters(),
            hasReport = state.hasReport,
            sort = state.sort,
        )
    }

    private fun publishEvents() {
        val now = clock.now()
        val cards = paging.events.map { it.toCardUiModel(now) }
        _uiState.update {
            it.copy(
                content = EventListContent.Loaded(cards),
                totalCount = paging.totalCount,
                isRefreshing = false,
                loadMore = if (paging.hasMore) LoadMoreState.Idle else LoadMoreState.End,
            )
        }
    }

    private fun publishFilterLabels() {
        _uiState.update {
            it.copy(
                regionLabel = appliedRegions.label(),
                conditionLabel = appliedConditions.label(tags),
            )
        }
    }

    private fun publishRegionSheet() {
        _uiState.update { it.copy(regionSheet = RegionSheetUiState(rows = buildRegionRows())) }
    }

    private fun publishConditionSheet() {
        val frequent = frequentTags(paging.events)
        val frequentIds = frequent.mapTo(HashSet()) { it.id }
        val sheet = ConditionSheetUiState(
            tagQuery = tagQuery,
            tagSuggestions = searchTags(tags, tagQuery, conditionDraft.tagIds, tagNameNormalizer),
            otherSelectedTags = tags.filter { it.id in conditionDraft.tagIds && it.id !in frequentIds },
            frequentTags = frequent,
            hasTags = tags.isNotEmpty(),
            draft = conditionDraft,
        )
        _uiState.update { it.copy(conditionSheet = sheet) }
    }

    // 地域のツリーを、開いている地方・都道府県の配下だけを含む行の並びにする
    private fun buildRegionRows(): List<RegionRowUiModel> = buildList {
        for (region in Regions.all) {
            val regionExpanded = region.name in expandedRegions
            add(
                RegionRowUiModel(
                    kind = RegionRowKind.REGION,
                    name = region.name,
                    prefectureName = null,
                    status = regionDraft.regionStatus(region.name),
                    isExpanded = regionExpanded,
                ),
            )
            if (!regionExpanded) continue
            for (prefecture in region.prefectures) {
                val prefectureExpanded = prefecture.name in expandedPrefectures
                add(
                    RegionRowUiModel(
                        kind = RegionRowKind.PREFECTURE,
                        name = prefecture.name,
                        prefectureName = null,
                        status = regionDraft.prefectureStatus(prefecture.name),
                        isExpanded = prefectureExpanded,
                    ),
                )
                if (!prefectureExpanded) continue
                prefecture.cities.forEach { city ->
                    add(
                        RegionRowUiModel(
                            kind = RegionRowKind.CITY,
                            name = city.name,
                            prefectureName = prefecture.name,
                            status = regionDraft.cityStatus(prefecture.name, city.name),
                            isExpanded = false,
                        ),
                    )
                }
            }
        }
    }

    private fun EventSummary.toCardUiModel(now: Instant): EventCardUiModel {
        val status = resolveEventStatus(this, now)
        return EventCardUiModel(
            id = id,
            title = title,
            location = location,
            date = eventLocalDate(),
            status = status,
            showReportLabel = shouldShowReportLabel(status, hasReport),
            tagNames = tags.map { it.name },
            hostName = host.displayName,
            hostAvatarUrl = host.avatarUrl,
            thumbnailUrl = thumbnailUrl,
        )
    }

    private fun Set<String>.toggle(value: String): Set<String> = if (value in this) this - value else this + value
}
