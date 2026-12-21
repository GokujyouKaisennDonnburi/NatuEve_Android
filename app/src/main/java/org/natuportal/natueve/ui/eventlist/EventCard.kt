package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.datetime.LocalDate
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.ui.theme.NatuEveTheme

/**
 * イベントのカード。項目と並びは Web の EventThumbnailCard に合わせ、部品と色は Material 3 の標準を使う。
 * 画面遷移はまだ無いので、押しても何もしない。
 */
@Composable
fun EventCard(event: EventCardUiModel, modifier: Modifier = Modifier) {
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        EventThumbnail(event = event)
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.widthIn(min = 52.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = event.date.monthDayText(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = event.date.weekdayText(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                VerticalDivider(modifier = Modifier.fillMaxHeight())
                // 2 行に満たないタイトルでも 2 行分の高さを取り、カードの高さをそろえる（Web と同じ）
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            HostAndLocation(event = event)
        }
    }
}

@Composable
private fun EventThumbnail(event: EventCardUiModel, modifier: Modifier = Modifier) {
    // 読み込みに失敗した写真は「写真なし」にする。URL が変わったらもう一度読む
    var failed by remember(event.thumbnailUrl) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(THUMBNAIL_ASPECT_RATIO),
    ) {
        if (event.thumbnailUrl == null || failed) {
            NoImage(modifier = Modifier.fillMaxSize())
        } else {
            AsyncImage(
                model = event.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
        // 状態ラベルの後ろに、1 行に収まるだけタグを並べ、残りは「+N」にまとめる（Web と同じ）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (event.showReportLabel) ReportLabel() else StatusLabel(status = event.status)
            TagRow(tagNames = event.tagNames, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun NoImage(modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_image),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.event_card_no_image),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HostAndLocation(event: EventCardUiModel, modifier: Modifier = Modifier) {
    // 文字を大きくしたときは、場所を次の行へ送る
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        val hostName = event.hostName ?: stringResource(R.string.event_card_host_default)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HostAvatar(name = hostName, avatarUrl = event.hostAvatarUrl)
            Text(
                text = hostName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_place),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = event.location,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HostAvatar(name: String, avatarUrl: String?, modifier: Modifier = Modifier) {
    var failed by remember(avatarUrl) { mutableStateOf(false) }
    val avatarModifier = modifier
        .size(18.dp)
        .clip(CircleShape)
    if (avatarUrl == null || failed) {
        // 画像が無いときは表示名の 1 文字目を出す（Web と同じ）。絵文字などを途中で切らないよう、コードポイントで取る
        val initial = if (name.isEmpty()) "" else name.substring(0, name.offsetByCodePoints(0, 1))
        Surface(modifier = avatarModifier, color = MaterialTheme.colorScheme.secondaryContainer) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    } else {
        AsyncImage(
            model = avatarUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onError = { failed = true },
            modifier = avatarModifier,
        )
    }
}

private const val THUMBNAIL_ASPECT_RATIO = 16f / 10f

@Preview(showBackground = true)
@Composable
private fun EventCardPreview() {
    NatuEveTheme {
        EventCard(
            event = EventCardUiModel(
                id = "1",
                title = "サクラ観察会",
                location = "東京都新宿御苑",
                date = LocalDate(2026, 7, 1),
                status = EventDisplayStatus.FEW_LEFT,
                showReportLabel = false,
                tagNames = listOf("植物", "外来生物", "初心者歓迎", "親子"),
                hostName = null,
                hostAvatarUrl = null,
                thumbnailUrl = null,
            ),
            modifier = Modifier.padding(16.dp),
        )
    }
}
