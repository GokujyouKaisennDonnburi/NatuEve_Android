package org.natuportal.natueve.domain.region

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RegionSelectionTest {
    private val hyogo = Regions.all.flatMap { it.prefectures }.first { it.name == "兵庫県" }

    @Test
    fun `取り込んだ地域データは8地方47都道府県`() {
        assertEquals(8, Regions.all.size)
        assertEquals(47, Regions.all.sumOf { it.prefectures.size })
        assertEquals("北海道", Regions.all.first().name)
        assertTrue(hyogo.cities.any { it.name == "神戸市" })
    }

    @Test
    fun `都道府県を選ぶと配下の市区町村をすべて選び、locationは都道府県名1件になる`() {
        val selection = RegionSelection().togglePrefecture("兵庫県")
        assertEquals(hyogo.cities.size, selection.cities.size)
        assertEquals(setOf("兵庫県"), selection.prefectures)
        assertEquals(listOf("兵庫県"), selection.buildLocationFilters())
        assertEquals(RegionFilterLabel.Single("兵庫県"), selection.label())
    }

    @Test
    fun `市区町村を一部だけ選ぶと都道府県名を前に付けて送る`() {
        val selection = RegionSelection().toggleCity("兵庫県", "神戸市")
        assertEquals(listOf("兵庫県神戸市"), selection.buildLocationFilters())
        assertEquals(RegionNodeStatus.INDETERMINATE, selection.prefectureStatus("兵庫県"))
        assertEquals(RegionNodeStatus.INDETERMINATE, selection.regionStatus("近畿"))
        assertEquals(RegionFilterLabel.Single("神戸市"), selection.label())
    }

    @Test
    fun `配下の市区町村をすべて選ぶと都道府県も選んだことになり、1つ外すと外れる`() {
        var selection = RegionSelection()
        hyogo.cities.forEach { selection = selection.toggleCity("兵庫県", it.name) }
        assertEquals(RegionNodeStatus.CHECKED, selection.prefectureStatus("兵庫県"))

        selection = selection.toggleCity("兵庫県", hyogo.cities.first().name)
        assertEquals(RegionNodeStatus.INDETERMINATE, selection.prefectureStatus("兵庫県"))
        assertTrue("兵庫県" !in selection.prefectures)
    }

    @Test
    fun `地方を選ぶと配下の都道府県をすべて選び、ボタンは地方名1件で数える`() {
        val selection = RegionSelection().toggleRegion("近畿")
        val kinki = Regions.all.first { it.name == "近畿" }
        assertEquals(kinki.prefectures.map { it.name }.toSet(), selection.prefectures)
        assertEquals(kinki.prefectures.map { it.name }, selection.buildLocationFilters())
        assertEquals(RegionFilterLabel.Single("近畿"), selection.label())

        val cleared = selection.toggleRegion("近畿")
        assertTrue(cleared.isEmpty)
    }

    @Test
    fun `2件以上は件数で表示する`() {
        val selection = RegionSelection().toggleRegion("近畿").togglePrefecture("東京都")
        assertEquals(RegionFilterLabel.Count(2), selection.label())
    }

    @Test
    fun `全都道府県を選んだときはlocationを送らない`() {
        var selection = RegionSelection()
        Regions.all.forEach { selection = selection.toggleRegion(it.name) }
        assertEquals(emptyList(), selection.buildLocationFilters())
    }

    @Test
    fun `市区町村を持たない都道府県は都道府県そのものを反転する`() {
        val regions = listOf(
            Region(
                name = "テスト地方",
                hiragana = emptyList(),
                prefectures = listOf(
                    Prefecture(name = "A県", hiragana = emptyList(), cities = emptyList()),
                    Prefecture(name = "B県", hiragana = emptyList(), cities = listOf(City("B市", "びーし"))),
                ),
            ),
        )
        val selection = RegionSelection().togglePrefecture("A県", regions)
        assertEquals(setOf("A県"), selection.prefectures)
        assertEquals(listOf("A県"), selection.buildLocationFilters(regions))
        assertEquals(RegionNodeStatus.INDETERMINATE, selection.regionStatus("テスト地方", regions))
    }
}
