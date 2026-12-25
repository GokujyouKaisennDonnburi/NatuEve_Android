package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.natuportal.natueve.R
import org.natuportal.natueve.ui.common.isLargeFontScale
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.NatuEveTheme
import org.natuportal.natueve.ui.theme.natuEveColors

// 一覧の上の検索欄と、地域・活動レポートあり・絞り込み・並び替えのボタン（Web の EventListControls に当たる）

/** 検索欄の高さ（Web の `--search-bar-height`）。この半分をヒーローの下端に重ねる。 */
internal val SEARCH_BAR_HEIGHT = 54.dp

/**
 * 縦長では「検索欄と検索ボタン」と「そのほかのボタン」の 2 行にする。
 * 横長では 1 行に並べ、収まらなければ折り返して中央にそろえる。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EventListControls(
    uiState: EventListUiState,
    actions: EventListActions,
    layout: EventListLayout,
    modifier: Modifier = Modifier,
) {
    if (layout.isDesktop) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            SearchRow(
                uiState = uiState,
                actions = actions,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(min = 400.dp, max = 640.dp)
                    .fillMaxWidth(),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                FilterButtons(uiState = uiState, actions = actions, layout = layout)
            }
        }
    } else {
        val gap = if (layout.isCompact) 6.dp else 12.dp
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (layout.isCompact) 10.dp else 12.dp),
        ) {
            SearchRow(uiState = uiState, actions = actions)
            if (isLargeFontScale()) {
                // 文字が大きいときに 1 行へ詰めるとほとんど「…」になるので、折り返す
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    FilterButtons(uiState = uiState, actions = actions, layout = layout)
                }
            } else {
                StretchRow(gap = gap, isEqual = !layout.isCompact) {
                    FilterButtons(uiState = uiState, actions = actions, layout = layout)
                }
            }
        }
    }
}

// 入力欄と検索ボタンは必ず隣り合わせる（Web と同じ）
@Composable
private fun SearchRow(uiState: EventListUiState, actions: EventListActions, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    val search = {
        focusManager.clearFocus()
        actions.onSearch()
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchField(
            text = uiState.searchText,
            onTextChange = actions::onSearchTextChange,
            onSearch = search,
            modifier = Modifier.weight(1f),
        )
        Button(
            onClick = search,
            modifier = Modifier.heightIn(min = SEARCH_BAR_HEIGHT),
            colors = brandButtonColors(),
            contentPadding = PaddingValues(horizontal = 24.dp),
        ) {
            Text(text = stringResource(R.string.event_list_search), style = NatuEveTextStyles.searchButton)
        }
    }
}

/** 緑で塗るボタンの色（「検索」「絞り込み」「再試行」）。 */
@Composable
internal fun brandButtonColors() = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.colorScheme.primaryContainer,
    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
)

/** 地域・活動レポートあり・絞り込み・並び替え。並べ方は呼び出し側が決める。 */
@Suppress("ktlint:compose:multiple-emitters-check")
@Composable
private fun FilterButtons(uiState: EventListUiState, actions: EventListActions, layout: EventListLayout) {
    val hasReportText = stringResource(R.string.event_list_has_report)
    PillButton(
        text = uiState.regionLabel.text(),
        layout = layout,
        onClick = actions::onRegionFilterClick,
    )
    PillButton(
        // スマホの幅では 1 行に収まるように短くする。読み上げは短くしない（Web と同じ）
        text = if (layout.isCompact) stringResource(R.string.event_list_has_report_short) else hasReportText,
        layout = layout,
        onClick = actions::onHasReportToggle,
        checked = uiState.hasReport,
        description = hasReportText,
    )
    PillButton(
        text = uiState.conditionLabel.text(),
        layout = layout,
        onClick = actions::onConditionFilterClick,
    )
    SortButton(sort = uiState.sort, showsLabel = layout.isDesktop, onSortChange = actions::onSortChange)
}

/**
 * 白い丸いボタン。
 *
 * @param checked null 以外なら、オンとオフを切り替えるボタンとして扱い、オンのときは緑で塗る。
 */
@Composable
private fun PillButton(
    text: String,
    layout: EventListLayout,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    checked: Boolean? = null,
    description: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val isOn = checked == true
    val color = if (isOn) scheme.primaryContainer else scheme.surface
    val contentColor = if (isOn) scheme.onPrimaryContainer else MaterialTheme.natuEveColors.pillContent
    val border = BorderStroke(1.dp, if (isOn) scheme.primaryContainer else scheme.outlineVariant)
    val pillModifier = modifier.semantics { if (description != null) contentDescription = description }
    val content = @Composable { PillText(text = text, layout = layout) }
    if (checked == null) {
        Surface(
            onClick = onClick,
            modifier = pillModifier.semantics { role = Role.Button },
            shape = CircleShape,
            color = color,
            contentColor = contentColor,
            border = border,
            content = content,
        )
    } else {
        Surface(
            checked = checked,
            onCheckedChange = { onClick() },
            modifier = pillModifier.semantics { role = Role.Checkbox },
            shape = CircleShape,
            color = color,
            contentColor = contentColor,
            border = border,
            content = content,
        )
    }
}

@Composable
private fun PillText(text: String, layout: EventListLayout, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = if (layout.isDesktop) 38.dp else 52.dp)
            .padding(horizontal = if (layout.isCompact) 11.dp else 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = pillTextStyle(layout), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private const val PILL_WIDTH_RATIO = 0.057f
private const val PILL_WIDTH_OFFSET = 7.6f
private const val PILL_MIN_FONT_SIZE = 12f
private const val PILL_MAX_FONT_SIZE = 14f

// 幅 390dp 未満では、4 つのボタンが 1 行に収まるように縮める（Web と同じ式）
private fun pillTextStyle(layout: EventListLayout): TextStyle = if (layout.isCompact) {
    NatuEveTextStyles.pill.copy(
        fontSize = (layout.screenWidth.value * PILL_WIDTH_RATIO - PILL_WIDTH_OFFSET)
            .coerceIn(PILL_MIN_FONT_SIZE, PILL_MAX_FONT_SIZE).sp,
    )
} else {
    NatuEveTextStyles.pill
}

/**
 * 最後の子（並び替え）は元の幅のまま、そのほかの子で残りの幅を分け合う 1 行。
 *
 * @param isEqual true なら同じ幅に、false なら文字の長さに応じた幅にする。
 */
@Composable
private fun StretchRow(gap: Dp, isEqual: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val last = measurables.last().measure(Constraints())
        val stretched = measurables.dropLast(1)
        val natural = stretched.map { if (isEqual) 1 else it.maxIntrinsicWidth(Constraints.Infinity) }
        val available = constraints.maxWidth - last.width - gapPx * stretched.size
        val placeables = stretched.zip(distributeWidths(natural, available)) { measurable, width ->
            measurable.measure(Constraints.fixedWidth(width))
        } + last
        val height = placeables.maxOf { it.height }
        layout(constraints.maxWidth, height) {
            var x = 0
            placeables.forEach {
                it.placeRelative(x, (height - it.height) / 2)
                x += it.width + gapPx
            }
        }
    }
}

@Preview(widthDp = 412, showBackground = true)
@Composable
private fun EventListControlsPreview() {
    NatuEveTheme {
        EventListControls(
            uiState = EventListUiState(hasReport = true),
            actions = PreviewActions,
            layout = eventListLayout(width = 412.dp, height = 915.dp, horizontalInsets = 0.dp),
            modifier = Modifier.padding(16.dp),
        )
    }
}
