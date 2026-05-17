package com.animo.ui.screens.interventions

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
import com.animo.ui.theme.LocalAnimoTokens

/**
 * 5-4-3-2-1 sensory inventory. The user taps once to confirm each notice.
 * Total of 15 taps (5+4+3+2+1). Designed to interrupt rumination by
 * forcing sensory attention.
 */
@Composable
fun GroundingExercise(
    sensorState: SensorState?,
    onClose: () -> Unit,
    onComplete: (rmssdBefore: Double?, rmssdAfter: Double?) -> Unit,
) {
    val meta = Interventions.GROUNDING_54321
    var rmssdBefore by remember { mutableStateOf<Double?>(null) }
    var rmssdAfter by remember { mutableStateOf<Double?>(null) }

    InterventionScaffold(
        meta = meta,
        onClose = onClose,
        onComplete = { onComplete(rmssdBefore, rmssdAfter) },
        rmssdBefore = rmssdBefore,
        rmssdAfter = rmssdAfter,
        active = { onFinish ->
            GroundingActive(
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

private data class GroundingStage(val sense: String, val count: Int, val verb: String)

private val stages = listOf(
    GroundingStage("see", 5, "Notice"),
    GroundingStage("touch", 4, "Feel"),
    GroundingStage("hear", 3, "Listen for"),
    GroundingStage("smell", 2, "Notice"),
    GroundingStage("taste", 1, "Notice"),
)

@Composable
private fun GroundingActive(
    onFinish: (Double?, Double?) -> Unit,
    onClose: () -> Unit,
    sensorState: SensorState?,
) {
    val t = LocalAnimoTokens.current
    val rmssdAtStart = remember { sensorState?.rmssd?.takeIf { it > 0 } }

    var stageIdx by remember { mutableIntStateOf(0) }
    var counted by remember { mutableIntStateOf(0) }

    val stage = stages[stageIdx]
    val isLastStage = stageIdx == stages.lastIndex
    val stageDone = counted >= stage.count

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
            ActiveHeader(label = "5-4-3-2-1 grounding")

            Spacer(Modifier.height(28.dp))

            // Big number — how many you still need to find
            Text(
                "${stage.count - counted}",
                color = Color(0xFFFFD36B),
                fontSize = 140.sp,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Medium,
                fontFamily = t.fontDisplay,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "things you can ${stage.sense}",
                color = Color(0xFFFDEAD0),
                fontSize = 22.sp,
                fontFamily = t.fontSans,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "${stage.verb} one. Tap to count.",
                color = Color(0xAAFFF5E6),
                fontSize = 14.sp,
                fontFamily = t.fontSans,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(40.dp))

            // Tap target
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (stageDone) Color(0x44FFD36B) else Color(0xFFFFD36B))
                    .clickable(enabled = !stageDone) { counted += 1 },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (stageDone) "✓" else "+1",
                    color = t.inkDark,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = t.fontDisplay,
                )
            }

            Spacer(Modifier.height(24.dp))

            // Stage progress
            Row {
                stages.forEachIndexed { i, _ ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(8.dp)
                            .background(
                                if (i <= stageIdx) Color(0xFFFFD36B) else Color(0x44FFF5E6),
                                shape = androidx.compose.foundation.shape.CircleShape,
                            )
                    )
                }
            }
        }

        Box(modifier = Modifier.padding(20.dp)) {
            if (stageDone) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFFD36B))
                        .clickable {
                            if (isLastStage) {
                                onFinish(rmssdAtStart, sensorState?.rmssd?.takeIf { it > 0 })
                            } else {
                                stageIdx += 1
                                counted = 0
                            }
                        }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isLastStage) "Done · finish" else "Next sense",
                        color = t.inkDark,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = t.fontSans,
                    )
                }
            } else {
                EndExerciseButton(
                    isComplete = false,
                    onClick = { onFinish(rmssdAtStart, sensorState?.rmssd?.takeIf { it > 0 }) },
                )
            }
        }
    }
}
