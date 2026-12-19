package com.christech.airtouch.interaction

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp

/**
 * Lightweight 1€ (One-Euro) adaptive low-pass filter.
 * Reduces jitter when the finger is still while keeping fast movements responsive.
 */
class OneEuroFilter(
    private val minCutoff: Float = 1.2f,
    private val beta: Float = 0.015f,
    private val dCutoff: Float = 1.0f
) {
    private var prevValue: Float? = null
    private var prevDerivative: Float = 0f
    private var prevTimestampMs: Long = 0L

    fun filter(value: Float, timestampMs: Long = System.currentTimeMillis()): Float {
        val prev = prevValue
        if (prev == null) {
            prevValue = value
            prevTimestampMs = timestampMs
            return value
        }

        val dtSec = ((timestampMs - prevTimestampMs).coerceAtLeast(1L)) / 1000f
        prevTimestampMs = timestampMs

        val rawDerivative = (value - prev) / dtSec
        val alphaD = alpha(dtSec, dCutoff)
        val smoothedDerivative = alphaD * rawDerivative + (1f - alphaD) * prevDerivative
        prevDerivative = smoothedDerivative

        val cutoff = minCutoff + beta * abs(smoothedDerivative)
        val alphaV = alpha(dtSec, cutoff)
        val filtered = alphaV * value + (1f - alphaV) * prev
        prevValue = filtered
        return filtered
    }

    fun reset() {
        prevValue = null
        prevDerivative = 0f
        prevTimestampMs = 0L
    }

    private fun alpha(dtSec: Float, cutoff: Float): Float {
        val tau = 1f / (2f * PI.toFloat() * cutoff.coerceAtLeast(0.01f))
        return 1f / (1f + tau / dtSec)
    }
}
