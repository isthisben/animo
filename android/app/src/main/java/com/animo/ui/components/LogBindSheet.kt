package com.animo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.data.models.LogCategory
import com.animo.data.models.tint
import com.animo.ui.theme.LocalAnimoTokens

/**
 * First-bind modal for a freshly-tapped wooden log.
 *
 * Designed to be fast for a stressed user: 6 large category cards in a 2-col
 * grid, each at ~96dp tap height. Big glyph, short label, one-line description.
 * Tap = bind + dismiss + log in one motion. No "are you sure" confirmations.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogBindSheet(
    tagUid: String,
    onDismiss: () -> Unit,
    onBind: (LogCategory) -> Unit,
) {
    val t = LocalAnimoTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = t.card,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 32.dp),
        ) {
            // Drag affordance — softer than the default bar.
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 14.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(t.hairline),
            )

            MonoLabel("new log")
            Spacer(Modifier.height(4.dp))
            DisplayText("What is this log?", fontSize = 28.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Pick once. Every time you tap this same log from now on, it'll record that action.",
                color = t.inkSoft,
                fontSize = 13.sp,
                fontFamily = t.fontSans,
                lineHeight = 18.sp,
            )

            Spacer(Modifier.height(20.dp))

            // 2-col grid of category cards. Compose has no native grid in foundation,
            // so we do three rows of two.
            val cats = LogCategory.all
            for (rowStart in cats.indices step 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CategoryCard(
                        cat = cats[rowStart],
                        modifier = Modifier.weight(1f),
                        onPick = onBind,
                    )
                    if (rowStart + 1 < cats.size) {
                        CategoryCard(
                            cat = cats[rowStart + 1],
                            modifier = Modifier.weight(1f),
                            onPick = onBind,
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "tag · ${tagUid.take(8)}…",
                color = t.inkSoft,
                fontSize = 10.sp,
                fontFamily = t.fontMono,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun CategoryCard(
    cat: LogCategory,
    modifier: Modifier = Modifier,
    onPick: (LogCategory) -> Unit,
) {
    val t = LocalAnimoTokens.current
    val tint = cat.tint()
    Box(
        modifier = modifier
            .heightIn(min = 116.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(t.card)
            .border(width = 1.dp, color = t.cardBorder, shape = RoundedCornerShape(20.dp))
            .clickable { onPick(cat) }
            .padding(14.dp),
    ) {
        Column {
            // Glyph in a tinted circle so each category gets its own warm accent.
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(cat.glyph, fontSize = 22.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                cat.displayName,
                color = t.ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = t.fontSans,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                cat.tagline,
                color = t.inkSoft,
                fontSize = 12.sp,
                fontFamily = t.fontSans,
                lineHeight = 16.sp,
                textAlign = TextAlign.Start,
            )
        }
    }
}
