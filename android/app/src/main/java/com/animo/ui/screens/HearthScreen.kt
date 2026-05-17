package com.animo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.AnimoApp
import com.animo.data.models.LogCategory
import com.animo.data.models.SensorState
import com.animo.data.models.tint
import com.animo.ui.components.*
import com.animo.ui.theme.LocalAnimoTokens
import java.util.Calendar

/**
 * Home / Hearth screen. Privacy-first redesign: no peers, no team data.
 * The hero fire is YOUR ember right now. Surrounding cards show your
 * across-shift trajectory, today's pulse, today's NFC log tally, and
 * a kindling shortcut.
 */
@Composable
fun HearthScreen(
    sensorState: SensorState,
    userName: String? = null,
    onOpenEmber: () -> Unit,
    onOpenPulse: () -> Unit,
    onOpenTend: () -> Unit,
    onOpenInsights: () -> Unit = {},
) {
    val t = LocalAnimoTokens.current
    val app = LocalContext.current.applicationContext as AnimoApp

    val todayCounts by app.logScanRepo.todayCounts.collectAsState(initial = emptyMap())
    val totalToday = todayCounts.values.sum()

    val hasData = sensorState.ppiSampleCount > 0
    val myScore = if (hasData) (100 - sensorState.stressScore).coerceIn(0, 100) else 0

    // Mock within-shift trajectory until persistence lands. Values scale with
    // the current ember so the curve always reads as a coherent arc toward now.
    val todayTrend = listOf(
        (myScore - 13f).coerceIn(5f, 100f),
        (myScore - 9f).coerceIn(5f, 100f),
        (myScore - 16f).coerceIn(5f, 100f),
        (myScore - 11f).coerceIn(5f, 100f),
        (myScore - 6f).coerceIn(5f, 100f),
        (myScore - 3f).coerceIn(5f, 100f),
        myScore.toFloat().coerceAtLeast(5f),
    )
    val avgToday = todayTrend.average().toInt()

    val statusLine = when {
        !sensorState.isConnected -> "sensor off · last reading shown"
        !hasData -> "warming up · ~25s for first reading"
        myScore >= 75 -> "bright · holding well"
        myScore >= 55 -> "steady"
        myScore >= 35 -> "dimming · consider a kindling break"
        else -> "low · your fire needs you"
    }

    val greeting = greeting(userName)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bgWarm)
            .verticalScroll(rememberScrollState()),
    ) {
        // ─── Hero — your personal ember ─────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(t.bgWarmDeep, t.bgWarm),
                    )
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MonoLabel("your hearth")
                            if (sensorState.isStreaming && sensorState.currentHr > 0) {
                                Spacer(Modifier.width(8.dp))
                                PulseDot(bpm = sensorState.currentHr)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        DisplayText(greeting, fontSize = 26.sp)
                    }
                    if (sensorState.batteryLevel != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            MonoLabel("battery")
                            Text(
                                "${sensorState.batteryLevel}%",
                                color = t.ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = t.fontSans,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Flame + score overlay
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Flame(
                        score = myScore,
                        sizeDp = 260.dp,
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MonoLabel("your ember")
                    }
                    DisplayText(
                        if (hasData) "${smoothInt(myScore, label = "hearthScore")}" else "--",
                        fontSize = 56.sp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 24.dp),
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
            Spacer(Modifier.height(8.dp))

            // ─── Nudge card (HRV dip) ─────────────────────────
            if (hasData && myScore in 1..69) {
                StaggeredEntrance(delayMs = 0) {
                AnimoCard(
                    backgroundColor = t.emberGlow,
                    borderColor = t.emberMid.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "◐",
                            fontSize = 22.sp,
                            color = t.emberDeep,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Your HRV just dipped",
                                color = t.ink,
                                fontWeight = FontWeight.Medium,
                                fontFamily = t.fontSans,
                                fontSize = 15.sp,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "A 1-minute physiological sigh can bring it back faster than anything else.",
                                color = t.inkSoft,
                                fontSize = 13.sp,
                                fontFamily = t.fontSans,
                                lineHeight = 18.sp,
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AnimoButton(
                                    text = "Spark · 1 min",
                                    onClick = onOpenTend,
                                    variant = BtnVariant.PRIMARY,
                                )
                                AnimoButton(
                                    text = "Later",
                                    onClick = { },
                                    variant = BtnVariant.SECONDARY,
                                )
                            }
                        }
                    }
                }
                }
                Spacer(Modifier.height(10.dp))
            }

            // ─── Across-shift trajectory + Pulse tile ─────────
            StaggeredEntrance(delayMs = 70) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AnimoCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenEmber,
                    glass = true,
                ) {
                    Column {
                        MonoLabel("today")
                        Row(verticalAlignment = Alignment.Bottom) {
                            DisplayText(
                                text = "${smoothInt(avgToday, label = "hearthAvgToday")}",
                                fontSize = 30.sp,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "avg",
                                color = t.inkSoft,
                                fontSize = 12.sp,
                                fontFamily = t.fontSans,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Sparkline(
                            data = todayTrend,
                            color = t.emberMid,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp),
                        )
                    }
                }
                AnimoCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPulse,
                    glass = true,
                ) {
                    Column {
                        MonoLabel("pulse · live")
                        Row(verticalAlignment = Alignment.Bottom) {
                            DisplayText(
                                text = if (sensorState.currentHr > 0)
                                    "${smoothInt(sensorState.currentHr, label = "hearthHr")}"
                                else "--",
                                fontSize = 30.sp,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "bpm",
                                color = t.inkSoft,
                                fontSize = 12.sp,
                                fontFamily = t.fontSans,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        // Tiny indicator bar — swap for live PPG when available
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxWidth().height(28.dp),
                        ) {
                            val hr = sensorState.currentHr.coerceAtLeast(0)
                            val tiles = 14
                            val active = if (hr == 0) 0 else ((hr - 50).coerceIn(0, 60) * tiles / 60)
                            for (i in 0 until tiles) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            if (i < active) t.emberMid
                                            else t.hairline,
                                        ),
                                )
                            }
                        }
                    }
                }
            }
            }

            Spacer(Modifier.height(10.dp))

            // ─── Today's logs (NFC scans) ────────────────────
            StaggeredEntrance(delayMs = 140) {
            TodaysLogsCard(
                counts = todayCounts,
                totalToday = totalToday,
                onClick = onOpenInsights,
            )
            }

            Spacer(Modifier.height(10.dp))

            // ─── Kindling tile ─────────────────────────────────
            StaggeredEntrance(delayMs = 210) {
            AnimoCard(
                onClick = onOpenTend,
                modifier = Modifier.fillMaxWidth(),
                glass = true,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        MonoLabel("kindling")
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "12 exercises · sparks, tends, hearths",
                            color = t.ink,
                            fontWeight = FontWeight.Medium,
                            fontFamily = t.fontSans,
                            fontSize = 15.sp,
                        )
                        Text(
                            "Pick by effort — under 1 min, 2-5 min, or 5-15 min.",
                            color = t.inkSoft,
                            fontSize = 13.sp,
                            fontFamily = t.fontSans,
                        )
                    }
                    AnimoButton(
                        text = "Open",
                        onClick = onOpenTend,
                        variant = BtnVariant.GHOST,
                    )
                }
            }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * Six-category counter row. Reads from LogScanRepository.todayCounts. When
 * no scans yet, renders a softer "tap a log to start tracking" hint.
 */
