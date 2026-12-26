package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.domain.event.EventSort
import org.natuportal.natueve.domain.event.EventStatusFilter
import org.natuportal.natueve.ui.SiteHeader
import org.natuportal.natueve.ui.theme.NatuEveTheme
import org.natuportal.natueve.ui.theme.leafPatternBackground
import kotlin.math.roundToInt

/** 起動時に表示するイベント一覧画面。ViewModel は Koin から受け取る。 */
@Composable
fun EventListRoute(
    onOpenComingSoon: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EventListViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // 画面には操作のインターフェースだけを渡し、ViewModel そのものは渡さない
    val actions: EventListActions = viewModel
    EventListScreen(
        uiState = uiState,
        actions = actions,
        onOpenComingSoon = onOpenComingSoon,
        modifier = modifier,
    )
}

/**
 * イベント一覧画面（Web の /event-list に当たる）。UiState を描き、操作を [actions] に伝えるだけ。
 *
 * @param onOpenComingSoon まだ無い画面へのリンクを押した。
 */
@Composable
fun EventListScreen(
    uiState: EventListUiState,
    actions: EventListActions,
    onOpenComingSoon: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    RefreshErrorEffect(uiState = uiState, actions = actions, snackbarHostState = snackbarHostState)
    val windowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val sideInsets = windowInsets.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val layout = rememberEventListLayout(sideInsets)
    val gridState = rememberLazyGridState()
    val scrollToSearch = rememberScrollToSearch(gridState)
    val showsBackToSearch by rememberBackToSearchVisible(gridState = gridState, headingIndex = HEADING_INDEX)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { SiteHeader(isCompact = layout.isCompact, windowInsets = windowInsets) },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            BackToSearchButton(
                visible = showsBackToSearch,
                isCompact = layout.isCompact,
                onClick = scrollToSearch::invoke,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = windowInsets,
    ) { innerPadding ->
        EventGrid(
            uiState = uiState,
            actions = actions,
            layout = layout,
            sideInsets = sideInsets,
            innerPadding = innerPadding,
            gridState = gridState,
            scrollToSearch = scrollToSearch,
            snackbarHostState = snackbarHostState,
            onOpenComingSoon = onOpenComingSoon,
        )
    }

    uiState.regionSheet?.let { RegionFilterSheet(state = it, actions = actions) }
    uiState.conditionSheet?.let { ConditionFilterSheet(state = it, actions = actions) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventGrid(
    uiState: EventListUiState,
    actions: EventListActions,
    layout: EventListLayout,
    sideInsets: PaddingValues,
    innerPadding: PaddingValues,
    gridState: LazyGridState,
    scrollToSearch: ScrollToSearch,
    snackbarHostState: SnackbarHostState,
    onOpenComingSoon: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loadedCount = (uiState.content as? EventListContent.Loaded)?.events?.size ?: 0
    LoadMoreEffect(
        gridState = gridState,
        loadMore = uiState.loadMore,
        loadedCount = loadedCount,
        onLoadMore = actions::onLoadMore,
    )
    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = actions::onRefresh,
        modifier = modifier
            .fillMaxSize()
            .padding(top = innerPadding.calculateTopPadding())
            .leafPatternBackground(),
    ) {
        val layoutDirection = LocalLayoutDirection.current
        val startPadding = sideInsets.calculateStartPadding(layoutDirection) + layout.sidePadding
        // edge-to-edge: 一覧はナビゲーションバーの下まで描き、最後の項目だけを持ち上げる
        LazyVerticalGrid(
            columns = GridCells.Fixed(layout.columns),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = startPadding,
                end = sideInsets.calculateEndPadding(layoutDirection) + layout.sidePadding,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(layout.columnGap),
        ) {
            fullWidthItem(key = "top") {
                HeroAndControls(
                    uiState = uiState,
                    actions = actions,
                    layout = layout,
                    sideInsets = sideInsets,
                    startPadding = startPadding,
                    snackbarHostState = snackbarHostState,
                    scrollToSearch = scrollToSearch,
                    onOpenComingSoon = onOpenComingSoon,
                )
            }
            fullWidthItem(key = "heading") {
                ListHeading(uiState = uiState, layout = layout)
            }
            eventListContent(uiState = uiState, actions = actions, layout = layout)
        }
    }
}

// 更新に失敗した理由を一度だけ知らせる
@Composable
private fun RefreshErrorEffect(
    uiState: EventListUiState,
    actions: EventListActions,
    snackbarHostState: SnackbarHostState,
) {
    val message = uiState.refreshError?.text()
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            actions.onRefreshErrorShown()
        }
    }
}

@Composable
private fun rememberEventListLayout(sideInsets: PaddingValues): EventListLayout {
    val windowSize = LocalWindowInfo.current.containerSize
    val layoutDirection = LocalLayoutDirection.current
    return with(LocalDensity.current) {
        eventListLayout(
            width = windowSize.width.toDp(),
            height = windowSize.height.toDp(),
            horizontalInsets = sideInsets.calculateStartPadding(layoutDirection) +
                sideInsets.calculateEndPadding(layoutDirection),
        )
    }
}

/**
 * ヒーローと、その下端に半分重ねる検索の行。
 * 重なった部分も押せるように、検索の行を手前に置いて 1 つの項目にまとめる。
 */
