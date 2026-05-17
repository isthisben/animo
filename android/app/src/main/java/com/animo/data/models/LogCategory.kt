package com.animo.data.models

import androidx.compose.ui.graphics.Color

/**
 * The six things a wooden log can mean. Tag UIDs map to one of these via
 * the LogScanRepository — a tag is unbound until the user picks a category
 * the first time they scan it. After that, every scan logs an action and
 * feeds the digital fire a small ember.
 *
 * Two categories (BREATH, GROUND) double as intervention launchers: tapping
 * the bound log doesn't just record — it offers the linked exercise.
 */
enum class LogCategory(
    val displayName: String,
    val glyph: String,
    val tagline: String,
    val description: String,
    /** id of an Intervention in the catalog, or null if this is a pure log. */
    val linkedInterventionId: String? = null,
) {
    WATER(
        displayName = "Water",
        glyph = "💧",
        tagline = "Drank a glass",
        description = "Logs hydration. Tap every time you take a real drink — a sip doesn't count.",
    ),
    AIR(
        displayName = "Air",
        glyph = "🌳",
        tagline = "Stepped outside",
        description = "Logs fresh air. Even 30 seconds at an open window or hallway with daylight counts.",
    ),
    TALK(
        displayName = "Talk",
        glyph = "👋",
        tagline = "Colleague check-in",
        description = "Logs a real human moment with a teammate. Not handover — just a how-are-you.",
    ),
    SIT(
        displayName = "Sit",
        glyph = "🪑",
        tagline = "Off your feet",
        description = "Logs a moment off your feet. Two minutes is the minimum that matters.",
    ),
    BREATH(
        displayName = "Breath",
        glyph = "🌬",
        tagline = "Conscious breath",
        description = "Logs a breathing moment. Offers the 1-min physiological sigh after you tap.",
        linkedInterventionId = "physiological_sigh",
    ),
    GROUND(
        displayName = "Ground",
        glyph = "🧘",
        tagline = "Anchor your senses",
        description = "Logs a grounding moment. Offers the 5-4-3-2-1 sensory exercise after you tap.",
        linkedInterventionId = "grounding_54321",
    );

    companion object {
        val all = values().toList()
        fun fromName(s: String?): LogCategory? = values().firstOrNull { it.name == s }
    }
}

/**
 * Per-category accent so each log gets its own warm tone in the UI.
 * All inside the warm cream palette — none of them clash with the ember.
 */
fun LogCategory.tint(): Color = when (this) {
    LogCategory.WATER -> Color(0xFF7FA8C8)   // soft blue-grey, the only cool note (water reads as cool)
    LogCategory.AIR -> Color(0xFF8FA67E)     // muted sage
    LogCategory.TALK -> Color(0xFFD9925C)    // warm amber
    LogCategory.SIT -> Color(0xFFB8956F)     // warm tan
    LogCategory.BREATH -> Color(0xFFC76A50)  // ember-leaning rose
    LogCategory.GROUND -> Color(0xFF8E6F8E)  // soft mauve
}
