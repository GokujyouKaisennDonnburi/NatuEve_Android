package org.natuportal.natueve.ui.common

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** スマホの縦のような狭い幅か。境目は Web（Tailwind の `sm`）と同じ。 */
internal fun isCompactWidth(width: Dp): Boolean = width < 640.dp
