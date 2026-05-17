package com.animo.hrv

/**
 * Converts HRV metrics into a 0-100 stress score.
 *
 * Lower RMSSD = higher stress (less parasympathetic activity).
 * Score is baseline-relative: uses the user's personal baseline RMSSD
 * to determine what's "normal" for them.
 *
 * For now, baseline is hardcoded. Later we'll compute it from their
 * first week of measurements.
 */
class StressScorer(
    private var baselineRmssd: Double = 40.0,  // placeholder baseline (ms)
    private var baselineStd: Double = 12.0     // placeholder std deviation
) {
    enum class StressLevel(val label: String) {
        LOW("relaxed"),
        MODERATE("moderate"),
        HIGH("stressed"),
        VERY_HIGH("very stressed")
    }

    data class StressResult(
        val score: Int,           // 0-100
        val level: StressLevel,
        val rmssd: Double
    )

    fun score(rmssd: Double): StressResult {
        // Score formula: deviation from baseline, scaled to 0-100
        // Higher score = more stressed
        val raw = 50.0 + (baselineRmssd - rmssd) / baselineStd * 25.0
        val clamped = raw.coerceIn(0.0, 100.0).toInt()

        val level = when {
            clamped <= 30 -> StressLevel.LOW
            clamped <= 55 -> StressLevel.MODERATE
            clamped <= 75 -> StressLevel.HIGH
            else -> StressLevel.VERY_HIGH
        }

        return StressResult(score = clamped, level = level, rmssd = rmssd)
    }

    fun updateBaseline(newBaselineRmssd: Double, newBaselineStd: Double) {
        baselineRmssd = newBaselineRmssd
        baselineStd = newBaselineStd
    }
}
