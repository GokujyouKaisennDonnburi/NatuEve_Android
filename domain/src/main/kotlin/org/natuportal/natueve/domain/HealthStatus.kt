package org.natuportal.natueve.domain

import kotlinx.datetime.LocalDateTime

data class HealthStatus(
    val ok: Boolean,
    val checkedAt: LocalDateTime,
)
