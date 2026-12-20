package org.natuportal.natueve.domain

interface HealthRepository {
    suspend fun fetchHealth(): HealthStatus
}
