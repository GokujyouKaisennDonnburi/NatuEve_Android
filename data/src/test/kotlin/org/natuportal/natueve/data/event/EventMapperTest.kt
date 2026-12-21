package org.natuportal.natueve.data.event

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.natuportal.natueve.data.api.model.EventListResponse
import org.natuportal.natueve.data.api.model.TagListResponse
import org.natuportal.natueve.domain.event.EventHost
import org.natuportal.natueve.domain.event.EventListQuery
import org.natuportal.natueve.domain.event.EventSort
import org.natuportal.natueve.domain.event.EventStatusFilter
import org.natuportal.natueve.domain.event.Tag
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * 一覧 API の固定の JSON を、生成した型を経てドメインのモデルに変えられることを確かめる。
 */
class EventMapperTest {
    // DataModule の HttpClient と同じ設定
    private val json = Json { ignoreUnknownKeys = true }

    private val listJson =
        """
        {
          "events": [
            {
              "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
              "title": "サクラ観察会",
              "location": "東京都新宿御苑",
              "eventDate": "2026-07-01T10:00:00Z",
              "endDate": "2026-07-01T17:00:00+09:00",
              "applicationDeadline": "2026-06-25T23:59:59Z",
              "createdAt": "2026-06-22T12:00:00Z",
              "hasReport": true,
              "profileId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
              "profile": {
                "id": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                "displayName": "なちゅいべ太郎",
                "avatarUrl": "https://example.com/avatar.png"
              },
              "tags": [{"id": "b2c3d4e5-f6a7-8901-bcde-f23456789012", "name": "外来生物"}],
              "thumbnailUrl": "https://assets.natuportal.org/events/a1b2c3d4/photo.jpg",
              "unknownField": 1
            },
            {
              "id": "e2",
              "title": "名前のない主催者",
              "location": "大阪府",
              "eventDate": "2026-08-01T01:00:00Z",
              "hasReport": false,
              "profileId": "p2",
              "profile": {"id": "p2", "displayName": "", "avatarUrl": ""},
              "thumbnailUrl": null
            },
            {
              "id": "e3",
              "title": "日時を読めない",
              "eventDate": "not-a-date",
              "hasReport": false
            }
          ],
          "limit": 20,
          "offset": 0,
          "totalCount": 153
        }
        """.trimIndent()

    @Test
    fun `一覧の応答をドメインのモデルに変える`() {
        val page = json.decodeFromString<EventListResponse>(listJson).toDomain()

        assertEquals(153, page.totalCount)
        assertEquals(3, page.fetchedCount)
        assertEquals(listOf("a1b2c3d4-e5f6-7890-abcd-ef1234567890", "e2"), page.events.map { it.id })

        val first = page.events[0]
        assertEquals("サクラ観察会", first.title)
        assertEquals("東京都新宿御苑", first.location)
        assertEquals(Instant.parse("2026-07-01T10:00:00Z"), first.eventDate)
        assertEquals(Instant.parse("2026-07-01T08:00:00Z"), first.endDate)
        assertEquals(Instant.parse("2026-06-25T23:59:59Z"), first.applicationDeadline)
        assertEquals(
            EventHost(
                profileId = "d290f1ee-6c54-4b01-90e6-d701748f0851",
                displayName = "なちゅいべ太郎",
                avatarUrl = "https://example.com/avatar.png",
            ),
            first.host,
        )
        assertEquals(listOf(Tag("b2c3d4e5-f6a7-8901-bcde-f23456789012", "外来生物")), first.tags)
        assertEquals("https://assets.natuportal.org/events/a1b2c3d4/photo.jpg", first.thumbnailUrl)
        assertTrue(first.hasReport)
        assertFalse(first.isCancelled)
    }

    @Test
    fun `空の表示名とアバターと省略された項目はnullや空にする`() {
        val second = json.decodeFromString<EventListResponse>(listJson).toDomain().events[1]

        assertNull(second.host.displayName)
        assertNull(second.host.avatarUrl)
        assertNull(second.endDate)
        assertNull(second.applicationDeadline)
        assertNull(second.thumbnailUrl)
        assertEquals(emptyList(), second.tags)
    }

    @Test
    fun `タグ一覧の応答をドメインのモデルに変える`() {
        val tags = json.decodeFromString<TagListResponse>(
            """{"tags": [{"id": "t1", "name": "ホタル"}, {"id": "", "name": "IDなし"}]}""",
        ).toDomain()

        assertEquals(listOf(Tag("t1", "ホタル")), tags)
    }

    @Test
    fun `検索条件をクエリパラメータにする`() {
        val query = EventListQuery(
            keywords = listOf("桜", "東京"),
            tagIds = linkedSetOf("t1", "t2"),
            statuses = linkedSetOf(EventStatusFilter.UPCOMING, EventStatusFilter.ONGOING),
            locations = listOf("兵庫県神戸市"),
            hasReport = true,
            sort = EventSort.CREATED_AT,
        )

        assertEquals(
            listOf(
                "q" to "桜",
                "q" to "東京",
                "tagId" to "t1",
                "tagId" to "t2",
                "status" to "upcoming",
                "status" to "ongoing",
                "location" to "兵庫県神戸市",
                "hasReport" to "true",
                "sort" to "created_at",
                "order" to "desc",
                "limit" to "20",
                "offset" to "40",
            ),
            eventListParameters(query, offset = 40, limit = 20),
        )
    }

    @Test
    fun `条件が無ければ並び替えと件数だけを送り、hasReportは送らない`() {
        assertEquals(
            listOf("sort" to "event_date", "order" to "asc", "limit" to "20", "offset" to "0"),
            eventListParameters(EventListQuery(), offset = 0, limit = 20),
        )
    }
}
