package org.natuportal.natueve.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** 文節の途中で折り返さない（Web の word-break: auto-phrase と同じ。API 33 以上で効く）。 */
internal val PHRASE_LINE_BREAK = LineBreak.Simple.copy(wordBreak = LineBreak.WordBreak.Phrase)

/**
 * Web の「文字の大きさ / 行の高さ」をそのまま持つ文字のスタイル。
 * sp で持つので、端末の文字サイズの設定に合わせて大きくなる。
 */
internal object NatuEveTextStyles {
    val brandName = webTextStyle(size = 16.sp, lineHeight = 24.sp, weight = FontWeight.Bold)
    val brandNameWide = webTextStyle(size = 18.sp, lineHeight = 28.sp, weight = FontWeight.Bold)
    val brandByline = webTextStyle(size = 10.sp, lineHeight = 15.sp)

    val heroEyebrow = webTextStyle(size = 14.sp, lineHeight = 20.sp, weight = FontWeight.Bold)
    val heroTitle = webTextStyle(size = 22.sp, lineHeight = 34.sp, weight = FontWeight.Bold)
    val heroTitleWide = webTextStyle(size = 34.sp, lineHeight = 50.sp, weight = FontWeight.Bold)
    val heroTitleDesktop = webTextStyle(size = 38.sp, lineHeight = 54.sp, weight = FontWeight.Bold)
    val heroDescription = webTextStyle(size = 14.sp, lineHeight = 22.4.sp)
    val heroDescriptionWide = webTextStyle(size = 15.sp, lineHeight = 27.sp)
    val heroPrimaryButton = webTextStyle(size = 16.sp, lineHeight = 24.sp, weight = FontWeight.Bold)

    val searchField = webTextStyle(size = 15.sp, lineHeight = 22.sp)
    val searchButton = webTextStyle(size = 15.sp, lineHeight = 22.sp, weight = FontWeight.Bold)
    val pill = webTextStyle(size = 14.sp, lineHeight = 20.sp, weight = FontWeight.Bold)

    val listHeading = webTextStyle(size = 26.sp, lineHeight = 38.sp, weight = FontWeight.Bold)
    val listHeadingWide = webTextStyle(size = 30.sp, lineHeight = 42.sp, weight = FontWeight.Bold)
    val listHeadingDesktop = webTextStyle(size = 32.sp, lineHeight = 46.sp, weight = FontWeight.Bold)
    val listCount = webTextStyle(size = 16.sp, lineHeight = 22.sp, weight = FontWeight.Bold)
    val listCountDesktop = webTextStyle(size = 18.sp, lineHeight = 22.sp, weight = FontWeight.Bold)
    val listSort = webTextStyle(size = 14.sp, lineHeight = 22.sp)
    val listEmpty = webTextStyle(size = 14.sp, lineHeight = 24.sp)

    val cardDate = webTextStyle(size = 22.sp, lineHeight = 26.sp, weight = FontWeight.Bold)
    val cardWeekday = webTextStyle(size = 12.sp, lineHeight = 18.sp)
    val cardTitle = webTextStyle(size = 16.sp, lineHeight = 24.sp, weight = FontWeight.Bold)
    val cardMeta = webTextStyle(size = 13.sp, lineHeight = 19.sp)
    val cardAvatar = webTextStyle(size = 10.sp, lineHeight = 10.sp, weight = FontWeight.Bold)
    val cardLabel = webTextStyle(size = 12.sp, lineHeight = 17.sp, weight = FontWeight.Bold)
    val cardTag = webTextStyle(size = 12.sp, lineHeight = 17.sp, weight = FontWeight.Medium)
    val cardNoImage = webTextStyle(size = 13.sp, lineHeight = 20.sp, weight = FontWeight.Bold)

    val backToSearch = webTextStyle(size = 15.sp, lineHeight = 22.sp, weight = FontWeight.Bold)
    val backToSearchWide = webTextStyle(size = 16.sp, lineHeight = 24.sp, weight = FontWeight.Bold)

    val comingSoon = webTextStyle(size = 30.sp, lineHeight = 36.sp, weight = FontWeight.Bold)
}

// CSS の line-height と同じく、行の高さの中央に文字を置き、最初と最後の行の余白も残す
private fun webTextStyle(size: TextUnit, lineHeight: TextUnit, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontSize = size,
    lineHeight = lineHeight,
    fontWeight = weight,
    // 文言は日本語だけなので、端末の言語によらず日本語の字形と文節での折り返しにする
    localeList = LocaleList("ja"),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    ),
)
