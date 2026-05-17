package com.animo.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.animo.ui.theme.FlameColors
import com.animo.ui.theme.FlamePalette
import com.animo.ui.theme.colors
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class FlameVariant { REALISTIC, ABSTRACT, PARTICLE }

/**
 * Animated fire metaphor. `score` 0-100 drives size, opacity, flicker cadence.
 * Layered radial-gradient blobs approximated in Compose — see DESIGN.md.
 */
@Composable
fun Flame(
    score: Int,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 180.dp,
    variant: FlameVariant = FlameVariant.REALISTIC,
    palette: FlamePalette = FlamePalette.EMBER,
) {
    val s = (score.coerceIn(0, 100) / 100f).coerceAtLeast(0.05f)
    val p = palette.colors()
    when (variant) {
        FlameVariant.REALISTIC -> RealisticFlame(s, sizeDp, p, modifier)
        FlameVariant.ABSTRACT -> AbstractFlame(s, sizeDp, p, modifier)
        FlameVariant.PARTICLE -> RealisticFlame(s, sizeDp, p, modifier) // fallback for now
    }
}

@Composable
private fun RealisticFlame(
    s: Float,
    sizeDp: Dp,
    p: FlameColors,
    modifier: Modifier,
) {
    val transition = rememberInfiniteTransition(label = "flame")

    // Outer flicker (slowest)
    val outerScaleY by transition.animateFloat(
        initialValue = 0.96f, targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween((1800 - s * 400).toInt().coerceAtLeast(1200), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "outerScaleY",
    )
    val outerScaleX by transition.animateFloat(
        initialValue = 1.03f, targetValue = 0.97f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "outerScaleX",
    )
    val outerOpacity by transition.animateFloat(
        initialValue = 1f, targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "outerOpacity",
    )

    // Inner flicker (faster, reversed)
    val innerScaleY by transition.animateFloat(
        initialValue = 1.05f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween((1400 - s * 300).toInt().coerceAtLeast(900), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "innerScaleY",
    )

    // Core flicker (fastest)
    val coreScaleY by transition.animateFloat(
        initialValue = 0.92f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "coreScaleY",
    )

    // Ember bed pulse
    val emberPulse by transition.animateFloat(
        initialValue = 0.7f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "emberPulse",
    )

    // Breath halo — slow 10s cycle (5s expand + 5s contract). Independent of
    // score/HR; the room is always breathing, even sensor-off. Sits behind
    // every other layer as the app's signature ambient element.
    val haloProgress by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathHalo",
    )

    // Dimensions — match prototype ratios
    val h = sizeDp * (0.4f + s * 0.55f)
    val w = sizeDp * (0.5f + s * 0.25f)
    val flameShape = RoundedCornerShape(
        topStartPercent = 50, topEndPercent = 50,
        bottomStartPercent = 45, bottomEndPercent = 45,
    )
    val density = LocalDensity.current
    val glowRadiusPx = with(density) { (sizeDp * 0.45f).toPx() }

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Breath halo — only on big flames so list-item flames stay clean.
        // Sits at the very back; pulses on a 10s cycle.
        if (sizeDp >= 100.dp) {
            Box(
                modifier = Modifier
                    .padding(bottom = sizeDp * 0.08f)
                    .size(width = sizeDp * 1.0f, height = sizeDp * 0.78f)
                    .graphicsLayer {
                        val scale = 0.94f + haloProgress * 0.12f
                        scaleX = scale
                        scaleY = scale
                        alpha = 0.06f + haloProgress * 0.14f
                    }
                    .blur(32.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(p.glow, Color.Transparent),
                        )
                    )
            )
        }

        // Ambient glow — wide ellipse behind everything
        Box(
            modifier = Modifier
                .padding(bottom = sizeDp * 0.1f)
                .size(width = sizeDp * 0.9f, height = sizeDp * 0.6f)
                .blur(20.dp)
                .graphicsLayer { alpha = 0.6f + s * 0.4f }
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.radialGradient(
                        colors = listOf(p.glow, Color.Transparent),
                        radius = glowRadiusPx,
                    )
                )
        )

        // Outer flame
        Box(
            modifier = Modifier
                .padding(bottom = sizeDp * 0.1f)
                .size(width = w, height = h)
                .graphicsLayer {
                    scaleY = outerScaleY
                    scaleX = outerScaleX
                    alpha = outerOpacity
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
                .blur((3 + s * 2).dp)
                .clip(flameShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            p.hot.copy(alpha = 0.3f),
                            p.mid,
                            p.base,
                        ),
                        startY = 0f,
                        endY = Float.POSITIVE_INFINITY,
                    )
                )
        )

        // Inner flame
        Box(
            modifier = Modifier
                .padding(bottom = sizeDp * 0.12f)
                .size(width = w * 0.6f, height = h * 0.75f)
                .graphicsLayer {
                    scaleY = innerScaleY
                    scaleX = 2f - innerScaleY
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
                .blur((1.5f + s).dp)
                .clip(flameShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            p.core.copy(alpha = 0.4f),
                            p.hot,
                            p.mid,
                        ),
                    )
                )
        )

        // Core hot spot
        Box(
            modifier = Modifier
                .padding(bottom = sizeDp * 0.14f)
                .size(width = w * 0.25f, height = h * 0.4f)
                .graphicsLayer {
                    scaleY = coreScaleY
                    alpha = s
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
                .blur(1.dp)
                .clip(flameShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, p.core, p.hot),
                    )
                )
        )

        // Log base
        Box(
            modifier = Modifier
                .padding(bottom = sizeDp * 0.05f)
                .size(width = sizeDp * 0.75f, height = sizeDp * 0.08f)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.verticalGradient(listOf(p.ash, Color(0xFF2A1810)))
                )
        )

        // Ember bed
        Box(
            modifier = Modifier
                .padding(bottom = sizeDp * 0.08f)
                .size(width = sizeDp * 0.65f, height = 6.dp)
                .graphicsLayer { alpha = emberPulse }
                .blur(2.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, p.hot, p.base, p.deep, Color.Transparent),
                    )
                )
        )

        // Spark layer — only on big flames so the list-item flames stay clean.
        if (sizeDp >= 100.dp) {
            SparkLayer(score = (s * 100).toInt(), sizeDp = sizeDp, p = p)
        }
    }
}

