package com.animo.ui.screens.interventions

/**
 * Catalog of every intervention the app offers, grouped by effort tier.
 *
 * Tiers (fire metaphor + plain effort):
 *   • SPARK  — ≤ 1 min · anywhere · no setup · quick reset
 *   • TEND   — 2-5 min · a real break · closing eyes optional
 *   • HEARTH — 5-15 min · deep restoration · find a quiet corner
 *
 * Every intervention should be backed by published research. Sources go in
 * the `source` field and surface in the InfoSheet so users can verify.
 */
enum class Tier(val label: String, val sub: String) {
    SPARK("Spark", "under 1 min"),
    TEND("Tend", "2–5 min"),
    HEARTH("Hearth", "5–15 min"),
}

enum class InterventionKind {
    PACED_BREATH,
    COHERENT_BREATH,
    GROUNDING_54321,
    COLD_SPLASH,
    GUIDED_SEQUENCE,
}

data class InterventionMeta(
    val id: String,
    val title: String,
    val tagline: String,
    val tier: Tier,
    val durationSec: Int,
    val howItWorks: String,
    val source: String,
    val kind: InterventionKind,
)

object Interventions {

    // ─── Spark tier ──────────────────────────────────────────
    val PHYSIOLOGICAL_SIGH = InterventionMeta(
        id = "physiological_sigh",
        title = "Physiological sigh",
        tagline = "Two inhales, long exhale",
        tier = Tier.SPARK,
        durationSec = 60,
        howItWorks = "Two short nasal inhales (the second tops off any collapsed alveoli), " +
                "followed by an extended exhale through the mouth. The long exhale slows " +
                "heart rate via the vagus nerve. Documented as the fastest documented way " +
                "to drop acute stress in seconds.",
        source = "Balban et al., 2023 — Stanford / Huberman Lab, Cell Reports Medicine",
        kind = InterventionKind.PACED_BREATH,
    )

    val BOX_BREATH_QUICK = InterventionMeta(
        id = "box_breath_quick",
        title = "Box breath · 3 cycles",
        tagline = "4-4-4-4 · ~48 seconds",
        tier = Tier.SPARK,
        durationSec = 48,
        howItWorks = "Inhale 4, hold 4, exhale 4, hold 4. Three cycles is enough to nudge " +
                "you out of acute stress. The held phases lengthen exhale → inhale ratio, " +
                "which biases toward parasympathetic activity.",
        source = "Used in U.S. Navy SEAL training; clinical evidence in Röttger et al., 2021",
        kind = InterventionKind.PACED_BREATH,
    )

    val GROUNDING_54321 = InterventionMeta(
        id = "grounding_54321",
        title = "5-4-3-2-1 grounding",
        tagline = "Anchor with your senses",
        tier = Tier.SPARK,
        durationSec = 90,
        howItWorks = "Notice 5 things you see, 4 you can touch, 3 you hear, 2 you smell, 1 you " +
                "taste. The exercise pulls attention out of rumination by demanding sensory " +
                "input. Used widely in trauma and acute anxiety treatment.",
        source = "Najavits, 2002 — Seeking Safety; modern variant in DBT and CPT protocols",
        kind = InterventionKind.GROUNDING_54321,
    )

    val COLD_SPLASH = InterventionMeta(
        id = "cold_splash",
        title = "Cold water splash",
        tagline = "Mammalian dive reflex",
        tier = Tier.SPARK,
        durationSec = 45,
        howItWorks = "Splash cold water on your face (or hold an ice pack against the cheeks " +
                "and forehead) for 30+ seconds. Triggers the mammalian dive reflex — heart " +
                "rate drops 10-25%, sympathetic tone falls, vagal activity rises.",
        source = "DBT TIPP skill (Linehan); mechanism reviewed in Foster & Sheel, 2005",
        kind = InterventionKind.COLD_SPLASH,
    )

