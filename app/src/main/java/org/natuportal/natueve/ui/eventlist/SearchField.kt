package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import org.natuportal.natueve.R
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.natuEveColors

/** キーワードの入力欄（Web の SearchBar に当たる）。 */
@Composable
internal fun SearchField(
    text: String,
    onTextChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.natuEveColors
    val label = stringResource(R.string.event_list_search_placeholder)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val focusRing = if (isFocused) Modifier.focusRing(MaterialTheme.colorScheme.secondary) else Modifier
    BasicTextField(
        value = text,
        onValueChange = onTextChange,
        // 入力した後も付けると、入力した文字の代わりに読まれてしまう
        modifier = modifier.semantics { if (text.isEmpty()) contentDescription = label },
        textStyle = NatuEveTextStyles.searchField.copy(color = colors.searchText),
        interactionSource = interactionSource,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .dropShadow(
                        CircleShape,
                        Shadow(radius = 18.dp, color = colors.searchShadow, offset = DpOffset(0.dp, 6.dp)),
                    )
                    .then(focusRing)
                    .background(color = MaterialTheme.colorScheme.surface, shape = CircleShape)
                    .border(width = 1.dp, color = colors.searchBorder, shape = CircleShape)
                    .heightIn(min = SEARCH_BAR_HEIGHT)
                    .padding(start = 20.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = colors.searchIcon,
                    modifier = Modifier.size(18.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (text.isEmpty()) {
                        Text(
                            text = label,
                            style = NatuEveTextStyles.searchField,
                            color = colors.searchText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clearAndSetSemantics {},
                        )
                    }
                    innerTextField()
                }
            }
        },
    )
}

/** フォーカス中の枠。Web の outline と同じく、2dp 離した外側に 2dp の線を描く。 */
private fun Modifier.focusRing(color: Color): Modifier = drawBehind {
    val lineWidth = 2.dp.toPx()
    // 線は輪郭の内と外に半分ずつ出るので、すき間に線の半分を足した位置を輪郭にする
    val outset = 2.dp.toPx() + lineWidth / 2
    val ringSize = Size(size.width + outset * 2, size.height + outset * 2)
    drawRoundRect(
        color = color,
        topLeft = Offset(-outset, -outset),
        size = ringSize,
        cornerRadius = CornerRadius(ringSize.height / 2),
        style = Stroke(width = lineWidth),
    )
}
