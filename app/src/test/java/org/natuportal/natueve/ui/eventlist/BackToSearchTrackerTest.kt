package org.natuportal.natueve.ui.eventlist

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackToSearchTrackerTest {
    private val tracker = BackToSearchTracker(threshold = 24)

    @Test
    fun `一覧の中で上へ続けて動いたら出し、下へ続けて動いたら隠す`() {
        assertFalse(tracker.update(delta = 500, isInList = true))
        assertFalse(tracker.update(delta = -10, isInList = true))
        assertTrue(tracker.update(delta = -14, isInList = true))
        assertTrue(tracker.update(delta = 23, isInList = true))
        assertFalse(tracker.update(delta = 1, isInList = true))
    }

    @Test
    fun `指の小さな揺れでは出さない`() {
        repeat(10) {
            assertFalse(tracker.update(delta = -20, isInList = true))
            assertFalse(tracker.update(delta = 20, isInList = true))
        }
    }

    @Test
    fun `見出しが見えるところまで戻ったら隠す`() {
        assertTrue(tracker.update(delta = -30, isInList = true))
        assertFalse(tracker.update(delta = -30, isInList = false))
        // 数え直すので、一覧に戻ってすぐには出さない
        assertFalse(tracker.update(delta = -10, isInList = true))
    }

    @Test
    fun `動いていないときは表示を変えない`() {
        assertTrue(tracker.update(delta = -30, isInList = true))
        assertTrue(tracker.update(delta = 0, isInList = true))
    }
}
