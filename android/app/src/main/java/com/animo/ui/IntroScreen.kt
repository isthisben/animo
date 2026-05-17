package com.animo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animo.ui.components.*
import com.animo.ui.theme.LocalAnimoTokens
import kotlinx.coroutines.launch

/**
 * Three-card swipeable intro shown the first time someone opens Animo.
 * Sets context before the Connect screen — what Animo does, the privacy
 * promise, and a soft segue into pairing the sensor.
 *
 * Swipe through or tap "Continue". On the last card, "Continue" calls
 * onComplete which dismisses + persists `intro_seen`.
 */
@Composable
fun IntroScreen(name: String?, onComplete: () -> Unit) {
    val t = LocalAnimoTokens.current
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    val pages = remember(name) { introPages(name) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bgWarm)
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        // Skip — kept low-contrast so it doesn't compete with primary action.
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Text(
                "Skip",
                color = t.inkSoft,
                fontSize = 13.sp,
                fontFamily = t.fontMono,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(t.chipNeutralBg.copy(alpha = 0.0f))
                    .clickable { onComplete() }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        Spacer(Modifier.weight(0.05f))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { page ->
            IntroPage(pages[page])
        }

        // Page indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            for (i in pages.indices) {
                val active = i == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(width = if (active) 22.dp else 8.dp, height = 8.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                        .background(if (active) t.emberDeep else t.hairline),
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        AnimoButton(
            text = if (pagerState.currentPage == pages.lastIndex) "Pair sensor" else "Continue",
            onClick = {
                if (pagerState.currentPage == pages.lastIndex) onComplete()
                else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun IntroPage(page: IntroPageContent) {
    val t = LocalAnimoTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        Flame(score = page.flameScore, sizeDp = 200.dp)
        Spacer(Modifier.height(20.dp))
        Text(
            page.eyebrow,
            color = t.emberDeep,
            fontSize = 11.sp,
            fontFamily = t.fontMono,
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            page.title,
            color = t.emberDeep,
            fontSize = 30.sp,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Medium,
            fontFamily = t.fontDisplay,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            page.body,
            color = t.inkSoft,
            fontSize = 14.sp,
            fontFamily = t.fontSans,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

private data class IntroPageContent(
    val eyebrow: String,
    val title: String,
    val body: String,
    val flameScore: Int,
)

private fun introPages(name: String?): List<IntroPageContent> {
    val n = name?.takeIf { it.isNotBlank() } ?: "you"
    return listOf(
        IntroPageContent(
            eyebrow = "WHAT IT IS",
            title = "A fire that knows how you're doing.",
            body = "Animo reads your heart's rhythm during a shift and shows it as a fire. " +
                    "Bright = recovered. Dim = stressed. No charts to read — just a glance.",
            flameScore = 80,
        ),
        IntroPageContent(
            eyebrow = "PRIVACY",
            title = "Yours alone.",
            body = "Animo never shows your data to colleagues, managers, or anyone else. " +
                    "By design, not by setting. Each fire is private.",
            flameScore = 70,
        ),
        IntroPageContent(
            eyebrow = "READY, $n?",
            title = "Pair your sensor.",
            body = "The Polar Verity Sense reads your pulse from your forearm. " +
                    "Snug strap, flashing yellow LED, then you're set. Takes about 30 seconds.",
            flameScore = 90,
        ),
    )
}

