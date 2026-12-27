package org.natuportal.natueve.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// 配色はすべてここに置く。画面のコードに色の値を書かない（ADR-0013）。
// ライトは Web（globals.css の変数と各部品の色）と同じ値。ダークは Web に無いので、同じ緑の色味で決めた

private val BrandGreen = Color(0xFF97C459)
private val OnBrandGreen = Color(0xFF1E2C10)

internal val LightColorScheme = lightColorScheme(
    primary = Color(0xFF4A661F),
    onPrimary = Color.White,
    // 「検索」など塗りのボタン
    primaryContainer = BrandGreen,
    onPrimaryContainer = OnBrandGreen,
    inversePrimary = BrandGreen,
    secondary = Color(0xFF5F8530),
    onSecondary = Color.White,
    // 選んでいるチップ
    secondaryContainer = BrandGreen,
    onSecondaryContainer = OnBrandGreen,
    tertiary = Color(0xFF85570F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF8C568),
    onTertiaryContainer = Color(0xFF5A3714),
    background = Color(0xFFF1F3EC),
    onBackground = Color(0xFF272E24),
    surface = Color.White,
    onSurface = Color(0xFF272E24),
    surfaceVariant = Color(0xFFE3E8DF),
    onSurfaceVariant = Color(0xFF4F584B),
    surfaceTint = Color(0xFF4A661F),
    inverseSurface = Color(0xFF272E24),
    inverseOnSurface = Color.White,
    error = Color(0xFFB91C1C),
    onError = Color.White,
    errorContainer = Color(0xFFFEF2F2),
    onErrorContainer = Color(0xFFB91C1C),
    outline = Color(0xFF8E9C86),
    outlineVariant = Color(0xFFCDD4C8),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFE3E8DF),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF8FAF6),
    surfaceContainerHighest = Color(0xFFF1F4EE),
)

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA9D26C),
    onPrimary = OnBrandGreen,
    primaryContainer = BrandGreen,
    onPrimaryContainer = OnBrandGreen,
    inversePrimary = Color(0xFF4A661F),
    secondary = Color(0xFFA9D26C),
    onSecondary = OnBrandGreen,
    secondaryContainer = BrandGreen,
    onSecondaryContainer = OnBrandGreen,
    tertiary = Color(0xFFF8C568),
    onTertiary = Color(0xFF5A3714),
    tertiaryContainer = Color(0xFFF8C568),
    onTertiaryContainer = Color(0xFF5A3714),
    background = Color(0xFF141912),
    onBackground = Color(0xFFE3E8DF),
    surface = Color(0xFF1F261C),
    onSurface = Color(0xFFE3E8DF),
    surfaceVariant = Color(0xFF3A4237),
    onSurfaceVariant = Color(0xFFB9C3B2),
    surfaceTint = Color(0xFFA9D26C),
    inverseSurface = Color(0xFFE3E8DF),
    inverseOnSurface = Color(0xFF272E24),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF4A1E1E),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF7E8C76),
    outlineVariant = Color(0xFF4F5A4A),
    surfaceBright = Color(0xFF333C2F),
    surfaceDim = Color(0xFF141912),
    surfaceContainerLowest = Color(0xFF0F130D),
    surfaceContainerLow = Color(0xFF1F261C),
    surfaceContainer = Color(0xFF242C21),
    surfaceContainerHigh = Color(0xFF2A3326),
    surfaceContainerHighest = Color(0xFF333C2F),
)

/** ラベルの地・文字・枠の組。枠が無いときは [border] を透明にする。 */
@Immutable
data class LabelColors(val container: Color, val content: Color, val border: Color = Color.Transparent)

/** Material 3 の色の役割に当てはまらない、なちゅいべの色。`MaterialTheme.natuEveColors` で使う。 */
@Immutable
data class NatuEveColors(
    /** ページの背景に敷く葉の柄。 */
    val leafPattern: Color,
    val headerBorder: Color,
    val logo: Color,
    val brandName: Color,
    val brandByline: Color,
    val listHeading: Color,
    val listCount: Color,
    val searchBorder: Color,
    val searchText: Color,
    val searchIcon: Color,
    val searchShadow: Color,
    val pillContent: Color,
    val cardShadow: Color,
    val cardDate: Color,
    val cardMeta: Color,
    val cardPlaceIcon: Color,
    val avatar: LabelColors,
    val noImage: LabelColors,
    val noImageLogo: LabelColors,
    val backToSearch: LabelColors,
    val backToSearchShadow: Color,
    val eventLabels: EventLabelColors = EventLabelColors(),
    val hero: HeroColors = HeroColors(),
    val detail: EventDetailColors,
)

/** 写真の上に重ねるラベルの色。写真の明るさはテーマで変わらないので、ライトとダークで同じにする。 */
@Immutable
data class EventLabelColors(
    val open: LabelColors = LabelColors(Color(0xFF85B7EB), OnBrandGreen),
    val fewLeft: LabelColors = LabelColors(Color(0xFFFAC775), Color(0xFF77471C)),
    val ongoing: LabelColors = LabelColors(Color(0xFFC5D9A3), OnBrandGreen),
    val ended: LabelColors = LabelColors(Color(0xFFE3E8DF), Color(0xFF3A4237), Color(0xFF838C7D)),
    val report: LabelColors = LabelColors(BrandGreen, OnBrandGreen),
    val tag: LabelColors = LabelColors(Color.White, Color(0xFF4F584B), BrandGreen),
)

