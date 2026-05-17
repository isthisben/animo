package com.animo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.AnimoApp
import com.animo.data.models.LogCategory
import com.animo.data.models.SensorState
import com.animo.data.models.tint
import com.animo.data.repo.LogScanRecord
import com.animo.ui.components.*
import com.animo.ui.theme.LocalAnimoTokens
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Insights — replaces the old Signals tab. Shows ONLY the user's own data:
 * personal patterns surfaced from history, NFC log book, intervention
 * history, mood log, and the AI coach entry point (placeholder until
 * backend lands).
 *
 * Privacy-first: never any peer comparison or other-user data.
 */
@Composable
fun InsightsScreen(sensorState: SensorState) {
    val t = LocalAnimoTokens.current
    val app = LocalContext.current.applicationContext as AnimoApp
    val scope = rememberCoroutineScope()

    var moodSheetOpen by remember { mutableStateOf(false) }

    val recentMoods by app.moodRepo.recent.collectAsState(initial = emptyList())
    val recentInterventions by app.interventionRepo.recent.collectAsState(initial = emptyList())
    val recentScans by app.logScanRepo.recentScans.collectAsState(initial = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bgWarm)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        MonoLabel("insights")
        Spacer(Modifier.height(12.dp))
        DisplayText("Patterns in your fire.", fontSize = 32.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            "What Animo has noticed about your own data. Yours alone — never compared to anyone else.",
            color = t.inkSoft,
            fontSize = 14.sp,
            fontFamily = t.fontSans,
            lineHeight = 20.sp,
        )

        Spacer(Modifier.height(20.dp))

        // ─── Pattern card (mock until enough history) ─────────
        AnimoCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = t.emberGlow,
            borderColor = t.emberMid.copy(alpha = 0.2f),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "◐",
                        color = t.emberDeep,
                        fontSize = 22.sp,
                    )
                    Spacer(Modifier.width(10.dp))
                    MonoLabel("pattern")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Your stress tends to climb around 15:00.",
                    color = t.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = t.fontSans,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Across the last 14 days, your ember dimmed in the early afternoon 9 days out of 14. " +
                            "A 1-min Spark right before that often kept it bright.",
                    color = t.inkSoft,
                    fontSize = 13.sp,
                    fontFamily = t.fontSans,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Pattern from your data, not a prediction.",
                    color = t.inkSoft,
                    fontSize = 11.sp,
                    fontFamily = t.fontMono,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // ─── Log book (NFC scans) ─────────────────────────────
        AnimoCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                MonoLabel("log book")
                Spacer(Modifier.height(6.dp))
                Text(
                    "Every time you tap a wooden log, it lands here.",
                    color = t.inkSoft,
                    fontSize = 13.sp,
                    fontFamily = t.fontSans,
                )
                if (recentScans.isEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Nothing yet — scan one to start.",
                        color = t.inkSoft,
                        fontSize = 13.sp,
                        fontFamily = t.fontSans,
                        fontWeight = FontWeight.Medium,
                    )
                } else {
                    Spacer(Modifier.height(12.dp))
                    recentScans.takeLast(8).reversed().forEach { scan ->
                        ScanRow(scan)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ─── Mood log ──────────────────────────────────
        AnimoCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MonoLabel("mood log")
                    Text(
                        "+ Log",
                        color = t.emberDeep,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = t.fontMono,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(t.emberGlow)
                            .clickable { moodSheetOpen = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Quick check-in. Works even when the sensor is off.",
                    color = t.inkSoft,
                    fontSize = 13.sp,
                    fontFamily = t.fontSans,
                )
                if (recentMoods.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    recentMoods.takeLast(5).reversed().forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                moodEmoji(entry.rating),
                                fontSize = 22.sp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    moodLabel(entry.rating),
                                    color = t.ink,
                                    fontSize = 14.sp,
                                    fontFamily = t.fontSans,
                                    fontWeight = FontWeight.Medium,
                                )
                                if (entry.note.isNotBlank()) {
                                    Text(
                                        entry.note,
                                        color = t.inkSoft,
                                        fontSize = 12.sp,
                                        fontFamily = t.fontSans,
                                        lineHeight = 17.sp,
                                    )
                                }
                            }
                            Text(
                                relativeTime(entry.loggedAtMs),
                                color = t.inkSoft,
                                fontSize = 11.sp,
                                fontFamily = t.fontMono,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ─── Intervention history ────────────────────────────
        AnimoCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                MonoLabel("recent kindling")
                Spacer(Modifier.height(10.dp))
                if (recentInterventions.isEmpty()) {
                    Text(
                        "No exercises logged yet. Pick one from the Tend tab — Animo will record the HRV change here.",
                        color = t.inkSoft,
                        fontSize = 13.sp,
                        fontFamily = t.fontSans,
                        lineHeight = 18.sp,
                    )
                } else {
                    recentInterventions.takeLast(8).reversed().forEach { rec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(t.emberGlow),
                                contentAlignment = Alignment.Center,
                            ) {
                                MiniFlame(score = 70, sizeDp = 18.dp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    rec.title,
                                    color = t.ink,
                                    fontSize = 14.sp,
                                    fontFamily = t.fontSans,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    interventionDeltaLine(rec.rmssdBefore, rec.rmssdAfter, rec.completedAtMs - rec.startedAtMs),
                                    color = t.inkSoft,
                                    fontSize = 12.sp,
                                    fontFamily = t.fontMono,
                                )
                            }
                            Text(
                                relativeTime(rec.completedAtMs),
                                color = t.inkSoft,
                                fontSize = 11.sp,
                                fontFamily = t.fontMono,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ─── AI coach (placeholder) ────────────────────
        AnimoCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { /* coach UI lands with backend */ },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(t.emberGlow),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "✦",
                        color = t.emberDeep,
                        fontSize = 18.sp,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Coach",
                        color = t.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = t.fontSans,
                    )
                    Text(
                        "Ask about your patterns, get an exercise picked for you.",
                        color = t.inkSoft,
                        fontSize = 13.sp,
                        fontFamily = t.fontSans,
                        lineHeight = 18.sp,
                    )
                }
                Chip(text = "Soon", tone = ChipTone.NEUTRAL)
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    if (moodSheetOpen) {
        MoodLogSheet(
            onDismiss = { moodSheetOpen = false },
            onSave = { rating, note ->
                scope.launch { app.moodRepo.add(rating, note) }
                moodSheetOpen = false
            },
        )
    }
}

@Composable
private fun ScanRow(scan: LogScanRecord) {
    val t = LocalAnimoTokens.current
    val cat = scan.category ?: return
    val tint = cat.tint()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(cat.glyph, fontSize = 16.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                cat.displayName,
                color = t.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = t.fontSans,
            )
            Text(
                cat.tagline,
                color = t.inkSoft,
                fontSize = 12.sp,
                fontFamily = t.fontSans,
            )
        }
        Text(
            relativeTime(scan.scannedAtMs),
            color = t.inkSoft,
            fontSize = 11.sp,
            fontFamily = t.fontMono,
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun MoodLogSheet(
    onDismiss: () -> Unit,
    onSave: (rating: Int, note: String) -> Unit,
) {
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = LocalAnimoTokens.current.card,
    ) {
        var rating by remember { mutableIntStateOf(3) }
        var note by remember { mutableStateOf("") }
        val t = LocalAnimoTokens.current

        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .padding(bottom = 32.dp),
        ) {
            MonoLabel("mood check")
            Spacer(Modifier.height(4.dp))
            DisplayText("How's your fire?", fontSize = 28.sp)

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                (1..5).forEach { i ->
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (rating == i) t.emberGlow else t.chipNeutralBg)
                            .clickable { rating = i },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            moodEmoji(i),
                            fontSize = 26.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                moodLabel(rating),
                color = t.ink,
                fontSize = 14.sp,
                fontFamily = t.fontSans,
                fontWeight = FontWeight.Medium,
            )

            Spacer(Modifier.height(16.dp))

            androidx.compose.material3.OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("note (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
            )

            Spacer(Modifier.height(20.dp))
            AnimoButton(
                text = "Save",
                onClick = { onSave(rating, note) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun moodEmoji(rating: Int): String = when (rating) {
    1 -> "◯"
    2 -> "◔"
    3 -> "◐"
    4 -> "◕"
    5 -> "●"
    else -> "◐"
}

private fun moodLabel(rating: Int): String = when (rating) {
    1 -> "Burned out"
    2 -> "Dimming"
    3 -> "Holding"
    4 -> "Steady"
    5 -> "Bright"
    else -> "—"
}

private fun interventionDeltaLine(before: Double?, after: Double?, durationMs: Long): String {
    val mins = (durationMs / 60_000).toInt()
    val secs = ((durationMs / 1000) % 60).toInt()
    val time = "$mins:${"%02d".format(secs)}"
    if (before == null || after == null || before <= 0 || after <= 0) {
        return "no HRV reading · $time"
    }
    val delta = (after - before).toInt()
    val sign = if (delta >= 0) "+" else ""
    return "$sign$delta ms RMSSD · $time"
}

/**
 * Casual relative timestamp — "just now", "12m ago", "2h ago", "yesterday",
 * "Mar 14". Designed for at-a-glance log skim, not exact timekeeping.
 */
private fun relativeTime(epochMs: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - epochMs
    val absDiff = abs(diff)
    return when {
        absDiff < 60_000L -> "just now"
        absDiff < 60 * 60_000L -> "${absDiff / 60_000L}m ago"
        absDiff < 24 * 60 * 60_000L -> "${absDiff / (60 * 60_000L)}h ago"
        absDiff < 48 * 60 * 60_000L -> "yesterday"
        absDiff < 7 * 24 * 60 * 60_000L -> "${absDiff / (24 * 60 * 60_000L)}d ago"
        else -> {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = epochMs }
            val month = listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")[cal.get(java.util.Calendar.MONTH)]
            "$month ${cal.get(java.util.Calendar.DAY_OF_MONTH)}"
        }
    }
}
