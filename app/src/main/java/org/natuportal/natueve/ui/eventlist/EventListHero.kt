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
import org.natuportal.natueve.domain.WebPage
import org.natuportal.natueve.ui.theme.NatuEveTheme
import org.natuportal.natueve.ui.theme.natuEveColors

/**
 * 利用者への案内を見せるヒーロー（Web の EventListHero に当たる）。[slides] が 2 枚以上のときだけ切り替わる。
 *
 * @param contentPadding 左右の安全領域。背景の絵はこの下まで広げる。
 * @param onShowEvents 「イベント一覧を見る」を押した。
 * @param onOpenPage Web のページ（説明など）を開く。
 * @param onOpenVideo 動画の URL を開く。
 * @param slides 表示する案内。1 枚以上。
 */
@Composable
internal fun EventListHero(
    layout: EventListLayout,
    contentPadding: PaddingValues,
    onShowEvents: () -> Unit,
    onOpenPage: (WebPage) -> Unit,
    onOpenVideo: (String) -> Unit,
    modifier: Modifier = Modifier,
    slides: List<HeroSlide> = VISIBLE_HERO_SLIDES,
) {
    var slide by rememberSaveable { mutableStateOf(slides.first()) }
    var isPaused by rememberSaveable { mutableStateOf(false) }
    var isTouched by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val isAutoplaying = slides.isSwitchable && !isPaused && !isTouched && !isFocused && canAutoplay()
    AutoplayEffect(isAutoplaying = isAutoplaying, slide = slide, onNext = { slide = slides.next(slide) })

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.hasFocus }
            .onTouchChange { isTouched = it }
            .semantics { isTraversalGroup = true },
    ) {
        HeroBackground(
            slides = slides,
            slide = slide,
            usesWideImage = layout.usesWideHeroImage,
            modifier = Modifier.matchParentSize(),
        )
        HeroContent(
            slides = slides,
            slide = slide,
            layout = layout,
            announcesChange = !isAutoplaying,
            onSlideSelect = { slide = it },
            onShowEvents = onShowEvents,
            onOpenPage = onOpenPage,
            onOpenVideo = onOpenVideo,
            modifier = Modifier.padding(contentPadding),
        )
        if (slides.isSwitchable) {
            HeroIndicator(
                slides = slides,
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
}

/** 案内の文と、黄色いボタン・補助リンク。 */
@Composable
private fun HeroContent(
    slides: List<HeroSlide>,
    slide: HeroSlide,
    layout: EventListLayout,
    announcesChange: Boolean,
    onSlideSelect: (HeroSlide) -> Unit,
    onShowEvents: () -> Unit,
    onOpenPage: (WebPage) -> Unit,
    onOpenVideo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = layout.heroMinHeight(slides.isSwitchable))
            .padding(
                top = if (layout.isCompact) 18.dp else 20.dp,
                bottom = layout.heroBottomPadding(slides.isSwitchable),
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HeroTexts(slides = slides, slide = slide, layout = layout, announcesChange = announcesChange)
        HeroPrimaryRow(
            slides = slides,
            slide = slide,
            layout = layout,
            onPrimaryClick = { item -> item.primaryPage?.let(onOpenPage) ?: onShowEvents() },
            onPrevious = { onSlideSelect(slides.previous(slide)) },
            onNext = { onSlideSelect(slides.next(slide)) },
            modifier = Modifier.padding(top = if (layout.isDesktop) 4.dp else 10.dp),
        )
        HeroLinks(
            slides = slides,
            slide = slide,
            onOpenPage = onOpenPage,
            onOpenVideo = onOpenVideo,
            // 押せる範囲（48dp）は見た目（44dp）より上下に 2dp ずつ大きいので、その分を引く
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(top = layout.heroLinksGap),
        )
    }
}

/** 背景の絵。下端をぼかしてページの背景につなげる。 */
@Composable
private fun HeroBackground(
    slides: List<HeroSlide>,
    slide: HeroSlide,
    usesWideImage: Boolean,
    modifier: Modifier = Modifier,
) {
    // 切り替えたときに絵の読み込みを待たせないよう、すべて先に読んでおく
    val painters = slides.associateWith { painterResource(if (usesWideImage) it.wideImage else it.image) }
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

// 横長は Web だと 318。下の余白を Web より広げた 7dp を足している。ドットを出さないときは、その分の余白だけ低くする
private fun EventListLayout.heroMinHeight(hasIndicator: Boolean): Dp {
    val height = when (shape) {
        ScreenShape.COMPACT -> 344.dp
        ScreenShape.MEDIUM -> 324.dp
        ScreenShape.DESKTOP -> 325.dp
    }
    return height - (heroBottomPadding(hasIndicator = true) - heroBottomPadding(hasIndicator))
}

private val EventListLayout.indicatorBottom: Dp
    get() = if (isDesktop) 30.dp else 34.dp

private fun EventListLayout.heroBottomPadding(hasIndicator: Boolean): Dp = if (hasIndicator) {
    // 補助リンクとドットの押せる範囲（48dp）が重ならない広さ
    indicatorBottom + 48.dp
} else {
    // 下端に半分重なる検索の行との間を空ける
    SEARCH_BAR_HEIGHT / 2 + 16.dp
}

private val EventListLayout.heroLinksGap: Dp
    get() = when (shape) {
        ScreenShape.COMPACT -> 8.dp
        ScreenShape.MEDIUM -> 10.dp
        ScreenShape.DESKTOP -> 4.dp
    }

@Preview(widthDp = 412)
@Composable
private fun EventListHeroPreview() = PreviewHero(slides = VISIBLE_HERO_SLIDES)

/** 主催者向けも表示したとき。 */
@Preview(widthDp = 412)
@Composable
private fun EventListHeroSwitchablePreview() = PreviewHero(slides = HeroSlide.entries)

@Composable
private fun PreviewHero(slides: List<HeroSlide>) {
    NatuEveTheme {
        EventListHero(
            layout = eventListLayout(width = 412.dp, height = 915.dp, horizontalInsets = 0.dp),
            contentPadding = PaddingValues(),
            onShowEvents = {},
            onOpenPage = {},
            onOpenVideo = {},
            slides = slides,
        )
    }
}
