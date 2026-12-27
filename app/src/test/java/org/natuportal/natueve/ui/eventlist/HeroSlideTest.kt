package org.natuportal.natueve.ui.eventlist

import org.junit.jupiter.api.Test
import org.natuportal.natueve.domain.WebPage
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HeroSlideTest {
    private val single = listOf(HeroSlide.PARTICIPANT)
    private val both = listOf(HeroSlide.PARTICIPANT, HeroSlide.ORGANIZER)

    @Test
    fun `表示するのは参加者向けだけ`() {
        assertEquals(single, VISIBLE_HERO_SLIDES)
    }

    @Test
    fun `案内が1枚のときは切り替えない`() {
        assertFalse(single.isSwitchable)
        assertEquals(HeroSlide.PARTICIPANT, single.next(HeroSlide.PARTICIPANT))
        assertEquals(HeroSlide.PARTICIPANT, single.previous(HeroSlide.PARTICIPANT))
    }

    @Test
    fun `案内が2枚のときは端まで行くと反対の端へ切り替わる`() {
        assertTrue(both.isSwitchable)
        assertEquals(HeroSlide.ORGANIZER, both.next(HeroSlide.PARTICIPANT))
        assertEquals(HeroSlide.PARTICIPANT, both.next(HeroSlide.ORGANIZER))
        assertEquals(HeroSlide.ORGANIZER, both.previous(HeroSlide.PARTICIPANT))
        assertEquals(HeroSlide.PARTICIPANT, both.previous(HeroSlide.ORGANIZER))
    }

    @Test
    fun `開くWebのページは案内ごとに決まっている`() {
        assertNull(HeroSlide.PARTICIPANT.primaryPage)
        assertEquals(WebPage.ABOUT, HeroSlide.PARTICIPANT.guidePage)
        assertEquals(WebPage.EVENT_POST, HeroSlide.ORGANIZER.primaryPage)
        assertEquals(WebPage.FOR_ORGANIZERS, HeroSlide.ORGANIZER.guidePage)
    }
}