/** ヒーローの色。淡い絵と白い縁取りに合わせた色なので、ライトとダークで同じにする。 */
@Immutable
data class HeroColors(
    val participantBackground: Color = Color(0xFFF6FAEE),
    val participantEyebrow: Color = Color(0xFF4A661F),
    val organizerBackground: Color = Color(0xFFFDF7EC),
    val organizerEyebrow: Color = Color(0xFF85570F),
    val outline: Color = Color.White,
    val title: Color = Color(0xFF272E24),
    val description: Color = Color(0xFF4F584B),
    val primaryButton: LabelColors = LabelColors(Color(0xFFF8C568), Color(0xFF5A3714), Color(0xFFF0B447)),
    val button: LabelColors = LabelColors(Color.White, Color(0xFF272E24), Color(0xFFCDD4C8)),
    val linkIcon: Color = Color(0xFF4A661F),
    val indicatorContainer: Color = Color.White.copy(alpha = 0.92f),
    val indicatorActive: Color = Color(0xFF5F8530),
    val indicatorInactive: Color = Color(0xFFA9B2A2),
    val indicatorIcon: Color = Color(0xFF4F584B),
)

/** イベント詳細の色。 */
@Immutable
data class EventDetailColors(
    val title: Color,
    val body: Color,
    /** 表の項目名など。 */
    val label: Color,
    val subText: Color,
    val muted: Color,
    /** 見出しの緑がかった文字。 */
    val emphasis: Color,
    val border: Color,
    val divider: Color,
    val headerBorder: Color,
    val headerDivider: Color,
    /** 表の項目名の列など、わずかに面を分ける地の色。 */
    val mutedSurface: Color,
    val photoBackground: Color,
    val iconTile: LabelColors,
    val tag: LabelColors,
    val selectedTab: LabelColors,
    val required: LabelColors,
    val optional: LabelColors,
    val avatar: LabelColors,
    val pdfIcon: LabelColors,
    val externalReport: LabelColors,
    val externalReportIconBackground: Color,
    val externalReportButton: LabelColors,
    val apply: ApplyBandColors,
)

/** イベント詳細の下に固定する、申し込みの帯の色。 */
@Immutable
data class ApplyBandColors(
    val border: Color,
    val shadow: Color,
    val button: LabelColors,
    val disabledButton: LabelColors,
    val capacity: Color,
    val remaining: Color,
    val fewLeft: Color,
    val full: Color,
    val barTrack: Color,
    val bar: Color,
    /** 残りわずか・満員のときの、バーの右端の色。 */
    val barFewLeft: Color,
)

internal val LightNatuEveColors = NatuEveColors(
    leafPattern = Color(0xFFEAEFE7),
    headerBorder = Color(0xFFE2E8F0),
    logo = Color(0xFF131212),
    brandName = Color(0xFF047857),
    brandByline = Color(0xFF64748B),
    listHeading = Color(0xFF315E26),
    listCount = Color(0xFF3A4237),
    searchBorder = Color(0xFFE3E8DF),
    searchText = Color(0xFF757575),
    searchIcon = Color(0xFFA8B1A2),
    searchShadow = Color(0x243C5A3C),
    pillContent = Color(0xFF3A4237),
    cardShadow = Color(0x0F272E24),
    cardDate = Color(0xFF171C15),
    cardMeta = Color(0xFF667061),
    cardPlaceIcon = Color(0xFF5F8530),
    avatar = LabelColors(Color(0xFFEEF5DF), Color(0xFF4A661F)),
    noImage = LabelColors(Color(0xFFE2EBD3), Color(0xFF2D401A)),
    noImageLogo = LabelColors(Color.White, Color(0xFF131212), Color(0xFFC0DC92)),
    backToSearch = LabelColors(Color(0xFF4A661F), Color.White, Color.White),
    backToSearchShadow = Color(0x2E272E24),
    detail = EventDetailColors(
        title = Color(0xFF0F172B),
        body = Color(0xFF1D293D),
        label = Color(0xFF314158),
        subText = Color(0xFF45556C),
        muted = Color(0xFF62748E),
        emphasis = OnBrandGreen,
        border = Color(0xFFE2E8F0),
        divider = Color(0xFFF1F5F9),
        headerBorder = Color(0xFFE3E8DF),
        headerDivider = Color(0xFFEEF2EA),
        mutedSurface = Color(0xFFF8FAF6),
        photoBackground = Color(0xFFF1F5F9),
        iconTile = LabelColors(Color(0xFFE8F3D6), Color(0xFF3F6212)),
        tag = LabelColors(Color.White, OnBrandGreen, BrandGreen),
        selectedTab = LabelColors(Color(0xFF9ACA4A), OnBrandGreen),
        required = LabelColors(Color(0xFFF8C568), Color(0xFF1D293D)),
        optional = LabelColors(Color(0xFF9ACA4A), Color(0xFF1D293D)),
        avatar = LabelColors(Color(0xFFF1F5F9), Color(0xFF45556C), Color(0xFFCAD5E2)),
        pdfIcon = LabelColors(Color(0xFFFEF2F2), Color(0xFFFF6467)),
        externalReport = LabelColors(Color(0xFFF0F9FF), Color(0xFF0084D1), Color(0xFFDFF2FE)),
        externalReportIconBackground = Color.White,
        externalReportButton = LabelColors(Color(0xFF85B7EB), OnBrandGreen),
        apply = ApplyBandColors(
            border = Color(0xFFDFE6D8),
            shadow = Color(0x1F272E24),
            button = LabelColors(Color(0xFF9ABD5A), Color(0xFF173315)),
            disabledButton = LabelColors(Color(0xFFC5D9A3), Color(0xFF173315)),
            capacity = Color(0xFF838C7D),
            remaining = Color(0xFF3F6212),
            fewLeft = Color(0xFFDE8F28),
            full = Color(0xFFFB2C36),
            barTrack = Color(0xFFF1F5F9),
            bar = Color(0xFF9ABD5A),
            barFewLeft = Color(0xFFF8C568),
        ),
    ),
)

