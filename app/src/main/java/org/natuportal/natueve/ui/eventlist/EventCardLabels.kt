package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventDisplayStatus

// カードの写真の上に重ねるラベル（開催状況・活動レポートあり・タグ）

@Composable
internal fun StatusLabel(status: EventDisplayStatus, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        EventDisplayStatus.OPEN -> colors.primaryContainer to colors.onPrimaryContainer

        EventDisplayStatus.FEW_LEFT -> colors.tertiaryContainer to colors.onTertiaryContainer

        EventDisplayStatus.ONGOING -> colors.secondaryContainer to colors.onSecondaryContainer

        // 受付終了と開催終了は「もう申し込めない」ことだけを伝えるので、控えめな同じ色にする（Web と同じ考え方）
        EventDisplayStatus.ENDED_REGISTRATION,
        EventDisplayStatus.CLOSED,
        -> colors.surfaceContainerHighest to colors.onSurfaceVariant
    }
    Pill(text = status.text(), container = container, content = content, modifier = modifier)
}

@Composable
internal fun ReportLabel(modifier: Modifier = Modifier) {
    Pill(
        text = stringResource(R.string.event_status_has_report),
        container = MaterialTheme.colorScheme.primary,
        content = MaterialTheme.colorScheme.onPrimary,
        iconRes = R.drawable.ic_description,
        modifier = modifier,
    )
}

@Composable
private fun Pill(text: String, container: Color, content: Color, modifier: Modifier = Modifier, iconRes: Int? = null) {
    Surface(modifier = modifier, shape = CircleShape, color = container, contentColor = content) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconRes != null) {
                Icon(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun TagChip(text: String, modifier: Modifier = Modifier) {
    Pill(
        text = text,
        container = MaterialTheme.colorScheme.surfaceContainerHigh,
        content = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}

/**
 * タグを 1 行に収まるだけ並べ、残りを「+N」にまとめる。
 * 文字を大きくしたときも、行からはみ出さずに「+N」へまとまる。
 */
@Composable
internal fun TagRow(tagNames: List<String>, modifier: Modifier = Modifier) {
    val moreFormat = stringResource(R.string.event_card_more_tags)
    SubcomposeLayout(modifier = modifier) { constraints ->
        val gap = 6.dp.roundToPx()
        val maxWidth = constraints.maxWidth
        val loose = Constraints(maxWidth = maxWidth)
        val chips = tagNames.mapIndexed { index, name ->
            subcompose("tag$index") { TagChip(text = name) }.single().measure(loose)
        }
        val moreChips = mutableMapOf<Int, Placeable>()
        fun more(count: Int): Placeable = moreChips.getOrPut(count) {
            subcompose("more$count") { TagChip(text = moreFormat.format(count)) }.single().measure(loose)
        }

        // 先頭から n 個を並べたときの幅
        fun widthOf(n: Int): Int = chips.take(n).sumOf { it.width } + gap * (n - 1).coerceAtLeast(0)

        val visibleCount = if (widthOf(chips.size) <= maxWidth) {
            chips.size
        } else {
            (chips.size - 1 downTo 0).firstOrNull { n ->
                widthOf(n) + (if (n > 0) gap else 0) + more(chips.size - n).width <= maxWidth
            } ?: 0
        }
        val moreChip = if (visibleCount < chips.size) more(chips.size - visibleCount) else null
        val placed = chips.take(visibleCount) + listOfNotNull(moreChip)
        val height = placed.maxOfOrNull { it.height } ?: 0
        layout(maxWidth, height) {
            var x = 0
            placed.forEach { chip ->
                // 「+N」も入らないほど狭いときは、はみ出さないように置かない
                if (x + chip.width <= maxWidth) chip.placeRelative(x, (height - chip.height) / 2)
                x += chip.width + gap
            }
        }
    }
}
