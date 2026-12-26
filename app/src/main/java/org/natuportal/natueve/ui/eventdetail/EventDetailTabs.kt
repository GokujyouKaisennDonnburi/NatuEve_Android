package org.natuportal.natueve.ui.eventdetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventDetailTab
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.natuEveColors

/** 「詳細」「活動レポート」のタブと、「活動レポートとは」の？ボタン。 */
@Composable
internal fun EventDetailTabRow(
    selectedTab: EventDetailTab,
    onTabSelect: (EventDetailTab) -> Unit,
    onOpenFaq: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EventDetailTabs(selectedTab = selectedTab, onTabSelect = onTabSelect, modifier = Modifier.weight(1f))
        ActivityReportHelp(onOpenFaq = onOpenFaq)
    }
}

@Composable
private fun EventDetailTabs(
    selectedTab: EventDetailTab,
    onTabSelect: (EventDetailTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.natuEveColors.detail
    // タブは 2 つだけなので、スイッチのようにどちらを押してももう片方へ切り替える（Web と同じ）
    val otherTab = if (selectedTab == EventDetailTab.DETAIL) EventDetailTab.REPORT else EventDetailTab.DETAIL
    Surface(
        modifier = modifier.thinShadow(CircleShape),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(1.dp)
                .selectableGroup(),
        ) {
            EventDetailTab.entries.forEach { tab ->
                TabButton(
                    text = when (tab) {
                        EventDetailTab.DETAIL -> stringResource(R.string.event_detail_tab_detail)
                        EventDetailTab.REPORT -> stringResource(R.string.event_detail_tab_report)
                    },
                    isSelected = tab == selectedTab,
                    onClick = { onTabSelect(otherTab) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun TabButton(text: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail
    val fill = if (isSelected) colors.selectedTab.container else MaterialTheme.colorScheme.surface
    // 塗りの高さは Web と同じ 40dp で、押せる範囲は 48dp
    Box(
        modifier = modifier
            .clip(CircleShape)
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick),
        propagateMinConstraints = true,
    ) {
        Box(
            modifier = Modifier
                .padding(4.dp)
                .background(color = fill, shape = CircleShape)
                .heightIn(min = 40.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = NatuEveTextStyles.detailTab,
                color = if (isSelected) colors.selectedTab.content else colors.subText,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** ？ボタンと、押すと開く「活動レポートとは」の吹き出し。外側を押すか「戻る」で閉じる。 */
@Composable
private fun ActivityReportHelp(onOpenFaq: () -> Unit, modifier: Modifier = Modifier) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(onClick = { isOpen = true }, modifier = Modifier.size(48.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_help),
                contentDescription = stringResource(R.string.report_help_title),
                tint = MaterialTheme.natuEveColors.detail.muted,
                modifier = Modifier.size(22.dp),
            )
        }
        if (isOpen) {
            val density = LocalDensity.current
            val positionProvider = remember(density) {
                with(density) { BelowEndPositionProvider(gap = 4.dp.roundToPx(), margin = 16.dp.roundToPx()) }
            }
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { isOpen = false },
                properties = PopupProperties(focusable = true),
            ) {
                HelpBubble(
                    onOpenFaq = {
                        isOpen = false
                        onOpenFaq()
                    },
                )
            }
        }
    }
}

@Composable
private fun HelpBubble(onOpenFaq: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail
    val title = stringResource(R.string.report_help_title)
    Surface(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .widthIn(max = 300.dp)
            .semantics { paneTitle = title },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier
                // 横向きや大きい文字で画面に収まらないときに読めるようにする
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp),
        ) {
            Text(
                text = title,
                style = NatuEveTextStyles.detailStrong,
                color = colors.emphasis,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.report_help_body),
                style = NatuEveTextStyles.detailHelp,
                color = colors.label,
                modifier = Modifier.padding(top = 4.dp),
            )
            TextButton(onClick = onOpenFaq, contentPadding = PaddingValues(0.dp)) {
                Text(
                    text = stringResource(R.string.report_help_faq),
                    style = NatuEveTextStyles.detailHelpLink,
                    color = colors.link,
                    textDecoration = TextDecoration.Underline,
                )
            }
        }
    }
}

// ボタンの下に右端をそろえて出す。画面からはみ出すときは内側に寄せる。
// 左右の余白は吹き出し自身が持つ（画面の端まで広がらないように）ので、その分だけ右にずらす
private class BelowEndPositionProvider(private val gap: Int, private val margin: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = anchorBounds.right + margin - popupContentSize.width
        val y = anchorBounds.bottom + gap
        return IntOffset(
            x = x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            y = y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)),
        )
    }
}
