package com.arupakaman.kohi.services

import com.arupakaman.kohi.services.ScreenTimeout.NEVER
import com.arupakaman.kohi.services.ScreenTimeout.toRemember
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenTimeoutTest {

    @Test
    fun `remembers the current timeout when turned on`() {
        assertEquals(30_000, toRemember(current = 30_000, wasOn = false, remembered = 0))
    }

    @Test
    fun `keeps the timeout of the user when the service is restarted`() {
        assertEquals(30_000, toRemember(current = NEVER, wasOn = true, remembered = 30_000))
    }

    @Test
    fun `a timeout changed while on replaces the remembered one`() {
        assertEquals(120_000, toRemember(current = 120_000, wasOn = true, remembered = 30_000))
    }

    @Test
    fun `respects a user who had already chosen never`() {
        assertEquals(NEVER, toRemember(current = NEVER, wasOn = false, remembered = 30_000))
    }

}
