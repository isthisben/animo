package com.animo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.data.models.LogCategory
import com.animo.data.models.tint
import com.animo.ui.theme.LocalAnimoTokens
import kotlinx.coroutines.delay

/**
 * Floating "logged" pill that confirms an NFC scan was recorded. Slides in
 * from the top with spring physics, lingers for ~1.4s, slides out.
 *
 * If the category has a linked intervention (BREATH, GROUND), an inline
 * "Run the exercise →" button stays in place a bit longer so the user can
 * choose whether to launch it. Optional — fades out either way.
 */
@Composable
fun ScanLoggedPill(
    visible: Boolean,
    category: LogCategory?,
    modifier: Modifier = Modifier,
    onRunIntervention: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val t = LocalAnimoTokens.current

    // Auto-dismiss timing — longer if there's a follow-up button.
    LaunchedEffect(visible, category) {
        if (visible && category != null) {
            val ms = if (category.linkedInterventionId != null) 3500L else 1400L
            delay(ms)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = visible && category != null,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        ) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier,
    ) {
        val cat = category ?: return@AnimatedVisibility
        val tint = cat.tint()

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .shadow(
                        elevation = 18.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = t.glassShadow,
                        spotColor = t.glassShadow,
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .background(t.card)
                    .border(1.dp, t.cardBorder, RoundedCornerShape(999.dp))
                    .padding(start = 8.dp, end = 18.dp, top = 8.dp, bottom = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(cat.glyph, fontSize = 18.sp)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    "${cat.displayName} · logged",
                    color = t.ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = t.fontSans,
                )
            }

            if (cat.linkedInterventionId != null && onRunIntervention != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Run the exercise →",
                    color = t.emberDeep,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = t.fontMono,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(t.emberGlow)
                        .clickable {
                            onRunIntervention(cat.linkedInterventionId)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}
