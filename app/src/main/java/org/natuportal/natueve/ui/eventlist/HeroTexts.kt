package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.natuportal.natueve.R
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.PHRASE_LINE_BREAK
import org.natuportal.natueve.ui.theme.natuEveColors

@Composable
internal fun HeroTexts(
    slides: List<HeroSlide>,
    slide: HeroSlide,
    layout: EventListLayout,
    announcesChange: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.natuEveColors.hero
    val position = stringResource(
        R.string.hero_slide_position,
        stringResource(slide.eyebrow),
        slides.indexOf(slide) + 1,
        slides.size,
    )
    Column(modifier = modifier.padding(horizontal = if (layout.isCompact) 16.dp else 24.dp)) {
        AllSlides(
            slides = slides,
            active = slide,
            // 切り替えても置いたままの部品に付け、文だけを変える。スライドごとの部品に付けると、変わったことが伝わらない
            modifier = if (slides.isSwitchable) {
                Modifier.clearAndSetSemantics {
                    contentDescription = position
                    // 自動で切り替わらないときだけ、切り替わったことを読み上げる（Web と同じ）
                    if (announcesChange) liveRegion = LiveRegionMode.Polite
                }
            } else {
                // 1 枚だけのときは「1 / 1」を付けず、見えている文字をそのまま読み上げる
                Modifier
            },
        ) { item ->
            OutlinedText(
                text = stringResource(item.eyebrow),
                style = NatuEveTextStyles.heroEyebrow,
                color = item.eyebrowColor(colors),
            )
        }
        AllSlides(slides = slides, active = slide) { item ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                OutlinedText(
                    text = stringResource(item.title),
                    style = heroTitleStyle(layout),
                    color = colors.title,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .semantics(mergeDescendants = true) { heading() },
                )
                OutlinedText(
                    text = stringResource(item.description),
                    style = heroDescriptionStyle(layout),
                    color = colors.description,
                    modifier = Modifier
                        .padding(top = if (layout.isCompact) 2.dp else 4.dp)
                        .widthIn(max = 760.dp),
                )
            }
        }
    }
}

// スマホでは 1 行に収まるよう、幅に合わせて縮める（Web と同じ式）
private fun heroTitleStyle(layout: EventListLayout): TextStyle = when (layout.shape) {
    ScreenShape.COMPACT -> NatuEveTextStyles.heroTitle.copy(
        fontSize = layout.fittingFontSize(TITLE_CHARS_PER_LINE).coerceAtMost(TITLE_MAX_FONT_SIZE).sp,
        letterSpacing = (-0.02).em,
    )

    ScreenShape.MEDIUM -> NatuEveTextStyles.heroTitleWide

    ScreenShape.DESKTOP -> NatuEveTextStyles.heroTitleDesktop
}

private fun heroDescriptionStyle(layout: EventListLayout): TextStyle = if (layout.isCompact) {
    NatuEveTextStyles.heroDescription.copy(
        fontSize = layout.fittingFontSize(DESCRIPTION_CHARS_PER_LINE).coerceIn(
            DESCRIPTION_MIN_FONT_SIZE,
            DESCRIPTION_MAX_FONT_SIZE,
        ).sp,
    )
} else {
    NatuEveTextStyles.heroDescriptionWide
}

// 左右の余白を除いた幅に [charsPerLine] 文字が入る大きさ
private fun EventListLayout.fittingFontSize(charsPerLine: Float): Float = (screenWidth - 32.dp).value / charsPerLine

private const val TITLE_MAX_FONT_SIZE = 22f
private const val DESCRIPTION_MIN_FONT_SIZE = 12f
private const val DESCRIPTION_MAX_FONT_SIZE = 14f
private const val TITLE_CHARS_PER_LINE = 15.75f
private const val DESCRIPTION_CHARS_PER_LINE = 24.5f

/** 淡い絵の上でも読めるよう、白い縁取りを付けた文字。 */
@Composable
private fun OutlinedText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val outlineColor = MaterialTheme.natuEveColors.hero.outline
    val centered = style.copy(textAlign = TextAlign.Center, lineBreak = PHRASE_LINE_BREAK)
    val outline = with(LocalDensity.current) {
        centered.copy(
            // 線は輪郭の内と外に半分ずつ出るので、外に 2dp 出すために 4dp にする
            drawStyle = Stroke(width = 4.dp.toPx(), join = StrokeJoin.Round),
            shadow = Shadow(color = outlineColor.copy(alpha = 0.9f), blurRadius = 4.dp.toPx()),
        )
    }
    Box(modifier = modifier) {
        Text(text = text, style = outline, color = outlineColor, modifier = Modifier.clearAndSetSemantics {})
        Text(text = text, style = centered, color = color)
    }
}

/**
 * [slides] のすべての中身を測って一番高いものに高さをそろえ、[active] だけを置く。
 * 文の折り返し方がスライドごとに違っても、切り替えで高さが変わらない。
 * 置かなかったものは、描かれず、押せず、読み上げもされない。
 */
@Composable
internal fun AllSlides(
    slides: List<HeroSlide>,
    active: HeroSlide,
    modifier: Modifier = Modifier,
    content: @Composable (HeroSlide) -> Unit,
) {
    Layout(
        content = { slides.forEach { slide -> Box { content(slide) } } },
        modifier = modifier,
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else placeables.maxOf { it.width }
        val height = placeables.maxOf { it.height }
        layout(width, height) {
            val placeable = placeables[slides.indexOf(active)]
            placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2)
        }
    }
}
