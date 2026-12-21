package org.natuportal.natueve.domain.event

/** 一覧を 1 回に読み込む件数。 */
const val EVENT_LIST_PAGE_SIZE = 20

/**
 * 下までスクロールしたときに続きを読み込む一覧の状態。
 *
 * - 取りやめ済みのイベントは出さず、総件数からも引く（Web と同じ）。
 * - 続きの読み込みで、前に読んだイベントと同じ ID のものは足さない
 *   （読み込みの間に新しいイベントが投稿されると、offset がずれて同じイベントが返ることがあるため）。
 *
 * @property events 表示するイベント。
 * @property nextOffset 次に読み込むときの offset（API が返した件数の合計）。
 * @property serverTotalCount API の totalCount。
 * @property hiddenCount 表示しなかった件数（取りやめ済み・変換できなかったもの）。
 * @property isExhausted API が 0 件のページを返したか。そのときは totalCount が残っていても続きなしにする
 *   （offset が進まず、同じ offset を繰り返し要求しないため）。
 */
data class EventListPaging(
    val events: List<EventSummary> = emptyList(),
    val nextOffset: Int = 0,
    val serverTotalCount: Int = 0,
    val hiddenCount: Int = 0,
    val isExhausted: Boolean = false,
) {
    /** 画面に出す総件数。 */
    val totalCount: Int get() = (serverTotalCount - hiddenCount).coerceAtLeast(0)

    /** まだ読み込んでいないイベントがあるか。 */
    val hasMore: Boolean get() = !isExhausted && nextOffset < serverTotalCount

    /** 読み込んだページを後ろに足した状態を返す。 */
    fun append(page: EventPage): EventListPaging {
        val knownIds = events.mapTo(HashSet()) { it.id }
        val visible = page.events.filter { !it.isCancelled }
        val added = visible.filter { knownIds.add(it.id) }
        return EventListPaging(
            events = events + added,
            nextOffset = nextOffset + page.fetchedCount,
            serverTotalCount = page.totalCount,
            hiddenCount = hiddenCount + (page.fetchedCount - visible.size),
            isExhausted = page.fetchedCount == 0,
        )
    }

    companion object {
        /** 最初のページから状態を作る。 */
        fun first(page: EventPage): EventListPaging = EventListPaging().append(page)
    }
}
