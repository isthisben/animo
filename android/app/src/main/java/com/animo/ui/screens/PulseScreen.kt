package com.animo.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.data.models.SensorState
import com.animo.ui.components.Chip
import com.animo.ui.components.ChipTone
import com.animo.ui.components.DisplayText
import com.animo.ui.components.InfoChip
import com.animo.ui.components.MetricCatalog
import com.animo.ui.components.MonoLabel
import com.animo.ui.components.smoothInt
import com.animo.ui.theme.EmberFlameColors
import com.animo.ui.theme.LocalAnimoTokens
import kotlin.math.exp

/**
 * Pulse Check — the dark, focused "what's my heart actually doing right now"
 * screen. Waveform is synthetic (driven by current HR) until the Polar SDK
 * exposes raw PPG. HR, RMSSD, and pulse-quality status come from SensorState.
 *
 * TODO: replace synthetic waveform with real PPG trace when PolarManager
 * surfaces it (Polar SDK has PPG channels — wiring pending).
 */
@Composable
fun PulseScreen(
    sensorState: SensorState,
    onClose: () -> Unit,
) {
    val t = LocalAnimoTokens.current
    val flame = EmberFlameColors

    val hr = sensorState.currentHr
    val hasHr = hr > 0
    val hasData = sensorState.ppiSampleCount > 0

    val qualityLabel: String
    val qualityTone: ChipTone
    when {
        !sensorState.isConnected -> {
            qualityLabel = "No sensor"; qualityTone = ChipTone.DANGER
        }
        sensorState.isWarmingUp -> {
            qualityLabel = "Warming up"; qualityTone = ChipTone.NEUTRAL
        }
        !hasHr -> {
            qualityLabel = "Listening"; qualityTone = ChipTone.NEUTRAL
        }
        sensorState.signalQuality < 0.5 && sensorState.ppiSampleCount > 10 -> {
            qualityLabel = "Noisy · adjust strap"; qualityTone = ChipTone.DANGER
        }
        sensorState.ppiSampleCount < 30 -> {
            qualityLabel = "Pulse gathering"; qualityTone = ChipTone.WARM
        }
        else -> {
            qualityLabel = "Pulse steady · ${(sensorState.signalQuality * 100).toInt()}%"
            qualityTone = ChipTone.COOL
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.inkDark)
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                MonoLabel("Pulse · live", color = Color(0xFFC9B898))
                Spacer(Modifier.height(2.dp))
                DisplayText("Your heart, now.", fontSize = 26.sp, color = Color(0xFFFDEAD0))
            }
            Text(
                text = "×",
                color = Color(0xFFC9B898),
                fontSize = 28.sp,
                fontFamily = t.fontSans,
                modifier = Modifier
                    .clickable(onClick = onClose)
                    .padding(horizontal = 6.dp),
            )
        }

        Spacer(Modifier.height(12.dp))
        Chip(text = qualityLabel, tone = qualityTone)

        Spacer(Modifier.height(20.dp))

        // ─── HR hero ────────────────────────────────
        Row(verticalAlignment = Alignment.Bottom) {
            DisplayText(
                if (hasHr) "${smoothInt(hr, label = "pulseHr")}" else "--",
                fontSize = 96.sp,
                color = flame.hot,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "bpm",
                color = Color(0xFFC9B898),
                fontSize = 14.sp,
                fontFamily = t.fontMono,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 22.dp),
            )
        }

        Spacer(Modifier.height(8.dp))

        // ─── Waveform ───────────────────────────────
        PpgWaveform(
            hr = hr.coerceAtLeast(60),
            active = hasHr,
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
        )

        Spacer(Modifier.height(20.dp))

        // ─── Secondary metrics ──────────────────────
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DarkMetric(
                label = "HRV · RMSSD",
                value = if (hasData) "${smoothInt(sensorState.rmssd.toInt(), label = "pulseRmssd")}" else "--",
                unit = "ms",
                info = MetricCatalog.rmssd,
                modifier = Modifier.weight(1f),
            )
            DarkMetric(
                label = "SDNN",
                value = if (hasData) "${smoothInt(sensorState.sdnn.toInt(), label = "pulseSdnn")}" else "--",
                unit = "ms",
                info = MetricCatalog.sdnn,
                modifier = Modifier.weight(1f),
            )
            DarkMetric(
                label = "Breath",
                value = if (sensorState.respirationRate > 0)
                    "${smoothInt(sensorState.respirationRate.toInt(), label = "pulseResp")}"
                else "--",
                unit = "/min",
                info = MetricCatalog.respirationRate,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.weight(1f))

        Text(
            "Waveform is a synthetic trace driven by your current rate. " +
                    "A real PPG channel is on the roadmap.",
            color = Color(0xFF8A7560),
            fontSize = 11.sp,
            fontFamily = t.fontSans,
            lineHeight = 16.sp,
            modifier = Modifier.padding(bottom = 24.dp),
        )
    }
}

