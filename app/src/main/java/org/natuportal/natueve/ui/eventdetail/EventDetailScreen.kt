package org.natuportal.natueve.ui.eventdetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventDetailTab
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.ui.SiteHeader
import org.natuportal.natueve.ui.common.isCompactWidth
import org.natuportal.natueve.ui.common.rememberWebUrlOpener
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.leafPatternBackground
import org.natuportal.natueve.ui.theme.natuEveColors

/** イベント詳細画面。ViewModel は Koin から受け取る。 */
@Composable
fun EventDetailRoute(
    eventId: String,
    onBack: () -> Unit,
    onOpenComingSoon: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EventDetailViewModel = koinViewModel { parametersOf(eventId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // 画面には操作のインターフェースだけを渡し、ViewModel そのものは渡さない
    val actions: EventDetailActions = viewModel
    LifecycleResumeEffect(actions) {
        actions.onResume()
        onPauseOrDispose {}
    }
    EventDetailScreen(
        uiState = uiState,
        actions = actions,
        onBack = onBack,
        onOpenComingSoon = onOpenComingSoon,
        modifier = modifier,
    )
}

/**
 * イベント詳細画面（Web の /event/[id] に当たる）。UiState を描き、操作を [actions] に伝えるだけ。
 *
 * @param onBack 「イベント一覧にもどる」を押した。
 * @param onOpenComingSoon まだ無い画面へのリンクを押した。
 */
@Composable
fun EventDetailScreen(
    uiState: EventDetailUiState,
    actions: EventDetailActions,
    onBack: () -> Unit,
    onOpenComingSoon: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val windowSize = LocalWindowInfo.current.containerSize
    val isCompact = isCompactWidth(with(LocalDensity.current) { windowSize.width.toDp() })
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { SiteHeader(isCompact = isCompact, windowInsets = windowInsets) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = windowInsets,
    ) { innerPadding ->
        // 葉の柄は画面に固定し、内容だけをスクロールする。申し込みの帯とも柄がつながる（Web と同じ）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .leafPatternBackground(),
        ) {
            val sideInsets = windowInsets.only(WindowInsetsSides.Horizontal).asPaddingValues()
            val bottomInsets = windowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                .asPaddingValues()
            when (val content = uiState.content) {
                is EventDetailContent.Loaded -> LoadedContent(
                    content = content,
                    selectedTab = uiState.selectedTab,
                    actions = actions,
                    isCompact = isCompact,
                    sideInsets = sideInsets,
                    bottomInsets = bottomInsets,
                    onBack = onBack,
                    onOpenComingSoon = onOpenComingSoon,
                )

                else -> ScrollingColumn(insetsPadding = bottomInsets) {
                    MessageContent(content = content, onRetry = actions::onRetry, onBack = onBack)
                }
            }
        }
    }
}

@Composable
private fun LoadedContent(
    content: EventDetailContent.Loaded,
    selectedTab: EventDetailTab,
    actions: EventDetailActions,
    isCompact: Boolean,
    sideInsets: PaddingValues,
    bottomInsets: PaddingValues,
    onBack: () -> Unit,
    onOpenComingSoon: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val openUrl = rememberWebUrlOpener(snackbarHostState)
    Column(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            ScrollingColumn(insetsPadding = sideInsets) {
                BackLink(onClick = onBack)
                EventDetailHeaderCard(event = content.event, status = content.status, isCompact = isCompact)
                EventDetailTabRow(
                    selectedTab = selectedTab,
                    onTabSelect = actions::onTabSelect,
                    onOpenFaq = onOpenComingSoon,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
                when (selectedTab) {
                    EventDetailTab.DETAIL -> EventInfoPanel(
                        event = content.event,
                        isCompact = isCompact,
                        onOpenHost = onOpenComingSoon,
                        onOpenUrl = openUrl,
                    )

                    EventDetailTab.REPORT -> EventReportPanel(
                        report = content.report,
                        isEnded = content.status == EventDisplayStatus.CLOSED,
                        isCompact = isCompact,
                        onRetry = actions::onReportRetry,
                        onOpenUrl = openUrl,
                    )
                }
            }
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
        }
        EventApplyBand(content = content, isCompact = isCompact, onApply = openUrl, insetsPadding = bottomInsets)
    }
}

/** 読み込み中と、イベントを表示できないとき。 */
@Composable
private fun MessageContent(
    content: EventDetailContent,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val messageModifier = Modifier.padding(vertical = 48.dp)
    val backText = stringResource(R.string.event_detail_back)
    Column(modifier = modifier) {
        when (content) {
            is EventDetailContent.Loaded -> Unit

            EventDetailContent.Loading -> {
                BackLink(onClick = onBack)
                LoadingMessage(text = stringResource(R.string.event_detail_loading), modifier = messageModifier)
            }

            is EventDetailContent.Error -> {
                BackLink(onClick = onBack)
                ErrorMessage(
                    title = stringResource(R.string.event_detail_error),
                    error = content.error,
                    onRetry = onRetry,
                    modifier = messageModifier,
                )
            }

            // 再試行しても変わらないので、一覧へ戻る道だけを出す
            EventDetailContent.NotFound -> CenteredMessage(
                title = stringResource(R.string.event_detail_not_found),
                description = stringResource(R.string.event_detail_not_found_description),
                actionText = backText,
                onAction = onBack,
                modifier = messageModifier,
            )

            EventDetailContent.Cancelled -> CenteredMessage(
                title = stringResource(R.string.event_detail_cancelled),
                description = null,
                actionText = backText,
                onAction = onBack,
                modifier = messageModifier,
            )
        }
    }
}

// 縦にスクロールする中身。広い画面では Web と同じ幅（1024px）までにして中央に置く
@Composable
private fun ScrollingColumn(
    insetsPadding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(insetsPadding)
            .padding(start = 16.dp, top = 2.dp, end = 16.dp, bottom = 32.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.widthIn(max = 1024.dp)) { content() }
    }
}

/** 「イベント一覧にもどる」。見た目の位置は Web と同じで、押せる高さを 48dp に広げている。 */
@Composable
private fun BackLink(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = MaterialTheme.natuEveColors.detail.muted
    Row(
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_chevron_left),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(R.string.event_detail_back),
            style = NatuEveTextStyles.detailBackLink,
            color = color,
        )
    }
}
