package com.animo.hrv

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.PI

/**
 * Calculates HRV metrics from PPI (pulse-to-pulse interval) data.
 * Uses a rolling window approach — feed it PPI samples and it maintains
 * the window internally.
 *
 * v2: extended from RMSSD/SDNN/meanHr to include recovery slope, signal
 * quality, and a respiration-rate estimate from the RSA (respiratory
 * sinus arrhythmia) band. See HRV.md for the science.
 */
class HrvCalculator(
    private val windowSizeMs: Long = 120_000L, // 2-minute window
) {
    data class HrvResult(
        val rmssd: Double,        // root mean square of successive differences (ms)
        val sdnn: Double,         // standard deviation of NN intervals (ms)
        val meanHr: Double,       // mean heart rate (bpm)
        val sampleCount: Int,
        val recoverySlope: Double,  // RMSSD slope (ms / min) over the window
        val respirationRate: Double, // breaths per min, derived from RSA. 0.0 if undetermined
        val signalQuality: Double, // 0.0-1.0 share of usable samples in last 30s
    )

    private data class PpiSample(
        val ppiMs: Int,
        val timestampMs: Long,
        val blocked: Boolean = false,
    )

    private val samples = mutableListOf<PpiSample>()
    private val rmssdHistory = mutableListOf<Pair<Long, Double>>() // (ts, rmssd)
    private val rmssdHistoryMs = 10 * 60_000L // keep last 10 min of RMSSD readings

    fun addSample(ppiMs: Int, timestampMs: Long) {
        samples.add(PpiSample(ppiMs, timestampMs, blocked = false))
        pruneOldSamples(timestampMs)
    }

    /** Adds a sample including its quality flag (motion artifact = blocked). */
    fun addSampleWithQuality(ppiMs: Int, timestampMs: Long, blocked: Boolean) {
        samples.add(PpiSample(ppiMs, timestampMs, blocked))
        pruneOldSamples(timestampMs)
    }

    fun addSamples(ppiValues: List<Int>, timestampMs: Long) {
        // PPI samples arrive in batches — space them out based on their own intervals
        var ts = timestampMs
        for (ppi in ppiValues.reversed()) {
            samples.add(PpiSample(ppi, ts, blocked = false))
            ts -= ppi
        }
        samples.sortBy { it.timestampMs }
        pruneOldSamples(timestampMs)
    }

    fun calculate(): HrvResult? {
        val usable = samples.filter { !it.blocked }
        if (usable.size < 4) return null

        val intervals = usable.map { it.ppiMs.toDouble() }

        // RMSSD: root mean square of successive differences
        val successiveDiffs = intervals.zipWithNext { a, b -> b - a }
        val rmssd = sqrt(successiveDiffs.map { it * it }.average())

        // SDNN: standard deviation of all NN intervals
        val mean = intervals.average()
        val variance = intervals.map { (it - mean) * (it - mean) }.average()
        val sdnn = sqrt(variance)

        // Mean HR from mean PPI
        val meanHr = if (mean > 0) 60_000.0 / mean else 0.0

        // Track RMSSD over time for recovery slope
        val now = usable.last().timestampMs
        rmssdHistory.add(now to rmssd)
        rmssdHistory.removeAll { it.first < now - rmssdHistoryMs }

        val recoverySlope = computeRecoverySlope()
        val respirationRate = estimateRespirationRate(usable)
        val signalQuality = computeSignalQuality(now)

        return HrvResult(
            rmssd = rmssd,
            sdnn = sdnn,
            meanHr = meanHr,
            sampleCount = usable.size,
            recoverySlope = recoverySlope,
            respirationRate = respirationRate,
            signalQuality = signalQuality,
        )
    }

    /**
     * Linear regression slope of RMSSD over the rolling history window,
     * normalized to ms/minute. Positive = recovering, negative = climbing.
     */
    private fun computeRecoverySlope(): Double {
        if (rmssdHistory.size < 4) return 0.0
        val first = rmssdHistory.first().first
        val xs = rmssdHistory.map { (it.first - first) / 60_000.0 } // minutes
        val ys = rmssdHistory.map { it.second }
        val xMean = xs.average()
        val yMean = ys.average()
        var num = 0.0
        var den = 0.0
        for (i in xs.indices) {
            val dx = xs[i] - xMean
            num += dx * (ys[i] - yMean)
            den += dx * dx
        }
        if (den == 0.0) return 0.0
        return num / den
    }

    /**
     * Respiration rate from RSA. Detrend the PPI series, then find the
     * dominant frequency in the 0.1-0.5 Hz band (6-30 bpm) via DFT.
     * Returns breaths per minute, or 0.0 if not enough signal.
     *
     * This is a coarse estimate — usable as a vibe metric, not for clinical
     * use. Needs ~60s of clean data to converge.
     */
    private fun estimateRespirationRate(usable: List<PpiSample>): Double {
        if (usable.size < 30) return 0.0

        val first = usable.first().timestampMs
        val totalSpanMs = usable.last().timestampMs - first
        if (totalSpanMs < 30_000L) return 0.0

        // Resample to a uniform timeline so DFT bins make sense.
        val sampleHz = 4.0
        val nSamples = (totalSpanMs / 1000.0 * sampleHz).toInt().coerceAtMost(512)
        if (nSamples < 16) return 0.0
        val resampled = DoubleArray(nSamples)
        var idx = 0
        for (i in 0 until nSamples) {
            val tMs = first + (i * 1000.0 / sampleHz).toLong()
            while (idx < usable.size - 1 && usable[idx + 1].timestampMs < tMs) idx++
            resampled[i] = usable[idx].ppiMs.toDouble()
        }

        // Detrend (subtract mean)
        val mean = resampled.average()
        for (i in resampled.indices) resampled[i] -= mean

        // DFT — only need bins in the respiration band.
        val minHz = 0.1
        val maxHz = 0.5
        val minBin = (minHz * nSamples / sampleHz).toInt().coerceAtLeast(1)
        val maxBin = (maxHz * nSamples / sampleHz).toInt().coerceAtMost(nSamples / 2)
        if (maxBin <= minBin) return 0.0

        var bestBin = -1
        var bestPower = 0.0
        for (k in minBin..maxBin) {
            var re = 0.0
            var im = 0.0
            for (n in 0 until nSamples) {
                val theta = -2.0 * PI * k * n / nSamples
                re += resampled[n] * cos(theta)
                im += resampled[n] * sin(theta)
            }
            val power = re * re + im * im
            if (power > bestPower) {
                bestPower = power
                bestBin = k
            }
        }

        if (bestBin <= 0) return 0.0
        val freqHz = bestBin * sampleHz / nSamples
        return freqHz * 60.0 // breaths per min
    }

    /**
     * Fraction of samples in the last 30 seconds that weren't motion-blocked.
     * 1.0 = clean, 0.0 = all corrupted. Used to surface "your reading is noisy" hints.
     */
    private fun computeSignalQuality(nowMs: Long): Double {
        val cutoff = nowMs - 30_000L
        val recent = samples.filter { it.timestampMs >= cutoff }
        if (recent.isEmpty()) return 0.0
        val good = recent.count { !it.blocked }
        return good.toDouble() / recent.size
    }

    fun clear() {
        samples.clear()
        rmssdHistory.clear()
    }

    private fun pruneOldSamples(currentTimestampMs: Long) {
        val cutoff = currentTimestampMs - windowSizeMs
        samples.removeAll { it.timestampMs < cutoff }
    }
}