    // ─── Tend tier ───────────────────────────────────────────
    val BOX_BREATH_FIVE = InterventionMeta(
        id = "box_breath_five",
        title = "Box breathing · 5 min",
        tagline = "4-4-4-4 · sustained",
        tier = Tier.TEND,
        durationSec = 5 * 60,
        howItWorks = "Same 4-4-4-4 pattern as the Spark version, run for 5 minutes. The " +
                "extended duration drops resting HR meaningfully and shifts you firmly " +
                "toward parasympathetic dominance.",
        source = "Röttger et al., 2021 — Mil. Med. clinical trial in high-stress occupations",
        kind = InterventionKind.PACED_BREATH,
    )

    val BREATH_478 = InterventionMeta(
        id = "breath_478",
        title = "4-7-8 breath",
        tagline = "Andrew Weil · deep calm",
        tier = Tier.TEND,
        durationSec = 4 * 19, // 4 cycles
        howItWorks = "Inhale 4 seconds, hold 7, exhale 8 through pursed lips. The long exhale " +
                "and longer hold push CO₂ tolerance up and parasympathetic tone with it. " +
                "Often induces yawning and a noticeable drop in arousal within 4 cycles.",
        source = "Weil, 2015; mechanism in Russo et al., 2017 (Breathe)",
        kind = InterventionKind.PACED_BREATH,
    )

    val BODY_SCAN_SHORT = InterventionMeta(
        id = "body_scan_short",
        title = "Body scan · 3 min",
        tagline = "Head-to-toe sweep",
        tier = Tier.TEND,
        durationSec = 3 * 60,
        howItWorks = "Move attention through the body in 6 stops — head, shoulders, chest, " +
                "abdomen, legs, feet. At each, notice tension without trying to change it. " +
                "Reduces rumination and improves interoception (body-state awareness).",
        source = "Kabat-Zinn, 1990 — MBSR; meta-analysis in Goldberg et al., 2018",
        kind = InterventionKind.GUIDED_SEQUENCE,
    )

    val NECK_SHOULDER = InterventionMeta(
        id = "neck_shoulder",
        title = "Neck & shoulder release",
        tagline = "5 micro-stretches",
        tier = Tier.TEND,
        durationSec = 4 * 60,
        howItWorks = "Short sequence targeting the upper trap, levator scapulae, scalenes, " +
                "and suboccipitals — the muscles that hold tension during long shifts on " +
                "your feet. Each stretch held 30-45 s.",
        source = "American College of Sports Medicine guidelines for occupational ergonomics",
        kind = InterventionKind.GUIDED_SEQUENCE,
    )

    // ─── Hearth tier ─────────────────────────────────────────
    val COHERENT_BREATH = InterventionMeta(
        id = "coherent_breath",
        title = "Coherent breathing · 5.5 BPM",
        tagline = "Resonance frequency · biofeedback",
        tier = Tier.HEARTH,
        durationSec = 6 * 60,
        howItWorks = "Breathe at 5.5 breaths per minute (5.5 s in, 5.5 s out). This matches " +
                "the cardiovascular system's resonance frequency, maximizing HRV amplitude. " +
                "Animo watches your live RMSSD during the session — the flame brightens as " +
                "your heart and breath sync up.",
        source = "Lehrer & Gevirtz, 2014 — Frontiers in Psychology; HRV biofeedback meta-analysis",
        kind = InterventionKind.COHERENT_BREATH,
    )

    val PROGRESSIVE_MUSCLE = InterventionMeta(
        id = "pmr",
        title = "Progressive muscle relaxation",
        tagline = "Jacobson · tense and release",
        tier = Tier.HEARTH,
        durationSec = 8 * 60,
        howItWorks = "Work through 8 muscle groups — hands, arms, shoulders, face, neck, " +
                "chest+belly, legs, feet. For each: tense 5 seconds, release 10. The contrast " +
                "between tension and relaxation makes residual tension visible and lets it go.",
        source = "Jacobson, 1938; Conrad & Roth, 2007 review (J. Anxiety Disorders)",
        kind = InterventionKind.GUIDED_SEQUENCE,
    )

    val BODY_SCAN_FULL = InterventionMeta(
        id = "body_scan_full",
        title = "Body scan · 10 min",
        tagline = "MBSR-style full sweep",
        tier = Tier.HEARTH,
        durationSec = 10 * 60,
        howItWorks = "Slow attention sweep through 12 body regions — feet up to crown. " +
                "Hold each for ~50 seconds. Builds interoceptive awareness; reduces " +
                "default-mode rumination after sustained practice.",
        source = "Kabat-Zinn, 1990 — Full Catastrophe Living",
        kind = InterventionKind.GUIDED_SEQUENCE,
    )

