package org.natuportal.natueve.ui.eventdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.natuportal.natueve.domain.event.ApplyButtonState
import org.natuportal.natueve.domain.event.EventAttachment
import org.natuportal.natueve.domain.event.EventCapacity
import org.natuportal.natueve.domain.event.EventCost
import org.natuportal.natueve.domain.event.EventDetail
import org.natuportal.natueve.domain.event.EventDetailTab
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.domain.event.EventHost
import org.natuportal.natueve.domain.event.EventItem
import org.natuportal.natueve.domain.event.Tag
import org.natuportal.natueve.ui.theme.NatuEveTheme
import kotlin.time.Instant

// 状態ごとの Preview

private object PreviewActions : EventDetailActions {
    override fun onTabSelect(tab: EventDetailTab) = Unit
    override fun onRetry() = Unit
    override fun onReportRetry() = Unit
    override fun onResume() = Unit
}

private val previewEvent = EventDetail(
    id = "1",
    title = "サクラ観察会",
    description = "桜を観察します。\n雨のときは中止です。",
    location = "東京都新宿御苑",
    eventDate = Instant.parse("2026-07-01T01:00:00Z"),
    endDate = Instant.parse("2026-07-01T03:00:00Z"),
    applicationDeadline = null,
    host = EventHost(profileId = "p", displayName = "なちゅいべ太郎", avatarUrl = null),
    tags = listOf(Tag("1", "植物"), Tag("2", "初心者歓迎")),
    costs = listOf(EventCost("大人", yen = 1000), EventCost("子ども", yen = 0)),
    items = listOf(EventItem("飲み物", isRequired = true), EventItem("双眼鏡", isRequired = false)),
    capacity = EventCapacity(total = 30, current = 30),
    participantCount = 30,
    imageUrl = null,
    attachments = listOf(EventAttachment("案内.pdf", "https://example.com/a.pdf")),
    externalUrl = null,
)

@Composable
private fun PreviewScreen(content: EventDetailContent, selectedTab: EventDetailTab = EventDetailTab.DETAIL) {
    NatuEveTheme {
        EventDetailScreen(
            uiState = EventDetailUiState(content = content, selectedTab = selectedTab),
            actions = PreviewActions,
            onBack = {},
        )
    }
}

@Preview(heightDp = 1500)
@Composable
private fun EventDetailFullPreview() = PreviewScreen(
    EventDetailContent.Loaded(
        event = previewEvent,
        status = EventDisplayStatus.OPEN,
        applyButton = ApplyButtonState.FULL,
        applyUrl = null,
        hostUrl = "https://example.com/users/p",
        report = ReportUiState.NotPosted,
    ),
)

@Preview
@Composable
private fun EventDetailExternalPreview() = PreviewScreen(
    content = EventDetailContent.Loaded(
        event = previewEvent.copy(externalUrl = "https://example.com"),
        status = EventDisplayStatus.OPEN,
        applyButton = ApplyButtonState.APPLY_EXTERNAL,
        applyUrl = "https://example.com",
        hostUrl = null,
        report = ReportUiState.NotPosted,
    ),
    selectedTab = EventDetailTab.REPORT,
)

@Preview
@Composable
private fun EventDetailCancelledPreview() = PreviewScreen(EventDetailContent.Cancelled)
