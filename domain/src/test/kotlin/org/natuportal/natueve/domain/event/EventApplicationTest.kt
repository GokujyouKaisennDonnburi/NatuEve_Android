package org.natuportal.natueve.domain.event

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EventApplicationTest {
    @Test
    fun `定員が未設定か0以下なら定員なし`() {
        assertNull(EventCapacity.of(total = null, current = 3))
        assertNull(EventCapacity.of(total = 0, current = 3))
        assertNull(EventCapacity.of(total = -1, current = 3))
        assertEquals(EventCapacity(total = 30, current = 7), EventCapacity.of(total = 30, current = 7))
    }

    @Test
    fun `残り人数は定員から申込中の人数を引き、0より小さくしない`() {
        assertEquals(23, EventCapacity(total = 30, current = 7).remaining)
        val over = EventCapacity(total = 30, current = 32)
        assertEquals(0, over.remaining)
        assertTrue(over.isFull)
        assertEquals(1f, over.filledRatio)
    }

    @Test
    fun `残りわずかは定員の20パーセント以下かつ10人以下`() {
        assertFalse(EventCapacity(total = 30, current = 23).isFewLeft)
        assertTrue(EventCapacity(total = 30, current = 24).isFewLeft)
        // 大きいイベントは 20% でも 10 人を超える間は出さない
        assertFalse(EventCapacity(total = 200, current = 189).isFewLeft)
        assertTrue(EventCapacity(total = 200, current = 190).isFewLeft)
    }

    @Test
    fun `満員のときは残りわずかにしない`() {
        assertFalse(EventCapacity(total = 30, current = 30).isFewLeft)
    }

    @Test
    fun `受付中で空きがあれば申し込める`() {
        val state = resolveApplyButtonState(testEventDetail(capacity = EventCapacity(30, 7)), EventDisplayStatus.OPEN)
        assertEquals(ApplyButtonState.APPLY, state)
        assertTrue(state.isEnabled)
        assertEquals(ApplyButtonState.APPLY, resolveApplyButtonState(testEventDetail(), EventDisplayStatus.FEW_LEFT))
    }

    @Test
    fun `満員なら申し込めない`() {
        val state = resolveApplyButtonState(testEventDetail(capacity = EventCapacity(30, 30)), EventDisplayStatus.OPEN)
        assertEquals(ApplyButtonState.FULL, state)
        assertFalse(state.isEnabled)
    }

    @Test
    fun `外部サイトで申し込むイベントは満員でも外部サイトへ進める`() {
        val event = testEventDetail(capacity = EventCapacity(30, 30), externalUrl = "https://example.com")
        assertEquals(ApplyButtonState.APPLY_EXTERNAL, resolveApplyButtonState(event, EventDisplayStatus.OPEN))
    }

    @Test
    fun `受付終了は満員や外部サイトより優先する`() {
        val full = testEventDetail(capacity = EventCapacity(30, 30))
        val external = testEventDetail(externalUrl = "https://example.com")
        listOf(EventDisplayStatus.ENDED_REGISTRATION, EventDisplayStatus.ONGOING, EventDisplayStatus.CLOSED).forEach {
            assertEquals(ApplyButtonState.CLOSED, resolveApplyButtonState(full, it))
            assertEquals(ApplyButtonState.CLOSED, resolveApplyButtonState(external, it))
        }
        assertFalse(ApplyButtonState.CLOSED.isEnabled)
    }

    @Test
    fun `開催終了かつレポートがあるときだけ活動レポートを最初に開く`() {
        assertEquals(EventDetailTab.REPORT, resolveInitialTab(EventDisplayStatus.CLOSED, hasReport = true))
        assertEquals(EventDetailTab.DETAIL, resolveInitialTab(EventDisplayStatus.CLOSED, hasReport = false))
        assertEquals(EventDetailTab.DETAIL, resolveInitialTab(EventDisplayStatus.ONGOING, hasReport = true))
    }
}
