package org.natuportal.natueve.ui.eventlist

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import org.natuportal.natueve.R
import org.natuportal.natueve.ui.theme.HeroColors

private const val WEB_BASE_URL = "https://natueve-web.natuportal.org"

/** ヒーローの案内 1 枚。内容は Web の `src/constants/eventListHero.ts` に合わせる。 */
@Suppress("LongParameterList")
internal enum class HeroSlide(
    @StringRes val eyebrow: Int,
    @StringRes val title: Int,
    @StringRes val description: Int,
    @StringRes val primaryLabel: Int,
    @StringRes val primaryDescription: Int,
    /** 黄色いボタンで開くページ。null のときは検索の行までスクロールする。 */
    val primaryUrl: String?,
    @StringRes val guideDescription: Int,
    val guideUrl: String,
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
        primaryUrl = null,
        guideDescription = R.string.hero_participant_guide_description,
        guideUrl = "$WEB_BASE_URL/about",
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
        primaryUrl = "$WEB_BASE_URL/event-post",
        guideDescription = R.string.hero_organizer_guide_description,
        guideUrl = "$WEB_BASE_URL/for-organizers",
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
