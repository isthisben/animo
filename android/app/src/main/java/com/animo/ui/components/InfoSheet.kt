package com.animo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.ui.theme.LocalAnimoTokens

/**
 * MetricInfo describes one tappable metric: what it is, how it's computed,
 * how to read the current value, and a research source. Every InfoChip on the
 * dashboard binds to one of these.
 */
data class MetricInfo(
    val name: String,
    val whatItIs: String,
    val howItWorks: String,        // formula/method in plain English
    val howToRead: String,         // what good/bad/typical looks like
    val source: String? = null,    // citation hint
)

/**
 * Small (i) icon that opens a bottom sheet describing the metric. Use this
 * next to every numeric readout on the dashboard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoChip(
    info: MetricInfo,
    modifier: Modifier = Modifier,
) {
    val t = LocalAnimoTokens.current
    var open by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Box(
        modifier = modifier
            .size(20.dp)
            .clip(RoundedCornerShape(50))
            .background(t.chipNeutralBg)
            .clickable { open = true },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "i",
            color = t.inkSoft,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = t.fontMono,
        )
    }

    if (open) {
        ModalBottomSheet(
            onDismissRequest = { open = false },
            sheetState = sheetState,
            containerColor = t.card,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .padding(bottom = 32.dp),
            ) {
                MonoLabel("metric")
                Spacer(Modifier.height(4.dp))
                DisplayText(info.name, fontSize = 32.sp)
                Spacer(Modifier.height(20.dp))

                InfoBlock("What it is", info.whatItIs)
                Spacer(Modifier.height(14.dp))
                InfoBlock("How it works", info.howItWorks, mono = true)
                Spacer(Modifier.height(14.dp))
                InfoBlock("How to read it", info.howToRead)
                if (info.source != null) {
                    Spacer(Modifier.height(14.dp))
                    InfoBlock("Source", info.source, soft = true)
                }
            }
        }
    }
}

@Composable
private fun InfoBlock(
    label: String,
    body: String,
    mono: Boolean = false,
    soft: Boolean = false,
) {
    val t = LocalAnimoTokens.current
    Column {
        MonoLabel(label)
        Spacer(Modifier.height(6.dp))
        Text(
            body,
            color = if (soft) t.inkSoft else t.ink,
            fontSize = if (mono) 13.sp else 14.sp,
            lineHeight = if (mono) 19.sp else 21.sp,
            fontFamily = if (mono) t.fontMono else t.fontSans,
        )
    }
}

/** Catalog of metric explanations. Add to this list — never duplicate strings inline. */
object MetricCatalog {
    val rmssd = MetricInfo(
        name = "RMSSD",
        whatItIs = "Root Mean Square of Successive Differences. The gold-standard short-term HRV metric. " +
                "Reflects parasympathetic (vagal) activity — the rest-and-digest side of your nervous system.",
        howItWorks = "Take the time between each heartbeat (PPI). " +
                "Compute the difference between every adjacent pair. " +
                "Square them, average, take the square root.\n\n" +
                "RMSSD = √( mean( (PPIᵢ₊₁ − PPIᵢ)² ) )\n\n" +
                "Computed over a rolling 2-minute window of clean samples.",
        howToRead = "Higher RMSSD = more recovered, more relaxed. " +
                "Typical resting range is 20–80 ms but varies hugely between people. " +
                "Yours becomes meaningful once Animo learns your personal baseline.",
        source = "Shaffer & Ginsberg, 2017 — \"An Overview of Heart Rate Variability Metrics and Norms\"",
    )

    val sdnn = MetricInfo(
        name = "SDNN",
        whatItIs = "Standard Deviation of Normal-to-Normal intervals. Captures total HRV — " +
                "everything from second-to-second vagal tone up to slower hormonal swings.",
        howItWorks = "Compute the standard deviation of all PPI values in the rolling window.\n\n" +
                "SDNN = √( mean( (PPIᵢ − PPI̅)² ) )\n\n" +
                "Most meaningful over 5-minute windows. The 2-min window here is a faster proxy.",
        howToRead = "SDNN tracks broader autonomic balance. Drops alongside RMSSD when you're stressed; " +
                "drops alone when you're physically active without acute stress.",
        source = "Task Force of the European Society of Cardiology, 1996",
    )

    val meanHr = MetricInfo(
        name = "Heart rate",
        whatItIs = "Beats per minute, averaged over the rolling 2-min window. " +
                "Smoother than the instant-by-instant number — useful for spotting trends.",
        howItWorks = "HR = 60000 ÷ mean(PPI in ms).",
        howToRead = "Resting adult HR is typically 50–80 bpm. Each person's resting baseline differs " +
                "by ~15 bpm depending on fitness, hydration, sleep, and time of day.",
    )

    val stressScore = MetricInfo(
        name = "Stress score",
        whatItIs = "A 0–100 number showing how far your current HRV is from your personal baseline. " +
                "0 = deeply recovered, 100 = sustained sympathetic activation.",
        howItWorks = "score = clamp(0, 100, 50 + (baseline_RMSSD − current_RMSSD) ÷ baseline_std × 25)\n\n" +
                "Until Animo has 5+ shifts of your data, baseline = 40 ms / 12 ms (a generic average).",
        howToRead = "0–30 relaxed · 30–55 normal working · 55–75 stressed · 75–100 sustained stress, take a real break.",
    )

    val recoverySlope = MetricInfo(
        name = "Recovery slope",
        whatItIs = "How fast your HRV is moving — climbing back up means you're recovering, " +
                "trending down means stress is building up across the shift.",
        howItWorks = "Linear regression of RMSSD over the last ~10 minutes. " +
                "Reported as ms / minute. +0.5 ms/min = comfortably recovering. −0.5 = building strain.",
        howToRead = "Stable around zero = holding. Strongly negative = a break is overdue. " +
                "Strongly positive = whatever you just did is working — keep going.",
    )

    val respirationRate = MetricInfo(
        name = "Respiration rate",
        whatItIs = "Breaths per minute, derived from the rhythmic effect of breathing on heart rate " +
                "(respiratory sinus arrhythmia).",
        howItWorks = "Find the dominant frequency in the 0.1–0.5 Hz band of your HR variability. " +
                "Multiply by 60 → breaths per minute. Needs ~60 s of clean samples to converge.",
        howToRead = "Adult resting rate is 12–20 bpm. Around 5–6 bpm during paced breathing means " +
                "you've hit the resonance frequency — peak HRV biofeedback territory.",
    )

    val signalQuality = MetricInfo(
        name = "Signal quality",
        whatItIs = "How clean your last 30 seconds of pulse data is. Movement, loose strap, " +
                "or weak skin contact corrupts samples.",
        howItWorks = "Polar tags each pulse interval with a `blockerBit` flag when it detects " +
                "motion artifact. Quality = (good samples) ÷ (all samples) over the last 30 s.",
        howToRead = "Above 80% = trust the readings. Below 50% = the strap is moving — tighten or " +
                "stay still. Below 20% = nothing computed is meaningful right now.",
    )

    val sampleCount = MetricInfo(
        name = "Pulse samples",
        whatItIs = "Number of clean heartbeats currently sitting in the rolling 2-minute window.",
        howItWorks = "Each PPI sample = one heartbeat. The window holds the last 2 minutes of " +
                "good (non-blocked) samples. At rest you'll see 100–160 samples once warmed up.",
        howToRead = "Below 30 = warming up or noisy. 60+ = full-fidelity HRV math.",
    )
}