/**
 * Rising-ember particle layer. Sits in front of the flame, draws ~10 small
 * sparks that float up from the log base and fade out. Counts and brightness
 * scale with score — a calm fire has fewer / dimmer embers, a strong fire
 * throws more.
 */
@Composable
private fun SparkLayer(score: Int, sizeDp: Dp, p: FlameColors) {
    val s = (score.coerceIn(0, 100) / 100f).coerceAtLeast(0.1f)
    val transition = rememberInfiniteTransition(label = "sparks")
    val tick by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sparkTick",
    )

    // Generate fixed particle params once — same flame, same particles per frame.
    val count = (6 + s * 8).toInt().coerceAtLeast(4)
    val particles = remember(count) { generateSparks(count) }

    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val baseY = h * 0.82f       // start a bit above the log
        val topY = h * 0.05f
        val ampPx = w * 0.22f       // horizontal jitter scale

        for (sp in particles) {
            // Each spark has its own phase offset so they're staggered.
            val age = ((tick + sp.phase) % 1f)

            val y = baseY + (topY - baseY) * age
            val xJitter = sp.amplitude * ampPx * sin((age * 4f + sp.phase * 6f) * PI).toFloat()
            val x = w * 0.5f + xJitter

            // Alpha envelope: fade in fast, hold, fade out toward top.
            val alpha = (when {
                age < 0.10f -> age / 0.10f
                age < 0.65f -> 1f
                else -> ((1f - age) / 0.35f).coerceAtLeast(0f)
            }) * sp.brightness * (0.5f + s * 0.5f)

            val radiusPx = (1.6f + sp.size * 1.8f) * (1f - age * 0.4f)

            // Two passes — small bright core + soft outer glow.
            drawCircle(
                color = p.core.copy(alpha = (alpha * 0.55f).coerceIn(0f, 1f)),
                radius = radiusPx * 2.2f,
                center = Offset(x, y),
            )
            drawCircle(
                color = p.hot.copy(alpha = alpha.coerceIn(0f, 1f)),
                radius = radiusPx,
                center = Offset(x, y),
            )
        }
    }
}

private data class Spark(
    val phase: Float,
    val amplitude: Float,
    val size: Float,
    val brightness: Float,
)

/** Deterministic spark params seeded by index so the same flame draws the same. */
private fun generateSparks(count: Int): List<Spark> = (0 until count).map { i ->
    val rng = Random(i * 7919 + 31)
    Spark(
        phase = rng.nextFloat(),
        amplitude = rng.nextFloat() * 1.4f - 0.7f,    // -0.7..0.7 of ampPx
        size = rng.nextFloat(),
        brightness = 0.55f + rng.nextFloat() * 0.45f,
    )
}

@Composable
private fun AbstractFlame(
    s: Float,
    sizeDp: Dp,
    p: FlameColors,
    modifier: Modifier,
) {
    val transition = rememberInfiniteTransition(label = "abstractFlame")
    val pulse by transition.animateFloat(
        initialValue = 1f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(sizeDp * (0.55f + s * 0.35f))
                .graphicsLayer {
                    scaleX = pulse; scaleY = pulse
                    alpha = 0.35f + s * 0.6f
                }
                .blur((2 + s * 2).dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.radialGradient(
                        colors = listOf(p.core, p.hot, p.mid, p.base, Color.Transparent),
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(sizeDp * 0.35f)
                .graphicsLayer { scaleX = 2f - pulse; scaleY = 2f - pulse }
                .blur(6.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.radialGradient(listOf(p.core, p.hot, Color.Transparent))
                )
        )
    }
}

/** Tiny flame for list items, avatars, grid cells. */
@Composable
fun MiniFlame(
    score: Int,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 24.dp,
    palette: FlamePalette = FlamePalette.EMBER,
) {
    val s = (score.coerceIn(0, 100) / 100f).coerceAtLeast(0.1f)
    val p = palette.colors()

    val transition = rememberInfiniteTransition(label = "miniFlame")
    val scaleY by transition.animateFloat(
        initialValue = 0.92f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "miniScaleY",
    )

    val h = sizeDp * (0.4f + s * 0.5f)
    val w = sizeDp * 0.55f

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .size(width = w, height = h)
                .graphicsLayer {
                    this.scaleY = scaleY
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
                .blur(1.dp)
                .clip(
                    RoundedCornerShape(
                        topStartPercent = 50, topEndPercent = 50,
                        bottomStartPercent = 45, bottomEndPercent = 45,
                    )
                )
                .background(
                    Brush.verticalGradient(listOf(p.hot, p.mid, p.base))
                )
        )
    }
}

/** Static label describing the flame level. Matches prototype's FlameLabel. */
fun flameStatusLabel(score: Int): String = when {
    score >= 75 -> "Strong"
    score >= 50 -> "Steady"
    score >= 30 -> "Low"
    score >= 15 -> "Smoldering"
    else -> "At risk"
}
