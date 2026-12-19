package com.christech.airtouch.interaction

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OneEuroFilterTest {

    @Test
    fun `smooths small jitter while tracking large movements`() {
        val filter = OneEuroFilter(minCutoff = 1.0f, beta = 0.02f)
        val first = filter.filter(100f, 1000L)
        assertEquals(100f, first, 0.01f)

        // Small jitter should be heavily damped
        val jitter = filter.filter(102f, 1066L)
        assertTrue(jitter < 101.5f)

        // Large movement should respond quickly
        val fastMove = filter.filter(500f, 1132L)
        assertTrue(fastMove > 250f)
    }
}
