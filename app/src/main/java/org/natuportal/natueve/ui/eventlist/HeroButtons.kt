package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.WebPage
import org.natuportal.natueve.ui.theme.LabelColors
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.PHRASE_LINE_BREAK
import org.natuportal.natueve.ui.theme.natuEveColors

// ヒーローのボタン（黄色いボタン・矢印・補助リンク・ドット・一時停止）

/** 黄色いボタンと、その左右の矢印。案内が 1 枚だけのときは矢印を出さない。 */
@Composable
internal fun HeroPrimaryRow(
    slides: List<HeroSlide>,
    slide: HeroSlide,
    layout: EventListLayout,
    onPrimaryClick: (HeroSlide) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 矢印の見た目の大きさと、画面の端からの距離
    val (arrowSize, edge) = when (layout.shape) {
        ScreenShape.COMPACT -> 44.dp to 12.dp
        ScreenShape.MEDIUM -> 48.dp to 16.dp
        ScreenShape.DESKTOP -> 64.dp to 24.dp
    }
    val touchSize = if (arrowSize < 48.dp) 48.dp else arrowSize
    val edgePadding = edge - (touchSize - arrowSize) / 2
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = edgePadding),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (slides.isSwitchable) {
            ArrowButton(
                iconRes = R.drawable.ic_chevron_left,
                description = stringResource(R.string.hero_previous),
                size = arrowSize,
                onClick = onPrevious,
            )
        }
        AllSlides(slides = slides, active = slide, modifier = Modifier.weight(1f)) { item ->
            val description = stringResource(item.primaryDescription)
            HeroPill(
                colors = MaterialTheme.natuEveColors.hero.primaryButton,
                minHeight = if (layout.isCompact) 50.dp else 52.dp,
                contentPadding = PaddingValues(horizontal = if (layout.screenWidth < 360.dp) 20.dp else 28.dp),
                description = description,
                onClick = { onPrimaryClick(item) },
            ) {
                Text(
                    text = stringResource(item.primaryLabel),
                    style = NatuEveTextStyles.heroPrimaryButton.copy(lineBreak = PHRASE_LINE_BREAK),
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (slides.isSwitchable) {
            ArrowButton(
                iconRes = R.drawable.ic_chevron_right,
                description = stringResource(R.string.hero_next),
                size = arrowSize,
                onClick = onNext,
            )
        }
    }
}

@Composable
private fun ArrowButton(
    iconRes: Int,
    description: String,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.natuEveColors.hero.button
    // Surface は押せる範囲を 48dp 以上に広げる
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { role = Role.Button },
        shape = CircleShape,
        color = colors.container,
        contentColor = colors.content,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 1.dp,
    ) {
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
            Icon(painter = painterResource(iconRes), contentDescription = description)
        }
    }
}

/** 補助リンク 2 つ（説明と動画）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HeroLinks(
    slides: List<HeroSlide>,
    slide: HeroSlide,
    onOpenPage: (WebPage) -> Unit,
    onOpenVideo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    AllSlides(slides = slides, active = slide, modifier = modifier) { item ->
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            HeroLink(
                iconRes = R.drawable.ic_book_open,
                label = stringResource(R.string.hero_guide),
                description = stringResource(item.guideDescription),
                onClick = { onOpenPage(item.guidePage) },
            )
            HeroLink(
                iconRes = R.drawable.ic_circle_play,
                label = stringResource(item.videoLabel),
                description = stringResource(item.videoDescription),
                onClick = { onOpenVideo(item.videoUrl) },
            )
        }
    }
}

@Composable
private fun HeroLink(
    iconRes: Int,
    label: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.natuEveColors.hero
    HeroPill(
        colors = colors.button,
        minHeight = 44.dp,
        contentPadding = PaddingValues(start = 13.dp, end = 16.dp),
        description = description,
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.linkIcon,
            modifier = Modifier.size(18.dp),
        )
        Text(text = label, style = NatuEveTextStyles.pill)
    }
}

@Composable
private fun HeroPill(
    colors: LabelColors,
    minHeight: Dp,
    contentPadding: PaddingValues,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics {
            contentDescription = description
            role = Role.Button
        },
        shape = CircleShape,
        color = colors.container,
        contentColor = colors.content,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            // 見えている文字（「↓」など）の代わりに、上の description だけを読み上げる
            modifier = Modifier
                .heightIn(min = minHeight)
                .padding(contentPadding)
                // 文字が大きくて折り返したときの、上下の余白
                .padding(vertical = 4.dp)
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

/** ドットと一時停止ボタン。見た目の間隔は、押せる範囲を 48dp にするため Web より広い。 */
@Composable
internal fun HeroIndicator(
    slides: List<HeroSlide>,
    slide: HeroSlide,
    isPaused: Boolean,
    hasContainer: Boolean,
    onSlideSelect: (HeroSlide) -> Unit,
    onPauseToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.natuEveColors.hero
    Box(modifier = modifier) {
        if (hasContainer) {
            // 絵の上でも見えるように敷く白い帯
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(vertical = 8.dp)
                    .background(color = colors.indicatorContainer, shape = CircleShape),
            )
        }
        Row {
            slides.forEach { item ->
                val isActive = item == slide
                val description = stringResource(item.showDescription)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .selectable(selected = isActive, role = Role.Tab, onClick = { onSlideSelect(item) })
                        .semantics { contentDescription = description },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = if (isActive) 24.dp else 8.dp, height = 8.dp)
                            .background(
                                color = if (isActive) colors.indicatorActive else colors.indicatorInactive,
                                shape = CircleShape,
                            ),
                    )
                }
            }
            IconButton(onClick = onPauseToggle, modifier = Modifier.size(48.dp)) {
                Icon(
                    painter = painterResource(if (isPaused) R.drawable.ic_play else R.drawable.ic_pause),
                    contentDescription = stringResource(if (isPaused) R.string.hero_resume else R.string.hero_pause),
                    tint = colors.indicatorIcon,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
