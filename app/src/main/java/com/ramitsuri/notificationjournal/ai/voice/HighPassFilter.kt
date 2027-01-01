package com.ramitsuri.notificationjournal.ai.voice

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 2nd-order Butterworth high-pass biquad filter (Direct Form II Transposed)
 * for removing DC offset and low-frequency wind rumble from 16-bit little-endian PCM audio.
 */
class HighPassFilter(
    sampleRateHz: Int,
    cutoffHz: Double = DEFAULT_CUTOFF_HZ,
) {
    private val b0: Double
    private val b1: Double
    private val b2: Double
    private val a1: Double
    private val a2: Double

    private var z1 = 0.0
    private var z2 = 0.0

    init {
        require(sampleRateHz > 0) { "sampleRateHz must be positive: $sampleRateHz" }
        require(cutoffHz > 0.0 && cutoffHz < sampleRateHz / 2.0) {
            "cutoffHz must be in (0, ${sampleRateHz / 2.0}): $cutoffHz"
        }

        val omega0 = 2.0 * PI * cutoffHz / sampleRateHz
        val cosOmega0 = cos(omega0)
        val sinOmega0 = sin(omega0)
        val q = sqrt(0.5)
        val alpha = sinOmega0 / (2.0 * q)
        val a0 = 1.0 + alpha

        b0 = ((1.0 + cosOmega0) / 2.0) / a0
        b1 = (-(1.0 + cosOmega0)) / a0
        b2 = ((1.0 + cosOmega0) / 2.0) / a0
        a1 = (-2.0 * cosOmega0) / a0
        a2 = (1.0 - alpha) / a0
    }

    fun processPcm16Le(
        buffer: ByteArray,
        bytesRead: Int,
    ) {
        val sampleCount = bytesRead / 2
        for (i in 0 until sampleCount) {
            val byteIndex = i * 2
            val low = buffer[byteIndex].toInt() and 0xFF
            val high = buffer[byteIndex + 1].toInt()
            val x = ((high shl 8) or low).toDouble()

            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y

            val out = y.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[byteIndex] = (out and 0xFF).toByte()
            buffer[byteIndex + 1] = ((out shr 8) and 0xFF).toByte()
        }
    }

    companion object {
        const val DEFAULT_CUTOFF_HZ = 90.0
    }
}
