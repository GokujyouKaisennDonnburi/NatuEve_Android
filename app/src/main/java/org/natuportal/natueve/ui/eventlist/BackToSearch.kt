package org.natuportal.natueve.ui.eventlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.natuportal.natueve.R
import org.natuportal.natueve.ui.common.rememberAnimationsEnabled
import org.natuportal.natueve.ui.theme.NatuEveTextStyles
import org.natuportal.natueve.ui.theme.natuEveColors
import kotlin.math.sign

/**
 * 「検索に戻る」を出すかどうかを、スクロールの動きから決める（Web の useBackToSearchVisibility と同じ）。
 * 一覧の中にいる間だけ、上へ続けて [threshold] 以上動いたら出し、下へ続けて動いたら隠す。
 */
internal class BackToSearchTracker(private val threshold: Int) {
    private var visible = false

    // 同じ向きへ続けて動いた量。下向きが正。向きが変わったら 0 から数え直す
    private var accumulated = 0

    fun update(delta: Int, isInList: Boolean): Boolean {
        if (!isInList) {
            accumulated = 0
            visible = false
            return visible
        }
        if (delta.sign != accumulated.sign && delta != 0) accumulated = 0
        accumulated += delta
        if (accumulated <= -threshold) {
            visible = true
        } else if (accumulated >= threshold) {
            visible = false
        }
        return visible
    }
}

/** [headingIndex] の見出しが画面の上に隠れたら「一覧の中にいる」とみなす。 */
@Composable
internal fun rememberBackToSearchVisible(gridState: LazyGridState, headingIndex: Int): State<Boolean> {
    val visible = remember { mutableStateOf(false) }
    val threshold = with(LocalDensity.current) { SCROLL_THRESHOLD.roundToPx() }
    LaunchedEffect(gridState, headingIndex, threshold) {
        val tracker = BackToSearchTracker(threshold)
        var previous = emptyMap<Any, Int>()
        snapshotFlow { gridState.layoutInfo }.collect { info ->
            val items = info.visibleItemsInfo
            val current = items.associate { it.key to it.offset.y }
            // 前のフレームにもあった項目の動きから、スクロールした量を求める
            val moved = current.entries.firstOrNull { it.key in previous }
            val delta = if (moved == null) 0 else previous.getValue(moved.key) - moved.value
            previous = current
            val first = items.firstOrNull()
            val heading = items.firstOrNull { it.index == headingIndex }
            val isInList = if (heading != null) {
                heading.offset.y < info.viewportStartOffset
            } else {
                first != null && first.index > headingIndex
            }
            visible.value = tracker.update(delta = delta, isInList = isInList)
        }
    }
    return visible
}

/** 検索の行がヘッダーのすぐ下に来るまでスクロールする。 */
internal class ScrollToSearch(
    private val gridState: LazyGridState,
    private val scope: CoroutineScope,
    private val animates: () -> Boolean,
    private val landingGap: Int,
) {
    /** 先頭の項目の中での、検索の行の上端の位置。まだ描いていなければ 0。 */
    var searchTop by mutableIntStateOf(0)

    fun invoke() {
        scope.launch {
            scroll()
            // 画面を回した直後などで位置が分からなかったときは、先頭を描いて位置が分かってから合わせ直す
            val target = searchTop - landingGap
            if (gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset != target) scroll()
        }
    }

    private suspend fun scroll() {
        val offset = (searchTop - landingGap).coerceAtLeast(0)
        if (animates()) gridState.animateScrollToItem(0, offset) else gridState.scrollToItem(0, offset)
    }
}

@Composable
internal fun rememberScrollToSearch(gridState: LazyGridState): ScrollToSearch {
    val scope = rememberCoroutineScope()
    val animationsEnabled = rememberAnimationsEnabled()
    val landingGap = with(LocalDensity.current) { 16.dp.roundToPx() }
    return remember(gridState, scope, landingGap) {
        ScrollToSearch(gridState, scope, { animationsEnabled.value }, landingGap)
    }
}

/** 一覧を下まで見た人が、検索の行へ戻るためのボタン。 */
@Composable
internal fun BackToSearchButton(
    visible: Boolean,
    isCompact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.natuEveColors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(FADE_MILLIS)),
        exit = fadeOut(tween(FADE_MILLIS)),
        modifier = modifier,
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                // 置く側（Scaffold）が右と下に 16dp 空ける。広い画面では Web と同じ 32dp にする
                .padding(if (isCompact) 0.dp else 16.dp)
                .dropShadow(
                    CircleShape,
                    Shadow(radius = 20.dp, color = colors.backToSearchShadow, offset = DpOffset(0.dp, 8.dp)),
                )
                .semantics { role = Role.Button },
            shape = CircleShape,
            color = colors.backToSearch.container,
            contentColor = colors.backToSearch.content,
            border = BorderStroke(2.dp, colors.backToSearch.border),
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = if (isCompact) 48.dp else 52.dp)
                    .padding(start = 14.dp, end = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_up),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.event_list_back_to_search),
                    style = if (isCompact) NatuEveTextStyles.backToSearch else NatuEveTextStyles.backToSearchWide,
                )
            }
        }
    }
}

private val SCROLL_THRESHOLD = 24.dp
private const val FADE_MILLIS = 200
