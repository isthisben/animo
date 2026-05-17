package com.animo.ui.screens.interventions

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.data.models.SensorState
import com.animo.ui.theme.LocalAnimoTokens
import kotlinx.coroutines.delay

/**
 * Cold splash exercise. Coaches user through 30s of face-cold exposure with
 * a calming pulsing-water visual. The cold-water response is automatic
 * (mammalian dive reflex) — the timer just gives the user a structure.
 *
 * The visual is intentionally cool-blue, breaking from the warm hearth
 * palette — the contrast is part of the cue ("step away into something cool").
 */
@Composable
fun ColdSplashExercise(
    sensorState: SensorState?,
    onClose: () -> Unit,
    onComplete: (rmssdBefore: Double?, rmssdAfter: Double?) -> Unit,
) {
    val meta = Interventions.COLD_SPLASH
    var rmssdBefore by remember { mutableStateOf<Double?>(null) }
    var rmssdAfter by remember { mutableStateOf<Double?>(null) }

    InterventionScaffold(
        meta = meta,
        onClose = onClose,
        onComplete = { onComplete(rmssdBefore, rmssdAfter) },
        rmssdBefore = rmssdBefore,
        rmssdAfter = rmssdAfter,
        active = { onFinish ->
            ColdSplashActive(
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
private fun ColdSplashActive(
    onFinish: (Double?, Double?) -> Unit,
    onClose: () -> Unit,
    sensorState: SensorState?,
) {
    val t = LocalAnimoTokens.current
    val rmssdAtStart = remember { sensorState?.rmssd?.takeIf { it > 0 } }

    val totalSec = 30
    var elapsed by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (elapsed < totalSec) {
            delay(1000L)
            elapsed += 1
        }
        onFinish(rmssdAtStart, sensorState?.rmssd?.takeIf { it > 0 })
    }

    val transition = rememberInfiniteTransition(label = "cold")
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val isComplete = elapsed >= totalSec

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
            verticalArrangement = Arrangement.Center,
        ) {
            ActiveHeader(label = "Cold splash")

            Spacer(Modifier.height(20.dp))

            // Cool-blue water orb
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .graphicsLayer { scaleX = pulse; scaleY = pulse }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFCFE7FF),
                                Color(0xFF7FB0FF),
                                Color(0xFF1A2E66),
                            ),
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${(totalSec - elapsed).coerceAtLeast(0)}",
                    color = Color(0xFFFDEAD0),
                    fontSize = 90.sp,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    fontFamily = t.fontDisplay,
                )
            }

            Spacer(Modifier.height(28.dp))

            Text(
                if (isComplete) "Done — give it 30 seconds to settle."
                else "Splash cool water on your face. Or hold a cold cloth against your cheeks.",
                color = Color(0xFFFDEAD0),
                fontSize = 16.sp,
                fontFamily = t.fontSans,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
            )

            Spacer(Modifier.height(10.dp))
            Text(
                "Mammalian dive reflex — heart rate drops, vagal tone rises.",
                color = Color(0xAAFFF5E6),
                fontSize = 12.sp,
                fontFamily = t.fontMono,
                letterSpacing = 0.5.sp,
                textAlign = TextAlign.Center,
            )
        }

        Box(modifier = Modifier.padding(20.dp)) {
            EndExerciseButton(
                isComplete = isComplete,
                onClick = { onFinish(rmssdAtStart, sensorState?.rmssd?.takeIf { it > 0 }) },
            )
        }
    }
}

// Preserve the rounded-corner import path used elsewhere in the project.
@Suppress("unused") private val _kp = RoundedCornerShape(0.dp)
