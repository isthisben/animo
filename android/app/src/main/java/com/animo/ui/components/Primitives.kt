package com.animo.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import com.animo.ui.theme.AnimoTokens
import com.animo.ui.theme.LocalAnimoTokens

enum class ChipTone { NEUTRAL, WARM, COOL, DANGER }

@Composable
fun Chip(
    text: String,
    tone: ChipTone = ChipTone.NEUTRAL,
    modifier: Modifier = Modifier,
) {
    val t = LocalAnimoTokens.current
    val bg = when (tone) {
        ChipTone.NEUTRAL -> t.chipNeutralBg
        ChipTone.WARM -> t.chipWarmBg
        ChipTone.COOL -> t.chipCoolBg
        ChipTone.DANGER -> t.chipDangerBg
    }
    val fg = when (tone) {
        ChipTone.NEUTRAL -> t.ink
        ChipTone.WARM -> t.emberDeep
        ChipTone.COOL -> t.coolDeep
        ChipTone.DANGER -> t.danger
    }
    Text(
        text = text.uppercase(),
        color = fg,
        fontSize = 11.sp,
        letterSpacing = 0.5.sp,
        fontFamily = t.fontMono,
        fontWeight = FontWeight.Medium,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun AnimoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = PaddingValues(16.dp),
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    glass: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val t = LocalAnimoTokens.current
    val bg = backgroundColor ?: if (glass) t.glass else t.card
    val border = borderColor ?: if (glass) t.glassEdge else t.cardBorder
    val shape = RoundedCornerShape(20.dp)

    val outer = if (glass) {
        modifier.shadow(
            elevation = 16.dp,
            shape = shape,
            clip = false,
            ambientColor = t.glassShadow,
            spotColor = t.glassShadow,
        )
    } else modifier

    Box(
        modifier = outer
            .clip(shape)
            .background(bg)
            .border(width = 1.dp, color = border, shape = shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val t = LocalAnimoTokens.current
    Text(
        text = text.uppercase(),
        fontFamily = t.fontMono,
        fontSize = 11.sp,
        letterSpacing = 1.5.sp,
        color = t.inkSoft,
        modifier = modifier.padding(bottom = 10.dp),
    )
}

@Composable
fun DisplayText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = 36.sp,
    color: Color? = null,
) {
    val t = LocalAnimoTokens.current
    Text(
        text = text,
        fontFamily = t.fontDisplay,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Medium,
        fontSize = fontSize,
        letterSpacing = (-0.5).sp,
        lineHeight = fontSize * 1.05f,
        color = color ?: t.emberDeep,
        modifier = modifier,
    )
}

@Composable
fun MonoLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    textAlign: TextAlign? = null,
) {
    val t = LocalAnimoTokens.current
    Text(
        text = text.uppercase(),
        fontFamily = t.fontMono,
        fontSize = 11.sp,
        letterSpacing = 1.sp,
        color = color ?: t.inkSoft,
        textAlign = textAlign,
        modifier = modifier,
    )
}

enum class BtnVariant { PRIMARY, SECONDARY, GHOST }

@Composable
fun AnimoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: BtnVariant = BtnVariant.PRIMARY,
    enabled: Boolean = true,
) {
    val t = LocalAnimoTokens.current
    val (bg, fg, border) = when (variant) {
        BtnVariant.PRIMARY -> Triple(t.emberDeep, Color(0xFFFFFAF0), null)
        BtnVariant.SECONDARY -> Triple(Color.Transparent, t.ink, t.hairline)
        BtnVariant.GHOST -> Triple(t.emberGlow, t.emberDeep, null)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.4f))
            .then(if (border != null) Modifier.border(1.dp, border, RoundedCornerShape(14.dp)) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = t.fontSans,
        )
    }
}

@Composable
fun Toggle(on: Boolean, onToggle: (() -> Unit)? = null) {
    val t = LocalAnimoTokens.current
    Box(
        modifier = Modifier
            .size(width = 40.dp, height = 22.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (on) t.emberMid else t.hairline)
            .then(if (onToggle != null) Modifier.clickable(onClick = onToggle) else Modifier)
            .padding(2.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

/** Minimal area+line sparkline. */
@Composable
fun Sparkline(
    data: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    if (data.size < 2) return
    val max = data.max()
    val min = data.min()
    val range = (max - min).takeIf { it > 0f } ?: 1f

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pts = data.mapIndexed { i, v ->
            val x = (i.toFloat() / (data.size - 1)) * w
            val y = h - ((v - min) / range) * h
            Offset(x, y)
        }

        // Area fill
        val areaPath = Path().apply {
            moveTo(0f, h)
            pts.forEach { lineTo(it.x, it.y) }
            lineTo(w, h)
            close()
        }
        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.35f), color.copy(alpha = 0f)),
            ),
        )

        // Line
        val linePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(width = 1.75.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Animated Int that eases between values over [durationMs]. Use it anywhere
 * a numeric readout would otherwise snap-update (score, BPM, RMSSD, …) so
 * the change reads as the fire settling rather than a counter ticking.
 *
 * The first composition starts at the given target instantly — only later
 * changes animate.
 */
@Composable
fun smoothInt(
    target: Int,
    durationMs: Int = 600,
    label: String = "smoothInt",
): Int {
    val animated by animateIntAsState(
        targetValue = target,
        animationSpec = tween(durationMs, easing = FastOutSlowInEasing),
        label = label,
    )
    return animated
}

/**
 * Wraps content in a soft fade-up entrance. Use to stagger cards on a screen
 * by passing increasing [delayMs] (e.g. 0, 80, 160, 240) — they cascade in
 * like a wave instead of all snapping at once.
 *
 * Layout-stable: the slot the content occupies is reserved at full size from
 * the start; only the visual rendering is offset and faded. So nothing below
 * shifts as the cascade plays.
 */
@Composable
fun StaggeredEntrance(
    delayMs: Int = 0,
    durationMs: Int = 360,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMs, delayMillis = delayMs, easing = FastOutSlowInEasing),
        label = "stagAlpha",
    )
    val offsetY by animateDpAsState(
        targetValue = if (visible) 0.dp else 16.dp,
        animationSpec = tween(durationMs, delayMillis = delayMs, easing = FastOutSlowInEasing),
        label = "stagOffset",
    )
    Box(
        modifier = Modifier
            .offset(y = offsetY)
            .graphicsLayer { this.alpha = alpha },
    ) {
        content()
    }
}
