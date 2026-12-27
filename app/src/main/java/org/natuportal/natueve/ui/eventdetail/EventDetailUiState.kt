package org.natuportal.natueve.ui.eventdetail

import androidx.compose.runtime.Immutable
import org.natuportal.natueve.domain.event.ApplyButtonState
import org.natuportal.natueve.domain.event.EventDetail
import org.natuportal.natueve.domain.event.EventDetailTab
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.domain.event.EventFetchError
import org.natuportal.natueve.domain.event.EventReport

/** イベント詳細画面の状態。 */
@Immutable
data class EventDetailUiState(
    val content: EventDetailContent = EventDetailContent.Loading,
    val selectedTab: EventDetailTab = EventDetailTab.DETAIL,
)

/** 画面の中身。 */
@Immutable
sealed interface EventDetailContent {
    data object Loading : EventDetailContent

    /** 読み込みに失敗した（再試行できる）。 */
    data class Error(val error: EventFetchError) : EventDetailContent

    /** 存在しないイベント。 */
    data object NotFound : EventDetailContent

    /** 取りやめ済みのイベント。画面では「削除」と呼ぶ。 */
    data object Cancelled : EventDetailContent

    data class Loaded(
        val event: EventDetail,
        val status: EventDisplayStatus,
        val applyButton: ApplyButtonState,
        /** 申し込みボタンで開く URL。押せないときは null。 */
        val applyUrl: String?,
        /** 主催者のページの URL。主催者の ID が無いときは null で、リンクにしない。 */
        val hostUrl: String?,
        val report: ReportUiState,
    ) : EventDetailContent
}

/** 活動レポートのタブの状態。 */
@Immutable
sealed interface ReportUiState {
    data object Loading : ReportUiState

    /** 取得に失敗した（再試行できる）。未投稿とは分けて見せる。 */
    data class Error(val error: EventFetchError) : ReportUiState

    data object NotPosted : ReportUiState

    data class Posted(val report: EventReport) : ReportUiState
}
