package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.filter
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.ConditionFilterLabel
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.domain.event.EventSort
import org.natuportal.natueve.domain.event.EventStatusFilter
import org.natuportal.natueve.domain.region.RegionFilterLabel
import org.natuportal.natueve.ui.theme.NatuEveTheme

/** 起動時に表示するイベント一覧画面。ViewModel は Koin から受け取る。 */
@Composable
fun EventListRoute(modifier: Modifier = Modifier, viewModel: EventListViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // 画面には操作のインターフェースだけを渡し、ViewModel そのものは渡さない
    val actions: EventListActions = viewModel
    EventListScreen(uiState = uiState, actions = actions, modifier = modifier)
}

/** イベント一覧画面（Web の /event-list のスマホ表示に当たる）。UiState を描き、操作を [actions] に伝えるだけ。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventListScreen(uiState: EventListUiState, actions: EventListActions, modifier: Modifier = Modifier) {
    val snackbarHostState = remember { SnackbarHostState() }
    val refreshErrorText = uiState.refreshError?.text()
    LaunchedEffect(refreshErrorText) {
        if (refreshErrorText != null) {
            snackbarHostState.showSnackbar(refreshErrorText)
            actions.onRefreshErrorShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(text = stringResource(R.string.event_list_title)) }) },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val listState = rememberLazyListState()
        val loadedCount = (uiState.content as? EventListContent.Loaded)?.events?.size ?: 0
        LoadMoreEffect(
            listState = listState,
            loadMore = uiState.loadMore,
            loadedCount = loadedCount,
            onLoadMore = actions::onLoadMore,
        )
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = actions::onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = innerPadding.calculateTopPadding(),
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                ),
        ) {
            // edge-to-edge: 一覧はナビゲーションバーの下まで描き、最後の項目だけを持ち上げる
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "controls", contentType = "controls") {
                    EventListControls(uiState = uiState, actions = actions)
                }
                eventListContent(uiState = uiState, actions = actions)
            }
        }
    }

    uiState.regionSheet?.let { RegionFilterSheet(state = it, actions = actions) }
    uiState.conditionSheet?.let { ConditionFilterSheet(state = it, actions = actions) }
}

// 一覧の終わり近くまでスクロールしたら続きを読み込む。続きがあり、読み込み中でも失敗中でもないときだけ。
// snapshotFlow は値が変わったときだけ流れるので、読み込んだ件数が変わったら見張り直す
// （最初のページが短く画面に収まるときも、続けて次のページを読む）
@Composable
private fun LoadMoreEffect(
    listState: LazyListState,
    loadMore: LoadMoreState,
    loadedCount: Int,
    onLoadMore: () -> Unit,
) {
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState, loadMore, loadedCount) {
        if (loadMore != LoadMoreState.Idle || loadedCount == 0) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - LOAD_MORE_THRESHOLD
        }
            .filter { it }
            .collect { currentOnLoadMore() }
    }
}

private fun LazyListScope.eventListContent(uiState: EventListUiState, actions: EventListActions) {
    when (val content = uiState.content) {
        EventListContent.Loading -> item(key = "loading", contentType = "status") {
            LoadingBox(modifier = Modifier.padding(vertical = 32.dp))
        }

        is EventListContent.Error -> item(key = "error", contentType = "status") {
            ErrorBox(message = content.error.text(), onRetry = actions::onRetry)
        }

        is EventListContent.Loaded -> {
            item(key = "count", contentType = "count") {
                EventCountRow(totalCount = uiState.totalCount, sort = uiState.sort)
            }
            if (content.events.isEmpty()) {
                item(key = "empty", contentType = "status") {
                    Text(
                        text = stringResource(R.string.event_list_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                    )
                }
            }
            items(items = content.events, key = { it.id }, contentType = { "event" }) { event ->
                EventCard(event = event)
            }
            if (content.events.isNotEmpty()) {
                item(key = "footer", contentType = "footer") {
                    LoadMoreFooter(state = uiState.loadMore, onRetry = actions::onLoadMore)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventCountRow(totalCount: Int, sort: EventSort, modifier: Modifier = Modifier) {
    // 件数と、選んでいる並び順（Web のスマホ表示と同じ）
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.event_list_count, totalCount),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = sort.text(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LoadingBox(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.event_list_loading)
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator()
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ErrorBox(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onRetry) { Text(text = stringResource(R.string.event_list_retry)) }
    }
}

@Composable
private fun LoadMoreFooter(state: LoadMoreState, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (state) {
            LoadMoreState.Idle, LoadMoreState.Loading -> CircularProgressIndicator()

            is LoadMoreState.Error -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = state.error.text(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
                OutlinedButton(onClick = onRetry) { Text(text = stringResource(R.string.event_list_retry)) }
            }

            LoadMoreState.End -> Text(
                text = stringResource(R.string.event_list_end),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// 最後から何件目が見えたら続きを読み込むか
private const val LOAD_MORE_THRESHOLD = 4

@Suppress("TooManyFunctions")
private object PreviewActions : EventListActions {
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
        )
    }
}
