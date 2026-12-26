package org.natuportal.natueve.data.event

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import io.ktor.http.appendPathSegments
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import org.natuportal.natueve.data.api.model.EventListResponse
import org.natuportal.natueve.data.api.model.EventResponse
import org.natuportal.natueve.data.api.model.ReportResponse
import org.natuportal.natueve.data.api.model.TagListResponse
import org.natuportal.natueve.domain.event.EventDetailResult
import org.natuportal.natueve.domain.event.EventFetchError
import org.natuportal.natueve.domain.event.EventFetchException
import org.natuportal.natueve.domain.event.EventListQuery
import org.natuportal.natueve.domain.event.EventPage
import org.natuportal.natueve.domain.event.EventReportResult
import org.natuportal.natueve.domain.event.EventRepository
import org.natuportal.natueve.domain.event.Tag
import java.io.IOException

/**
 * NatuEve_API のイベントの API（ログイン不要）を呼ぶ。
 * 応答の本文や座標はログに出さない。端末にも保存しない（キャッシュも持たない）。
 */
class KtorEventRepository(private val client: HttpClient) : EventRepository {
    override suspend fun fetchEvents(query: EventListQuery, offset: Int, limit: Int): EventPage = request {
        client.get(EVENTS_PATH) {
            expectSuccess = true
            url {
                eventListParameters(query, offset, limit).forEach { (name, value) ->
                    parameters.append(name, value)
                }
            }
        }.body<EventListResponse>().toDomain()
    }

    override suspend fun fetchTags(): List<Tag> = request {
        client.get(TAGS_PATH) {
            expectSuccess = true
        }.body<TagListResponse>().toDomain()
    }

    override suspend fun fetchEventDetail(eventId: String): EventDetailResult = request {
        requestEvent(notFound = EventDetailResult.NotFound, gone = EventDetailResult.Cancelled) {
            client.get(EVENTS_PATH) {
                expectSuccess = true
                url.appendPathSegments(listOf(eventId), encodeSlash = true)
            }.body<EventResponse>().toDomain()
        }
    }

    override suspend fun fetchEventReport(eventId: String): EventReportResult = request {
        requestEvent(notFound = EventReportResult.NotPosted, gone = EventReportResult.EventCancelled) {
            client.get(EVENTS_PATH) {
                expectSuccess = true
                url.appendPathSegments(listOf(eventId, "report"), encodeSlash = true)
            }.body<ReportResponse>().let { EventReportResult.Found(it.toDomain()) }
        }
    }

    // 404 と 410 は失敗ではなく結果として返す。判定はステータスだけで行い、本文は読まない（Web と同じ）
    private suspend fun <T> requestEvent(notFound: T, gone: T, block: suspend () -> T): T = try {
        block()
    } catch (e: ClientRequestException) {
        when (e.response.status) {
            HttpStatusCode.NotFound -> notFound
            HttpStatusCode.Gone -> gone
            else -> throw e
        }
    }

    // 失敗をドメインの例外に変える。理由だけを持ち、応答の本文は持たない。
    // ResponseException と SerializationException はメッセージに応答の本文の一部が入ることがあるため、
    // cause に付けない（本文には座標が含まれうる）
    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private suspend fun <T> request(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: EventFetchException) {
        throw e
    } catch (e: ResponseException) {
        val error = if (e.response.status == HttpStatusCode.TooManyRequests) {
            EventFetchError.RATE_LIMITED
        } else {
            EventFetchError.SERVER
        }
        throw EventFetchException(error)
    } catch (e: SerializationException) {
        throw EventFetchException(EventFetchError.SERVER)
    } catch (e: IOException) {
        throw EventFetchException(EventFetchError.NETWORK, e)
    } catch (e: Exception) {
        throw EventFetchException(EventFetchError.SERVER)
    }

    private companion object {
        const val EVENTS_PATH = "/api/v1/events"
        const val TAGS_PATH = "/api/v1/tags"
    }
}
