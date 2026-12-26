package org.natuportal.natueve.ui.eventlist

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.ui.common.isCompactWidth

/** 画面の形ごとの並べ方。境目は Web（Tailwind の `sm` と globals.css の `desktop`）に合わせる。 */
internal enum class ScreenShape {
    /** 幅 640dp 未満（スマホの縦）。 */
    COMPACT,

    /** 幅 640dp 以上で、横長でない（タブレットの縦）。 */
    MEDIUM,

    /** 幅 640dp 以上で、縦横比が 4:3 以上の横長（スマホ・タブレットの横）。 */
    DESKTOP,
}

/** イベント一覧画面の、画面の大きさで変わる寸法。 */
@Immutable
internal data class EventListLayout(
    val screenWidth: Dp,
    val shape: ScreenShape,
    /** ヒーローに横長の絵を使うか。 */
    val usesWideHeroImage: Boolean,
    /** 検索の行とカードの、安全領域からの左右の余白。 */
    val sidePadding: Dp,
    /** カードの列数。 */
    val columns: Int,
) {
    val isCompact: Boolean get() = shape == ScreenShape.COMPACT
    val isDesktop: Boolean get() = shape == ScreenShape.DESKTOP
    val columnGap: Dp get() = if (columns == 1) 20.dp else 24.dp
    val rowGap: Dp get() = if (columns == 1) 20.dp else 28.dp
}

/**
 * 画面の大きさから寸法を決める。
 * カードの列数は、Web と同じく画面ではなく一覧の幅で決める（カードが細くなりすぎないように）。
 *
 * @param horizontalInsets 左右のシステムバー・カメラの切り欠きの幅の合計。
 */
internal fun eventListLayout(width: Dp, height: Dp, horizontalInsets: Dp): EventListLayout {
    val shape = when {
        isCompactWidth(width) -> ScreenShape.COMPACT
        width.value / height.value >= DESKTOP_ASPECT_RATIO -> ScreenShape.DESKTOP
        else -> ScreenShape.MEDIUM
    }
    val mainWidth = width - horizontalInsets - MAIN_PADDING * 2
    val innerPadding = (mainWidth * INNER_PADDING_RATIO).coerceAtLeast(16.dp)
    val centering = ((mainWidth - MAX_CONTENT_WIDTH) / 2).coerceAtLeast(0.dp)
    val listWidth = mainWidth.coerceAtMost(MAX_CONTENT_WIDTH) - innerPadding * 2
    return EventListLayout(
        screenWidth = width,
        shape = shape,
        usesWideHeroImage = width >= 560.dp,
        sidePadding = MAIN_PADDING + centering + innerPadding,
        columns = when {
            listWidth >= 1520.dp -> 4
            listWidth >= 896.dp -> 3
            listWidth >= 576.dp -> 2
            else -> 1
        },
    )
}

/**
 * 1 行に並べるボタンの幅を決める（Web の `flex-auto` と同じ考え方）。
 * 余ったら同じだけ広げ、足りなければ元の幅の比で縮める。合計は [available] に等しい。
 */
internal fun distributeWidths(naturalWidths: List<Int>, available: Int): List<Int> {
    val total = naturalWidths.sum()
    if (naturalWidths.isEmpty() || total == 0) return naturalWidths
    val space = available.coerceAtLeast(0)
    val widths = if (total <= space) {
        naturalWidths.map { it + (space - total) / naturalWidths.size }
    } else {
        naturalWidths.map { (it.toLong() * space / total).toInt() }
    }
    // 割り算の余りは最後のボタンに足す
    return widths.dropLast(1) + (widths.last() + space - widths.sum())
}

private const val DESKTOP_ASPECT_RATIO = 4f / 3f
private const val INNER_PADDING_RATIO = 0.03f
private val MAIN_PADDING = 16.dp
private val MAX_CONTENT_WIDTH = 1728.dp
