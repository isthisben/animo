package com.animo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.ui.theme.LocalAnimoTokens

enum class AnimoTab(val label: String, val glyph: String) {
    HEARTH("Hearth", "◉"),
    TEND("Tend", "◐"),
    INSIGHTS("Insights", "◔"),
    EMBER("Me", "◆"),
}

@Composable
fun AnimoTabBar(
    current: AnimoTab,
    onTabChange: (AnimoTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalAnimoTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(28.dp),
                    clip = false,
                )
                .clip(RoundedCornerShape(28.dp))
                .background(t.card)
                .border(
                    width = 1.dp,
                    color = t.cardBorder,
                    shape = RoundedCornerShape(28.dp),
                )
                .padding(vertical = 6.dp),
        ) {
            AnimoTab.entries.forEach { tab ->
                val active = tab == current
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onTabChange(tab) }
                        .padding(top = 8.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = tab.glyph,
                        color = if (active) t.emberDeep else t.inkSoft,
                        fontSize = 18.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tab.label.uppercase(),
                        color = if (active) t.emberDeep else t.inkSoft,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        fontFamily = t.fontMono,
                    )
                }
            }
        }
    }
}
