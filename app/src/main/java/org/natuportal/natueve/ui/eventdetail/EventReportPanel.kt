package org.natuportal.natueve.ui.eventdetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventReport
import org.natuportal.natueve.domain.event.toEventLocalDateTime
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.natuEveColors
import kotlin.time.Instant

/**
 * 「活動レポート」タブの中身（Web の EventReportList に当たる）。
 *
 * @param isEnded 開催終了しているか。未投稿の予告の文言が変わる。
 */
@Composable
internal fun EventReportPanel(
    report: ReportUiState,
    isEnded: Boolean,
    isCompact: Boolean,
    onRetry: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val padding = if (isCompact) 16.dp else 24.dp
    when (report) {
        ReportUiState.Loading -> DetailCard(horizontalPadding = padding, modifier = modifier) {
            LoadingMessage(text = stringResource(R.string.report_loading))
        }

        is ReportUiState.Error -> DetailCard(horizontalPadding = padding, modifier = modifier) {
            ErrorMessage(title = stringResource(R.string.report_error), error = report.error, onRetry = onRetry)
        }

        ReportUiState.NotPosted -> ReportPreviewCard(isEnded = isEnded, isCompact = isCompact, modifier = modifier)

        is ReportUiState.Posted -> DetailCard(horizontalPadding = padding, modifier = modifier) {
            SectionTitle(text = stringResource(R.string.report_heading))
            PostedAt(createdAt = report.report.createdAt)
            val externalUrl = report.report.externalUrl
            if (externalUrl != null) {
                ExternalReport(url = externalUrl, onOpenUrl = onOpenUrl, modifier = Modifier.padding(top = 20.dp))
            } else {
                ReportContent(
                    report = report.report,
                    isCompact = isCompact,
                    onOpenUrl = onOpenUrl,
                    modifier = Modifier.padding(top = 20.dp),
                )
            }
        }
    }
}

@Composable
private fun PostedAt(createdAt: Instant?, modifier: Modifier = Modifier) {
    if (createdAt == null) return
    Text(
        text = stringResource(R.string.report_posted_at, createdAt.toEventLocalDateTime().date.text()),
        style = NatuEveTextStyles.detailCaption,
        color = MaterialTheme.natuEveColors.detail.muted,
        modifier = modifier.padding(top = 6.dp),
    )
}

@Composable
private fun ReportContent(
    report: EventReport,
    isCompact: Boolean,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.natuEveColors.detail
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        if (report.content.isEmpty()) {
            Text(
                text = stringResource(R.string.report_no_content),
                style = NatuEveTextStyles.detailText,
                color = colors.muted,
            )
        } else {
            // API の文字列をそのまま出す。HTML やリンクとして扱わない
            Text(text = report.content, style = NatuEveTextStyles.detailLongText, color = colors.body)
        }
        if (report.imageUrls.isNotEmpty()) {
            ReportPhotos(urls = report.imageUrls, photosPerPage = if (isCompact) 1 else PHOTOS_PER_WIDE_PAGE)
        }
        if (report.attachments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                report.attachments.forEach { attachment ->
                    AttachmentRow(
                        attachment = attachment,
                        onOpenUrl = onOpenUrl,
                        isStacked = isCompact,
                        contentPadding = PaddingValues(12.dp),
                        openIconRes = R.drawable.ic_external_link,
                    )
                }
            }
        }
    }
}

/** 写真。左右のボタンで切り替える。 */
@Composable
private fun ReportPhotos(urls: List<String>, photosPerPage: Int, modifier: Modifier = Modifier) {
    // 回転で 1 ページの枚数が変わっても同じ写真を見せられるよう、ページではなく先頭の写真の番号で持つ
    var firstIndex by rememberSaveable(urls.size) { mutableIntStateOf(0) }
    val page = firstIndex / photosPerPage
    val pageCount = (urls.size + photosPerPage - 1) / photosPerPage
    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val visible = urls.drop(page * photosPerPage).take(photosPerPage)
            visible.forEach { url ->
                ContainedPhoto(
                    url = url,
                    description = stringResource(R.string.report_image),
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(PHOTO_ASPECT_RATIO)
                        .clip(RoundedCornerShape(16.dp)),
                )
            }
            // 最後のページで足りない分も、同じ大きさで並べるために空けておく
            repeat(photosPerPage - visible.size) { Spacer(modifier = Modifier.weight(1f)) }
        }
        if (pageCount > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PageButton(
                    iconRes = R.drawable.ic_chevron_left,
                    description = stringResource(R.string.report_image_previous),
                    enabled = page > 0,
                    onClick = { firstIndex = (page - 1) * photosPerPage },
                )
                Text(
                    text = stringResource(R.string.report_image_page, page + 1, pageCount),
                    style = NatuEveTextStyles.detailPageCount,
                    color = MaterialTheme.natuEveColors.detail.muted,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                PageButton(
                    iconRes = R.drawable.ic_chevron_right,
                    description = stringResource(R.string.report_image_next),
                    enabled = page < pageCount - 1,
                    onClick = { firstIndex = (page + 1) * photosPerPage },
                )
            }
        }
    }
}