@Composable
private fun HeroAndControls(
    uiState: EventListUiState,
    actions: EventListActions,
    layout: EventListLayout,
    sideInsets: PaddingValues,
    startPadding: Dp,
    snackbarHostState: SnackbarHostState,
    scrollToSearch: ScrollToSearch,
    onOpenComingSoon: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val noAppText = stringResource(R.string.event_list_no_app_to_open)
    Column(modifier = modifier) {
        EventListHero(
            layout = layout,
            contentPadding = sideInsets,
            onShowEvents = scrollToSearch::invoke,
            onOpenComingSoon = onOpenComingSoon,
            onOpenVideo = { url ->
                try {
                    uriHandler.openUri(url)
                } catch (_: IllegalArgumentException) {
                    // 開けるアプリが無い
                    scope.launch { snackbarHostState.showSnackbar(noAppText) }
                }
            },
            modifier = Modifier.fullBleed(screenWidth = layout.screenWidth, startPadding = startPadding),
        )
        EventListControls(
            uiState = uiState,
            actions = actions,
            layout = layout,
            modifier = Modifier
                .overlapAbove(SEARCH_BAR_HEIGHT / 2)
                .onPlaced { scrollToSearch.searchTop = it.positionInParent().y.roundToInt() }
                .padding(
                    bottom = when (layout.shape) {
                        ScreenShape.COMPACT -> 14.dp
                        ScreenShape.MEDIUM -> 20.dp
                        ScreenShape.DESKTOP -> 22.dp
                    },
                ),
        )
    }
}

// 一覧の左右の余白を打ち消して、画面の幅いっぱいに広げる
private fun Modifier.fullBleed(screenWidth: Dp, startPadding: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints.fixedWidth(screenWidth.roundToPx()))
    layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(-startPadding.roundToPx(), 0) }
}

// 自分の上端を、すぐ上の部品に [overlap] だけ重ねる
private fun Modifier.overlapAbove(overlap: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val overlapPx = overlap.roundToPx()
    layout(placeable.width, placeable.height - overlapPx) { placeable.place(0, -overlapPx) }
}

// 一覧の終わり近くまでスクロールしたら続きを読み込む。続きがあり、読み込み中でも失敗中でもないときだけ。
// snapshotFlow は値が変わったときだけ流れるので、読み込んだ件数が変わったら見張り直す
// （最初のページが短く画面に収まるときも、続けて次のページを読む）
@Composable
private fun LoadMoreEffect(
    gridState: LazyGridState,
    loadMore: LoadMoreState,
    loadedCount: Int,
    onLoadMore: () -> Unit,
) {
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(gridState, loadMore, loadedCount) {
        if (loadMore != LoadMoreState.Idle || loadedCount == 0) return@LaunchedEffect
        snapshotFlow {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - LOAD_MORE_THRESHOLD
        }
            .filter { it }
            .collect { currentOnLoadMore() }
    }
}

// 最後から何件目が見えたら続きを読み込むか
private const val LOAD_MORE_THRESHOLD = 4

// 見出しの項目の位置（0 はヒーローと検索の行）
private const val HEADING_INDEX = 1

@Suppress("TooManyFunctions")
internal object PreviewActions : EventListActions {
    override fun onSearchTextChange(text: String) = Unit
    override fun onSearch() = Unit
    override fun onSortChange(sort: EventSort) = Unit
    override fun onHasReportToggle() = Unit
    override fun onRegionFilterClick() = Unit
    override fun onRegionSheetDismiss() = Unit
    override fun onRegionToggle(regionName: String) = Unit
    override fun onPrefectureToggle(prefectureName: String) = Unit
    override fun onCityToggle(prefectureName: String, cityName: String) = Unit
    override fun onRegionExpandToggle(regionName: String) = Unit
    override fun onPrefectureExpandToggle(prefectureName: String) = Unit
    override fun onRegionApply() = Unit
    override fun onRegionClear() = Unit
    override fun onConditionFilterClick() = Unit
    override fun onConditionSheetDismiss() = Unit
    override fun onTagQueryChange(text: String) = Unit
    override fun onTagToggle(tagId: String) = Unit
    override fun onStatusToggle(status: EventStatusFilter) = Unit
    override fun onConditionApply() = Unit
    override fun onConditionClear() = Unit
    override fun onRefresh() = Unit
    override fun onRetry() = Unit
    override fun onRefreshErrorShown() = Unit
    override fun onLoadMore() = Unit
}

@Preview(showBackground = true)
@Composable
private fun EventListScreenPreview() {
    NatuEveTheme {
        EventListScreen(
            uiState = EventListUiState(
                content = EventListContent.Loaded(
                    listOf(
                        EventCardUiModel(
                            id = "1",
                            title = "サクラ観察会",
                            location = "東京都新宿御苑",
                            date = LocalDate(2026, 7, 1),
                            status = EventDisplayStatus.OPEN,
                            showReportLabel = false,
                            tagNames = listOf("植物"),
                            hostName = "なちゅいべ太郎",
                            hostAvatarUrl = null,
                            thumbnailUrl = null,
                        ),
                    ),
                ),
                totalCount = 1,
                loadMore = LoadMoreState.End,
            ),
            actions = PreviewActions,
            onOpenComingSoon = {},
        )
    }
}
