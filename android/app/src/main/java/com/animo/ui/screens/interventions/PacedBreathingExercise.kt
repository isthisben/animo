package com.animo.ui.screens.interventions

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.data.models.SensorState
import com.animo.ui.components.Flame
import com.animo.ui.components.HapticWeight
import com.animo.ui.components.hapticBump
import com.animo.ui.theme.LocalAnimoTokens
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Generic paced-breathing exercise. Drives the flame size from a fixed
 * pattern (sigh, box, 4-7-8, coherent). Can optionally be wired to live
 * SensorState for biofeedback — coherent breathing uses this; the others
 * default to a session-progress brightness ramp.
 */
@Composable
fun PacedBreathingExercise(
    meta: InterventionMeta,
    pattern: BreathPattern,
    onClose: () -> Unit,
    onComplete: (rmssdBefore: Double?, rmssdAfter: Double?) -> Unit,
    sensorState: SensorState? = null,
    biofeedback: Boolean = false,
) {
    var rmssdBefore by remember { mutableStateOf<Double?>(null) }
    var rmssdAfter by remember { mutableStateOf<Double?>(null) }

    InterventionScaffold(
        meta = meta,
        onClose = onClose,
        onComplete = { onComplete(rmssdBefore, rmssdAfter) },
        rmssdBefore = rmssdBefore,
        rmssdAfter = rmssdAfter,
        active = { onFinish ->
            PacedBreathActive(
                meta = meta,
                pattern = pattern,
                sensorState = sensorState,
                biofeedback = biofeedback,
                onFinish = { before, after ->
                    rmssdBefore = before
                    rmssdAfter = after
                    onFinish()
                },
                onClose = onClose,
            )
        },
    )
}

@Composable
private fun PacedBreathActive(
    meta: InterventionMeta,
    pattern: BreathPattern,
    sensorState: SensorState?,
    biofeedback: Boolean,
    onFinish: (Double?, Double?) -> Unit,
    onClose: () -> Unit,
) {
    val t = LocalAnimoTokens.current

    val totalSec = meta.durationSec
    var elapsedMs by remember { mutableLongStateOf(0L) }

    // Capture HRV at start so post-screen can show delta.
    val rmssdAtStart = remember { sensorState?.rmssd?.takeIf { it > 0 } }

    // 50ms tick — smooth phase transitions but not animation-frame frequent.
    LaunchedEffect(Unit) {
        val tickMs = 50L
        while (elapsedMs < totalSec * 1000L) {
            delay(tickMs)
            elapsedMs += tickMs
        }
        // Auto-advance to post when complete.
        onFinish(rmssdAtStart, sensorState?.rmssd?.takeIf { it > 0 })
    }

    val cycleSec = pattern.totalSec.toFloat()
    val tInCycle = (elapsedMs / 1000f) % cycleSec
    val (currentPhase, phaseProgress) = phaseAt(pattern, tInCycle)

    val minSize = 120.dp
    val maxSize = 240.dp
    val flameSize = remember { Animatable(minSize.value + (maxSize.value - minSize.value) * pattern.phases.first().targetSize) }

    val ctx = LocalContext.current

    // Re-target the animatable each phase + haptic so the user can keep
    // their eyes closed and still know when to switch.
    LaunchedEffect(currentPhase) {
        val target = minSize.value + (maxSize.value - minSize.value) * pattern.phases[currentPhase].targetSize
        val durMs = (pattern.phases[currentPhase].seconds * 1000).toInt().coerceAtLeast(0)
        // Subtle phase-change tap.
        hapticBump(ctx, HapticWeight.TICK)
        flameSize.animateTo(
            targetValue = target,
            animationSpec = tween(durationMillis = durMs, easing = FastOutSlowInEasing),
        )
    }

    // Flame brightness: in biofeedback mode, scale by current RMSSD vs starting value.
    // Otherwise ramp gently as the session progresses (existing behavior).
    val score = if (biofeedback && sensorState != null && rmssdAtStart != null) {
        val ratio = sensorState.rmssd / rmssdAtStart
        ((ratio * 65) + 15).roundToInt().coerceIn(20, 100)
    } else {
        (40 + (elapsedMs / 1000f) * 0.5f).roundToInt().coerceIn(40, 100)
    }

    val phasesLeft = max(0, totalSec - (elapsedMs / 1000).toInt())
    val isComplete = elapsedMs >= totalSec * 1000L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.inkDark),
    ) {
        // Close ✕
        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                "✕",
                color = Color(0xCCFFF5E6),
                fontSize = 22.sp,
                modifier = Modifier.clickable(onClick = onClose),
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            ActiveHeader(
                label = meta.title,
                sub = if (biofeedback) "biofeedback · live HRV" else null,
            )

            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier.size(maxSize),
                contentAlignment = Alignment.Center,
            ) {
                Flame(score = score, sizeDp = flameSize.value.dp)
            }

            Spacer(Modifier.height(28.dp))
            Text(
                pattern.phases[currentPhase].label,
                color = Color(0xFFFFD36B),
                fontSize = 38.sp,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Medium,
                fontFamily = t.fontDisplay,
            )
            Spacer(Modifier.height(8.dp))

            // Cycle progress dot row
            Row {
                pattern.phases.forEachIndexed { i, _ ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(6.dp)
                            .background(
                                if (i == currentPhase) Color(0xFFFFD36B) else Color(0x44FFF5E6),
                                shape = androidx.compose.foundation.shape.CircleShape,
                            )
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                "${phasesLeft}s remaining",
                color = Color(0xAAFFF5E6),
                fontSize = 13.sp,
                fontFamily = t.fontMono,
                letterSpacing = 1.sp,
            )

            // Live HRV during biofeedback so the user can watch it move.
            if (biofeedback && sensorState != null && sensorState.rmssd > 0) {
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "${sensorState.rmssd.toInt()}",
                        color = Color(0xFFFDEAD0),
                        fontSize = 28.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium,
                        fontFamily = t.fontDisplay,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "ms RMSSD",
                        color = Color(0x88FFF5E6),
                        fontSize = 11.sp,
                        fontFamily = t.fontMono,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
        }

        Box(modifier = Modifier.padding(20.dp)) {
            EndExerciseButton(
                isComplete = isComplete,
                onClick = {
                    onFinish(rmssdAtStart, sensorState?.rmssd?.takeIf { it > 0 })
                },
            )
        }
    }
    @Suppress("UnusedExpression")
    phaseProgress // intentionally captured but unused — animatable handles the in-phase tween
}

/**
 * Returns (phaseIndex, progressWithinPhase 0..1) given seconds elapsed in the
 * current cycle.
 */
private fun phaseAt(pattern: BreathPattern, tInCycle: Float): Pair<Int, Float> {
    var acc = 0f
    for ((i, phase) in pattern.phases.withIndex()) {
        if (tInCycle < acc + phase.seconds) {
            val progress = (tInCycle - acc) / phase.seconds
            return i to progress
        }
        acc += phase.seconds
    }
    return pattern.phases.lastIndex to 1f
}
