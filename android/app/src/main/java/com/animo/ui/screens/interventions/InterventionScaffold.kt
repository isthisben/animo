package com.animo.ui.screens.interventions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.animo.ui.theme.LocalAnimoTokens

/**
 * Top-level state machine every intervention follows: PRE → ACTIVE → POST.
 * The scaffold owns the dark background, close button, and bottom action bar.
 * Each intervention plugs into the [active] slot.
 */
enum class ExercisePhase { PRE, ACTIVE, POST }

@Composable
fun InterventionScaffold(
    meta: InterventionMeta,
    onClose: () -> Unit,
    onComplete: () -> Unit,
    rmssdBefore: Double? = null,
    rmssdAfter: Double? = null,
    active: @Composable (onFinish: () -> Unit) -> Unit,
) {
    var phase by remember { mutableStateOf(ExercisePhase.PRE) }

    when (phase) {
        ExercisePhase.PRE -> PreScreen(
            meta = meta,
            onClose = onClose,
            onStart = { phase = ExercisePhase.ACTIVE },
        )
        ExercisePhase.ACTIVE -> active { phase = ExercisePhase.POST }
        ExercisePhase.POST -> PostScreen(
            meta = meta,
            rmssdBefore = rmssdBefore,
            rmssdAfter = rmssdAfter,
            onDone = {
                onComplete()
                onClose()
            },
        )
    }
}

@Composable
private fun PreScreen(
    meta: InterventionMeta,
    onClose: () -> Unit,
    onStart: () -> Unit,
) {
    val t = LocalAnimoTokens.current
    var showHow by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.inkDark)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            "✕",
            color = Color(0xCCFFF5E6),
            fontSize = 22.sp,
            modifier = Modifier.clickable(onClick = onClose),
        )

        Spacer(Modifier.height(40.dp))

        Text(
            text = meta.tier.label.uppercase() + " · " + meta.tier.sub,
            color = Color(0xFFFFD36B),
            fontSize = 11.sp,
            letterSpacing = 2.sp,
            fontFamily = t.fontMono,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = meta.title,
            color = Color(0xFFFDEAD0),
            fontSize = 36.sp,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Medium,
            fontFamily = t.fontDisplay,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = meta.tagline,
            color = Color(0xCCFFF5E6),
            fontSize = 15.sp,
            fontFamily = t.fontSans,
        )

        Spacer(Modifier.height(24.dp))

        Row {
            Pill(
                "${meta.durationSec / 60} min",
                bg = Color(0xFF2A1F13),
                fg = Color(0xFFFDEAD0),
            )
        }

        Spacer(Modifier.height(28.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF2A1F13))
                .clickable { showHow = !showHow }
                .padding(16.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "How this works",
                        color = Color(0xFFFFD36B),
                        fontSize = 11.sp,
                        letterSpacing = 1.5.sp,
                        fontFamily = t.fontMono,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        if (showHow) "−" else "+",
                        color = Color(0xFFFDEAD0),
                        fontSize = 18.sp,
                    )
                }
                if (showHow) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        meta.howItWorks,
                        color = Color(0xCCFFF5E6),
                        fontSize = 13.sp,
                        fontFamily = t.fontSans,
                        lineHeight = 19.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Source: ${meta.source}",
                        color = Color(0x88FFF5E6),
                        fontSize = 11.sp,
                        fontFamily = t.fontMono,
                        lineHeight = 16.sp,
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(40.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFFD36B))
                .clickable(onClick = onStart)
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Begin",
                color = t.inkDark,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = t.fontSans,
            )
        }
    }
}

@Composable
private fun PostScreen(
    meta: InterventionMeta,
    rmssdBefore: Double?,
    rmssdAfter: Double?,
    onDone: () -> Unit,
) {
    val t = LocalAnimoTokens.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.inkDark)
            .padding(24.dp),
    ) {
        Spacer(Modifier.height(40.dp))

        Text(
            "DONE",
            color = Color(0xFFFFD36B),
            fontSize = 11.sp,
            letterSpacing = 2.sp,
            fontFamily = t.fontMono,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Nice work.",
            color = Color(0xFFFDEAD0),
            fontSize = 40.sp,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Medium,
            fontFamily = t.fontDisplay,
        )

        Spacer(Modifier.height(28.dp))

        if (rmssdBefore != null && rmssdAfter != null && rmssdBefore > 0 && rmssdAfter > 0) {
            val delta = (rmssdAfter - rmssdBefore).toInt()
            val sign = if (delta >= 0) "+" else ""
            Text(
                "Your HRV during ${meta.title.lowercase()}",
                color = Color(0xCCFFF5E6),
                fontSize = 13.sp,
                fontFamily = t.fontSans,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "${rmssdBefore.toInt()} → ${rmssdAfter.toInt()} ms",
                    color = Color(0xFFFDEAD0),
                    fontSize = 28.sp,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    fontFamily = t.fontDisplay,
                )
                Spacer(Modifier.width(10.dp))
                Pill(
                    text = "$sign$delta",
                    bg = if (delta >= 0) Color(0x33FFD36B) else Color(0x338A1E0A),
                    fg = if (delta >= 0) Color(0xFFFFD36B) else Color(0xFFFFC9BB),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (delta >= 5) "Strong recovery — that worked."
                else if (delta >= 0) "Holding steady."
                else "Reading didn't change much. The benefit may show up in the next few minutes.",
                color = Color(0xAAFFF5E6),
                fontSize = 13.sp,
                fontFamily = t.fontSans,
                lineHeight = 18.sp,
            )
        } else {
            Text(
                "Sensor wasn't connected — no HRV delta this session. " +
                        "Connect the Polar to see the recovery readout.",
                color = Color(0xAAFFF5E6),
                fontSize = 13.sp,
                fontFamily = t.fontSans,
                lineHeight = 18.sp,
            )
        }

        Spacer(Modifier.weight(1f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFFD36B))
                .clickable(onClick = onDone)
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Done",
                color = t.inkDark,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = t.fontSans,
            )
        }
    }
}

@Composable
fun Pill(text: String, bg: Color, fg: Color) {
    val t = LocalAnimoTokens.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = text.uppercase(),
            color = fg,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            fontFamily = t.fontMono,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** Bottom "End early" / "End · nice work" button used by every active phase. */
@Composable
fun EndExerciseButton(
    isComplete: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalAnimoTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFFFD36B))
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (isComplete) "End · nice work" else "End early",
            color = t.inkDark,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = t.fontSans,
        )
    }
}

/** Centered text used during active phase headers. */
@Composable
fun ActiveHeader(label: String, sub: String? = null) {
    val t = LocalAnimoTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            label,
            color = Color(0xAAFFF5E6),
            fontSize = 12.sp,
            letterSpacing = 2.sp,
            fontFamily = t.fontMono,
            textAlign = TextAlign.Center,
        )
        if (sub != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                sub,
                color = Color(0x88FFF5E6),
                fontSize = 11.sp,
                fontFamily = t.fontMono,
                letterSpacing = 1.sp,
            )
        }
    }
}
