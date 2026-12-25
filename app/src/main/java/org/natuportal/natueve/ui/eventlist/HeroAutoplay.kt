package org.natuportal.natueve.ui.eventlist

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay
import org.natuportal.natueve.ui.common.rememberAnimationsEnabled
import org.natuportal.natueve.ui.common.rememberScreenReaderEnabled

// ヒーローの自動の切り替えを、いつ動かすか

/** 端末の設定と画面の状態から見て、自動で切り替えてよいか。 */
@Composable
internal fun canAutoplay(): Boolean {
    val animationsEnabled by rememberAnimationsEnabled()
    val screenReaderEnabled by rememberScreenReaderEnabled()
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    // シートなど別のウィンドウが手前に出ている間も止める
    val isWindowFocused = LocalWindowInfo.current.isWindowFocused
    return animationsEnabled &&
        !screenReaderEnabled &&
        lifecycleState.isAtLeast(Lifecycle.State.RESUMED) &&
        isWindowFocused
}

@Composable
internal fun AutoplayEffect(isAutoplaying: Boolean, slide: HeroSlide, onNext: () -> Unit) {
    val currentOnNext by rememberUpdatedState(onNext)
    // slide が変わるたびに数え直すので、手で切り替えた直後にまた切り替わることはない
    LaunchedEffect(isAutoplaying, slide) {
        if (isAutoplaying) {
            delay(AUTOPLAY_INTERVAL_MILLIS)
            currentOnNext()
        }
    }
}

// 子のボタンやスクロールの邪魔をしないよう、イベントを消費せずに触っているかだけを見る
internal fun Modifier.onTouchChange(onChange: (Boolean) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onChange(true)
        try {
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
            } while (event.changes.any { it.pressed })
        } finally {
            onChange(false)
        }
    }
}

private const val AUTOPLAY_INTERVAL_MILLIS = 7_000L
