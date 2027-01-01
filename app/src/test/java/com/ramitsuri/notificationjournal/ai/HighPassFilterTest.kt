package com.ramitsuri.notificationjournal.ai

import com.ramitsuri.notificationjournal.ai.voice.HighPassFilter
import com.ramitsuri.notificationjournal.ai.voice.PcmAudioRecorder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class HighPassFilterTest {
    @Test
    fun silenceRemainsSilent() {
        val filter = HighPassFilter(sampleRateHz = 16000)
        val buffer = ByteArray(2048)

        filter.processPcm16Le(buffer, buffer.size)

        assertEquals(0f, PcmAudioRecorder.calculateRms(buffer, buffer.size), 0.0001f)
    }

    @Test
    fun removesDcOffset() {
        val filter = HighPassFilter(sampleRateHz = 16000)
        val totalSamples = 16000 // 1 second
        val samples = ShortArray(totalSamples) { 8000 }
        val buffer = toPcm16Le(samples)

        filter.processPcm16Le(buffer, buffer.size)

        val tailRms = rmsOfRange(buffer, startSample = totalSamples - 1600, sampleCount = 1600)
        assertTrue("Expected DC offset tail RMS near 0, was $tailRms", tailRms < 0.005f)
    }

    @Test
    fun attenuatesLowFrequencyWindRumble() {
        val filter = HighPassFilter(sampleRateHz = 16000)
        val samples = sineWave(sampleRateHz = 16000, frequencyHz = 30.0, durationSeconds = 1.0, amplitude = 10000.0)
        val buffer = toPcm16Le(samples)
        val inputRms = rmsOfRange(buffer, startSample = 8000, sampleCount = 8000)

        filter.processPcm16Le(buffer, buffer.size)

        val outputRms = rmsOfRange(buffer, startSample = 8000, sampleCount = 8000)
        val ratio = outputRms / inputRms
        assertTrue("Expected 30Hz attenuation ratio < 0.12 (>-18dB), was $ratio", ratio < 0.12f)
    }

    @Test
    fun cutoffFrequencyIsMinus3dB() {
        val sampleRate = 16000
        val filter = HighPassFilter(sampleRateHz = sampleRate, cutoffHz = 90.0)
        val samples =
            sineWave(
                sampleRateHz = sampleRate,
                frequencyHz = 90.0,
                durationSeconds = 1.0,
                amplitude = 10000.0,
            )
        val buffer = toPcm16Le(samples)
        val inputRms = rmsOfRange(buffer, startSample = 8000, sampleCount = 8000)

        filter.processPcm16Le(buffer, buffer.size)

        val outputRms = rmsOfRange(buffer, startSample = 8000, sampleCount = 8000)
        val ratio = outputRms / inputRms
        assertEquals(0.707f, ratio, 0.03f)
    }

    @Test
    fun preservesSpeechFrequencies() {
        val sampleRate = 16000
        for (freq in listOf(300.0, 1000.0, 3000.0)) {
            val filter = HighPassFilter(sampleRateHz = sampleRate)
            val samples =
                sineWave(
                    sampleRateHz = sampleRate,
                    frequencyHz = freq,
                    durationSeconds = 0.5,
                    amplitude = 10000.0,
                )
            val buffer = toPcm16Le(samples)
            val inputRms = rmsOfRange(buffer, startSample = 4000, sampleCount = 4000)

            filter.processPcm16Le(buffer, buffer.size)

            val outputRms = rmsOfRange(buffer, startSample = 4000, sampleCount = 4000)
            val ratio = outputRms / inputRms
            assertTrue("Expected ${freq}Hz ratio > 0.98, was $ratio", ratio > 0.98f)
        }
    }

    @Test
    fun maintains90HzCutoffAt8kHzBluetoothScoSampleRate() {
        val sampleRate = 8000
        val filter = HighPassFilter(sampleRateHz = sampleRate, cutoffHz = 90.0)
        val samples =
            sineWave(
                sampleRateHz = sampleRate,
                frequencyHz = 90.0,
                durationSeconds = 1.0,
                amplitude = 10000.0,
            )
        val buffer = toPcm16Le(samples)
        val inputRms = rmsOfRange(buffer, startSample = 4000, sampleCount = 4000)

        filter.processPcm16Le(buffer, buffer.size)

        val outputRms = rmsOfRange(buffer, startSample = 4000, sampleCount = 4000)
        val ratio = outputRms / inputRms
        assertEquals(0.707f, ratio, 0.03f)
    }

    @Test
    fun clampsWithoutWrapAroundOverflow() {
        val filter = HighPassFilter(sampleRateHz = 16000)
        val samples = ShortArray(16) { i -> if (i % 2 == 0) Short.MAX_VALUE else Short.MIN_VALUE }
        val buffer = toPcm16Le(samples)

        filter.processPcm16Le(buffer, buffer.size)

        val out0 = readSample(buffer, 0)
        val out1 = readSample(buffer, 1)
        assertTrue("Expected positive first sample, was $out0", out0 > 0)
        assertTrue("Expected negative second sample, was $out1", out1 < 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveSampleRate() {
        HighPassFilter(sampleRateHz = 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCutoffAtOrAboveNyquist() {
        HighPassFilter(sampleRateHz = 16000, cutoffHz = 8000.0)
    }

    private fun sineWave(
        sampleRateHz: Int,
        frequencyHz: Double,
        durationSeconds: Double,
        amplitude: Double,
    ): ShortArray {
        val count = (sampleRateHz * durationSeconds).toInt()
        return ShortArray(count) { i ->
            (amplitude * sin(2.0 * PI * frequencyHz * i / sampleRateHz)).toInt().toShort()
        }
    }

    private fun toPcm16Le(samples: ShortArray): ByteArray {
        val bytes = ByteArray(samples.size * 2)
        for (i in samples.indices) {
            val v = samples[i].toInt()
            bytes[i * 2] = (v and 0xFF).toByte()
            bytes[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
        }
        return bytes
    }

    private fun readSample(
        buffer: ByteArray,
        index: Int,
    ): Int {
        val low = buffer[index * 2].toInt() and 0xFF
        val high = buffer[index * 2 + 1].toInt()
        return (high shl 8) or low
    }

    private fun rmsOfRange(
        buffer: ByteArray,
        startSample: Int,
        sampleCount: Int,
    ): Float {
        val slice = buffer.copyOfRange(startSample * 2, (startSample + sampleCount) * 2)
        return PcmAudioRecorder.calculateRms(slice, slice.size)
    }
}
