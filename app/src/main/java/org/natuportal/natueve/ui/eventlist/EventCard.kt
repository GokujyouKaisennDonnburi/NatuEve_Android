package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.datetime.LocalDate
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.ui.common.isLargeFontScale
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.NatuEveTheme
import org.natuportal.natueve.ui.theme.natuEveColors

/**
 * イベントのカード。項目・並び・色・形は Web の EventThumbnailCard に合わせる。
 * 画面遷移はまだ無いので、押しても何もしない。
 */
@Composable
fun EventCard(event: EventCardUiModel, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .dropShadow(
                CARD_SHAPE,
                Shadow(radius = 12.dp, color = colors.cardShadow, offset = DpOffset(0.dp, 4.dp)),
            ),
        shape = CARD_SHAPE,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
    ) {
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
                        style = NatuEveTextStyles.cardDate,
                        color = colors.cardDate,
                        maxLines = 1,
                    )
                    Text(
                        text = event.date.weekdayText(),
                        style = NatuEveTextStyles.cardWeekday,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                VerticalDivider(modifier = Modifier.fillMaxHeight(), color = MaterialTheme.colorScheme.outline)
                // 2 行に満たないタイトルでも 2 行分の高さを取り、カードの高さをそろえる（Web と同じ）
                Text(
                    text = event.title,
                    style = NatuEveTextStyles.cardTitle,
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
    // 読み込みに失敗した写真は、写真が無いときと同じ見た目で文だけ変える。URL が変わったらもう一度読む
    var failed by remember(event.thumbnailUrl) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(THUMBNAIL_ASPECT_RATIO),
    ) {
        if (event.thumbnailUrl == null) {
            PhotoPlaceholder(
                text = stringResource(R.string.event_card_no_image),
                modifier = Modifier.fillMaxSize(),
            )
        } else if (failed) {
            PhotoPlaceholder(
                text = stringResource(R.string.event_card_image_failed),
                modifier = Modifier.fillMaxSize(),
            )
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

// 壊れた画像のマークは使わず、ロゴと文で写真を出せないことを伝える（見た目は Web の EventNoImage）
@Composable
private fun PhotoPlaceholder(text: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors
    Column(
        // 上の余白は、写真の上に重ねるラベルと重ならないようにするため
        modifier = modifier
            .background(colors.noImage.container)
            .padding(top = 22.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .background(color = colors.noImageLogo.container, shape = CircleShape)
                .border(width = 1.dp, color = colors.noImageLogo.border, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.web_logo),
                contentDescription = null,
                tint = colors.noImageLogo.content,
                modifier = Modifier.size(42.dp),
            )
        }
        Text(
            text = text,
            style = NatuEveTextStyles.cardNoImage,
            color = colors.noImage.content,
            // 文字が大きいと折り返すので、2 行目も中央にそろえる
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun HostAndLocation(event: EventCardUiModel, modifier: Modifier = Modifier) {
    if (isLargeFontScale()) {
        // 文字が大きいときに 1 行へ詰めるとほとんど「…」になるので、場所を次の行へ送る
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Host(event = event)
            Location(text = event.location)
        }
    } else {
        // 主催者名は半分の幅まで使い、残りを場所に回す（Web と同じ）
        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val hostMaxWidth = maxWidth / 2
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Host(event = event, modifier = Modifier.widthIn(max = hostMaxWidth))
                Location(text = event.location, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Host(event: EventCardUiModel, modifier: Modifier = Modifier) {
    val hostName = event.hostName ?: stringResource(R.string.event_card_host_default)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HostAvatar(name = hostName, avatarUrl = event.hostAvatarUrl)
        MetaText(text = hostName)
    }
}

@Composable
private fun Location(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_place),
            contentDescription = null,
            tint = MaterialTheme.natuEveColors.cardPlaceIcon,
            modifier = Modifier.size(13.dp),
        )
        MetaText(text = text)
    }
}

@Composable
private fun MetaText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = NatuEveTextStyles.cardMeta,
        color = MaterialTheme.natuEveColors.cardMeta,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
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
        val colors = MaterialTheme.natuEveColors.avatar
        Surface(modifier = avatarModifier, color = colors.container, contentColor = colors.content) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initial,
                    style = NatuEveTextStyles.cardAvatar,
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

private val CARD_SHAPE = RoundedCornerShape(16.dp)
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
