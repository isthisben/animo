package com.animo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.animo.ui.theme.LocalAnimoTokens
import kotlinx.coroutines.delay

/**
 * Tiny dot that pulses once per heartbeat. Lives in headers to read as
 * "this is alive."
 *
 * - When `bpm > 0`, it expands and contracts on each beat (period derived
 *   from the actual BPM so the cadence matches what the user feels).
 * - When `bpm == 0`, it sits dim and still.
 *
 * Used in HearthScreen header and elsewhere we want a subtle vital-sign cue.
 */
@Composable
fun PulseDot(
    bpm: Int,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
    color: Color? = null,
) {
    val t = LocalAnimoTokens.current
    val tint = color ?: t.emberMid

    val scale = remember { Animatable(1f) }

    LaunchedEffect(bpm) {
        if (bpm <= 0) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        // Period of one beat in ms.
        val periodMs = (60_000L / bpm.coerceIn(30, 220)).coerceAtLeast(250L)
        // 22% of the cycle is the squeeze-and-release pulse, the rest is rest.
        val pulseMs = (periodMs * 0.22f).toInt().coerceAtLeast(120)
        val restMs = periodMs - pulseMs
        while (true) {
            scale.animateTo(1.6f, animationSpec = tween(pulseMs / 2, easing = FastOutSlowInEasing))
            scale.animateTo(1f, animationSpec = tween(pulseMs / 2, easing = FastOutSlowInEasing))
            delay(restMs.coerceAtLeast(60L))
        }
    }

    Box(modifier = modifier.size(size * 1.6f)) {
        Box(
            modifier = Modifier
                .size(size)
                .scale(scale.value)
                .clip(CircleShape)
                .background(tint.copy(alpha = if (bpm > 0) 0.95f else 0.35f)),
        )
    }
}
