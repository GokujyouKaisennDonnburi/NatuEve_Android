package org.natuportal.natueve.domain.event

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EventListRulesTest {
    @Test
    fun `検索欄の文字列を半角と全角の空白で分ける`() {
        assertEquals(listOf("桜", "東京", "観察"), parseSearchKeywords("  桜　東京  観察 "))
    }

    @Test
    fun `空白だけならキーワードなし`() {
        assertEquals(emptyList(), parseSearchKeywords(" 　 "))
    }

    @Test
    fun `キーワードは10語まで`() {
        val text = (1..12).joinToString(" ") { "語$it" }
        assertEquals((1..10).map { "語$it" }, parseSearchKeywords(text))
    }

    @Test
    fun `並び替えの既定は開催日が近い順`() {
        assertEquals(EventSort.EVENT_DATE, EventListQuery().sort)
        assertEquals("event_date" to "asc", EventSort.EVENT_DATE.apiSort to EventSort.EVENT_DATE.apiOrder)
        assertEquals("created_at" to "desc", EventSort.CREATED_AT.apiSort to EventSort.CREATED_AT.apiOrder)
    }

    @Test
    fun `続きを読み込むと後ろに足し、同じIDは足さない`() {
        val first = EventListPaging.first(
            EventPage(events = listOf(testEvent("a"), testEvent("b")), totalCount = 3, fetchedCount = 2),
        )
        assertTrue(first.hasMore)
        assertEquals(2, first.nextOffset)

        val next = first.append(
            EventPage(events = listOf(testEvent("b"), testEvent("c")), totalCount = 4, fetchedCount = 2),
        )
        assertEquals(listOf("a", "b", "c"), next.events.map { it.id })
        assertEquals(4, next.nextOffset)
        assertEquals(4, next.totalCount)
        assertFalse(next.hasMore)
    }

    @Test
    fun `取りやめ済みと変換できなかったものは出さず総件数から引く`() {
        val paging = EventListPaging.first(
            EventPage(
                events = listOf(testEvent("a"), testEvent("b", isCancelled = true)),
                totalCount = 10,
                // API は 3 件返し、1 件は変換できなかった
                fetchedCount = 3,
            ),
        )
        assertEquals(listOf("a"), paging.events.map { it.id })
        assertEquals(3, paging.nextOffset)
        assertEquals(8, paging.totalCount)
        assertTrue(paging.hasMore)
    }

    @Test
    fun `絞り込みボタンの表示は1件なら名前、2件以上なら件数`() {
        val tags = listOf(Tag("t1", "ホタル"), Tag("t2", "外来生物"))
        assertEquals(ConditionFilterLabel.None, EventConditionFilter().label(tags))
        assertEquals(ConditionFilterLabel.SingleTag("ホタル"), EventConditionFilter(tagIds = setOf("t1")).label(tags))
        assertEquals(
            ConditionFilterLabel.SingleStatus(EventStatusFilter.ONGOING),
            EventConditionFilter(statuses = setOf(EventStatusFilter.ONGOING)).label(tags),
        )
        assertEquals(
            ConditionFilterLabel.Count(2),
            EventConditionFilter(tagIds = setOf("t1"), statuses = setOf(EventStatusFilter.ENDED)).label(tags),
        )
        // タグ一覧に無いタグは名前を出せないので件数にする
        assertEquals(ConditionFilterLabel.Count(1), EventConditionFilter(tagIds = setOf("gone")).label(tags))
    }

    @Test
    fun `絞り込みの選択を反転する`() {
        val filter = EventConditionFilter()
            .toggleTag("t1")
            .toggleStatus(EventStatusFilter.UPCOMING)
            .toggleTag("t1")
        assertEquals(EventConditionFilter(statuses = setOf(EventStatusFilter.UPCOMING)), filter)
    }

    @Test
    fun `タグの検索は正規化した名前の部分一致で、選んだタグと空の入力は候補にしない`() {
        val tags = listOf(Tag("t1", "Firefly"), Tag("t2", "ホタル観察"), Tag("t3", "外来生物"))
        val normalizer = TagNameNormalizer { it.lowercase() }

        assertEquals(listOf(Tag("t1", "Firefly")), searchTags(tags, " FIRE ", emptySet(), normalizer))
        assertEquals(listOf(Tag("t2", "ホタル観察")), searchTags(tags, "ホタル", emptySet(), normalizer))
        assertEquals(emptyList(), searchTags(tags, "ホタル", setOf("t2"), normalizer))
        assertEquals(emptyList(), searchTags(tags, "  ", emptySet(), normalizer))
    }

    @Test
    fun `よく使うタグは付いている数の多い順、同じ数なら先に出た順`() {
        val a = Tag("a", "A")
        val b = Tag("b", "B")
        val c = Tag("c", "C")
        val events = listOf(
            testEvent("1").copy(tags = listOf(a, b)),
            testEvent("2").copy(tags = listOf(c, b)),
            testEvent("3").copy(tags = listOf(c)),
        )
        assertEquals(listOf(b, c, a), frequentTags(events))
    }

    @Test
    fun `APIが0件のページを返したらtotalCountが残っていても続きなしにする`() {
        val first = EventListPaging.first(
            EventPage(events = listOf(testEvent("a"), testEvent("b")), totalCount = 5, fetchedCount = 2),
        )
        assertTrue(first.hasMore)

        val empty = first.append(EventPage(events = emptyList(), totalCount = 5, fetchedCount = 0))
        assertEquals(2, empty.nextOffset)
        assertFalse(empty.hasMore)
    }
}
