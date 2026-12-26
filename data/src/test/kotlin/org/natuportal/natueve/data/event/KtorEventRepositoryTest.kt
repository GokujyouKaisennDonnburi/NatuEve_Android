package org.natuportal.natueve.data.event

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.natuportal.natueve.domain.event.EventAttachment
import org.natuportal.natueve.domain.event.EventCapacity
import org.natuportal.natueve.domain.event.EventCost
import org.natuportal.natueve.domain.event.EventDetail
import org.natuportal.natueve.domain.event.EventDetailResult
import org.natuportal.natueve.domain.event.EventFetchError
import org.natuportal.natueve.domain.event.EventFetchException
import org.natuportal.natueve.domain.event.EventHost
import org.natuportal.natueve.domain.event.EventItem
import org.natuportal.natueve.domain.event.EventReport
import org.natuportal.natueve.domain.event.EventReportResult
import org.natuportal.natueve.domain.event.Tag
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

/** 詳細とレポートの API の応答を、ステータスも含めてドメインの結果に変えられることを確かめる。通信はしない。 */
class KtorEventRepositoryTest {
    private var status = 200
    private var body = "{}"
    private var failure: IOException? = null
    private val requestedUrls = mutableListOf<String>()

    // ライブラリを足さずに済むよう、OkHttp の interceptor で応答を差し替える
    private val client = HttpClient(OkHttp) {
        engine {
            addInterceptor { chain ->
                requestedUrls += chain.request().url.toString()
                failure?.let { throw it }
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(status)
                    .message("test")
                    .header("Content-Type", "application/json")
                    .body(body.toResponseBody())
                    .build()
            }
        }
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        defaultRequest { url("https://api.example") }
    }
    private val repository = KtorEventRepository(client)

    @AfterEach
    fun tearDown() = client.close()

    private fun respond(status: Int, body: String) {
        this.status = status
        this.body = body
    }

    private fun fetchDetail(id: String = "e1") = runBlocking { repository.fetchEventDetail(id) }

    private fun fetchReport(id: String = "e1") = runBlocking { repository.fetchEventReport(id) }

    @Test
    fun `詳細の応答をドメインのモデルに変える`() {
        respond(
            200,
            """
            {
              "id": "e1", "title": "サクラ観察会", "description": "1行目\n<b>2行目</b>", "location": "東京都新宿御苑",
              "eventDate": "2026-07-01T10:00:00Z", "endDate": "2026-07-01T21:00:00+09:00",
              "applicationDeadline": "2026-06-25T14:59:59Z",
              "capacity": 30, "participantCount": 7,
              "costs": [{"category": " 大人 ", "cost": 1000}, {"category": "", "cost": 0}],
              "items": [{"item": "双眼鏡", "isRequired": true}, {"item": "飲み物"}],
              "tags": [{"id": "t1", "name": "植物"}],
              "profile": {"id": "p1", "displayName": "なちゅいべ太郎", "avatarUrl": "https://example.com/a.png"},
              "imageUrls": ["https://assets.example/1.jpg", "https://assets.example/2.jpg"],
              "pdfUrls": ["https://assets.example/x/1.pdf", "javascript:alert(1)", "https://assets.example/x/3.pdf"],
              "pdfFilenames": ["案内.pdf", "危険.pdf", ""],
              "externalUrl": "https://example.com/apply", "unknownField": 1
            }
            """.trimIndent(),
        )

        assertEquals(
            EventDetailResult.Found(
                EventDetail(
                    id = "e1",
                    title = "サクラ観察会",
                    description = "1行目\n<b>2行目</b>",
                    location = "東京都新宿御苑",
                    eventDate = Instant.parse("2026-07-01T10:00:00Z"),
                    endDate = Instant.parse("2026-07-01T12:00:00Z"),
                    applicationDeadline = Instant.parse("2026-06-25T14:59:59Z"),
                    host = EventHost("p1", "なちゅいべ太郎", "https://example.com/a.png"),
                    tags = listOf(Tag("t1", "植物")),
                    costs = listOf(EventCost("大人", 1000), EventCost("", 0)),
                    items = listOf(EventItem("双眼鏡", isRequired = true), EventItem("飲み物", isRequired = false)),
                    capacity = EventCapacity(total = 30, current = 7),
                    participantCount = 7,
                    imageUrl = "https://assets.example/1.jpg",
                    // 開いてはいけない URL は除き、ファイル名は元の位置で対応させる
                    attachments = listOf(
                        EventAttachment("案内.pdf", "https://assets.example/x/1.pdf"),
                        EventAttachment("3.pdf", "https://assets.example/x/3.pdf"),
                    ),
                    externalUrl = "https://example.com/apply",
                ),
            ),
            fetchDetail(),
        )
        assertEquals(listOf("https://api.example/api/v1/events/e1"), requestedUrls)
    }

