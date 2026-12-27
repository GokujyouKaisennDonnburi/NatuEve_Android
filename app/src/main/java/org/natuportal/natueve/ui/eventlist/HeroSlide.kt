package org.natuportal.natueve.ui.eventlist

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.WebPage
import org.natuportal.natueve.ui.theme.HeroColors

/** ヒーローの案内 1 枚。内容は Web の `src/constants/eventListHero.ts` に合わせる。 */
@Suppress("LongParameterList")
internal enum class HeroSlide(
    @StringRes val eyebrow: Int,
    @StringRes val title: Int,
    @StringRes val description: Int,
    @StringRes val primaryLabel: Int,
    @StringRes val primaryDescription: Int,
    /** 黄色いボタンで開く Web のページ。null なら、画面の中のイベント一覧へ移動する。 */
    val primaryPage: WebPage?,
    @StringRes val guideDescription: Int,
    /** 「説明を読む」で開く Web のページ。 */
    val guidePage: WebPage,
    @StringRes val videoLabel: Int,
    @StringRes val videoDescription: Int,
    val videoUrl: String,
    /** このスライドに切り替えるドットの読み上げ。 */
    @StringRes val showDescription: Int,
    @DrawableRes val image: Int,
    @DrawableRes val wideImage: Int,
    /** 横長の絵の縦の位置（CSS の background-position と同じ 0〜1）。 */
    val wideImagePosition: Float,
    val eyebrowColor: (HeroColors) -> Color,
    val backgroundColor: (HeroColors) -> Color,
) {
    PARTICIPANT(
        eyebrow = R.string.hero_participant_eyebrow,
        title = R.string.hero_participant_title,
        description = R.string.hero_participant_description,
        primaryLabel = R.string.hero_participant_primary,
        primaryDescription = R.string.hero_participant_primary_description,
        primaryPage = null,
        guideDescription = R.string.hero_participant_guide_description,
        guidePage = WebPage.ABOUT,
        videoLabel = R.string.hero_participant_video,
        videoDescription = R.string.hero_participant_video_description,
        videoUrl = "https://youtu.be/5kplyxWwgtM?si=f2c1HNxrFSbnU93x",
        showDescription = R.string.hero_participant_show,
        image = R.drawable.hero_participant_mobile,
        wideImage = R.drawable.hero_participant_desktop,
        wideImagePosition = 0.66f,
        eyebrowColor = HeroColors::participantEyebrow,
        backgroundColor = HeroColors::participantBackground,
    ),
    ORGANIZER(
        eyebrow = R.string.hero_organizer_eyebrow,
        title = R.string.hero_organizer_title,
        description = R.string.hero_organizer_description,
        primaryLabel = R.string.hero_organizer_primary,
        primaryDescription = R.string.hero_organizer_primary_description,
        primaryPage = WebPage.EVENT_POST,
        guideDescription = R.string.hero_organizer_guide_description,
        guidePage = WebPage.FOR_ORGANIZERS,
        videoLabel = R.string.hero_organizer_video,
        videoDescription = R.string.hero_organizer_video_description,
        videoUrl = "https://youtu.be/UuDstPFLQdk?si=6qPvoKo5W8tcPuqD",
        showDescription = R.string.hero_organizer_show,
        image = R.drawable.hero_organizer_mobile,
        wideImage = R.drawable.hero_organizer_desktop,
        wideImagePosition = 0.48f,
        eyebrowColor = HeroColors::organizerEyebrow,
        backgroundColor = HeroColors::organizerBackground,
    ),
}

/**
 * ヒーローに表示する案内。並べた順に切り替わる。
 * 今は参加者向けだけを出す（ADR-0013）。[HeroSlide.ORGANIZER] を足すと、自動の切り替え・前後のボタン・ドットも出る。
 */
internal val VISIBLE_HERO_SLIDES: List<HeroSlide> = listOf(HeroSlide.PARTICIPANT)

/** 切り替える相手があるか。無ければ、自動の切り替えも切り替えの部品も出さない。 */
internal val List<HeroSlide>.isSwitchable: Boolean get() = size > 1

/** [slide] の次の案内。最後の次は最初に戻る。 */
internal fun List<HeroSlide>.next(slide: HeroSlide): HeroSlide = this[(indexOf(slide) + 1) % size]

/** [slide] の前の案内。最初の前は最後に戻る。 */
internal fun List<HeroSlide>.previous(slide: HeroSlide): HeroSlide = this[(indexOf(slide) - 1 + size) % size]
