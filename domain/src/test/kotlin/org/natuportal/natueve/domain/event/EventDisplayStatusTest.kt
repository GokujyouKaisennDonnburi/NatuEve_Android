package org.natuportal.natueve.domain.event

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class EventDisplayStatusTest {
    // 2026-06-22 12:00 JST
    private val now = Instant.parse("2026-06-22T03:00:00Z")

    @Test
    fun `終了日時を過ぎていれば開催終了`() {
        val event = testEvent(eventDate = "2026-06-20T01:00:00Z", endDate = "2026-06-22T02:59:59Z")
        assertEquals(EventDisplayStatus.CLOSED, resolveEventStatus(event, now))
    }

    @Test
    fun `終了日時が無いときは開催日時で終了を判定する`() {
        val event = testEvent(eventDate = "2026-06-22T02:00:00Z", endDate = null)
        assertEquals(EventDisplayStatus.CLOSED, resolveEventStatus(event, now))
    }

    @Test
    fun `申込期限を過ぎて開始済みなら開催中`() {
        val event = testEvent(
            eventDate = "2026-06-22T00:00:00Z",
            endDate = "2026-06-22T08:00:00Z",
            applicationDeadline = "2026-06-21T00:00:00Z",
        )
        assertEquals(EventDisplayStatus.ONGOING, resolveEventStatus(event, now))
    }

    @Test
    fun `申込期限を過ぎて開始前なら受付終了`() {
        val event = testEvent(eventDate = "2026-07-01T00:00:00Z", applicationDeadline = "2026-06-21T00:00:00Z")
        assertEquals(EventDisplayStatus.ENDED_REGISTRATION, resolveEventStatus(event, now))
    }

    @Test
    fun `開始済みでも申込期限内なら開催中にしない`() {
        val event = testEvent(
            eventDate = "2026-06-22T00:00:00Z",
            endDate = "2026-06-30T00:00:00Z",
            applicationDeadline = "2026-06-29T00:00:00Z",
        )
        assertEquals(EventDisplayStatus.FEW_LEFT, resolveEventStatus(event, now))
    }

    @Test
    fun `申込期限が日本時間で7日後の日付の終わりまでなら期限間近`() {
        // 7 日後（6/29）の 23:59:59 JST
        val event = testEvent(eventDate = "2026-07-10T00:00:00Z", applicationDeadline = "2026-06-29T14:59:59Z")
        assertEquals(EventDisplayStatus.FEW_LEFT, resolveEventStatus(event, now))
    }

    @Test
    fun `申込期限が日本時間で8日後の日付なら受付中`() {
        // 8 日後（6/30）の 00:00 JST
        val event = testEvent(eventDate = "2026-07-10T00:00:00Z", applicationDeadline = "2026-06-29T15:00:00Z")
        assertEquals(EventDisplayStatus.OPEN, resolveEventStatus(event, now))
    }

    @Test
    fun `申込期限が無ければ開催終了まで受付中`() {
        val event = testEvent(eventDate = "2026-06-22T00:00:00Z", endDate = "2026-06-23T00:00:00Z")
        assertEquals(EventDisplayStatus.OPEN, resolveEventStatus(event, now))
    }

    @Test
    fun `活動レポートありは開催終了かつレポートがあるときだけ出す`() {
        assertTrue(shouldShowReportLabel(EventDisplayStatus.CLOSED, hasReport = true))
        assertFalse(shouldShowReportLabel(EventDisplayStatus.CLOSED, hasReport = false))
        assertFalse(shouldShowReportLabel(EventDisplayStatus.ONGOING, hasReport = true))
    }

    @Test
    fun `開催日は日本時間の日付にする`() {
        // UTC では 6/30、日本時間では 7/1
        val event = testEvent(eventDate = "2026-06-30T15:30:00Z")
        assertEquals(LocalDate(2026, 7, 1), event.eventLocalDate())
    }

    @Test
    fun `詳細の日時は日本時間にする`() {
        assertEquals(LocalDateTime(2026, 7, 1, 0, 30), Instant.parse("2026-06-30T15:30:00Z").toEventLocalDateTime())
    }

    @Test
    fun `開催状況が変わる時刻を近い順にたどれる`() {
        val event = testEventDetail(
            eventDate = "2026-07-10T00:00:00Z",
            endDate = "2026-07-10T08:00:00Z",
            applicationDeadline = "2026-07-08T10:00:00Z",
        )
        // 期限の 7 日前（7/1）の 00:00 JST
        val fewLeft = Instant.parse("2026-06-30T15:00:00Z")
        assertEquals(fewLeft, event.nextStatusChangeAt(now))
        assertEquals(event.applicationDeadline, event.nextStatusChangeAt(fewLeft))
        assertEquals(event.eventDate, event.nextStatusChangeAt(event.applicationDeadline!!))
        assertEquals(event.endDate, event.nextStatusChangeAt(event.eventDate))
        assertNull(event.nextStatusChangeAt(event.endDate!!))
    }

    @Test
    fun `変わる時刻をまたぐと開催状況も変わる`() {
        val event = testEventDetail(
            eventDate = "2026-07-10T00:00:00Z",
            endDate = "2026-07-10T08:00:00Z",
            applicationDeadline = "2026-07-08T10:00:00Z",
        )
        val statuses = generateSequence(event.nextStatusChangeAt(now)) { event.nextStatusChangeAt(it) }
            .map { resolveEventStatus(event, it + 1.seconds) }
            .toList()
        assertEquals(
            listOf(
                EventDisplayStatus.FEW_LEFT,
                EventDisplayStatus.ENDED_REGISTRATION,
                EventDisplayStatus.ONGOING,
                EventDisplayStatus.CLOSED,
            ),
            statuses,
        )
    }

    @Test
    fun `申込期限が無ければ開始と終了だけをたどる`() {
        val event = testEventDetail(eventDate = "2026-07-10T00:00:00Z", endDate = "2026-07-10T08:00:00Z")
        assertEquals(event.eventDate, event.nextStatusChangeAt(now))
    }
}
