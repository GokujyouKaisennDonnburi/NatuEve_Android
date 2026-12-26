package org.natuportal.natueve.ui.eventlist

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.ui.common.LabelPill
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.natuEveColors

// カードの写真の上に重ねるラベル（活動レポートあり・タグ）

@Composable
internal fun ReportLabel(modifier: Modifier = Modifier) {
    LabelPill(
        text = stringResource(R.string.event_status_has_report),
        colors = MaterialTheme.natuEveColors.eventLabels.report,
        horizontalPadding = 8.dp,
        iconRes = R.drawable.ic_description,
        modifier = modifier,
    )
}

@Composable
private fun TagChip(text: String, modifier: Modifier = Modifier) {
    LabelPill(
        text = text,
        colors = MaterialTheme.natuEveColors.eventLabels.tag,
        textStyle = NatuEveTextStyles.cardTag,
        borderWidth = 1.5.dp,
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
