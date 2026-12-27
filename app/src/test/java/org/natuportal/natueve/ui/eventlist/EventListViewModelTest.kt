package org.natuportal.natueve.ui.eventlist

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.natuportal.natueve.domain.event.ConditionFilterLabel
import org.natuportal.natueve.domain.event.EventDetailResult
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.domain.event.EventFetchError
import org.natuportal.natueve.domain.event.EventFetchException
import org.natuportal.natueve.domain.event.EventHost
import org.natuportal.natueve.domain.event.EventListQuery
import org.natuportal.natueve.domain.event.EventPage
import org.natuportal.natueve.domain.event.EventReportResult
import org.natuportal.natueve.domain.event.EventRepository
import org.natuportal.natueve.domain.event.EventSort
import org.natuportal.natueve.domain.event.EventStatusFilter
import org.natuportal.natueve.domain.event.EventSummary
import org.natuportal.natueve.domain.event.Tag
import org.natuportal.natueve.domain.region.RegionFilterLabel
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class EventListViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeEventRepository()

    // 2026-06-22 12:00 JST
    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-06-22T03:00:00Z")
    }

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = EventListViewModel("https://web.example", repository, { it.lowercase() }, clock)

    private fun EventListUiState.events() = assertIs<EventListContent.Loaded>(content).events

    @Test
    fun `起動すると読み込み中になり、読み込めたらカードを出す`() = runTest(dispatcher) {
        repository.pages += page(ids = (1..20).map { "e$it" }, totalCount = 45)
        val viewModel = createViewModel()

        assertEquals(EventListContent.Loading, viewModel.uiState.value.content)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(20, state.events().size)
        assertEquals(45, state.totalCount)
        assertEquals(LoadMoreState.Idle, state.loadMore)
        assertEquals(EventDisplayStatus.OPEN, state.events().first().status)
        assertEquals(EventListQuery(), repository.requests.single().query)
        assertEquals(0, repository.requests.single().offset)
    }

    @Test
    fun `下までスクロールすると続きを読み込み、すべて読めたら終わりにする`() = runTest(dispatcher) {
        repository.pages += page(ids = (1..20).map { "e$it" }, totalCount = 25)
        repository.pages += page(ids = (21..25).map { "e$it" }, totalCount = 25)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onLoadMore()
        assertEquals(LoadMoreState.Loading, viewModel.uiState.value.loadMore)
        // 読み込み中にもう一度呼ばれても、二重に読まない
        viewModel.onLoadMore()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(25, state.events().size)
        assertEquals(LoadMoreState.End, state.loadMore)
        assertEquals(listOf(0, 20), repository.requests.map { it.offset })

        viewModel.onLoadMore()
        advanceUntilIdle()
        assertEquals(2, repository.requests.size)
    }

    @Test
    fun `最初の読み込みに失敗したらエラーを出し、再試行で読み直す`() = runTest(dispatcher) {
        repository.failures += EventFetchError.NETWORK
        repository.pages += page(ids = listOf("e1"), totalCount = 1)
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(EventListContent.Error(EventFetchError.NETWORK), viewModel.uiState.value.content)

        viewModel.onRetry()
        assertEquals(EventListContent.Loading, viewModel.uiState.value.content)
        advanceUntilIdle()
        assertEquals(listOf("e1"), viewModel.uiState.value.events().map { it.id })
    }

    @Test
    fun `続きの読み込みに失敗したら一覧は残して再試行できる`() = runTest(dispatcher) {
        repository.pages += page(ids = (1..20).map { "e$it" }, totalCount = 30)
        repository.failures += null
        repository.failures += EventFetchError.RATE_LIMITED
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onLoadMore()
        advanceUntilIdle()
        assertEquals(LoadMoreState.Error(EventFetchError.RATE_LIMITED), viewModel.uiState.value.loadMore)
        assertEquals(20, viewModel.uiState.value.events().size)
    }

    @Test
    fun `続きの読み込み中に更新して失敗しても、続きを読み込める`() = runTest(dispatcher) {
        repository.pages += page(ids = (1..20).map { "e$it" }, totalCount = 30)
        val viewModel = createViewModel()
        advanceUntilIdle()

        // 続きの読み込みを止めたまま、更新する
        val slow = CompletableDeferred<EventPage>()
        repository.deferred = slow
        viewModel.onLoadMore()
        assertEquals(LoadMoreState.Loading, viewModel.uiState.value.loadMore)

        repository.deferred = null
        repository.failures += EventFetchError.NETWORK
        viewModel.onRefresh()
        advanceUntilIdle()
        assertEquals(EventFetchError.NETWORK, viewModel.uiState.value.refreshError)
        assertEquals(LoadMoreState.Idle, viewModel.uiState.value.loadMore)

        repository.pages += page(ids = (21..30).map { "e$it" }, totalCount = 30)
        viewModel.onLoadMore()
        advanceUntilIdle()
        assertEquals(30, viewModel.uiState.value.events().size)
        assertEquals(20, repository.requests.last().offset)
    }

    @Test
    fun `引っぱって更新に失敗したら一覧は残して知らせる`() = runTest(dispatcher) {
        repository.pages += page(ids = listOf("e1"), totalCount = 1)
        repository.failures += null
        repository.failures += EventFetchError.SERVER
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onRefresh()
        assertTrue(viewModel.uiState.value.isRefreshing)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(false, state.isRefreshing)
        assertEquals(EventFetchError.SERVER, state.refreshError)
        assertEquals(listOf("e1"), state.events().map { it.id })

        viewModel.onRefreshErrorShown()
        assertNull(viewModel.uiState.value.refreshError)
    }

    @Test
    fun `検索ボタンを押すとキーワードで読み直し、入力中は読み直さない`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onSearchTextChange("  桜　東京 ")
        advanceUntilIdle()
        assertEquals(1, repository.requests.size)

        viewModel.onSearch()
        advanceUntilIdle()
        assertEquals("桜　東京", viewModel.uiState.value.searchText)
        assertEquals(listOf("桜", "東京"), repository.requests.last().query.keywords)
        assertEquals(0, repository.requests.last().offset)

        // 同じキーワードでもう一度押しても読み直さない
        viewModel.onSearch()
        advanceUntilIdle()
        assertEquals(2, repository.requests.size)
    }

    @Test
    fun `並び替えと活動レポートありで読み直す`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onSortChange(EventSort.CREATED_AT)
        advanceUntilIdle()
        assertEquals(EventSort.CREATED_AT, repository.requests.last().query.sort)

        viewModel.onHasReportToggle()
        advanceUntilIdle()
        assertTrue(repository.requests.last().query.hasReport)
        assertEquals(3, repository.requests.size)
    }

    @Test
    fun `地域は絞り込みを押したときだけ適用し、内容が同じなら読み直さない`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onRegionFilterClick()
        viewModel.onPrefectureToggle("兵庫県")
        advanceUntilIdle()
        assertEquals(1, repository.requests.size)

        viewModel.onRegionApply()
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertNull(state.regionSheet)
        assertEquals(RegionFilterLabel.Single("兵庫県"), state.regionLabel)
        assertEquals(listOf("兵庫県"), repository.requests.last().query.locations)

        viewModel.onRegionFilterClick()
        viewModel.onRegionApply()
        advanceUntilIdle()
        assertEquals(2, repository.requests.size)

        viewModel.onRegionClear()
        advanceUntilIdle()
        assertEquals(RegionFilterLabel.None, viewModel.uiState.value.regionLabel)
        assertEquals(emptyList(), repository.requests.last().query.locations)
    }

    @Test
    fun `地域のツリーは開いた地方と都道府県の配下だけを出す`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onRegionFilterClick()
        assertEquals(8, viewModel.uiState.value.regionSheet!!.rows.size)

        viewModel.onRegionExpandToggle("近畿")
        viewModel.onPrefectureExpandToggle("兵庫県")
        val rows = viewModel.uiState.value.regionSheet!!.rows
        assertTrue(rows.any { it.kind == RegionRowKind.CITY && it.name == "神戸市" && it.prefectureName == "兵庫県" })
        assertTrue(rows.none { it.kind == RegionRowKind.PREFECTURE && it.name == "東京都" })
    }

    @Test
    fun `タグと開催状況は絞り込みを押したときだけ適用する`() = runTest(dispatcher) {
        repository.tags = listOf(Tag("t1", "ホタル"))
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onConditionFilterClick()
        viewModel.onTagToggle("t1")
        assertEquals(setOf("t1"), viewModel.uiState.value.conditionSheet!!.draft.tagIds)
        viewModel.onConditionApply()
        advanceUntilIdle()
        assertEquals(ConditionFilterLabel.SingleTag("ホタル"), viewModel.uiState.value.conditionLabel)
        assertEquals(setOf("t1"), repository.requests.last().query.tagIds)

        viewModel.onConditionFilterClick()
        viewModel.onStatusToggle(EventStatusFilter.ENDED)
        viewModel.onConditionApply()
        advanceUntilIdle()
        assertEquals(ConditionFilterLabel.Count(2), viewModel.uiState.value.conditionLabel)
        assertEquals(setOf(EventStatusFilter.ENDED), repository.requests.last().query.statuses)
    }

    @Test
    fun `条件を変えたら読み込み中の古い結果は使わない`() = runTest(dispatcher) {
        val slow = CompletableDeferred<EventPage>()
        repository.deferred = slow
        val viewModel = createViewModel()
        advanceUntilIdle()

        repository.deferred = null
        repository.pages += page(ids = listOf("new"), totalCount = 1)
        viewModel.onSortChange(EventSort.CREATED_AT)
        advanceUntilIdle()
        slow.complete(page(ids = listOf("old"), totalCount = 1))
        advanceUntilIdle()

        assertEquals(listOf("new"), viewModel.uiState.value.events().map { it.id })
    }

    private fun page(ids: List<String>, totalCount: Int) = EventPage(
        events = ids.map(::event),
        totalCount = totalCount,
        fetchedCount = ids.size,
    )

    private fun event(id: String) = EventSummary(
        id = id,
        title = "イベント $id",
        location = "東京都",
        eventDate = Instant.parse("2026-07-01T01:00:00Z"),
        endDate = null,
        applicationDeadline = null,
        host = EventHost(profileId = "p", displayName = null, avatarUrl = null),
        tags = emptyList(),
        thumbnailUrl = null,
        hasReport = false,
        isCancelled = false,
    )

    private data class Request(val query: EventListQuery, val offset: Int, val limit: Int)

    // 呼ばれた条件を記録し、用意した結果を順に返す偽物
    private class FakeEventRepository : EventRepository {
        val requests = mutableListOf<Request>()
        val pages = ArrayDeque<EventPage>()

        // null は成功として扱う
        val failures = ArrayDeque<EventFetchError?>()
        var deferred: CompletableDeferred<EventPage>? = null
        var tags: List<Tag> = emptyList()

        override suspend fun fetchEvents(query: EventListQuery, offset: Int, limit: Int): EventPage {
            requests += Request(query, offset, limit)
            deferred?.let { return it.await() }
            failures.removeFirstOrNull()?.let { throw EventFetchException(it) }
            return pages.removeFirstOrNull() ?: EventPage(events = emptyList(), totalCount = 0, fetchedCount = 0)
        }

        override suspend fun fetchTags(): List<Tag> = tags

        override suspend fun fetchEventDetail(eventId: String): EventDetailResult = error("一覧では使わない")

        override suspend fun fetchEventReport(eventId: String): EventReportResult = error("一覧では使わない")
    }
}
