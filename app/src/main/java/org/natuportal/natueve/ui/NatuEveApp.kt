package org.natuportal.natueve.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable
import org.natuportal.natueve.ui.comingsoon.ComingSoonScreen
import org.natuportal.natueve.ui.eventdetail.EventDetailRoute
import org.natuportal.natueve.ui.eventlist.EventListRoute

/** 起動時に表示するイベント一覧画面。 */
@Serializable
private data object EventListKey : NavKey

/** イベント詳細画面。バックスタックは端末に保存されるので、ID 以外（内容や場所）は持たせない。 */
@Serializable
private data class EventDetailKey(val eventId: String) : NavKey

/** まだ無い画面へのリンクから開く Coming Soon 画面。どのリンクからも同じものを使う。 */
@Serializable
private data object ComingSoonKey : NavKey

@Composable
fun NatuEveApp() {
    val backStack = rememberNavBackStack(EventListKey)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        // 画面（entry）ごとに ViewModel を持たせ、閉じたら破棄する。順番は ADR-0010 の決定 11 のとおり
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<EventListKey> {
                EventListRoute(
                    onOpenEvent = { backStack.open(EventDetailKey(it), from = EventListKey) },
                    onOpenComingSoon = { backStack.open(ComingSoonKey, from = EventListKey) },
                )
            }
            entry<EventDetailKey> { key ->
                EventDetailRoute(
                    eventId = key.eventId,
                    // 画面が閉じきる前にもう一度押されても、下の一覧まで閉じない
                    onBack = { if (backStack.lastOrNull() == key) backStack.removeLastOrNull() },
                    onOpenComingSoon = { backStack.open(ComingSoonKey, from = key) },
                )
            }
            entry<ComingSoonKey> {
                ComingSoonScreen()
            }
        },
    )
}

// 押された画面 [from] が一番上にあるときだけ開く。画面が切り替わる前に連打されたり、
// 2 枚のカードを同時に押されたりしても、二重に積まない
private fun NavBackStack<NavKey>.open(key: NavKey, from: NavKey) {
    if (lastOrNull() == from) add(key)
}
