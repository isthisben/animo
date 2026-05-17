package com.animo.ui.screens.interventions

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.data.models.SensorState
import com.animo.ui.components.Flame
import com.animo.ui.theme.LocalAnimoTokens
import kotlinx.coroutines.delay
import kotlin.math.max

/**
 * Generic guided-sequence runner. Drives a list of timed steps (body scan,
 * PMR, neck stretches, visualization). Shows the current step's instruction
 * with a progress ring + skip-ahead button.
 *
 * Each step is independent — the runtime just walks through them on a timer.
 */
@Composable
fun GuidedSequenceExercise(
    meta: InterventionMeta,
    sensorState: SensorState?,
    onClose: () -> Unit,
    onComplete: (rmssdBefore: Double?, rmssdAfter: Double?) -> Unit,
) {
    val steps = remember(meta.id) { GuidedScripts.forIntervention(meta.id) }
    if (steps.isEmpty()) {
        // Defensive — if catalog is misconfigured, just close.
        LaunchedEffect(Unit) { onClose() }
        return
    }

    var rmssdBefore by remember { mutableStateOf<Double?>(null) }
    var rmssdAfter by remember { mutableStateOf<Double?>(null) }

    InterventionScaffold(
        meta = meta,
        onClose = onClose,
        onComplete = { onComplete(rmssdBefore, rmssdAfter) },
        rmssdBefore = rmssdBefore,
        rmssdAfter = rmssdAfter,
        active = { onFinish ->
            GuidedActive(
                meta = meta,
                steps = steps,
                onFinish = { before, after ->
                    rmssdBefore = before
                    rmssdAfter = after
                    onFinish()
                },
                onClose = onClose,
                sensorState = sensorState,
            )
        },
    )
}

@Composable
private fun GuidedActive(
    meta: InterventionMeta,
    steps: List<GuidedStep>,
    onFinish: (Double?, Double?) -> Unit,
    onClose: () -> Unit,
    sensorState: SensorState?,
) {
    val t = LocalAnimoTokens.current
    val rmssdAtStart = remember { sensorState?.rmssd?.takeIf { it > 0 } }

    var stepIdx by remember { mutableIntStateOf(0) }
    var stepElapsed by remember { mutableIntStateOf(0) }

    val step = steps[stepIdx]

    // Tick once per second — simple timer
    LaunchedEffect(stepIdx) {
        stepElapsed = 0
        while (stepElapsed < step.seconds) {
            delay(1000L)
            stepElapsed += 1
        }
        if (stepIdx < steps.lastIndex) {
            stepIdx += 1
        } else {
            onFinish(rmssdAtStart, sensorState?.rmssd?.takeIf { it > 0 })
        }
    }

    val secondsLeft = max(0, step.seconds - stepElapsed)
    val totalElapsed = steps.take(stepIdx).sumOf { it.seconds } + stepElapsed
    val totalSec = steps.sumOf { it.seconds }
    val overallProgress by animateFloatAsState(
        targetValue = totalElapsed / totalSec.toFloat(),
        animationSpec = tween(durationMillis = 600),
        label = "progress",
    )
    val isLastStep = stepIdx == steps.lastIndex
    val score = (50 + overallProgress * 50).toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.inkDark),
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                "✕",
                color = Color(0xCCFFF5E6),
                fontSize = 22.sp,
                modifier = Modifier.clickable(onClick = onClose),
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            ActiveHeader(
                label = meta.title,
                sub = "step ${stepIdx + 1} of ${steps.size}",
            )
            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier.size(180.dp),
                contentAlignment = Alignment.Center,
            ) {
                Flame(score = score, sizeDp = 180.dp)
            }

            Spacer(Modifier.height(24.dp))

            Text(
                step.title,
                color = Color(0xFFFDEAD0),
                fontSize = 28.sp,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Medium,
                fontFamily = t.fontDisplay,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                step.instruction,
                color = Color(0xCCFFF5E6),
                fontSize = 15.sp,
                fontFamily = t.fontSans,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
            )

            Spacer(Modifier.height(24.dp))
            Text(
                "${secondsLeft}s",
                color = Color(0xFFFFD36B),
                fontSize = 20.sp,
                fontFamily = t.fontMono,
                letterSpacing = 1.sp,
            )

            Spacer(Modifier.weight(1f))

            // Step progress dots
            Row(modifier = Modifier.padding(bottom = 8.dp)) {
                steps.forEachIndexed { i, _ ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(width = 18.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (i <= stepIdx) Color(0xFFFFD36B) else Color(0x44FFF5E6),
                            )
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF2A1F13))
                    .clickable {
                        if (isLastStep) {
                            onFinish(rmssdAtStart, sensorState?.rmssd?.takeIf { it > 0 })
                        } else {
                            stepIdx += 1
                        }
                    }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isLastStep) "Finish" else "Skip step",
                    color = Color(0xFFFDEAD0),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = t.fontSans,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFFD36B))
                    .clickable { onFinish(rmssdAtStart, sensorState?.rmssd?.takeIf { it > 0 }) }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "End early",
                    color = t.inkDark,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = t.fontSans,
                )
            }
        }
    }
}