@Composable
private fun DarkMetric(
    label: String,
    value: String,
    unit: String,
    info: com.animo.ui.components.MetricInfo,
    modifier: Modifier = Modifier,
) {
    val t = LocalAnimoTokens.current
    Column(
        modifier = modifier
            .background(Color(0xFF2A1F13))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label.uppercase(),
                color = Color(0xFF8A7560),
                fontSize = 10.sp,
                fontFamily = t.fontMono,
                letterSpacing = 1.sp,
            )
            InfoChip(info)
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            DisplayText(value, fontSize = 22.sp, color = Color(0xFFFDEAD0))
            Spacer(Modifier.width(3.dp))
            Text(
                unit,
                color = Color(0xFF8A7560),
                fontSize = 10.sp,
                fontFamily = t.fontSans,
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
    }
}

/**
 * Scrolling synthetic PPG waveform. Periodic systolic peak + dicrotic lobe,
 * speed locked to HR. The waveform is dimmed if [active] is false.
 */
@Composable
private fun PpgWaveform(
    hr: Int,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val flame = EmberFlameColors
    val transition = rememberInfiniteTransition(label = "ppg")
    // Scroll speed scales with HR so visual cadence matches perceived rate.
    // One full "screen" of beats = roughly 4 seconds.
    val durationMs = ((60_000 / hr.coerceAtLeast(40)) * 4).coerceIn(2000, 6000)
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ppgPhase",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h * 0.55f
        val amp = h * 0.32f
        val beatsAcross = 4f

        // Subtle grid glow — warm ember midline.
        drawLine(
            color = Color(0xFF4A3022),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1f,
        )

        val steps = 220
        val pts = ArrayList<Offset>(steps + 1)
        for (i in 0..steps) {
            val x = i.toFloat() / steps
            // Position within a cycle, scrolled by phase.
            val local = ((x * beatsAcross) + phase * beatsAcross) % 1f
            val y = midY - amp * ppgSample(local)
            pts.add(Offset(x * w, y))
        }

        val alpha = if (active) 1f else 0.35f

        val linePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        // Glow pass (thicker, softer).
        drawPath(
            path = linePath,
            color = flame.mid.copy(alpha = 0.35f * alpha),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // Crisp line.
        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(
                colors = listOf(flame.mid.copy(alpha = alpha), flame.hot.copy(alpha = alpha)),
            ),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Single-cycle synthetic PPG waveform in [0,1] time → roughly [-0.2, 1.0]
 * amplitude. Systolic peak near 0.15, dicrotic bump near 0.38.
 */
private fun ppgSample(u: Float): Float {
    val systolic = exp(-((u - 0.15f) * (u - 0.15f)) / 0.0035f)
    val dicrotic = 0.45f * exp(-((u - 0.38f) * (u - 0.38f)) / 0.012f)
    val baseline = -0.08f * exp(-((u - 0.7f) * (u - 0.7f)) / 0.06f)
    return systolic + dicrotic + baseline
}
