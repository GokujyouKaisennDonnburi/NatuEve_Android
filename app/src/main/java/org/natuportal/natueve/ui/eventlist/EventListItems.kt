package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventSort
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.natuEveColors

// 一覧の見出しと中身（読み込み中・エラー・0 件・カード・続きの読み込み・サイトの説明）

internal fun LazyGridScope.fullWidthItem(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, contentType = key) { content() }
}

internal fun LazyGridScope.eventListContent(
    uiState: EventListUiState,
    actions: EventListActions,
    layout: EventListLayout,
) {
    when (val content = uiState.content) {
        EventListContent.Loading -> fullWidthItem(key = "loading") {
            LoadingBox(modifier = Modifier.padding(vertical = 32.dp))
        }

        is EventListContent.Error -> fullWidthItem(key = "error") {
            ErrorBox(message = content.error.text(), onRetry = actions::onRetry)
        }

        is EventListContent.Loaded -> {
            if (content.events.isEmpty()) {
                fullWidthItem(key = "empty") {
                    CenteredText(
                        text = stringResource(R.string.event_list_empty),
                        modifier = Modifier.padding(vertical = 32.dp),
                    )
                }
            }
            items(items = content.events, key = { it.id }, contentType = { "event" }) { event ->
                EventCard(event = event, modifier = Modifier.padding(bottom = layout.rowGap))
            }
            if (content.events.isNotEmpty()) {
                fullWidthItem(key = "footer") {
                    LoadMoreFooter(state = uiState.loadMore, onRetry = actions::onLoadMore)
                }
            }
            // サイトの説明は、続きが無くなったときに一覧の最後に置く
            if (uiState.loadMore == LoadMoreState.End) {
                fullWidthItem(key = "intro") {
                    CenteredText(
                        text = stringResource(R.string.event_list_intro),
                        modifier = Modifier.padding(top = 16.dp, bottom = 24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CenteredText(text: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = NatuEveTextStyles.listIntro.copy(lineBreak = PHRASE_LINE_BREAK),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 880.dp),
        )
    }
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
        // 件数は読み込めてから出す
        if (uiState.content is EventListContent.Loaded) {
            CountAndSort(
                totalCount = uiState.totalCount,
                sort = uiState.sort,
                isDesktop = layout.isDesktop,
                modifier = countModifier,
            )
        }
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

@Composable
private fun CountAndSort(totalCount: Int, sort: EventSort, isDesktop: Boolean, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.event_list_count, totalCount),
            style = if (isDesktop) NatuEveTextStyles.listCountDesktop else NatuEveTextStyles.listCount,
            color = MaterialTheme.natuEveColors.listCount,
            modifier = Modifier.alignByBaseline(),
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
private fun LoadingBox(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.event_list_loading)
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator()
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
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
            Text(text = message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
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
