package org.natuportal.natueve.ui.eventlist

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.ConditionFilterLabel
import org.natuportal.natueve.domain.event.EventDisplayStatus
import org.natuportal.natueve.domain.event.EventFetchError
import org.natuportal.natueve.domain.event.EventSort
import org.natuportal.natueve.domain.event.EventStatusFilter
import org.natuportal.natueve.domain.region.RegionFilterLabel

// ドメインの値を画面の文言に変える（文言は strings.xml に置く）

@Composable
internal fun RegionFilterLabel.text(): String = when (this) {
    RegionFilterLabel.None -> stringResource(R.string.event_list_region)
    is RegionFilterLabel.Single -> stringResource(R.string.event_list_region_single, name)
    is RegionFilterLabel.Count -> stringResource(R.string.event_list_region_count, count)
}

@Composable
internal fun ConditionFilterLabel.text(): String = when (this) {
    ConditionFilterLabel.None -> stringResource(R.string.event_list_condition)
    is ConditionFilterLabel.SingleTag -> stringResource(R.string.event_list_condition_single, name)
    is ConditionFilterLabel.SingleStatus -> stringResource(R.string.event_list_condition_single, status.text())
    is ConditionFilterLabel.Count -> stringResource(R.string.event_list_condition_count, count)
}

@Composable
internal fun EventSort.text(): String = when (this) {
    EventSort.EVENT_DATE -> stringResource(R.string.event_list_sort_event_date)
    EventSort.CREATED_AT -> stringResource(R.string.event_list_sort_created_at)
}

@Composable
internal fun EventStatusFilter.text(): String = when (this) {
    EventStatusFilter.UPCOMING -> stringResource(R.string.filter_status_upcoming)
    EventStatusFilter.ONGOING -> stringResource(R.string.filter_status_ongoing)
    EventStatusFilter.ENDED -> stringResource(R.string.filter_status_ended)
}

@Composable
internal fun EventDisplayStatus.text(): String = when (this) {
    EventDisplayStatus.OPEN -> stringResource(R.string.event_status_open)
    EventDisplayStatus.FEW_LEFT -> stringResource(R.string.event_status_few_left)
    EventDisplayStatus.ENDED_REGISTRATION -> stringResource(R.string.event_status_ended_registration)
    EventDisplayStatus.ONGOING -> stringResource(R.string.event_status_ongoing)
    EventDisplayStatus.CLOSED -> stringResource(R.string.event_status_closed)
}

@Composable
internal fun EventFetchError.text(): String = when (this) {
    EventFetchError.NETWORK -> stringResource(R.string.event_list_error_network)
    EventFetchError.RATE_LIMITED -> stringResource(R.string.event_list_error_rate_limited)
    EventFetchError.SERVER -> stringResource(R.string.event_list_error_server)
}

/** カードの日付（例: 7/1）。 */
internal fun LocalDate.monthDayText(): String = "${month.number}/$day"

/** カードの曜日（例: （水））。 */
@Composable
internal fun LocalDate.weekdayText(): String {
    val weekdays = stringArrayResource(R.array.weekdays_short)
    return stringResource(R.string.event_card_weekday, weekdays[dayOfWeek.isoDayNumber - 1])
}

/** 入力欄の placeholder。文字が大きいときも 1 行に収め、はみ出す分は「…」にする。 */
@Composable
internal fun SingleLinePlaceholder(text: String, modifier: Modifier = Modifier) {
    Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier)
}
