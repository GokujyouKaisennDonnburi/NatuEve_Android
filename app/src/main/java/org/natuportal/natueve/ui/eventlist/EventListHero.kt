package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.ui.theme.NatuEveTheme
import org.natuportal.natueve.ui.theme.natuEveColors

/**
 * 参加者・主催者向けの案内を切り替えて見せるヒーロー（Web の EventListHero に当たる）。
 *
 * @param contentPadding 左右の安全領域。背景の絵はこの下まで広げる。
 * @param onShowEvents 「イベント一覧を見る」を押した。
 * @param onOpenComingSoon まだ無い画面へのリンク（説明を読む・イベントを投稿する）を押した。
 * @param onOpenVideo 動画の URL を開く。
 */
@Composable
internal fun EventListHero(
    layout: EventListLayout,
    contentPadding: PaddingValues,
    onShowEvents: () -> Unit,
    onOpenComingSoon: () -> Unit,
    onOpenVideo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var slide by rememberSaveable { mutableStateOf(HeroSlide.PARTICIPANT) }
    var isPaused by rememberSaveable { mutableStateOf(false) }
    var isTouched by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val isAutoplaying = !isPaused && !isTouched && !isFocused && canAutoplay()
    AutoplayEffect(isAutoplaying = isAutoplaying, slide = slide, onNext = { slide = slide.next() })

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.hasFocus }
            .onTouchChange { isTouched = it }
            .semantics { isTraversalGroup = true },
    ) {
        HeroBackground(slide = slide, usesWideImage = layout.usesWideHeroImage, modifier = Modifier.matchParentSize())
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding)
                .heightIn(min = layout.heroMinHeight)
                .padding(layout.heroPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HeroTexts(slide = slide, layout = layout, announcesChange = !isAutoplaying)
            HeroPrimaryRow(
                slide = slide,
                layout = layout,
                onPrimaryClick = {
                    when (it) {
                        HeroSlide.PARTICIPANT -> onShowEvents()
                        HeroSlide.ORGANIZER -> onOpenComingSoon()
                    }
                },
                onPrevious = { slide = slide.previous() },
                onNext = { slide = slide.next() },
                modifier = Modifier.padding(top = if (layout.isDesktop) 4.dp else 10.dp),
            )
            HeroLinks(
                slide = slide,
                onOpenGuide = onOpenComingSoon,
                onOpenVideo = onOpenVideo,
                // 押せる範囲（48dp）は見た目（44dp）より上下に 2dp ずつ大きいので、その分を引く
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(top = layout.heroLinksGap),
            )
        }
        HeroIndicator(
            slide = slide,
            isPaused = isPaused,
            hasContainer = !layout.isDesktop,
            onSlideSelect = { slide = it },
            onPauseToggle = { isPaused = !isPaused },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(contentPadding)
                // 見た目の白い帯（32dp）の下端が Web と同じ位置になるよう、押せる範囲の余り（8dp）を引く
                .padding(bottom = layout.indicatorBottom),
        )
    }
}

private fun HeroSlide.next(): HeroSlide = HeroSlide.entries[(ordinal + 1) % HeroSlide.entries.size]

private fun HeroSlide.previous(): HeroSlide =
    HeroSlide.entries[(ordinal - 1 + HeroSlide.entries.size) % HeroSlide.entries.size]

/** 背景の絵。下端をぼかしてページの背景につなげる。 */
@Composable
private fun HeroBackground(slide: HeroSlide, usesWideImage: Boolean, modifier: Modifier = Modifier) {
    // 切り替えたときに絵の読み込みを待たせないよう、2 枚とも先に読んでおく
    val painters = HeroSlide.entries.associateWith { painterResource(if (usesWideImage) it.wideImage else it.image) }
    Image(
        painter = painters.getValue(slide),
        contentDescription = null,
        contentScale = if (usesWideImage) ContentScale.Crop else ContentScale.FillWidth,
        alignment = if (usesWideImage) {
            BiasAlignment(horizontalBias = 0f, verticalBias = slide.wideImagePosition * 2 - 1)
        } else {
            Alignment.BottomCenter
        },
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(FADE_START to Color.Black, 1f to Color.Transparent),
                    blendMode = BlendMode.DstIn,
                )
            }
            .background(slide.backgroundColor(MaterialTheme.natuEveColors.hero))
            .clipToBounds(),
    )
}

// 下端の 12% をぼかす
private const val FADE_START = 0.88f

// 横長は Web だと 318。下の余白を Web より広げた 7dp を足している
private val EventListLayout.heroMinHeight: Dp
    get() = when (shape) {
        ScreenShape.COMPACT -> 344.dp
        ScreenShape.MEDIUM -> 324.dp
        ScreenShape.DESKTOP -> 325.dp
    }

private val EventListLayout.indicatorBottom: Dp
    get() = if (isDesktop) 30.dp else 34.dp

private val EventListLayout.heroPadding: PaddingValues
    get() = PaddingValues(
        top = if (isCompact) 18.dp else 20.dp,
        // 補助リンクとドットの押せる範囲（48dp）が重ならない広さ
        bottom = indicatorBottom + 48.dp,
    )

private val EventListLayout.heroLinksGap: Dp
    get() = when (shape) {
        ScreenShape.COMPACT -> 8.dp
        ScreenShape.MEDIUM -> 10.dp
        ScreenShape.DESKTOP -> 4.dp
    }

@Preview(widthDp = 412)
@Composable
private fun EventListHeroPreview() {
    NatuEveTheme {
        EventListHero(
            layout = eventListLayout(width = 412.dp, height = 915.dp, horizontalInsets = 0.dp),
            contentPadding = PaddingValues(),
            onShowEvents = {},
            onOpenComingSoon = {},
            onOpenVideo = {},
        )
    }
}
