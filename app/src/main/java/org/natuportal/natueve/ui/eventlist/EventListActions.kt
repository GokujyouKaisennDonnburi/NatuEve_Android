package org.natuportal.natueve.ui.eventlist

import org.natuportal.natueve.domain.event.EventSort
import org.natuportal.natueve.domain.event.EventStatusFilter

/** 画面から ViewModel へ伝える操作。ViewModel が実装する。 */
@Suppress("TooManyFunctions")
interface EventListActions {
    fun onSearchTextChange(text: String)
    fun onSearch()
    fun onSortChange(sort: EventSort)
    fun onHasReportToggle()
    fun onRegionFilterClick()
    fun onRegionSheetDismiss()
    fun onRegionToggle(regionName: String)
    fun onPrefectureToggle(prefectureName: String)
    fun onCityToggle(prefectureName: String, cityName: String)
    fun onRegionExpandToggle(regionName: String)
    fun onPrefectureExpandToggle(prefectureName: String)
    fun onRegionApply()
    fun onRegionClear()
    fun onConditionFilterClick()
    fun onConditionSheetDismiss()
    fun onTagQueryChange(text: String)
    fun onTagToggle(tagId: String)
    fun onStatusToggle(status: EventStatusFilter)
    fun onConditionApply()
    fun onConditionClear()
    fun onRefresh()
    fun onRetry()
    fun onRefreshErrorShown()
    fun onLoadMore()
}
