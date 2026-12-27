package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventSort
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.PHRASE_LINE_BREAK
import org.natuportal.natueve.ui.theme.natuEveColors

// 一覧の見出しと中身（読み込み中・エラー・0 件・カード・続きの読み込み）

internal fun LazyGridScope.fullWidthItem(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, contentType = key) { content() }
}

internal fun LazyGridScope.eventListContent(
    uiState: EventListUiState,
    actions: EventListActions,
    layout: EventListLayout,
    onOpenEvent: (String) -> Unit,
) {
    when (val content = uiState.content) {
        // 読み込み中は、見出しの件数の場所に出す（ListHeading）
        EventListContent.Loading -> Unit

        is EventListContent.Error -> fullWidthItem(key = "error") {
            ErrorBox(message = content.error.text(), onRetry = actions::onRetry)
        }

        is EventListContent.Loaded -> {
            if (content.events.isEmpty()) {
                fullWidthItem(key = "empty") {
                    EmptyText(modifier = Modifier.padding(vertical = 32.dp))
                }
            }
            items(items = content.events, key = { it.id }, contentType = { "event" }) { event ->
                EventCard(
                    event = event,
                    onClick = { onOpenEvent(event.id) },
                    modifier = Modifier.padding(bottom = layout.rowGap),
                )
            }
            if (content.events.isNotEmpty()) {
                fullWidthItem(key = "footer") {
                    LoadMoreFooter(state = uiState.loadMore, onRetry = actions::onLoadMore)
                }
            }
        }
    }
}

@Composable
private fun EmptyText(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.event_list_empty),
        style = NatuEveTextStyles.listEmpty.copy(lineBreak = PHRASE_LINE_BREAK),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

/** 見出しと、件数・選んでいる並び順。スマホの幅では件数を見出しの下の行に置く（Web と同じ）。 */
@Composable
internal fun ListHeading(uiState: EventListUiState, layout: EventListLayout, modifier: Modifier = Modifier) {
    val heading = @Composable { headingModifier: Modifier ->
        Text(
            text = stringResource(R.string.event_list_heading),
            style = when (layout.shape) {
                ScreenShape.COMPACT -> NatuEveTextStyles.listHeading
                ScreenShape.MEDIUM -> NatuEveTextStyles.listHeadingWide
                ScreenShape.DESKTOP -> NatuEveTextStyles.listHeadingDesktop
            },
            color = MaterialTheme.natuEveColors.listHeading,
            modifier = headingModifier.semantics { heading() },
        )
    }
    val count = @Composable { countModifier: Modifier ->
        CountAndSort(uiState = uiState, isDesktop = layout.isDesktop, modifier = countModifier)
    }
    val bottomPadding = when (layout.shape) {
        ScreenShape.COMPACT -> 12.dp
        ScreenShape.MEDIUM -> 14.dp
        ScreenShape.DESKTOP -> 16.dp
    }
    if (layout.isCompact) {
        Column(modifier = modifier.padding(bottom = bottomPadding)) {
            heading(Modifier)
            count(Modifier)
        }
    } else {
        Row(
            modifier = modifier.padding(bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            heading(
                Modifier
                    .weight(1f, fill = false)
                    .alignByBaseline(),
            )
            count(Modifier.alignByBaseline())
        }
    }
}

/** 件数（読み込み中は「読み込み中...」）と、選んでいる並び順。 */
@Composable
private fun CountAndSort(uiState: EventListUiState, isDesktop: Boolean, modifier: Modifier = Modifier) {
    val loadingText = stringResource(R.string.event_list_loading)
    val countText = when (uiState.content) {
        EventListContent.Loading -> loadingText

        // 「0件」と誤って伝えないよう、何も出さない
        is EventListContent.Error -> ""

        is EventListContent.Loaded -> stringResource(R.string.event_list_count, uiState.totalCount)
    }
    Box(modifier = modifier) {
        // 文字が大きいと「読み込み中...」のときだけ折り返すことがある。
        // 読み込みの前後で行の高さが変わらないよう、見えない同じ行で場所を取っておく
        CountAndSortLine(
            countText = loadingText,
            sort = uiState.sort,
            isDesktop = isDesktop,
            modifier = Modifier
                .alpha(0f)
                .clearAndSetSemantics {},
        )
        CountAndSortLine(
            countText = countText,
            sort = uiState.sort,
            isDesktop = isDesktop,
            // 件数の部品は出すものが無いときも置いたままにし、文だけを変える。
            // 部品ごと出し入れすると、変わったことが読み上げで伝わらない
            countModifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun CountAndSortLine(
    countText: String,
    sort: EventSort,
    isDesktop: Boolean,
    modifier: Modifier = Modifier,
    countModifier: Modifier = Modifier,
) {
    FlowRow(modifier = modifier) {
        Text(
            text = countText,
            style = if (isDesktop) NatuEveTextStyles.listCountDesktop else NatuEveTextStyles.listCount,
            color = MaterialTheme.natuEveColors.listCount,
            modifier = countModifier
                .alignByBaseline()
                .padding(end = if (countText.isEmpty()) 0.dp else 12.dp),
        )
        // 横長では並び替えのボタンに並び順が出ているので、ここには出さない
        if (!isDesktop) {
            Text(
                text = sort.text(),
                style = NatuEveTextStyles.listSort,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

@Composable
private fun ErrorBox(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.3f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Button(onClick = onRetry, colors = brandButtonColors()) {
                Text(text = stringResource(R.string.event_list_retry))
            }
        }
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

/** 一覧の一番下の「プライバシーポリシー」。Web のページをブラウザで開く。 */
@Composable
internal fun PrivacyPolicyLink(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val text = stringResource(R.string.event_list_privacy_policy)
    val description = stringResource(R.string.opens_browser, text)
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp)
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = NatuEveTextStyles.listFooterLink,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}
