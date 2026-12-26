package org.natuportal.natueve.domain.event

import kotlin.time.Instant

internal fun testEvent(
    id: String = "event-1",
    eventDate: String = "2026-07-01T10:00:00Z",
    endDate: String? = null,
    applicationDeadline: String? = null,
    isCancelled: Boolean = false,
): EventSummary = EventSummary(
    id = id,
    title = "サクラ観察会",
    location = "東京都新宿御苑",
    eventDate = Instant.parse(eventDate),
    endDate = endDate?.let(Instant::parse),
    applicationDeadline = applicationDeadline?.let(Instant::parse),
    host = EventHost(profileId = "profile-1", displayName = "なちゅいべ太郎", avatarUrl = null),
    tags = emptyList(),
    thumbnailUrl = null,
    hasReport = false,
    isCancelled = isCancelled,
)

internal fun testEventDetail(
    eventDate: String = "2026-07-01T10:00:00Z",
    endDate: String? = null,
    applicationDeadline: String? = null,
    capacity: EventCapacity? = null,
    externalUrl: String? = null,
): EventDetail = EventDetail(
    id = "event-1",
    title = "サクラ観察会",
    description = "桜を観察します。",
    location = "東京都新宿御苑",
    eventDate = Instant.parse(eventDate),
    endDate = endDate?.let(Instant::parse),
    applicationDeadline = applicationDeadline?.let(Instant::parse),
    host = null,
    tags = emptyList(),
    costs = emptyList(),
    items = emptyList(),
    capacity = capacity,
    participantCount = capacity?.current ?: 0,
    imageUrl = null,
    attachments = emptyList(),
    externalUrl = externalUrl,
)
