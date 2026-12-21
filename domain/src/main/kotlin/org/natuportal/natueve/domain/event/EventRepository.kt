package org.natuportal.natueve.domain.event

/** イベントの取得。実装は :data にある。 */
interface EventRepository {
    /**
     * 公開イベントの一覧を取得する。
     *
     * @throws EventFetchException 取得に失敗したとき
     */
    suspend fun fetchEvents(query: EventListQuery, offset: Int, limit: Int): EventPage

    /**
     * タグの一覧を取得する。
     *
     * @throws EventFetchException 取得に失敗したとき
     */
    suspend fun fetchTags(): List<Tag>
}

/** 取得に失敗した理由。画面の文言の出し分けに使う。 */
enum class EventFetchError {
    /** 通信できない（圏外・タイムアウトなど） */
    NETWORK,

    /** アクセスが多すぎる（API の 429） */
    RATE_LIMITED,

    /** サーバーのエラー、または応答を読めない */
    SERVER,
}

class EventFetchException(val error: EventFetchError, cause: Throwable? = null) :
    Exception("イベントの取得に失敗しました: $error", cause)
