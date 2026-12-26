package org.natuportal.natueve.ui.common

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.natuportal.natueve.ui.theme.LabelColors

/** 主催者のアバター。画像が無いか、読めないときは表示名の 1 文字目を出す。 */
@Composable
internal fun HostAvatar(
    name: String,
    avatarUrl: String?,
    size: Dp,
    colors: LabelColors,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    var failed by remember(avatarUrl) { mutableStateOf(false) }
    val avatarModifier = modifier
        .size(size)
        .clip(CircleShape)
        .border(width = 1.dp, color = colors.border, shape = CircleShape)
    if (avatarUrl == null || failed) {
        // 画像が無いときは表示名の 1 文字目を出す（Web と同じ）。絵文字などを途中で切らないよう、コードポイントで取る
        val initial = if (name.isEmpty()) "" else name.substring(0, name.offsetByCodePoints(0, 1))
        Surface(modifier = avatarModifier, color = colors.container, contentColor = colors.content) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initial,
                    style = textStyle,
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
