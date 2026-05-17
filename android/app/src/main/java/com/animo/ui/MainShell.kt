package com.animo.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.animo.data.models.SensorState
import com.animo.ui.components.AnimoTab
import com.animo.ui.components.AnimoTabBar
import com.animo.ui.screens.*
import com.animo.ui.screens.interventions.Interventions

/**
 * The post-connect shell: tabbed container with Hearth as the default.
 * Tabs: Hearth · Tend · Insights · Me. Pulse opens as a full-screen overlay
 * from Hearth's pulse tile (it's a detail view, not a destination).
 *
 * `pendingInterventionId` lets a parent (e.g. the NFC scan handler) request
 * an intervention launch. When set, we route to Tend and auto-open it.
 *
 * Privacy-first: no Shift tab, no peer data anywhere.
 */
@Composable
fun MainShell(
    sensorState: SensorState,
    userName: String?,
    onDisconnect: () -> Unit,
    onReconnect: () -> Unit,
    pendingInterventionId: String? = null,
    onPendingHandled: () -> Unit = {},
) {
    var current by remember { mutableStateOf(AnimoTab.HEARTH) }
    var showPulse by remember { mutableStateOf(false) }

    // Intervention requested from outside (NFC scan, future deep link, etc.).
    // Translate id → meta and route to Tend with it pre-selected.
    var requestedIntervention by remember { mutableStateOf<com.animo.ui.screens.interventions.InterventionMeta?>(null) }
    LaunchedEffect(pendingInterventionId) {
        val id = pendingInterventionId
        if (id != null) {
            val meta = Interventions.all.firstOrNull { it.id == id }
            if (meta != null) {
                requestedIntervention = meta
                current = AnimoTab.TEND
            }
            onPendingHandled()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = current,
                    transitionSpec = {
                        fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(180, easing = FastOutSlowInEasing))
                    },
                    label = "tabSwitch",
                ) { target ->
                    when (target) {
                        AnimoTab.HEARTH -> HearthScreen(
                            sensorState = sensorState,
                            userName = userName,
                            onOpenEmber = { current = AnimoTab.EMBER },
                            onOpenPulse = { showPulse = true },
                            onOpenTend = { current = AnimoTab.TEND },
                            onOpenInsights = { current = AnimoTab.INSIGHTS },
                        )
                        AnimoTab.TEND -> TendScreen(
                            sensorState = sensorState,
                            autoLaunch = requestedIntervention,
                            onAutoLaunchHandled = { requestedIntervention = null },
                        )
                        AnimoTab.INSIGHTS -> InsightsScreen(sensorState = sensorState)
                        AnimoTab.EMBER -> EmberScreen(
                            sensorState = sensorState,
                            onDisconnect = onDisconnect,
                            onConnectSensor = onReconnect,
                        )
                    }
                }
            }
            AnimoTabBar(current = current, onTabChange = { current = it })
        }

        AnimatedVisibility(
            visible = showPulse,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            PulseScreen(
                sensorState = sensorState,
                onClose = { showPulse = false },
            )
        }
    }
}
