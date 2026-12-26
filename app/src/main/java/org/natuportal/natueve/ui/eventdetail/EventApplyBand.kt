package org.natuportal.natueve.ui.eventdetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.ApplyButtonState
import org.natuportal.natueve.domain.event.EventCapacity
import org.natuportal.natueve.ui.common.isLargeFontScale
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.natuEveColors

/**
 * 画面の下に固定する、参加申し込みの帯（Web の EventParticipationButton に当たる。未ログインの表示だけ）。
 * 地は塗らず、画面に固定した葉の柄をそのまま見せる。
 */
@Composable
internal fun EventApplyBand(
    content: EventDetailContent.Loaded,
    isCompact: Boolean,
    onApply: (String) -> Unit,
    insetsPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.natuEveColors.detail.apply
    Column(
        modifier = modifier
            .fillMaxWidth()
            // 上の内容に影を落として、浮いて見せる
            .drawBehind {
                val height = SHADOW_HEIGHT.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, colors.shadow),
                        startY = -height,
                        endY = 0f,
                    ),
                    topLeft = Offset(0f, -height),
                    size = Size(size.width, height),
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider(color = colors.border)
        Box(
            modifier = Modifier
                .padding(insetsPadding)
                .padding(
                    start = if (isCompact) 12.dp else 16.dp,
                    top = if (isCompact) 10.dp else 12.dp,
                    end = if (isCompact) 12.dp else 16.dp,
                    bottom = if (isCompact) 14.dp else 12.dp,
                ),
        ) {
            ApplyPill(content = content, isCompact = isCompact, onApply = onApply)
        }
    }
}

@Composable
private fun ApplyPill(
    content: EventDetailContent.Loaded,
    isCompact: Boolean,
    onApply: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val event = content.event
    val capacity = event.capacity
    val button = @Composable { buttonModifier: Modifier ->
        ApplyButton(
            state = content.applyButton,
            onClick = { content.applyUrl?.let(onApply) },
            modifier = buttonModifier,
        )
    }
    // 外部サイトで申し込むイベントは定員も外部で管理するので、ボタンだけを出す
    if (event.externalUrl != null) {
        PillSurface(
            modifier = modifier.alpha(if (content.applyButton.isEnabled) 1f else CLOSED_EXTERNAL_ALPHA),
        ) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { button(Modifier) }
        }
        return
    }
    val info = @Composable { infoModifier: Modifier ->
        if (capacity != null) {
            CapacityInfo(capacity = capacity, modifier = infoModifier)
        } else {
            NoCapacityInfo(participantCount = event.participantCount, modifier = infoModifier)
        }
    }
    val pillModifier = modifier.widthIn(max = if (capacity != null) 520.dp else 400.dp)
    if (isCompact && isLargeFontScale()) {
        // 文字が大きいときに横に並べると入りきらないので、上下に積む
        PillSurface(modifier = pillModifier, isStacked = true) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                info(Modifier.fillMaxWidth())
                button(Modifier.fillMaxWidth())
            }
        }
    } else {
        PillSurface(modifier = pillModifier) {
            Row(
                modifier = Modifier.padding(start = 20.dp, top = 6.dp, end = 8.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                info(Modifier.weight(1f))
                button(Modifier)
            }
        }
    }
}

@Composable
private fun PillSurface(modifier: Modifier = Modifier, isStacked: Boolean = false, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        shape = if (isStacked) RoundedCornerShape(24.dp) else CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.natuEveColors.detail.border),
        content = content,
    )
}

/** 定員・残りの人数と、埋まり具合のバー。 */
@Composable
private fun CapacityInfo(capacity: EventCapacity, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail.apply
    val progressDescription = stringResource(R.string.apply_progress)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowTexts(horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(R.string.apply_capacity, capacity.total),
                style = NatuEveTextStyles.detailCapacity,
                color = colors.capacity,
            )
            Text(
                text = if (capacity.isFull) {
                    stringResource(R.string.apply_full)
                } else {
                    stringResource(R.string.apply_remaining, capacity.remaining)
                },
                style = NatuEveTextStyles.detailCapacity,
                color = when {
                    capacity.isFull -> colors.full
                    capacity.isFewLeft -> colors.fewLeft
                    else -> colors.remaining
                },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(colors.barTrack)
                .semantics {
                    contentDescription = progressDescription
                    progressBarRangeInfo = ProgressBarRangeInfo(current = capacity.filledRatio, range = 0f..1f)
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(capacity.filledRatio)
                    .fillMaxHeight()
                    .background(
                        brush = if (capacity.isFull || capacity.isFewLeft) {
                            Brush.horizontalGradient(listOf(colors.bar, colors.barFewLeft))
                        } else {
                            SolidColor(colors.bar)
                        },
                        shape = CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun NoCapacityInfo(participantCount: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail.apply
    FlowTexts(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier) {
        Text(
            text = stringResource(R.string.event_detail_no_capacity),
            style = NatuEveTextStyles.detailCapacity,
            color = colors.capacity,
        )
        Text(
            text = stringResource(R.string.apply_current, participantCount),
            style = NatuEveTextStyles.detailCapacity,
            color = colors.remaining,
        )
    }
}

// 2 つの文字を横に並べる。入りきらないときは、文字の途中ではなく 2 つの間で折り返す
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowTexts(
    horizontalArrangement: Arrangement.Horizontal,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) { content() }
}

@Composable
private fun ApplyButton(state: ApplyButtonState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.natuEveColors.detail.apply
    val text = state.text()
    val description = if (state.isEnabled) stringResource(R.string.apply_opens_browser, text) else text
    Button(
        onClick = onClick,
        enabled = state.isEnabled,
        modifier = modifier
            .widthIn(min = if (state == ApplyButtonState.APPLY_EXTERNAL) 164.dp else 140.dp)
            .heightIn(min = 44.dp)
            .semantics { contentDescription = description },
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.button.container,
            contentColor = colors.button.content,
            disabledContainerColor = colors.disabledButton.container,
            disabledContentColor = colors.disabledButton.content,
        ),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Text(text = text, style = NatuEveTextStyles.detailApplyButton, textAlign = TextAlign.Center)
    }
}

private val SHADOW_HEIGHT = 12.dp
private const val CLOSED_EXTERNAL_ALPHA = 0.7f
