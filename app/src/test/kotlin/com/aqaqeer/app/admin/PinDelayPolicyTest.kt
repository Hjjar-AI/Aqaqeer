package com.aqaqeer.app.admin

import org.junit.Assert.assertEquals
import org.junit.Test

class PinDelayPolicyTest {
    @Test fun missingBootIdentityRearmsOncePerProcessAndRetainsFailures() {
        val saved = PinDelay("pharmacy", failures = 3, boot = -1, retryAtElapsed = 9_000,
            bootSession = "boot:12345678-abcd-abcd-abcd-123456789abc")
        val firstProcess = legacyPinBootSession(null) { "process:first" }
        assertEquals("process:first", firstProcess)
        val first = reconcilePinDelay(saved, "pharmacy", 0, -1, firstProcess, 20_000)
        assertEquals(saved.copy(retryAtElapsed = 28_000, bootSession = firstProcess), first)
        assertEquals(first, reconcilePinDelay(first, "pharmacy", 0, -1, firstProcess, 21_000))

        val secondProcess = legacyPinBootSession(null) { "process:second" }
        val second = reconcilePinDelay(first, "pharmacy", 0, -1, secondProcess, 22_000)
        assertEquals(saved.copy(retryAtElapsed = 30_000, bootSession = secondProcess), second)
        assertEquals(second, reconcilePinDelay(second, "pharmacy", 0, -1, secondProcess, 23_000))
    }
}
