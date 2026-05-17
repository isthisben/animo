package com.animo.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Single small haptic. Used by NFC scans, breathing-phase transitions,
 * intervention completion, mood-log saves — anywhere we want a tactile
 * confirmation. Length cues weight: TICK (12ms) = subtle, TAP (28ms) =
 * confirm, BUMP (55ms) = the wow moment.
 */
enum class HapticWeight(internal val ms: Long) {
    TICK(12L),
    TAP(28L),
    BUMP(55L),
}

fun hapticBump(context: Context, weight: HapticWeight = HapticWeight.TAP) {
    val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= 31) {
        val mgr = context.getSystemService(VibratorManager::class.java) ?: return
        mgr.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java) ?: return
    }
    if (!vibrator.hasVibrator()) return
    vibrator.vibrate(VibrationEffect.createOneShot(weight.ms, VibrationEffect.DEFAULT_AMPLITUDE))
}
