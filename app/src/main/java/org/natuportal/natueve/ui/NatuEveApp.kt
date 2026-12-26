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
import org.natuportal.natueve.ui.eventlist.EventListRoute

/** 起動時に表示するイベント一覧画面。 */
@Serializable
private data object EventListKey : NavKey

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
                    onOpenComingSoon = {
                        // 画面が切り替わる前にもう一度押されても、二重に積まない
                        if (backStack.lastOrNull() != ComingSoonKey) backStack.add(ComingSoonKey)
                    },
                )
            }
            entry<ComingSoonKey> {
                ComingSoonScreen()
            }
        },
    )
}