internal val DarkNatuEveColors = NatuEveColors(
    leafPattern = Color(0xFF1B2218),
    headerBorder = Color(0xFF333C2F),
    logo = Color(0xFFE3E8DF),
    brandName = Color(0xFF6EE7B7),
    brandByline = Color(0xFFA8B1A2),
    listHeading = Color(0xFFB5DB7E),
    listCount = Color(0xFFE3E8DF),
    searchBorder = Color(0xFF4F5A4A),
    searchText = Color(0xFFB9C3B2),
    searchIcon = Color(0xFF9CAA94),
    searchShadow = Color(0x66000000),
    pillContent = Color(0xFFE3E8DF),
    cardShadow = Color(0x40000000),
    cardDate = Color(0xFFF1F4EE),
    cardMeta = Color(0xFFB4BFAD),
    cardPlaceIcon = Color(0xFFA9D26C),
    avatar = LabelColors(Color(0xFF3A4A25), Color(0xFFD5E8B4)),
    noImage = LabelColors(Color(0xFF2C3822), Color(0xFFD5E3BF)),
    noImageLogo = LabelColors(Color(0xFFF1F4EE), Color(0xFF131212), Color(0xFF6B8A3A)),
    backToSearch = LabelColors(Color(0xFFA9D26C), OnBrandGreen, Color(0xFF141912)),
    backToSearchShadow = Color(0x66000000),
    detail = EventDetailColors(
        title = Color(0xFFF1F4EE),
        body = Color(0xFFE3E8DF),
        label = Color(0xFFCDD4C8),
        subText = Color(0xFFB9C3B2),
        muted = Color(0xFFA8B1A2),
        emphasis = Color(0xFFD5E8B4),
        border = Color(0xFF3F4A3A),
        divider = Color(0xFF333C2F),
        headerBorder = Color(0xFF3F4A3A),
        headerDivider = Color(0xFF333C2F),
        mutedSurface = Color(0xFF2A3326),
        photoBackground = Color(0xFF2A3326),
        iconTile = LabelColors(Color(0xFF33421F), Color(0xFFC0DC92)),
        tag = LabelColors(Color(0xFF1F261C), Color(0xFFD5E8B4), Color(0xFF6B8A3A)),
        selectedTab = LabelColors(BrandGreen, OnBrandGreen),
        required = LabelColors(Color(0xFFF8C568), Color(0xFF5A3714)),
        optional = LabelColors(BrandGreen, OnBrandGreen),
        avatar = LabelColors(Color(0xFF3A4A25), Color(0xFFD5E8B4), Color(0xFF6B8A3A)),
        pdfIcon = LabelColors(Color(0xFF4A2424), Color(0xFFFF9A9C)),
        externalReport = LabelColors(Color(0xFF1C2A33), Color(0xFF7CC4F0), Color(0xFF2F4656)),
        externalReportIconBackground = Color(0xFF2A3D49),
        externalReportButton = LabelColors(Color(0xFF85B7EB), OnBrandGreen),
        apply = ApplyBandColors(
            border = Color(0xFF3F4A3A),
            shadow = Color(0x66000000),
            button = LabelColors(Color(0xFF9ABD5A), Color(0xFF173315)),
            disabledButton = LabelColors(Color(0xFF4F5F3A), Color(0xFFDCE6CC)),
            capacity = Color(0xFFA8B1A2),
            remaining = Color(0xFFB5DB7E),
            fewLeft = Color(0xFFF8C568),
            full = Color(0xFFFF8A8E),
            barTrack = Color(0xFF3A4237),
            bar = Color(0xFF9ABD5A),
            barFewLeft = Color(0xFFF8C568),
        ),
    ),
)
