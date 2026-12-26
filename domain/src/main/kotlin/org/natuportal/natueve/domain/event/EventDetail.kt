package org.natuportal.natueve.domain.event

import kotlin.time.Instant

/**
 * イベントの詳細。API の生成型を UI に出さないための、ドメインのモデル。
 *
 * [location] は API が返したものをそのまま持つ。座標の加工や公開判定はアプリではしない（API の責務）。
 */
data class EventDetail(
    val id: String,
    val title: String,
    val description: String,
    val location: String,
    override val eventDate: Instant,
    override val endDate: Instant?,
    override val applicationDeadline: Instant?,
    /** 主催者。API がプロフィールを返さなかったときは null。 */
    val host: EventHost?,
    val tags: List<Tag>,
    /** 参加費。空なら無料。 */
    val costs: List<EventCost>,
    val items: List<EventItem>,
    /** 定員。定員なしのときは null。 */
    val capacity: EventCapacity?,
    /** 申込中の参加人数。定員が無くても入る。 */
    val participantCount: Int,
    /** 見出しに出す画像の URL。無ければ null。 */
    val imageUrl: String?,
    val attachments: List<EventAttachment>,
    /** 外部の申し込みページ。未設定か、開いてよい URL でないときは null。 */
    val externalUrl: String?,
) : EventSchedule

/** 参加費 1 件。 */
data class EventCost(
    /** 区分（例: 大人）。未入力なら空。 */
    val category: String,
    /** 金額（円）。 */
    val yen: Int,
)

/** 持ち物 1 件。 */
data class EventItem(val name: String, val isRequired: Boolean)

/** 添付資料（PDF）1 件。 */
data class EventAttachment(val name: String, val url: String)

/** 活動レポート。 */
data class EventReport(
    val content: String,
    /** 投稿日時。読めないときは null。 */
    val createdAt: Instant?,
    val imageUrls: List<String>,
    val attachments: List<EventAttachment>,
    /** 主催者のサイトにあるレポート。あるときは本文などの代わりにこれを案内する。無ければ null。 */
    val externalUrl: String?,
)

/** イベントの詳細を取得した結果。 */
sealed interface EventDetailResult {
    data class Found(val event: EventDetail) : EventDetailResult

    /** 存在しない（API の 404）。 */
    data object NotFound : EventDetailResult

    /** 取りやめ済み（API の 410）。画面では「削除」と呼ぶ。 */
    data object Cancelled : EventDetailResult
}

/** 活動レポートを取得した結果。 */
sealed interface EventReportResult {
    data class Found(val report: EventReport) : EventReportResult

    /** まだ投稿されていない（API の 404）。 */
    data object NotPosted : EventReportResult

    /** イベントが取りやめ済み（API の 410）。 */
    data object EventCancelled : EventReportResult
}

/** 詳細画面のタブ。 */
enum class EventDetailTab { DETAIL, REPORT }

/** 最初に開くタブ。開催終了かつレポートがあるときだけ「活動レポート」にする（Web と同じ）。 */
fun resolveInitialTab(status: EventDisplayStatus, hasReport: Boolean): EventDetailTab =
    if (shouldShowReportLabel(status, hasReport)) EventDetailTab.REPORT else EventDetailTab.DETAIL
