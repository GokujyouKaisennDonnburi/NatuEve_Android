package org.natuportal.natueve.domain.event

import kotlin.time.Instant

/** 開催状況の判定に使う日時。一覧と詳細で同じ判定を使うための共通の形。 */
interface EventSchedule {
    val eventDate: Instant

    /** 終了日時。API は省略時に開催日時と同じ値を補う。 */
    val endDate: Instant?

    /** 申込期限。null は期限なし。 */
    val applicationDeadline: Instant?
}

/**
 * イベント一覧の 1 件。API の生成型を UI に出さないための、ドメインのモデル。
 *
 * [location] は開催場所の文字列（例: 東京都新宿御苑）で、API が返したものをそのまま持つ。
 * 座標の加工や公開判定はアプリではしない（API の責務）。
 */
data class EventSummary(
    val id: String,
    val title: String,
    val location: String,
    override val eventDate: Instant,
    override val endDate: Instant?,
    override val applicationDeadline: Instant?,
    val host: EventHost,
    val tags: List<Tag>,
    /** 写真の URL。写真が無いときは null。 */
    val thumbnailUrl: String?,
    val hasReport: Boolean,
    /** 取りやめ済みかどうか。一覧 API は今は取りやめ済みを返さない。 */
    val isCancelled: Boolean,
) : EventSchedule

/** イベントの主催者。 */
data class EventHost(
    val profileId: String,
    /** 表示名。未設定（空）なら null。 */
    val displayName: String?,
    /** アバター画像の URL。未設定（空）なら null。 */
    val avatarUrl: String?,
)

/** イベントに付くタグ。 */
data class Tag(val id: String, val name: String)

/**
 * 一覧 API の 1 回分の結果。
 *
 * @property events 変換できたイベント。
 * @property totalCount 絞り込み条件に一致する総件数（API の totalCount）。
 * @property fetchedCount API が返した件数。次の offset の計算に使う（変換できなかった分も数える）。
 */
data class EventPage(val events: List<EventSummary>, val totalCount: Int, val fetchedCount: Int)