@Composable
private fun TodaysLogsCard(
    counts: Map<LogCategory, Int>,
    totalToday: Int,
    onClick: () -> Unit,
) {
    val t = LocalAnimoTokens.current
    AnimoCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        glass = true,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MonoLabel("today's logs")
                Text(
                    if (totalToday == 0) "—" else "$totalToday total",
                    color = t.inkSoft,
                    fontSize = 11.sp,
                    fontFamily = t.fontMono,
                    letterSpacing = 0.5.sp,
                )
            }
            Spacer(Modifier.height(10.dp))
            if (totalToday == 0) {
                Text(
                    "Tap a wooden log to record a self-care moment.",
                    color = t.inkSoft,
                    fontSize = 13.sp,
                    fontFamily = t.fontSans,
                    lineHeight = 18.sp,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    LogCategory.all.forEach { cat ->
                        LogChip(cat = cat, count = counts[cat] ?: 0)
                    }
                }
            }
        }
    }
}

@Composable
private fun LogChip(cat: LogCategory, count: Int) {
    val t = LocalAnimoTokens.current
    val tint = cat.tint()
    val active = count > 0
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (active) tint.copy(alpha = 0.20f) else t.chipNeutralBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(cat.glyph, fontSize = 18.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            count.toString(),
            color = if (active) t.ink else t.inkSoft,
            fontSize = 13.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            fontFamily = t.fontMono,
        )
    }
}

private fun greeting(name: String?): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val timeOfDay = when {
        hour in 5..11 -> "Good morning"
        hour in 12..17 -> "Good afternoon"
        hour in 18..21 -> "Good evening"
        else -> "Hi"
    }
    val n = name?.trim()?.takeIf { it.isNotEmpty() }
    return if (n != null) "$timeOfDay, $n." else "Welcome back."
}
