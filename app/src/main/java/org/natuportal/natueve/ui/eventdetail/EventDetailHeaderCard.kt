package org.natuportal.natueve.ui.eventdetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventDetail
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.ui.common.StatusLabel
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.natuEveColors

/** 見出しカード（Web の EventDetailHeader に当たる）。どちらのタブでも同じものを出す。 */
@Composable
internal fun EventDetailHeaderCard(
    event: EventDetail,
    status: EventDisplayStatus,
    isCompact: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.natuEveColors.detail
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .dropShadow(
                CARD_SHAPE,
                Shadow(radius = 12.dp, color = MaterialTheme.natuEveColors.cardShadow, offset = DpOffset(0.dp, 4.dp)),
            ),
        shape = CARD_SHAPE,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.headerBorder),
    ) {
        Column {
            event.imageUrl?.let { url ->
                ContainedPhoto(
                    url = url,
                    description = stringResource(R.string.event_detail_image),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(IMAGE_ASPECT_RATIO),
                )
            }
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Web は 4 行以上を省略するが、タッチでは全文を見る手段が無いので、すべて出す
                Text(
                    text = event.title,
                    style = NatuEveTextStyles.detailTitle,
                    color = colors.title,
                    modifier = Modifier.semantics { heading() },
                )
                StatusAndTags(event = event, status = status)
                HorizontalDivider(color = colors.headerDivider, modifier = Modifier.padding(top = 4.dp))
                Summary(event = event, isCompact = isCompact, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun StatusAndTags(event: EventDetail, status: EventDisplayStatus, modifier: Modifier = Modifier) {
    LabelFlowRow(modifier = modifier) {
        StatusLabel(status = status)
        // タグはひとまとまりで並べる。状態の隣に入りきらないときは、まとめて次の行に送る（Web と同じ）
        if (event.tags.isNotEmpty()) {
            LabelFlowRow {
                event.tags.forEach { TagLabel(it.name) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LabelFlowRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

@Composable
private fun TagLabel(name: String) {
    val colors = MaterialTheme.natuEveColors.detail.tag
    Surface(
        shape = CircleShape,
        color = colors.container,
        contentColor = colors.content,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 28.dp)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = name, style = NatuEveTextStyles.detailTag)
        }
    }
}

@Composable
private fun Summary(event: EventDetail, isCompact: Boolean, modifier: Modifier = Modifier) {
    val date = @Composable { itemModifier: Modifier ->
        SummaryItem(
            iconRes = R.drawable.ic_calendar_days,
            label = stringResource(R.string.event_detail_start),
            value = event.eventDate.dateTimeText(),
            modifier = itemModifier,
        )
    }
    val location = @Composable { itemModifier: Modifier ->
        SummaryItem(
            iconRes = R.drawable.ic_place,
            label = stringResource(R.string.event_detail_location),
            value = event.location.ifBlank { stringResource(R.string.event_detail_unknown) },
            modifier = itemModifier,
        )
    }
    val cost = @Composable { itemModifier: Modifier ->
        SummaryItem(
            iconRes = R.drawable.ic_yen,
            label = stringResource(R.string.event_detail_cost),
            value = event.costs.text(),
            modifier = itemModifier,
        )
    }
    val capacity = @Composable { itemModifier: Modifier ->
        SummaryItem(
            iconRes = R.drawable.ic_users,
            label = stringResource(R.string.event_detail_capacity),
            value = event.capacity
                ?.let { stringResource(R.string.event_detail_capacity_with_remaining, it.total, it.remaining) }
                ?: stringResource(R.string.event_detail_no_capacity),
            modifier = itemModifier,
        )
    }
    if (isCompact) {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf(date, location, cost, capacity).forEach { it(Modifier) }
        }
    } else {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            listOf(date to location, cost to capacity).forEach { (start, end) ->
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    start(Modifier.weight(1f))
                    end(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SummaryItem(iconRes: Int, label: String, value: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail
    Row(
        // 項目名と値をまとめて読み上げる
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(color = colors.iconTile.container, shape = RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = colors.iconTile.content,
                modifier = Modifier.size(18.dp),
            )
        }
        Column {
            Text(text = label, style = NatuEveTextStyles.detailSummaryLabel, color = colors.muted)
            Text(text = value, style = NatuEveTextStyles.detailSummaryValue, color = colors.body)
        }
    }
}

private val CARD_SHAPE = RoundedCornerShape(20.dp)
private const val IMAGE_ASPECT_RATIO = 16f / 10f