@Composable
private fun PageButton(
    iconRes: Int,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.natuEveColors.detail
    // Surface は押せる範囲を 48dp に広げる
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .semantics { role = Role.Button }
            .alpha(if (enabled) 1f else DISABLED_ALPHA),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = colors.subText,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = description,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** 主催者のサイトで公開されているレポートの案内。 */
@Composable
private fun ExternalReport(url: String, onOpenUrl: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.externalReport.container,
        border = BorderStroke(1.dp, colors.externalReport.border),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(color = colors.externalReportIconBackground, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_external_link),
                    contentDescription = null,
                    tint = colors.externalReport.content,
                )
            }
            Text(
                text = stringResource(R.string.report_external_title),
                style = NatuEveTextStyles.detailSection,
                color = colors.body,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                text = stringResource(R.string.report_external_url, url),
                style = NatuEveTextStyles.detailText,
                color = colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            ReadExternalReportButton(onClick = { onOpenUrl(url) }, modifier = Modifier.padding(top = 20.dp))
        }
    }
}

@Composable
private fun ReadExternalReportButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail.externalReportButton
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .semantics { role = Role.Button },
        shape = CircleShape,
        color = colors.container,
        contentColor = colors.content,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = stringResource(R.string.report_external_open), style = NatuEveTextStyles.detailExternalButton)
            Icon(
                painter = painterResource(R.drawable.ic_external_link),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** まだ投稿されていないときの予告。何が公開されるのかを先に伝える。 */
@Composable
private fun ReportPreviewCard(isEnded: Boolean, isCompact: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail
    DetailCard(horizontalPadding = if (isCompact) 20.dp else 24.dp, modifier = modifier) {
        Surface(shape = CircleShape, color = colors.iconTile.container, contentColor = colors.emphasis) {
            Text(
                text = stringResource(
                    if (isEnded) R.string.report_preview_badge_after else R.string.report_preview_badge_before,
                ),
                style = NatuEveTextStyles.detailSmallButton,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Text(
            text = stringResource(
                if (isEnded) R.string.report_preview_title_after else R.string.report_preview_title_before,
            ),
            style = NatuEveTextStyles.detailPreviewTitle,
            color = colors.title,
            modifier = Modifier
                .padding(top = 10.dp, bottom = 6.dp)
                .semantics { heading() },
        )
        Text(
            text = stringResource(R.string.report_preview_body),
            style = NatuEveTextStyles.detailHelp,
            color = colors.label,
            modifier = Modifier.padding(bottom = 20.dp),
        )
        if (isCompact) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PREVIEW_ITEMS.forEach { (title, body) ->
                    PreviewItem(titleRes = title, bodyRes = body, modifier = Modifier.fillMaxWidth())
                }
            }
        } else {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PREVIEW_ITEMS.forEach { (title, body) ->
                    PreviewItem(
                        titleRes = title,
                        bodyRes = body,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewItem(titleRes: Int, bodyRes: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(12.dp),
        color = colors.mutedSurface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = stringResource(titleRes), style = NatuEveTextStyles.detailStrong, color = colors.emphasis)
            Text(text = stringResource(bodyRes), style = NatuEveTextStyles.detailPreviewItem, color = colors.subText)
        }
    }
}

private val PREVIEW_ITEMS = listOf(
    R.string.report_preview_photo_title to R.string.report_preview_photo_body,
    R.string.report_preview_result_title to R.string.report_preview_result_body,
    R.string.report_preview_file_title to R.string.report_preview_file_body,
)
private const val PHOTOS_PER_WIDE_PAGE = 3
private const val PHOTO_ASPECT_RATIO = 4f / 3f
private const val DISABLED_ALPHA = 0.4f