    @Test
    fun `省略された項目や使えない値は、無しとして扱う`() {
        respond(
            200,
            """
            {"id": "e1", "title": "最小", "eventDate": "2026-07-01T10:00:00Z", "capacity": 0, "participantCount": 4,
             "externalUrl": "", "imageUrls": [], "applicationDeadline": null, "profile": {"id": "p1", "displayName": ""}}
            """.trimIndent(),
        )

        val event = assertIs<EventDetailResult.Found>(fetchDetail()).event
        assertNull(event.capacity)
        assertEquals(4, event.participantCount)
        assertNull(event.externalUrl)
        assertNull(event.imageUrl)
        assertNull(event.applicationDeadline)
        assertNull(event.endDate)
        assertEquals(EventHost("p1", displayName = null, avatarUrl = null), event.host)
        assertEquals(emptyList(), event.items + event.costs + event.attachments + event.tags)
    }

    @Test
    fun `詳細の404は見つからない、410とcancelledAtは取りやめ済み`() {
        respond(404, """{"error": {"code": "not_found"}}""")
        assertEquals(EventDetailResult.NotFound, fetchDetail())

        // 本文は読まない
        respond(410, "not json")
        assertEquals(EventDetailResult.Cancelled, fetchDetail())

        respond(
            200,
            """
            {"id": "e1", "title": "t", "eventDate": "2026-07-01T10:00:00Z", "cancelledAt": "2026-06-01T00:00:00Z"}
            """.trimIndent(),
        )
        assertEquals(EventDetailResult.Cancelled, fetchDetail())
    }

    @Test
    fun `レポートの404は未投稿、410は取りやめ済み`() {
        respond(404, """{"error": {"code": "not_found"}}""")
        assertEquals(EventReportResult.NotPosted, fetchReport())
        respond(410, "{}")
        assertEquals(EventReportResult.EventCancelled, fetchReport())
        assertEquals("https://api.example/api/v1/events/e1/report", requestedUrls.last())
    }

    @Test
    fun `レポートの応答をドメインのモデルに変える`() {
        respond(
            200,
            """
            {"id": "r1", "eventId": "e1", "content": "138匹\nでした。", "createdAt": "2026-06-26T03:08:24Z",
             "externalUrls": ["ftp://example.com/a", "https://example.com/report"],
             "imageUrls": ["https://assets.example/1.jpg", "https://assets.example/2.jpg"],
             "pdfUrls": ["https://assets.example/r.pdf"], "pdfFilenames": ["記録.pdf"]}
            """.trimIndent(),
        )

        assertEquals(
            EventReportResult.Found(
                EventReport(
                    content = "138匹\nでした。",
                    createdAt = Instant.parse("2026-06-26T03:08:24Z"),
                    imageUrls = listOf("https://assets.example/1.jpg", "https://assets.example/2.jpg"),
                    attachments = listOf(EventAttachment("記録.pdf", "https://assets.example/r.pdf")),
                    externalUrl = "https://example.com/report",
                ),
            ),
            fetchReport(),
        )
    }

    @Test
    fun `そのほかの失敗は理由に分け、本文を例外に残さない`() {
        fun failureOf(block: () -> Any): EventFetchException = assertFailsWith<EventFetchException> { block() }

        respond(429, """{"secret": "本文"}""")
        assertEquals(EventFetchError.RATE_LIMITED, failureOf { fetchDetail() }.error)
        respond(500, """{"secret": "本文"}""")
        val server = failureOf { fetchReport() }
        assertEquals(EventFetchError.SERVER, server.error)
        assertNull(server.cause)
        assertFalse(server.message.orEmpty().contains("本文"))
        respond(200, """{"id": "e1", "title": "日時なし"}""")
        assertEquals(EventFetchError.SERVER, failureOf { fetchDetail() }.error)
        failure = IOException("offline")
        assertEquals(EventFetchError.NETWORK, failureOf { fetchDetail() }.error)
    }

    @Test
    fun `IDは1つの区切りとして送る`() {
        respond(404, "{}")
        fetchDetail("a/b?c")
        assertEquals("https://api.example/api/v1/events/a%2Fb%3Fc", requestedUrls.single())
    }
}
