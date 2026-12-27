package org.natuportal.natueve.ui.eventdetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventDetail
import org.natuportal.natueve.domain.event.EventHost
import org.natuportal.natueve.domain.event.EventItem
import org.natuportal.natueve.ui.common.HostAvatar
import org.natuportal.natueve.ui.common.isLargeFontScale
import org.natuportal.natueve.ui.theme.LabelColors
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.natuEveColors

/** 「詳細」タブの中身。イベント概要・イベント詳細の表・添付資料（Web の EventDetailInfoPanel に当たる）。 */
@Composable
internal fun EventInfoPanel(
    event: EventDetail,
    isCompact: Boolean,
    hostUrl: String?,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        DetailCard(horizontalPadding = CARD_PADDING) {
            SectionTitle(text = stringResource(R.string.event_detail_overview))
            // API の文字列をそのまま出す。HTML やリンクとして扱わない
            Text(
                text = event.description,
                style = NatuEveTextStyles.detailLongText,
                color = MaterialTheme.natuEveColors.detail.body,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
        DetailCard(horizontalPadding = CARD_PADDING) {
            SectionTitle(text = stringResource(R.string.event_detail_info))
            EventInfoTable(
                event = event,
                isCompact = isCompact,
                hostUrl = hostUrl,
                onOpenUrl = onOpenUrl,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
        if (event.attachments.isNotEmpty()) {
            DetailCard(horizontalPadding = CARD_PADDING) {
                SectionTitle(text = stringResource(R.string.event_detail_attachments))
                Column(
                    modifier = Modifier.padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    event.attachments.forEach { attachment ->
                        AttachmentRow(
                            attachment = attachment,
                            onOpenUrl = onOpenUrl,
                            isStacked = isLargeFontScale() && isCompact,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventInfoTable(
    event: EventDetail,
    isCompact: Boolean,
    hostUrl: String?,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val none = stringResource(R.string.event_detail_none)
    // 文字が大きいときに項目名を左に置くと値の幅が足りないので、すべての行で上下に積む
    val stacksAll = isCompact && isLargeFontScale()
    val row = @Composable { labelRes: Int, value: String ->
        InfoRow(label = stringResource(labelRes), isCompact = isCompact, isStacked = stacksAll) {
            CellText(text = value)
        }
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.natuEveColors.detail.border),
    ) {
        Column {
            InfoRow(
                label = stringResource(R.string.event_detail_host),
                isCompact = isCompact,
                isStacked = stacksAll,
                // 押せる範囲（48dp）が余白も兼ねる
                valuePadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                mergesText = false,
            ) {
                HostCell(host = event.host, url = hostUrl, onOpenUrl = onOpenUrl)
            }
            RowDivider()
            row(R.string.event_detail_start, event.eventDate.dateTimeText())
            RowDivider()
            row(R.string.event_detail_end, event.endDate.dateTimeText())
            RowDivider()
            row(R.string.event_detail_deadline, event.applicationDeadline?.dateTimeText() ?: none)
            RowDivider()
            row(R.string.event_detail_location, event.location)
            RowDivider()
            row(R.string.event_detail_cost, event.costs.text())
            RowDivider()
            row(
                R.string.event_detail_capacity,
                event.capacity?.let { stringResource(R.string.event_detail_people, it.total) }
                    ?: stringResource(R.string.event_detail_no_capacity),
            )
            RowDivider()
            // 持ち物は件数が多く長くなりやすいので、スマホの幅では項目名の下に幅いっぱいで出す（Web と同じ）
            InfoRow(
                label = stringResource(R.string.event_detail_items),
                isCompact = isCompact,
                isStacked = isCompact,
                mergesText = event.items.isEmpty(),
            ) {
                if (event.items.isEmpty()) CellText(text = none) else ItemList(items = event.items)
            }
        }
    }
}

@Composable
private fun RowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, color = MaterialTheme.natuEveColors.detail.border)
}

/**
 * 表の 1 行。
 *
 * @param isStacked 項目名と値を上下に積むか。
 * @param mergesText 項目名と値をまとめて読み上げるか。中に押せるものや長い一覧があるときは false にする。
 */
@Composable
private fun InfoRow(
    label: String,
    isCompact: Boolean,
    isStacked: Boolean,
    modifier: Modifier = Modifier,
    valuePadding: PaddingValues? = null,
    mergesText: Boolean = true,
    value: @Composable () -> Unit,
) {
    val colors = MaterialTheme.natuEveColors.detail
    val padding = if (isCompact) PaddingValues(horizontal = 12.dp, vertical = 14.dp) else PaddingValues(16.dp)
    // 並べ方が変わっても、値の中の状態（読み込んだアバターなど）を引き継ぐ
    val currentValue by rememberUpdatedState(value)
    val valueContent = remember { movableContentOf { currentValue() } }
    val header = @Composable { headerModifier: Modifier ->
        Text(
            text = label,
            style = NatuEveTextStyles.detailTableLabel,
            color = colors.label,
            modifier = headerModifier
                .background(colors.mutedSurface)
                .padding(padding),
        )
    }
    val rowModifier = modifier
        .fillMaxWidth()
        .then(if (mergesText) Modifier.semantics(mergeDescendants = true) {} else Modifier)
    if (isStacked) {
        Column(modifier = rowModifier) {
            header(Modifier.fillMaxWidth())
            RowDivider()
            Box(modifier = Modifier.padding(valuePadding ?: padding)) { valueContent() }
        }
    } else {
        Row(modifier = rowModifier.height(IntrinsicSize.Min)) {
            header(
                Modifier
                    .width(if (isCompact) 96.dp else 128.dp)
                    .fillMaxHeight(),
            )
            VerticalDivider(color = colors.border)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(valuePadding ?: padding),
            ) { valueContent() }
        }
    }
}

@Composable
private fun CellText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = NatuEveTextStyles.detailText,
        color = MaterialTheme.natuEveColors.detail.body,
        modifier = modifier,
    )
}

@Composable
private fun HostCell(host: EventHost?, url: String?, onOpenUrl: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail
    val name = when {
        host == null -> stringResource(R.string.event_detail_host_unset)

        // 名前が未設定の主催者は、一覧のカードと同じ名前にする
        else -> host.displayName ?: stringResource(R.string.event_card_host_default)
    }
    Row(
        modifier = modifier
            // 主催者の ID が無いときは、開く先が無いのでリンクにしない（Web と同じ）
            .then(if (url != null) Modifier.clickable(role = Role.Button) { onOpenUrl(url) } else Modifier)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HostAvatar(
            name = name,
            avatarUrl = host?.avatarUrl,
            size = 32.dp,
            colors = colors.avatar,
            textStyle = NatuEveTextStyles.detailAvatar,
        )
        Text(text = name, style = NatuEveTextStyles.detailStrong, color = colors.body)
    }
}

/** 持ち物。必須と任意に分け、見出しのバッジの下に並べる。 */
@Composable
private fun ItemList(items: List<EventItem>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail
    val (required, optional) = items.partition { it.isRequired }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        if (required.isNotEmpty()) {
            ItemGroup(title = stringResource(R.string.event_detail_item_required), items = required, colors.required)
        }
        if (optional.isNotEmpty()) {
            ItemGroup(title = stringResource(R.string.event_detail_item_optional), items = optional, colors.optional)
        }
    }
}

@Composable
private fun ItemGroup(title: String, items: List<EventItem>, badge: LabelColors, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail
    // 点を 1 行目の文字の中央にそろえる
    val dotTop = with(LocalDensity.current) { DOT_TOP.toDp() }
    Column(modifier = modifier) {
        Surface(shape = CircleShape, color = badge.container, contentColor = badge.content) {
            Text(
                text = title,
                style = NatuEveTextStyles.detailBadge,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(min = 44.dp)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = colors.divider)
            Row(
                modifier = Modifier.padding(
                    top = if (index == 0) 16.dp else 10.dp,
                    bottom = if (index == items.lastIndex) 0.dp else 10.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = dotTop)
                        .size(6.dp)
                        .background(color = badge.container, shape = CircleShape),
                )
                CellText(text = item.name)
            }
        }
    }
}

private val CARD_PADDING = 24.dp
private val DOT_TOP = 7.7.sp