    val VISUALIZATION = InterventionMeta(
        id = "visualization",
        title = "Safe-place visualization",
        tagline = "Guided imagery · 8 min",
        tier = Tier.HEARTH,
        durationSec = 8 * 60,
        howItWorks = "Step into a place where you've felt safe — real or imagined. Build it " +
                "across all five senses. Effective for acute anxiety; used in EMDR resource " +
                "installation and trauma stabilization.",
        source = "Shapiro, 2001 — EMDR; Holmes & Mathews, 2010 (Clinical Psychology Review)",
        kind = InterventionKind.GUIDED_SEQUENCE,
    )

    val all: List<InterventionMeta> = listOf(
        PHYSIOLOGICAL_SIGH, BOX_BREATH_QUICK, GROUNDING_54321, COLD_SPLASH,
        BOX_BREATH_FIVE, BREATH_478, BODY_SCAN_SHORT, NECK_SHOULDER,
        COHERENT_BREATH, PROGRESSIVE_MUSCLE, BODY_SCAN_FULL, VISUALIZATION,
    )

    fun byTier(tier: Tier): List<InterventionMeta> = all.filter { it.tier == tier }
}

/**
 * Generic guided-sequence step. Each intervention that uses GUIDED_SEQUENCE
 * supplies its own list of steps. The runtime moves through them on a timer.
 */
data class GuidedStep(
    val title: String,
    val instruction: String,
    val seconds: Int,
)

object GuidedScripts {
    val bodyScanShort = listOf(
        GuidedStep("Head & jaw", "Notice the muscles around your eyes and jaw. Let them soften.", 30),
        GuidedStep("Shoulders", "Drop your shoulders away from your ears. Notice any holding.", 30),
        GuidedStep("Chest", "Feel your breath move through your ribs. Don't change it — just notice.", 30),
        GuidedStep("Belly", "Soften the belly. Let it expand on the inhale.", 30),
        GuidedStep("Legs", "Feel the weight of your legs. Notice the contact with the ground.", 30),
        GuidedStep("Feet", "Notice your feet. Toes, arches, heels. Done.", 30),
    )

    val neckShoulder = listOf(
        GuidedStep("Upper trap · right", "Right ear toward right shoulder. Gentle. Hold.", 45),
        GuidedStep("Upper trap · left", "Left ear toward left shoulder. Hold.", 45),
        GuidedStep("Levator scapulae", "Chin to chest, then turn slightly toward right armpit. Hold. Switch.", 60),
        GuidedStep("Scalenes", "Drop right ear toward shoulder, look up at the ceiling. Hold. Switch.", 45),
        GuidedStep("Suboccipital release", "Tuck chin toward chest. Roll head slowly side to side.", 45),
    )

    val pmr = listOf(
        GuidedStep("Hands", "Make tight fists. Hold 5. Release 10. Notice the difference.", 15),
        GuidedStep("Arms", "Curl arms tight to your body. Hold 5. Release 10.", 15),
        GuidedStep("Shoulders", "Lift shoulders to ears. Hold 5. Drop.", 15),
        GuidedStep("Face", "Scrunch every facial muscle tight. Hold 5. Release.", 15),
        GuidedStep("Neck", "Press head gently back. Hold 5. Release.", 15),
        GuidedStep("Chest & belly", "Take a deep breath, hold tension. Hold 5. Release with the exhale.", 15),
        GuidedStep("Legs", "Tense thighs and calves. Hold 5. Release.", 15),
        GuidedStep("Feet", "Curl toes hard. Hold 5. Release. Notice the whole body now.", 15),
        GuidedStep("Whole body", "Sit with the relaxation. Notice anywhere still tight, and let it go.", 60),
    )

