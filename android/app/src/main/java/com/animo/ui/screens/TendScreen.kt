package com.animo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import com.animo.data.models.SensorState
import com.animo.data.repo.InterventionRecord
import com.animo.ui.components.*
import com.animo.ui.screens.interventions.*
import com.animo.ui.theme.LocalAnimoTokens
import kotlinx.coroutines.launch

/**
 * Kindling library. Twelve research-backed interventions grouped by effort
 * tier (Spark / Tend / Hearth). Tap a row → full-screen exercise overlay.
 *
 * Privacy-first: every exercise is private to the user. The post-screen shows
 * only the user's own HRV delta — never compared to anyone else.
 *
 * If `autoLaunch` is non-null (e.g. requested by a wooden-log NFC scan), the
 * matching intervention opens automatically on first composition.
 */
@Composable
fun TendScreen(
    sensorState: SensorState,
    autoLaunch: InterventionMeta? = null,
    onAutoLaunchHandled: () -> Unit = {},
) {
    val t = LocalAnimoTokens.current
    val app = LocalContext.current.applicationContext as AnimoApp
    val scope = rememberCoroutineScope()

    var active by remember { mutableStateOf<InterventionMeta?>(null) }
    var activeStartedAtMs by remember { mutableLongStateOf(0L) }
    val hrAtStart = remember { mutableStateOf<Int?>(null) }

    // Honour an external auto-launch request once. Clear it so we don't
    // re-open the same intervention on every recomposition.
    LaunchedEffect(autoLaunch) {
        if (autoLaunch != null && active == null) {
            active = autoLaunch
            activeStartedAtMs = System.currentTimeMillis()
            hrAtStart.value = sensorState.currentHr.takeIf { it > 0 }
            onAutoLaunchHandled()
        }
    }

    if (active != null) {
        InterventionRouter(
            meta = active!!,
            sensorState = sensorState,
            onClose = { active = null },
            onLogged = { rmssdBefore, rmssdAfter ->
                val meta = active ?: return@InterventionRouter
                scope.launch {
                    app.interventionRepo.log(
                        InterventionRecord(
                            interventionId = meta.id,
                            title = meta.title,
                            startedAtMs = activeStartedAtMs,
                            completedAtMs = System.currentTimeMillis(),
                            rmssdBefore = rmssdBefore,
                            rmssdAfter = rmssdAfter,
                            hrBefore = hrAtStart.value,
                            hrAfter = sensorState.currentHr.takeIf { it > 0 },
                        )
                    )
                }
            },
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bgWarm)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        MonoLabel("kindling")
        Spacer(Modifier.height(12.dp))
        DisplayText("Feed the fire.", fontSize = 34.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            "Twelve research-backed exercises. Pick by how much time and energy you have.",
            color = t.inkSoft,
            fontSize = 14.sp,
            fontFamily = t.fontSans,
            lineHeight = 20.sp,
        )

        Spacer(Modifier.height(24.dp))

        TierSection(
            tier = Tier.SPARK,
            description = "Quick reset. Anywhere, no setup.",
            interventions = Interventions.byTier(Tier.SPARK),
            onPick = { meta ->
                active = meta
                activeStartedAtMs = System.currentTimeMillis()
                hrAtStart.value = sensorState.currentHr.takeIf { it > 0 }
            },
        )
        Spacer(Modifier.height(20.dp))
        TierSection(
            tier = Tier.TEND,
            description = "A real break. Find a chair, close your eyes if you can.",
            interventions = Interventions.byTier(Tier.TEND),
            onPick = { meta ->
                active = meta
                activeStartedAtMs = System.currentTimeMillis()
                hrAtStart.value = sensorState.currentHr.takeIf { it > 0 }
            },
        )
        Spacer(Modifier.height(20.dp))
        TierSection(
            tier = Tier.HEARTH,
            description = "Deeper restoration. Find a quiet corner.",
            interventions = Interventions.byTier(Tier.HEARTH),
            onPick = { meta ->
                active = meta
                activeStartedAtMs = System.currentTimeMillis()
                hrAtStart.value = sensorState.currentHr.takeIf { it > 0 }
            },
        )

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun TierSection(
    tier: Tier,
    description: String,
    interventions: List<InterventionMeta>,
    onPick: (InterventionMeta) -> Unit,
) {
    val t = LocalAnimoTokens.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                Text(
                    text = tier.label,
                    color = t.emberDeep,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = t.fontDisplay,
                )
                Spacer(Modifier.height(2.dp))
                MonoLabel(tier.sub)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            description,
            color = t.inkSoft,
            fontSize = 13.sp,
            fontFamily = t.fontSans,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            interventions.forEach { it ->
                InterventionRow(it, onClick = { onPick(it) })
            }
        }
    }
}

@Composable
private fun InterventionRow(
    meta: InterventionMeta,
    onClick: () -> Unit,
) {
    val t = LocalAnimoTokens.current
    AnimoCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(t.emberGlow),
                contentAlignment = Alignment.Center,
            ) {
                MiniFlame(
                    score = scoreForKind(meta),
                    sizeDp = 24.dp,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    meta.title,
                    color = t.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = t.fontSans,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    meta.tagline,
                    color = t.inkSoft,
                    fontSize = 13.sp,
                    fontFamily = t.fontSans,
                    lineHeight = 18.sp,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                if (meta.durationSec >= 60) "${meta.durationSec / 60} min"
                else "${meta.durationSec}s",
                color = t.inkSoft,
                fontSize = 12.sp,
                fontFamily = t.fontMono,
                letterSpacing = 0.5.sp,
            )
        }
    }
}

/**
 * Static "score" used to colour the mini-flame icon for each intervention card.
 * Higher = brighter flame. Hearth-tier exercises get the brightest flames.
 */
private fun scoreForKind(meta: InterventionMeta): Int = when (meta.tier) {
    Tier.SPARK -> 50
    Tier.TEND -> 70
    Tier.HEARTH -> 90
}

/**
 * Picks the right exercise UI for an intervention based on its kind.
 * `onLogged` fires when the exercise reaches its post-screen with the
 * captured HRV deltas — TendScreen uses this to persist the session.
 */
@Composable
private fun InterventionRouter(
    meta: InterventionMeta,
    sensorState: SensorState,
    onClose: () -> Unit,
    onLogged: (rmssdBefore: Double?, rmssdAfter: Double?) -> Unit,
) {
    when (meta.kind) {
        InterventionKind.PACED_BREATH -> {
            val pattern = BreathPatterns.forIntervention(meta.id) ?: return
            PacedBreathingExercise(
                meta = meta,
                pattern = pattern,
                sensorState = sensorState,
                biofeedback = false,
                onClose = onClose,
                onComplete = onLogged,
            )
        }
        InterventionKind.COHERENT_BREATH -> {
            val pattern = BreathPatterns.forIntervention(meta.id) ?: return
            PacedBreathingExercise(
                meta = meta,
                pattern = pattern,
                sensorState = sensorState,
                biofeedback = true,
                onClose = onClose,
                onComplete = onLogged,
            )
        }
        InterventionKind.GROUNDING_54321 -> {
            GroundingExercise(
                sensorState = sensorState,
                onClose = onClose,
                onComplete = onLogged,
            )
        }
        InterventionKind.COLD_SPLASH -> {
            ColdSplashExercise(
                sensorState = sensorState,
                onClose = onClose,
                onComplete = onLogged,
            )
        }
        InterventionKind.GUIDED_SEQUENCE -> {
            GuidedSequenceExercise(
                meta = meta,
                sensorState = sensorState,
                onClose = onClose,
                onComplete = onLogged,
            )
        }
    }
}
