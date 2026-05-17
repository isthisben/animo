package com.animo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.data.models.SensorState
import com.animo.ui.components.*
import com.animo.ui.theme.LocalAnimoTokens

/**
 * Personal ember screen. Real data drives every value here. Each numeric
 * metric has an (i) info chip — tap to read the formula + how to interpret it.
 *
 * The 7-day trend is mock until persistence lands; everything else is live.
 */
@Composable
fun EmberScreen(
    sensorState: SensorState,
    onDisconnect: () -> Unit = {},
    onConnectSensor: () -> Unit = {},
) {
    val t = LocalAnimoTokens.current

    val hasData = sensorState.ppiSampleCount > 0
    val myScore = if (hasData) (100 - sensorState.stressScore).coerceIn(0, 100) else 0
    val statusLine = when {
        !sensorState.isConnected -> "Connect the sensor to see your ember."
        !hasData -> "Warming up — give it ~25 seconds."
        myScore >= 75 -> "Bright — holding well."
        myScore >= 55 -> "Steady."
        myScore >= 35 -> "Dimming — consider a kindling break."
        else -> "Low — your fire needs you."
    }

    // Mock 7-shift ember trend — values scale with current so the arc always
    // tells a coherent story (climbing toward today). Replace with real series
    // when persistence lands. Shifts only — Animo isn't worn during sleep.
    val weekTrend = listOf(
        (myScore - 18f).coerceIn(5f, 100f),
        (myScore - 23f).coerceIn(5f, 100f),
        (myScore - 12f).coerceIn(5f, 100f),
        (myScore - 16f).coerceIn(5f, 100f),
        (myScore - 9f).coerceIn(5f, 100f),
        (myScore - 4f).coerceIn(5f, 100f),
        myScore.toFloat().coerceAtLeast(5f),
    )
    val shiftLabels = listOf("Apr 12", "14", "17", "21", "24", "27", "Today")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bgWarm)
            .verticalScroll(rememberScrollState()),
    ) {
        // ─── Hero ────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(t.bgWarmDeep, t.bgWarm))
                )
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                MonoLabel("your ember", modifier = Modifier.align(Alignment.Start))
                Spacer(Modifier.height(2.dp))
                DisplayText(
                    "You",
                    fontSize = 30.sp,
                    modifier = Modifier.align(Alignment.Start),
                )

                Spacer(Modifier.height(4.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Flame(score = myScore, sizeDp = 240.dp)
                    DisplayText(
                        if (hasData) "${smoothInt(myScore, label = "emberHero")}" else "--",
                        fontSize = 64.sp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 20.dp),
                    )
                }

                Spacer(Modifier.height(6.dp))
                MonoLabel(
                    statusLine,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(12.dp))

            // ─── Score with info chip ────────────────────
            AnimoCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MonoLabel("stress score")
                            Spacer(Modifier.width(8.dp))
                            InfoChip(MetricCatalog.stressScore)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            DisplayText(
                                if (hasData) "${smoothInt(sensorState.stressScore, label = "emberStress")}" else "--",
                                fontSize = 36.sp,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "/ 100",
                                color = t.inkSoft,
                                fontSize = 12.sp,
                                fontFamily = t.fontSans,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Chip(
                            text = sensorState.stressLabel,
                            tone = stressTone(sensorState.stressScore, hasData),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // ─── 7-day trend ─────────────────────────────
            AnimoCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MonoLabel("past 7 shifts")
                        Chip(
                            text = trendDirectionLabel(weekTrend),
                            tone = trendDirectionTone(weekTrend),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    DisplayText(
                        "${weekTrend.average().toInt()} avg",
                        fontSize = 28.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Sparkline(
                        data = weekTrend,
                        color = t.emberMid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        shiftLabels.forEach { d ->
                            Text(
                                d,
                                color = if (d == "Today") t.emberDeep else t.inkSoft,
                                fontSize = 10.sp,
                                fontFamily = t.fontMono,
                                fontWeight = if (d == "Today") FontWeight.Medium else FontWeight.Normal,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ─── Real metrics breakdown ──────────────────
            SectionLabel("What's feeding the fire")

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    info = MetricCatalog.rmssd,
                    value = if (hasData) "${smoothInt(sensorState.rmssd.toInt(), label = "emberRmssd")}" else "--",
                    unit = "ms",
                    caption = hrvCaption(sensorState.rmssd, hasData),
                    tone = hrvTone(sensorState.rmssd, hasData),
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    info = MetricCatalog.meanHr,
                    value = if (sensorState.currentHr > 0)
                        "${smoothInt(sensorState.currentHr, label = "emberHr")}"
                    else "--",
                    unit = "bpm",
                    caption = hrCaption(sensorState.currentHr),
                    tone = hrTone(sensorState.currentHr),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    info = MetricCatalog.recoverySlope,
                    value = if (hasData) recoveryDisplay(sensorState.recoverySlope) else "--",
                    unit = "ms/min",
                    caption = recoveryCaption(sensorState.recoverySlope, hasData),
                    tone = recoveryTone(sensorState.recoverySlope, hasData),
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    info = MetricCatalog.respirationRate,
                    value = if (sensorState.respirationRate > 0)
                        "${smoothInt(sensorState.respirationRate.toInt(), label = "emberResp")}"
                    else "--",
                    unit = "/min",
                    caption = respirationCaption(sensorState.respirationRate),
                    tone = ChipTone.NEUTRAL,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    info = MetricCatalog.sdnn,
                    value = if (hasData) "${smoothInt(sensorState.sdnn.toInt(), label = "emberSdnn")}" else "--",
                    unit = "ms",
                    caption = "Total HRV",
                    tone = ChipTone.NEUTRAL,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    info = MetricCatalog.signalQuality,
                    value = if (sensorState.ppiSampleCount > 0)
                        "${smoothInt((sensorState.signalQuality * 100).toInt(), label = "emberSignal")}"
                    else "--",
                    unit = "%",
                    caption = signalCaption(sensorState.signalQuality, sensorState.ppiSampleCount),
                    tone = signalTone(sensorState.signalQuality, sensorState.ppiSampleCount),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(14.dp))

            AnimoCard(
                backgroundColor = t.emberGlow,
                borderColor = t.emberMid.copy(alpha = 0.2f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    MonoLabel("baseline")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Still using a generic 40 ms baseline. " +
                                "Once you log ~5 shifts, Animo will calibrate to your own.",
                        color = t.ink,
                        fontSize = 13.sp,
                        fontFamily = t.fontSans,
                        lineHeight = 18.sp,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // ─── Sensor + account ────────────────────────
            AnimoCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    MonoLabel("sensor")
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (sensorState.deviceId != null)
                                    "Polar · ${sensorState.deviceId}"
                                else
                                    "No sensor connected",
                                color = t.ink,
                                fontSize = 14.sp,
                                fontFamily = t.fontSans,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (sensorState.batteryLevel != null)
                                    "Battery ${sensorState.batteryLevel}%"
                                else
                                    "—",
                                color = t.inkSoft,
                                fontSize = 12.sp,
                                fontFamily = t.fontMono,
                            )
                        }
                        if (sensorState.isConnected) {
                            AnimoButton(
                                text = "Disconnect",
                                onClick = onDisconnect,
                                variant = BtnVariant.SECONDARY,
                            )
                        } else {
                            AnimoButton(
                                text = "Connect",
                                onClick = onConnectSensor,
                                variant = BtnVariant.PRIMARY,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            AnimoCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    MonoLabel("privacy")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Your data stays yours. Animo never shows your stress to other " +
                                "users — by design, not by setting.",
                        color = t.ink,
                        fontSize = 13.sp,
                        fontFamily = t.fontSans,
                        lineHeight = 18.sp,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MetricCard(
    info: MetricInfo,
    value: String,
    unit: String,
    caption: String,
    tone: ChipTone,
    modifier: Modifier = Modifier,
) {
    val t = LocalAnimoTokens.current
    AnimoCard(modifier = modifier) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MonoLabel(info.name)
                InfoChip(info)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                DisplayText(value, fontSize = 28.sp)
                Spacer(Modifier.width(4.dp))
                Text(
                    unit,
                    color = t.inkSoft,
                    fontSize = 11.sp,
                    fontFamily = t.fontSans,
                    modifier = Modifier.padding(bottom = 5.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Chip(text = caption, tone = tone)
        }
    }
}

private fun hrvCaption(rmssd: Double, hasData: Boolean): String = when {
    !hasData -> "—"
    rmssd >= 50 -> "Recovered"
    rmssd >= 30 -> "Steady"
    rmssd >= 15 -> "Tense"
    else -> "Strained"
}

private fun hrvTone(rmssd: Double, hasData: Boolean): ChipTone = when {
    !hasData -> ChipTone.NEUTRAL
    rmssd >= 50 -> ChipTone.COOL
    rmssd >= 30 -> ChipTone.NEUTRAL
    rmssd >= 15 -> ChipTone.WARM
    else -> ChipTone.DANGER
}

private fun hrCaption(hr: Int): String = when {
    hr == 0 -> "—"
    hr < 65 -> "Calm"
    hr < 85 -> "Normal"
    hr < 105 -> "Elevated"
    else -> "High"
}

private fun hrTone(hr: Int): ChipTone = when {
    hr == 0 -> ChipTone.NEUTRAL
    hr < 65 -> ChipTone.COOL
    hr < 85 -> ChipTone.NEUTRAL
    hr < 105 -> ChipTone.WARM
    else -> ChipTone.DANGER
}

private fun recoveryDisplay(slope: Double): String {
    val sign = if (slope > 0) "+" else ""
    return "$sign${"%.1f".format(slope)}"
}

private fun recoveryCaption(slope: Double, hasData: Boolean): String = when {
    !hasData -> "—"
    slope > 0.5 -> "Recovering"
    slope > -0.5 -> "Holding"
    slope > -1.5 -> "Climbing"
    else -> "Strain rising"
}

private fun recoveryTone(slope: Double, hasData: Boolean): ChipTone = when {
    !hasData -> ChipTone.NEUTRAL
    slope > 0.5 -> ChipTone.COOL
    slope > -0.5 -> ChipTone.NEUTRAL
    slope > -1.5 -> ChipTone.WARM
    else -> ChipTone.DANGER
}

private fun respirationCaption(rate: Double): String = when {
    rate <= 0.0 -> "Gathering…"
    rate < 7 -> "Slow / paced"
    rate < 13 -> "Calm range"
    rate < 20 -> "Normal"
    else -> "Fast"
}

private fun signalCaption(q: Double, count: Int): String = when {
    count == 0 -> "—"
    q >= 0.8 -> "Clean"
    q >= 0.5 -> "Some motion"
    q >= 0.2 -> "Noisy — adjust strap"
    else -> "Unreliable"
}

private fun signalTone(q: Double, count: Int): ChipTone = when {
    count == 0 -> ChipTone.NEUTRAL
    q >= 0.8 -> ChipTone.COOL
    q >= 0.5 -> ChipTone.NEUTRAL
    q >= 0.2 -> ChipTone.WARM
    else -> ChipTone.DANGER
}

private fun stressTone(score: Int, hasData: Boolean): ChipTone = when {
    !hasData -> ChipTone.NEUTRAL
    score <= 30 -> ChipTone.COOL
    score <= 55 -> ChipTone.NEUTRAL
    score <= 75 -> ChipTone.WARM
    else -> ChipTone.DANGER
}

private fun trendDirectionLabel(series: List<Float>): String {
    if (series.size < 2) return "—"
    val delta = series.last() - series.first()
    return when {
        delta > 6f -> "Rising"
        delta < -6f -> "Falling"
        else -> "Holding"
    }
}

private fun trendDirectionTone(series: List<Float>): ChipTone {
    if (series.size < 2) return ChipTone.NEUTRAL
    val delta = series.last() - series.first()
    return when {
        delta > 6f -> ChipTone.WARM
        delta < -6f -> ChipTone.DANGER
        else -> ChipTone.NEUTRAL
    }
}
