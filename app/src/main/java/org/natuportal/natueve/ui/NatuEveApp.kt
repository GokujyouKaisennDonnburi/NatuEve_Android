package org.natuportal.natueve.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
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
        onBack = { backStack.goBack() },
        // 画面（entry）ごとに ViewModel を持たせ、閉じたら破棄する。順番は ADR-0010 の決定 11 のとおり
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<EventListKey> {
                EventListRoute(
                    onOpenEvent = { backStack.openFrom(EventListKey, EventDetailKey(it)) },
                    onOpenComingSoon = { backStack.openFrom(EventListKey, ComingSoonKey) },
                )
            }
            entry<EventDetailKey> { key ->
                EventDetailRoute(
                    eventId = key.eventId,
                    onBack = { backStack.goBackFrom(key) },
                    onOpenComingSoon = { backStack.openFrom(key, ComingSoonKey) },
                )
            }
            entry<ComingSoonKey> {
                ComingSoonScreen()
            }
        },
    )
}
