package com.financetrack

import com.financetrack.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun `semantic ordering handles the current release history`() {
        assertTrue(UpdateChecker.compareVersions("1.2.1", "1.2.0") > 0)
        assertTrue(UpdateChecker.compareVersions("1.1.0", "1.0") > 0)
        assertTrue(UpdateChecker.compareVersions("1.0", "1.1.0") < 0)
        assertEquals(0, UpdateChecker.compareVersions("1.2.1", "1.2.1"))
        assertEquals(0, UpdateChecker.compareVersions("1.2", "1.2.0"))
        assertTrue(UpdateChecker.compareVersions("1.10.0", "1.9.9") > 0)
    }
}
