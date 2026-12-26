package org.natuportal.natueve.ui.eventdetail

import org.natuportal.natueve.domain.event.EventDetailTab

/** 画面から ViewModel へ伝える操作。ViewModel が実装する。 */
interface EventDetailActions {
    fun onTabSelect(tab: EventDetailTab)
    fun onRetry()
    fun onReportRetry()

    /** 画面が前に出てきた。 */
    fun onResume()
}
