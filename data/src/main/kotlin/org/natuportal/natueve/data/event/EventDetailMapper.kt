package org.natuportal.natueve.data.event

import org.natuportal.natueve.data.api.model.EventResponse
import org.natuportal.natueve.data.api.model.ProfileSummary
import org.natuportal.natueve.data.api.model.ReportResponse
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
import org.natuportal.natueve.domain.resolveSafeWebUrl

/**
 * 詳細 API の応答をドメインの結果に変える。
 * 200 で cancelledAt が入っているときも、410 と同じく取りやめ済みにする（Web と同じ）。
 */
internal fun EventResponse.toDomain(): EventDetailResult =
    if (cancelledAt != null) EventDetailResult.Cancelled else EventDetailResult.Found(toEventDetail())

// ID・タイトル・開催日時が無いか、日時を読めないものは表示できないので、応答を読めなかった扱いにする。
// 座標や場所の文字列は加工しない（API の責務）
private fun EventResponse.toEventDetail(): EventDetail {
    val id = id?.takeIf { it.isNotBlank() }
    val title = title
    val eventDate = eventDate.toInstantOrNull()
    if (id == null || title == null || eventDate == null) throw EventFetchException(EventFetchError.SERVER)
    val participantCount = participantCount ?: 0
    return EventDetail(
        id = id,
        title = title,
        description = description.orEmpty(),
        location = location.orEmpty(),
        eventDate = eventDate,
        endDate = endDate.toInstantOrNull(),
        applicationDeadline = applicationDeadline.toInstantOrNull(),
        host = profile?.toDomain(),
        tags = tags.orEmpty().mapNotNull { it.toDomainOrNull() },
        costs = costs.orEmpty().map { EventCost(category = it.category.orEmpty().trim(), yen = it.cost ?: 0) },
        items = items.orEmpty().map { EventItem(name = it.item.orEmpty(), isRequired = it.isRequired ?: false) },
        capacity = EventCapacity.of(total = capacity, current = participantCount),
        participantCount = participantCount,
        imageUrl = imageUrls.toSafeUrls().firstOrNull(),
        attachments = toAttachments(urls = pdfUrls, filenames = pdfFilenames),
        externalUrl = resolveSafeWebUrl(externalUrl),
    )
}

/** レポート API の応答をドメインのモデルに変える。 */
internal fun ReportResponse.toDomain(): EventReport = EventReport(
    content = content.orEmpty(),
    createdAt = createdAt.toInstantOrNull(),
    imageUrls = imageUrls.toSafeUrls(),
    attachments = toAttachments(urls = pdfUrls, filenames = pdfFilenames),
    externalUrl = externalUrls.toSafeUrls().firstOrNull(),
)

private fun ProfileSummary.toDomain(): EventHost = EventHost(
    profileId = id.orEmpty(),
    displayName = displayName?.takeIf { it.isNotBlank() },
    avatarUrl = avatarUrl?.takeIf { it.isNotBlank() },
)

private fun List<String>?.toSafeUrls(): List<String> = orEmpty().mapNotNull { resolveSafeWebUrl(it) }

// ファイル名は URL と同じ位置に入っている。空なら URL の末尾を名前にする（Web と同じ）
private fun toAttachments(urls: List<String>?, filenames: List<String>?): List<EventAttachment> =
    urls.orEmpty().mapIndexedNotNull { index, source ->
        resolveSafeWebUrl(source)?.let { url ->
            val filename = filenames?.getOrNull(index)?.takeIf { it.isNotBlank() }
            EventAttachment(name = filename ?: url.substringAfterLast('/').ifEmpty { url }, url = url)
        }
    }
