package org.natuportal.natueve.domain

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HealthStatusTest {
    @Test
    fun `HealthStatus keeps ok flag and timestamp`() = runTest {
        val checkedAt = LocalDateTime(2026, 12, 21, 0, 0)
        val status = HealthStatus(ok = true, checkedAt = checkedAt)

        assertTrue(status.ok)
        assertEquals(checkedAt, status.checkedAt)
    }
}