    val bodyScanFull = listOf(
        GuidedStep("Feet", "Toes, arches, heels. Notice without judgement.", 50),
        GuidedStep("Lower legs", "Calves, shins. Just attention, nothing more.", 50),
        GuidedStep("Upper legs", "Thighs, hamstrings. Notice weight and warmth.", 50),
        GuidedStep("Hips & lower back", "Sit-bones, lumbar. Soften if you can.", 50),
        GuidedStep("Belly", "Rise and fall with the breath.", 50),
        GuidedStep("Chest", "Heart, lungs. Don't try to slow them.", 50),
        GuidedStep("Hands", "Fingertips, palms, backs of the hands.", 50),
        GuidedStep("Arms", "Forearms, upper arms.", 50),
        GuidedStep("Shoulders & neck", "The most common holding place. Soften.", 50),
        GuidedStep("Face", "Forehead, cheeks, jaw. Let the face be still.", 50),
        GuidedStep("Crown", "The whole head, then the whole body at once.", 50),
        GuidedStep("Done", "Stay with the felt sense for the last few breaths.", 50),
    )

    val visualization = listOf(
        GuidedStep("Pick the place", "A place you've felt safe — real or imagined. Bring it to mind.", 60),
        GuidedStep("See it", "What's in front of you? What's the light like? Colors, shapes, textures.", 90),
        GuidedStep("Hear it", "Sounds in this place. Near and far. Wind, water, voices, silence.", 60),
        GuidedStep("Feel it", "Temperature on your skin. What's under you? Solid? Soft? Warm?", 60),
        GuidedStep("Smell & taste", "Any scents in the air? Any taste in your mouth?", 45),
        GuidedStep("Be there", "Just stay. Nothing to do. Let the place hold you.", 90),
        GuidedStep("Anchor", "Notice one detail you can call back to. That's your anchor for later.", 75),
    )

    fun forIntervention(id: String): List<GuidedStep> = when (id) {
        Interventions.BODY_SCAN_SHORT.id -> bodyScanShort
        Interventions.NECK_SHOULDER.id -> neckShoulder
        Interventions.PROGRESSIVE_MUSCLE.id -> pmr
        Interventions.BODY_SCAN_FULL.id -> bodyScanFull
        Interventions.VISUALIZATION.id -> visualization
        else -> emptyList()
    }
}

/**
 * Paced-breath cycle definition. Each phase has a label, duration in seconds,
 * and a target flame size on a 0-1 scale (0 = small, 1 = large).
 */
data class BreathPhase(val label: String, val seconds: Float, val targetSize: Float)

data class BreathPattern(
    val phases: List<BreathPhase>,
    val totalSec: Int,
)

object BreathPatterns {
    val PHYSIOLOGICAL_SIGH = BreathPattern(
        phases = listOf(
            BreathPhase("Breathe in", 1.5f, 0.65f),
            BreathPhase("Top off", 0.8f, 1.0f),
            BreathPhase("Long exhale", 4.0f, 0.0f),
            BreathPhase("Pause", 0.7f, 0.0f),
        ),
        totalSec = 60,
    )

    val BOX_4444 = BreathPattern(
        phases = listOf(
            BreathPhase("Breathe in", 4f, 1f),
            BreathPhase("Hold", 4f, 1f),
            BreathPhase("Breathe out", 4f, 0f),
            BreathPhase("Hold", 4f, 0f),
        ),
        totalSec = 16, // one cycle
    )

    val BREATH_478 = BreathPattern(
        phases = listOf(
            BreathPhase("Breathe in", 4f, 1f),
            BreathPhase("Hold", 7f, 1f),
            BreathPhase("Breathe out", 8f, 0f),
        ),
        totalSec = 19, // one cycle
    )

    val COHERENT_55 = BreathPattern(
        phases = listOf(
            BreathPhase("Breathe in", 5.5f, 1f),
            BreathPhase("Breathe out", 5.5f, 0f),
        ),
        totalSec = 11, // one cycle
    )

    fun forIntervention(id: String): BreathPattern? = when (id) {
        Interventions.PHYSIOLOGICAL_SIGH.id -> PHYSIOLOGICAL_SIGH
        Interventions.BOX_BREATH_QUICK.id, Interventions.BOX_BREATH_FIVE.id -> BOX_4444
        Interventions.BREATH_478.id -> BREATH_478
        Interventions.COHERENT_BREATH.id -> COHERENT_55
        else -> null
    }
}
