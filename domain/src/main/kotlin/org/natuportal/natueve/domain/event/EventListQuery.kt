package org.natuportal.natueve.domain.event

/**
 * イベント一覧の検索条件。値は API（GET /api/v1/events）の q / tagId / status / location / hasReport / sort / order に対応する。
 *
 * @property keywords キーワード（AND 検索）。[parseSearchKeywords] で作る。
 * @property tagIds タグ（OR 検索）。
 * @property statuses 開催状況（OR 検索）。
 * @property locations 地域（OR 検索）。[org.natuportal.natueve.domain.region.buildLocationFilters] で作る。
 * @property hasReport true のときはレポートがあるイベントだけにする。
 */
data class EventListQuery(
    val keywords: List<String> = emptyList(),
    val tagIds: Set<String> = emptySet(),
    val statuses: Set<EventStatusFilter> = emptySet(),
    val locations: List<String> = emptyList(),
    val hasReport: Boolean = false,
    val sort: EventSort = EventSort.DEFAULT,
)

/** 並び替え。選択肢と既定は Web と同じ。 */
enum class EventSort(val apiSort: String, val apiOrder: String) {
    /** 開催日が近い順。API は終了していないイベントを開催日の昇順で先に、終了済みを後に並べる。 */
    EVENT_DATE(apiSort = "event_date", apiOrder = "asc"),

    /** 投稿が新しい順。 */
    CREATED_AT(apiSort = "created_at", apiOrder = "desc"),
    ;

    companion object {
        val DEFAULT = EVENT_DATE
    }
}

/** 開催状況の絞り込み。並びは Web の選択肢と同じ（開催前・開催中・開催終了）。 */
enum class EventStatusFilter(val apiValue: String) {
    UPCOMING("upcoming"),
    ONGOING("ongoing"),
    ENDED("ended"),
}

/** API が受け付けるキーワードの最大数。 */
const val MAX_SEARCH_KEYWORDS = 10

/**
 * 検索欄の文字列をキーワードに分ける。
 * 半角・全角の空白で区切り、空の語を除き、先頭から [MAX_SEARCH_KEYWORDS] 語までにする（Web と同じ）。
 */
fun parseSearchKeywords(text: String): List<String> = text
    .split(Regex("[\\s\\u3000]+"))
    .map { it.trim() }
    .filter { it.isNotEmpty() }
    .take(MAX_SEARCH_KEYWORDS)
