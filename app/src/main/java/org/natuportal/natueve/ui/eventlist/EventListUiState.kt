package org.natuportal.natueve.ui.eventlist

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate
import org.natuportal.natueve.domain.event.ConditionFilterLabel
import org.natuportal.natueve.domain.event.EventConditionFilter
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.domain.event.EventFetchError
import org.natuportal.natueve.domain.event.EventSort
import org.natuportal.natueve.domain.event.Tag
import org.natuportal.natueve.domain.region.RegionFilterLabel
import org.natuportal.natueve.domain.region.RegionNodeStatus

/** イベント一覧画面の状態。 */
@Immutable
data class EventListUiState(
    /** 「説明を読む」やプライバシーポリシーなどを開く Web のサイト。 */
    val webBaseUrl: String = "",
    /** 検索欄に入力中の文字列（検索ボタンを押すまで一覧には使わない）。 */
    val searchText: String = "",
    val sort: EventSort = EventSort.DEFAULT,
    /** 「活動レポートあり」で絞り込んでいるか。 */
    val hasReport: Boolean = false,
    val regionLabel: RegionFilterLabel = RegionFilterLabel.None,
    val conditionLabel: ConditionFilterLabel = ConditionFilterLabel.None,
    val content: EventListContent = EventListContent.Loading,
    val totalCount: Int = 0,
    /** 引っぱって更新している途中か。 */
    val isRefreshing: Boolean = false,
    val loadMore: LoadMoreState = LoadMoreState.Idle,
    /** 更新に失敗したときに一度だけ知らせる理由。 */
    val refreshError: EventFetchError? = null,
    val regionSheet: RegionSheetUiState? = null,
    val conditionSheet: ConditionSheetUiState? = null,
)

/** 一覧の部分の状態。 */
@Immutable
sealed interface EventListContent {
    /** 最初の読み込み中。 */
    data object Loading : EventListContent

    /** 最初の読み込みに失敗した（再試行できる）。 */
    data class Error(val error: EventFetchError) : EventListContent

    /** 読み込めた。0 件のこともある。 */
    data class Loaded(val events: List<EventCardUiModel>) : EventListContent
}

/** 下までスクロールしたときの続きの読み込みの状態。 */
@Immutable
sealed interface LoadMoreState {
    /** 続きがある（まだ読み込んでいない）。 */
    data object Idle : LoadMoreState

    data object Loading : LoadMoreState

    data class Error(val error: EventFetchError) : LoadMoreState

    /** すべて読み込んだ。 */
    data object End : LoadMoreState
}

/** カード 1 枚に出すもの。並びと項目は Web の EventThumbnailCard に合わせる。 */
@Immutable
data class EventCardUiModel(
    val id: String,
    val title: String,
    val location: String,
    /** 開催日（日本時間）。 */
    val date: LocalDate,
    val status: EventDisplayStatus,
    /** 状態の代わりに「活動レポートあり」を出すか。 */
    val showReportLabel: Boolean,
    val tagNames: List<String>,
    /** 主催者の表示名。未設定なら null（画面で既定の名前を出す）。 */
    val hostName: String?,
    val hostAvatarUrl: String?,
    val thumbnailUrl: String?,
)

/** 地域を選ぶシートの状態。選んだものは「絞り込み」を押すまで一覧に使わない。 */
@Immutable
data class RegionSheetUiState(
    /** 表示する行（開いている地方・都道府県の配下だけを含む）。 */
    val rows: List<RegionRowUiModel>,
)

/** 地域のツリーの 1 行。 */
@Immutable
data class RegionRowUiModel(
    val kind: RegionRowKind,
    val name: String,
    /** 市区町村の行のときの都道府県名。 */
    val prefectureName: String?,
    val status: RegionNodeStatus,
    /** 開いているか（市区町村の行では使わない）。 */
    val isExpanded: Boolean,
)

enum class RegionRowKind { REGION, PREFECTURE, CITY }

/** 「絞り込み」シートの状態。選んだものは「絞り込み」を押すまで一覧に使わない。 */
@Immutable
data class ConditionSheetUiState(
    /** タグの検索欄に入力中の文字列。 */
    val tagQuery: String,
    /** タグの検索の候補。 */
    val tagSuggestions: List<Tag>,
    /** 選んだタグのうち、よく使うタグに無いもの（外せるように出す）。 */
    val otherSelectedTags: List<Tag>,
    /** よく使うタグ（表示中のイベントに多く付いている順）。 */
    val frequentTags: List<Tag>,
    /** タグの一覧を読み込めているか。 */
    val hasTags: Boolean,
    val draft: EventConditionFilter,
)
