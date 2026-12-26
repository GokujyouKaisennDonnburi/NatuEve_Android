package org.natuportal.natueve.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.ui.theme.LabelColors
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.natuEveColors

// 一覧のカードと詳細の両方で使うラベル

/** 開催状況のラベル。 */
@Composable
internal fun StatusLabel(status: EventDisplayStatus, modifier: Modifier = Modifier) {
    val labels = MaterialTheme.natuEveColors.eventLabels
    val colors = when (status) {
        EventDisplayStatus.OPEN -> labels.open

        EventDisplayStatus.FEW_LEFT -> labels.fewLeft

        EventDisplayStatus.ONGOING -> labels.ongoing

        // 受付終了と開催終了は「もう申し込めない」ことだけを伝えるので、控えめな同じ色にする（Web と同じ）
        EventDisplayStatus.ENDED_REGISTRATION, EventDisplayStatus.CLOSED -> labels.ended
    }
    LabelPill(text = status.text(), colors = colors, modifier = modifier, minHeight = 22.dp)
}

@Composable
internal fun EventDisplayStatus.text(): String = when (this) {
    EventDisplayStatus.OPEN -> stringResource(R.string.event_status_open)
    EventDisplayStatus.FEW_LEFT -> stringResource(R.string.event_status_few_left)
    EventDisplayStatus.ENDED_REGISTRATION -> stringResource(R.string.event_status_ended_registration)
    EventDisplayStatus.ONGOING -> stringResource(R.string.event_status_ongoing)
    EventDisplayStatus.CLOSED -> stringResource(R.string.event_status_closed)
}

@Composable
internal fun LabelPill(
    text: String,
    colors: LabelColors,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = NatuEveTextStyles.cardLabel,
    minHeight: Dp = 24.dp,
    horizontalPadding: Dp = 12.dp,
    borderWidth: Dp = 1.dp,
    iconRes: Int? = null,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colors.container,
        contentColor = colors.content,
        border = BorderStroke(borderWidth, colors.border),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = minHeight)
                .padding(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconRes != null) {
                Icon(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(12.dp))
            }
            Text(text = text, style = textStyle, maxLines = 1)
        }
    }
}
