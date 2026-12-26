package org.natuportal.natueve.ui.eventdetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventAttachment
import org.natuportal.natueve.domain.event.EventFetchError
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.natuEveColors

// 詳細画面の中で使い回す部品

/** 内容をまとめる白いカード（Web の SurfaceCard に当たる）。 */
@Composable
internal fun DetailCard(
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .thinShadow(shape),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.natuEveColors.detail.border),
    ) {
        Column(modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 24.dp), content = content)
    }
}

/** Web の box-shadow に合わせた、ごく薄い影。shadowElevation は画面の下のほうほど濃くなるので使わない。 */
@Composable
internal fun Modifier.thinShadow(shape: Shape): Modifier = dropShadow(
    shape,
    Shadow(radius = 3.dp, color = MaterialTheme.natuEveColors.cardShadow, offset = DpOffset(0.dp, 1.dp)),
)

/** カードの見出し。 */
@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = NatuEveTextStyles.detailSection,
        color = MaterialTheme.natuEveColors.detail.title,
        modifier = modifier.semantics { heading() },
    )
}

/** 切り取らずに全体を表示する写真。余白は薄い色で埋める（Web と同じ）。 */
@Composable
internal fun ContainedPhoto(url: String, description: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail
    var failed by remember(url) { mutableStateOf(false) }
    Box(modifier = modifier.background(colors.photoBackground), contentAlignment = Alignment.Center) {
        if (failed) {
            Text(
                text = stringResource(R.string.event_card_image_failed),
                style = NatuEveTextStyles.cardNoImage,
                color = colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            AsyncImage(
                model = url,
                contentDescription = description,
                contentScale = ContentScale.Fit,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * 添付の PDF 1 件。行全体を押すと開く。
 *
 * @param isStacked 「開く」を名前の下に置くか（スマホの幅の活動レポート）。
 */
@Composable
internal fun AttachmentRow(
    attachment: EventAttachment,
    onOpenUrl: (String) -> Unit,
    isStacked: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    openIconRes: Int? = null,
) {
    Surface(
        onClick = { onOpenUrl(attachment.url) },
        modifier = modifier
            .fillMaxWidth()
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.natuEveColors.detail.border),
    ) {
        if (isStacked) {
            Column(modifier = Modifier.padding(contentPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AttachmentName(name = attachment.name)
                OpenLabel(iconRes = openIconRes, modifier = Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.padding(contentPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AttachmentName(name = attachment.name, modifier = Modifier.weight(1f))
                OpenLabel(iconRes = openIconRes)
            }
        }
    }
}

@Composable
private fun AttachmentName(name: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(color = colors.pdfIcon.container, shape = RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_description),
                contentDescription = null,
                tint = colors.pdfIcon.content,
                modifier = Modifier.size(20.dp),
            )
        }
        // 似た名前の資料を見分けられるよう、Web（1 行）と違って 2 行まで出す
        Text(
            text = name,
            style = NatuEveTextStyles.detailStrong,
            color = colors.body,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ボタンに見えるが、押せるのは行全体
@Composable
private fun OpenLabel(iconRes: Int?, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = colors.label,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconRes != null) {
                Icon(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(text = stringResource(R.string.event_detail_open), style = NatuEveTextStyles.detailSmallButton)
        }
    }
}

/** 読み込み中。 */
@Composable
internal fun LoadingMessage(text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator()
        Text(
            text = text,
            style = NatuEveTextStyles.detailText,
            color = MaterialTheme.natuEveColors.detail.subText,
            textAlign = TextAlign.Center,
        )
    }
}

/** 読み込みの失敗。理由と「再読み込み」を出す。 */
@Composable
internal fun ErrorMessage(title: String, error: EventFetchError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    CenteredMessage(
        title = title,
        description = error.reasonText(),
        actionText = stringResource(R.string.event_detail_reload),
        onAction = onRetry,
        modifier = modifier,
    )
}

/** 見出し・説明・下線付きの操作を中央に並べる。中身が入れ替わったことが読み上げで伝わるようにする。 */
@Composable
internal fun CenteredMessage(
    title: String,
    description: String?,
    actionText: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.natuEveColors.detail
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = title,
            style = NatuEveTextStyles.detailSection,
            color = colors.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
        )
        if (description != null) {
            Text(
                text = description,
                style = NatuEveTextStyles.detailText,
                color = colors.subText,
                textAlign = TextAlign.Center,
            )
        }
        TextButton(onClick = onAction) {
            Text(
                text = actionText,
                style = NatuEveTextStyles.detailText,
                color = MaterialTheme.natuEveColors.brandName,
                textDecoration = TextDecoration.Underline,
            )
        }
    }
}
