package org.natuportal.natueve.ui.eventdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.natuportal.natueve.R
import org.natuportal.natueve.domain.event.ApplyButtonState
import org.natuportal.natueve.domain.event.EventCost
import org.natuportal.natueve.domain.event.EventFetchError
import org.natuportal.natueve.domain.event.toEventLocalDateTime
import java.text.NumberFormat
import java.util.Locale
import kotlin.time.Instant

// ドメインの値を画面の文言に変える（文言は strings.xml に置く）

/** 日本時間の日時（例: 2026年8月10日 09:00）。無いときは「—」。 */
@Composable
internal fun Instant?.dateTimeText(): String {
    val dateTime = this?.toEventLocalDateTime() ?: return stringResource(R.string.event_detail_unknown)
    val time = "${dateTime.hour.twoDigits()}:${dateTime.minute.twoDigits()}"
    return stringResource(R.string.event_detail_date_time, dateTime.date.text(), time)
}

@Composable
internal fun LocalDate.text(): String = stringResource(R.string.event_detail_date, year, month.number, day)

private fun Int.twoDigits(): String = toString().padStart(2, '0')

/** 参加費 1 件（例: 大人：1,000円）。0 円は「無料」、区分が無ければ金額だけにする（Web と同じ）。 */
@Composable
internal fun EventCost.text(): String {
    val amount = if (yen == 0) {
        stringResource(R.string.event_detail_free)
    } else {
        stringResource(R.string.event_detail_yen, NumberFormat.getIntegerInstance(Locale.JAPAN).format(yen))
    }
    return if (category.isEmpty()) {
        amount
    } else {
        stringResource(R.string.event_detail_cost_with_category, category, amount)
    }
}

/** 参加費。複数あるときは 1 行ずつ。 */
@Composable
internal fun List<EventCost>.text(): String =
    if (isEmpty()) stringResource(R.string.event_detail_free) else map { it.text() }.joinToString("\n")

@Composable
internal fun ApplyButtonState.text(): String = when (this) {
    ApplyButtonState.APPLY -> stringResource(R.string.apply_button)
    ApplyButtonState.APPLY_EXTERNAL -> stringResource(R.string.apply_button_external)
    ApplyButtonState.FULL -> stringResource(R.string.apply_button_full)
    ApplyButtonState.CLOSED -> stringResource(R.string.apply_button_closed)
}

/** 失敗の見出しの下に出す、理由と次にすること。 */
@Composable
internal fun EventFetchError.reasonText(): String = when (this) {
    EventFetchError.NETWORK -> stringResource(R.string.fetch_error_network)
    EventFetchError.RATE_LIMITED -> stringResource(R.string.fetch_error_rate_limited)
    EventFetchError.SERVER -> stringResource(R.string.event_detail_error_server)
}
