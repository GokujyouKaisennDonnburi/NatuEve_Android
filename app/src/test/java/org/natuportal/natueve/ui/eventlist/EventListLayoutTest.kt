package org.natuportal.natueve.ui.eventlist

import androidx.compose.ui.unit.dp
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EventListLayoutTest {
    @Test
    fun `スマホの縦は1列で縦長の絵を使う`() {
        val layout = eventListLayout(width = 412.dp, height = 915.dp, horizontalInsets = 0.dp)

        assertEquals(ScreenShape.COMPACT, layout.shape)
        assertEquals(1, layout.columns)
        assertEquals(32.dp, layout.sidePadding)
        assertFalse(layout.usesWideHeroImage)
    }

    @Test
    fun `スマホの横は横長の並べ方で2列になる`() {
        val layout = eventListLayout(width = 915.dp, height = 412.dp, horizontalInsets = 48.dp)

        assertEquals(ScreenShape.DESKTOP, layout.shape)
        assertEquals(2, layout.columns)
        assertTrue(layout.usesWideHeroImage)
    }

    @Test
    fun `タブレットの縦は横長の並べ方にしない`() {
        val layout = eventListLayout(width = 800.dp, height = 1280.dp, horizontalInsets = 0.dp)

        assertEquals(ScreenShape.MEDIUM, layout.shape)
        assertEquals(2, layout.columns)
    }

    @Test
    fun `タブレットの横は3列、とても広い画面は4列になる`() {
        assertEquals(3, eventListLayout(1280.dp, 800.dp, 0.dp).columns)
        assertEquals(4, eventListLayout(1920.dp, 1080.dp, 0.dp).columns)
    }

    @Test
    fun `余った幅は同じだけ足し、合計を使える幅にそろえる`() {
        assertEquals(listOf(60, 110, 81), distributeWidths(listOf(50, 100, 70), available = 251))
    }

    @Test
    fun `足りない幅は元の幅の比で縮める`() {
        assertEquals(listOf(50, 100, 50), distributeWidths(listOf(100, 200, 100), available = 200))
    }

    @Test
    fun `使える幅が無くても負の幅にしない`() {
        assertEquals(listOf(0, 0), distributeWidths(listOf(10, 20), available = -5))
    }
}
