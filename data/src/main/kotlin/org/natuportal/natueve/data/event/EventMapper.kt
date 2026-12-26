package org.natuportal.natueve.data.event

import org.natuportal.natueve.data.api.model.EventListResponse
import org.natuportal.natueve.data.api.model.TagListResponse
import org.natuportal.natueve.data.api.model.TagResponse
import org.natuportal.natueve.domain.event.EventHost
import org.natuportal.natueve.domain.event.EventListQuery
import org.natuportal.natueve.domain.event.EventPage
import org.natuportal.natueve.domain.event.EventSummary
import org.natuportal.natueve.domain.event.Tag
import kotlin.time.Instant
import org.natuportal.natueve.data.api.model.EventSummary as ApiEventSummary

/**
 * 一覧 API のクエリパラメータを作る。q / tagId / status / location は繰り返して指定する。
 * 空の条件は送らない。hasReport は true のときだけ送る（false は API が 400 を返す）。
 */
internal fun eventListParameters(query: EventListQuery, offset: Int, limit: Int): List<Pair<String, String>> =
    buildList {
        query.keywords.forEach { add("q" to it) }
        query.tagIds.forEach { add("tagId" to it) }
        query.statuses.forEach { add("status" to it.apiValue) }
        query.locations.forEach { add("location" to it) }
        if (query.hasReport) add("hasReport" to "true")
        add("sort" to query.sort.apiSort)
        add("order" to query.sort.apiOrder)
        add("limit" to limit.toString())
        add("offset" to offset.toString())
    }

/** 一覧 API の応答をドメインのモデルに変える。 */
internal fun EventListResponse.toDomain(): EventPage {
    val items = events.orEmpty()
    return EventPage(
        events = items.mapNotNull { it.toDomainOrNull() },
        totalCount = totalCount ?: items.size,
        fetchedCount = items.size,
    )
}

/**
 * 1 件を変換する。ID・タイトル・開催日時が無いか、日時を読めないものは表示できないので null にする。
 * 座標や場所の文字列は加工しない（API の責務）。
 */
internal fun ApiEventSummary.toDomainOrNull(): EventSummary? {
    val id = id?.takeIf { it.isNotBlank() }
    val title = title
    val eventDate = eventDate.toInstantOrNull()
    if (id == null || title == null || eventDate == null) return null
    return EventSummary(
        id = id,
        title = title,
        location = location.orEmpty(),
        eventDate = eventDate,
        endDate = endDate.toInstantOrNull(),
        applicationDeadline = applicationDeadline.toInstantOrNull(),
        host = EventHost(
            profileId = profileId ?: profile?.id.orEmpty(),
            displayName = profile?.displayName?.takeIf { it.isNotBlank() },
            avatarUrl = profile?.avatarUrl?.takeIf { it.isNotBlank() },
        ),
        tags = tags.orEmpty().mapNotNull { it.toDomainOrNull() },
        thumbnailUrl = thumbnailUrl?.takeIf { it.isNotBlank() },
        hasReport = hasReport ?: false,
        isCancelled = cancelledAt != null,
    )
}

/** タグ一覧 API の応答をドメインのモデルに変える。 */
internal fun TagListResponse.toDomain(): List<Tag> = tags.orEmpty().mapNotNull { it.toDomainOrNull() }

internal fun TagResponse.toDomainOrNull(): Tag? =
    id?.takeIf { it.isNotBlank() }?.let { Tag(id = it, name = name.orEmpty()) }

internal fun String?.toInstantOrNull(): Instant? =
    this?.takeIf { it.isNotBlank() }?.let { runCatching { Instant.parse(it) }.getOrNull() }
