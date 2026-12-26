package org.natuportal.natueve.domain.event

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** カードと詳細に出す開催状況。判定のルールは Web（src/utils/eventStatus.ts の resolveEventStatus）と同じ。 */
enum class EventDisplayStatus {
    /** 受付中 */
    OPEN,

    /** 期限間近（申込期限まで 7 日以内） */
    FEW_LEFT,

    /** 受付終了（申込期限を過ぎ、開始前） */
    ENDED_REGISTRATION,

    /** 開催中（申込期限を過ぎ、開始済みで未終了） */
    ONGOING,

    /** 開催終了 */
    CLOSED,
}

/** イベントの日付を決める時刻帯。閲覧者の端末によらず開催地（日本）の日付で表示する。 */
val EventTimeZone: TimeZone = TimeZoneContext.System.get("Asia/Tokyo")

/** 申込期限の何日前から「期限間近」にするか。 */
const val DAYS_BEFORE_DEADLINE = 7

/**
 * 開催状況を判定する。
 *
 * 終了日時を過ぎていれば「開催終了」。それ以外で申込期限を過ぎていれば、開始済みなら「開催中」、開始前なら「受付終了」。
 * それ以外で申込期限が今日（日本時間）から 7 日後の日付までなら「期限間近」、残りは「受付中」。
 * 申込期限が無いイベントは、開催終了までずっと「受付中」。
 */
fun resolveEventStatus(event: EventSchedule, now: Instant): EventDisplayStatus {
    val closesAt = event.endDate ?: event.eventDate
    val deadline = event.applicationDeadline
    return when {
        closesAt < now -> EventDisplayStatus.CLOSED

        deadline != null && deadline < now ->
            if (event.eventDate <= now) EventDisplayStatus.ONGOING else EventDisplayStatus.ENDED_REGISTRATION

        deadline != null && isWithinDeadlineWindow(deadline, now) -> EventDisplayStatus.FEW_LEFT

        else -> EventDisplayStatus.OPEN
    }
}

// 申込期限が未来で、日本時間の日付で今日から 7 日後までに入るか
private fun isWithinDeadlineWindow(deadline: Instant, now: Instant): Boolean {
    if (deadline <= now) return false
    val today = now.toLocalDateTime(EventTimeZone).date
    val lastDay = today.plus(DatePeriod(days = DAYS_BEFORE_DEADLINE))
    return deadline.toLocalDateTime(EventTimeZone).date <= lastDay
}

/**
 * 「開催終了」の代わりに「活動レポートあり」を出すかどうか（Web の shouldShowReportLabel と同じ）。
 */
fun shouldShowReportLabel(status: EventDisplayStatus, hasReport: Boolean): Boolean =
    status == EventDisplayStatus.CLOSED && hasReport

/** 参加申し込みを締め切る開催状況か（Web の isReceptionClosed と同じ）。 */
val EventDisplayStatus.isReceptionClosed: Boolean
    get() = when (this) {
        EventDisplayStatus.OPEN, EventDisplayStatus.FEW_LEFT -> false
        EventDisplayStatus.ENDED_REGISTRATION, EventDisplayStatus.ONGOING, EventDisplayStatus.CLOSED -> true
    }

/**
 * [now] より後で、開催状況が次に変わりうる時刻。もう変わらないときは null。
 * 「期限間近」になる日（申込期限の 7 日前の日本時間 0 時）・申込期限・開始・終了のうち、最も近いもの。
 */
fun EventSchedule.nextStatusChangeAt(now: Instant): Instant? = listOfNotNull(
    applicationDeadline?.fewLeftStartAt(),
    applicationDeadline,
    eventDate,
    endDate,
).filter { it > now }.minOrNull()

private fun Instant.fewLeftStartAt(): Instant = toEventLocalDateTime().date
    .minus(DatePeriod(days = DAYS_BEFORE_DEADLINE))
    .atStartOfDayIn(EventTimeZone)

/** 画面に出す日時（日本時間）。 */
fun Instant.toEventLocalDateTime(): LocalDateTime = toLocalDateTime(EventTimeZone)

/** カードに出す開催日（日本時間の日付）。 */
fun EventSummary.eventLocalDate(): LocalDate = eventDate.toEventLocalDateTime().date
