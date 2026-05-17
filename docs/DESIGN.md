# Design — UI/UX Decisions

**Last updated:** 2026-05-17 (report-alignment note added)

**Direction update (2026-05-17):** the current app UI is still personal/local-first. The next implementation target adds report-aligned multi-nurse backend aggregation and an aggregate team fireplace. Preserve the existing private personal app views, but allow future UI/backend work for joining an active shift and contributing anonymized/aggregate stress windows to the fireplace.

---

## Design Philosophy

Animo is for ER nurses mid-shift. They don't have time to interpret graphs. The interface must communicate stress level in under 1 second — a glance.

**Core principle:** The fire IS the interface. Everything else is optional depth.

**Tone:** warm, quiet, anti-clinical. A hearth, not a hospital monitor.

**Privacy-first, report-aligned update (2026-05-17):** The app remains private and personal: users see only their own detailed data, with no peer list and no individual comparison. The planned shared fireplace is allowed to show an aggregate active-shift fire, but only through a privacy-preserving backend endpoint that hides individual nurse values.

**Shifts only — no sleep tracking (locked 2026-04-30):** the sensor is worn on shift and removed when the shift ends. Animo does not track sleep, off-shift hours, or commutes. All trend copy reflects this: "past 7 shifts" not "past 7 nights", "across-shift trajectory" not "across the day", baseline calibration "after ~5 shifts" not days. Rationale: nurses already use other wearables off-shift, and tracking sleep would extend Animo into territory it doesn't have consent for.

---

## The HTML Prototype

Source of truth for the current visual direction lives in `inspiration/prototype/`:

- `Animo.html` — entry point that wires everything together
- `fire.jsx` — the Flame component (realistic / abstract / particle variants)
- `android-frame.jsx` — Material 3 Android chrome for the prototype viewer
- `screens.jsx` / `screens2.jsx` / `screens3.jsx` — all 7 screens
- `handoff.html` — design handoff doc

Open `Animo.html` in a browser to see the target. The implementation is following this 1:1 within Compose capabilities.

---

## Screen Map (current)

| # | Screen           | Role                                              | Implementation status |
|---|------------------|---------------------------------------------------|-----------------------|
| 1 | Connect          | First-run BLE pair OR "continue without sensor" OR "Try demo" | **Built** — `ConnectScreen.kt` |
| 2 | Hearth (Home)    | Personal ember hero + today trend + pulse + nudge + kindling shortcut | **Built** — `HearthScreen.kt` |
| 3 | Your Ember (Me)  | Stress score + week trend + 6 metric cards + sensor controls + privacy note | **Built** — `EmberScreen.kt` (week trend is mock) |
| 4 | Pulse Check      | Dark screen, live HR + waveform + secondary metrics | **Built** — `PulseScreen.kt` (waveform synthetic; PPG plumb-through pending) |
| 5 | Tend             | 12-intervention library in 3 tiers                | **Built** — `TendScreen.kt` + `interventions/` |
| 6 | Insights         | Personal patterns + mood log + intervention history + AI coach entry | **Built** — `InsightsScreen.kt` (patterns/history/coach mock until backend) |

### Removed from earlier prototype
- ~~Shift screen~~ — deleted 2026-04-28. Privacy-first redesign drops the team/mantle view entirely.
- ~~Signals (notifications feed)~~ — deleted 2026-04-28. Replaced by Insights, which surfaces patterns + history rather than notifications.
- Notifications themselves: deferred to a header bell icon in a future iteration.

### Intervention sub-screens (within Tend)

| Tier   | Intervention                  | Composable                         |
|--------|-------------------------------|------------------------------------|
| SPARK  | Physiological sigh            | `PacedBreathingExercise`           |
| SPARK  | Box breath · 3 cycles         | `PacedBreathingExercise`           |
| SPARK  | 5-4-3-2-1 grounding           | `GroundingExercise`                |
| SPARK  | Cold water splash             | `ColdSplashExercise`               |
| TEND   | Box breathing · 5 min         | `PacedBreathingExercise`           |
| TEND   | 4-7-8 breath                  | `PacedBreathingExercise`           |
| TEND   | Body scan · 3 min             | `GuidedSequenceExercise`           |
| TEND   | Neck & shoulder release       | `GuidedSequenceExercise`           |
| HEARTH | Coherent breathing 5.5 BPM    | `PacedBreathingExercise (biofeedback=true)` |
| HEARTH | Progressive muscle relaxation | `GuidedSequenceExercise`           |
| HEARTH | Body scan · 10 min            | `GuidedSequenceExercise`           |
| HEARTH | Safe-place visualization      | `GuidedSequenceExercise`           |

Every exercise follows PRE → ACTIVE → POST scaffold. Pre-screen has duration + collapsible "How this works" with research source. Post-screen shows delta-RMSSD when sensor was connected.

---

## Design Tokens

Defined in `android/app/src/main/java/com/animo/ui/theme/Theme.kt` as `AnimoTokens`, provided via `LocalAnimoTokens` composition local.

### Ember palette (default)

| Token            | Hex       | Use                                |
|------------------|-----------|-------------------------------------|
| `bgWarm`         | #FAF3E8   | Screen background                   |
| `bgWarmDeep`     | #F3E5D0   | Hero gradient top                   |
| `card`           | #FFFAF0   | Card surface                        |
| `cardBorder`     | #E8DCC4   | Card 1px border                     |
| `hairline`       | #E8DCC4   | Dividers                            |
| `ink`            | #2A1810   | Primary text                        |
| `inkSoft`        | #78604C   | Secondary text, labels              |
| `inkDark`        | #1A1108   | Dark screens (PPG)                  |
| `emberDeep`      | #7A1E0A   | Display type, primary button bg     |
| `emberBase`      | #C73A1A   | Flame base ring                     |
| `emberMid`       | #E0521C   | Mid-flame, accents                  |
| `emberHot`       | #FF9A3C   | Bright flame tips, warm chips       |
| `emberGlow`      | #FDEAD0   | Nudge card bg, ghost button bg      |
| `coolDeep`       | #1A2E66   | Used in `cool` flame variant only   |
| `chipNeutralBg`  | #EFE4D1   | Neutral chip                        |
| `chipWarmBg`     | #FCE2C4   | Warm chip                           |
| `chipCoolBg`     | #DDE4F2   | Cool chip                           |
| `chipDangerBg`   | #F7D6CC   | Danger chip (e.g. "Check in?")      |
| `danger`         | #8A1E0A   | Danger text / dots                  |
| `glass`          | #CCFFFAF0 | 80% alpha cream — frosted card fill |
| `glassEdge`      | #60FFFFFF | Soft white inner highlight stroke   |
| `glassShadow`    | #227A1E0A | Warm ember underlay for floating cards |

### Flame palette (FlameColors, separate from surface tokens)

Stays warm regardless of surface theme (so clinical-surface mode still has warm fire).

- `core` #FFF5C8, `hot` #FFD36B, `mid` #FF9A3C, `base` #E0521C, `deep` #8A1E0A
- `glow` rgba(255,150,60,0.45), `ash` #6B4A3A

---

## Typography

The prototype's signature is **Instrument Serif italic** for display, **Inter** for UI, **JetBrains Mono** for labels/eyebrows. **Wired in Session 2b (cont'd)** via `androidx.compose.ui:ui-text-google-fonts` + `res/values/font_certs.xml`. Fonts download via Google Play Services on first render; the system serif shows for ~1 frame while the Instrument Serif blob resolves. Requires Google Play Services on the device/emulator.

- `fontDisplay` → `FontFamily` with Instrument Serif Regular + Italic
- `fontSans` → Inter (Normal / Medium / SemiBold / Bold)
- `fontMono` → JetBrains Mono (Normal / Medium)

Import note: the `Font(googleFont = …)` builder lives in `androidx.compose.ui.text.googlefonts`, not the default `androidx.compose.ui.text.font`. Don't shadow the imports.

### Type roles

- **Display** (`DisplayText` composable) — italic serif, medium weight, -0.5sp tracking. Used for screen titles, scores, metaphorical labels.
- **Sans body** — default text, Inter-style. Paragraphs, card titles, buttons.
- **Mono labels** (`MonoLabel` composable) — uppercase, 11sp, 1-1.5sp letter-spacing. Eyebrows, section labels, metric units.

---

## Flame Component

`ui/components/Flame.kt` ports the prototype's multi-layered flame.

### Realistic variant (default)

Six stacked `Box` elements, each with a radial/vertical gradient and `Modifier.blur()`. Animation via `rememberInfiniteTransition` with three different flicker cadences:

1. **Ambient glow** — wide ellipse behind, heavy blur, opacity = `0.6 + s*0.4`
2. **Outer flame** — teardrop shape, base→mid→hot gradient, slow scale+opacity flicker
3. **Inner flame** — 60% of outer, reverse-direction flicker (faster)
4. **Core hot spot** — 25% width, opacity = score/100, fastest flicker
5. **Log base** — ash-to-charcoal vertical gradient
6. **Ember bed** — horizontal gradient strip with pulsing alpha

Score drives:
- Flame height (`h = size * (0.4 + s*0.55)`) and width (`w = size * (0.5 + s*0.25)`)
- Core opacity = s
- Flicker speed (higher s → faster flicker)

### Why blur at minSdk 33

`Modifier.blur()` requires API 31+. We're at minSdk 33, so it's free. On lower APIs the layers would render as hard-edged ellipses, which is why the CSS-version-looks-good port works here.

### Abstract & Particle variants

`ABSTRACT` implemented (two concentric radial-gradient blobs, pulse animation). `PARTICLE` currently falls back to realistic — needs a particle loop added next session.

### MiniFlame

Tiny single-layer flame for list items (`sizeDp = 24-44.dp`). One gradient, one flicker, no glow or log — just the flame shape.

---

## Navigation

Simple state-based nav (`MainShell.kt`) with a **floating** 4-tab bar:

- Hearth (◉) — the Home screen
- Tend (◐) — intervention library
- Insights (◔) — personal patterns + mood log + history
- Me (◆) — personal ember + sensor controls + privacy

The tab bar floats with 14dp horizontal margin, 28dp corner radius, and a soft elevation shadow — it reads as a pill above the content rather than a chrome-like bottom edge.

No Navigation Compose yet. Add it when we need deep links or a proper back stack.

**Pulse is not a tab.** It's a full-screen overlay launched from the Hearth "Pulse · live" quick tile (`MainShell.kt` — `showPulse` state + `AnimatedVisibility` slide-up). The 4-tab bar is for destinations; Pulse is a detail view.

**Each intervention is also an overlay**, not a tab — `TendScreen` swaps to a full-screen `InterventionRouter` when one is picked, then returns.

---

## Component Inventory

Current reusable components in `ui/components/`:

- `AnimoCard` — 20dp radius, cardBorder stroke, optional click. `contentPadding` / `backgroundColor` / `borderColor` overrides; `glass: Boolean` flag for frosted/floating mode (uses `glass`/`glassEdge`/`glassShadow` tokens + `Modifier.shadow`).
- `Chip` — pill with 4 tones (neutral/warm/cool/danger), mono label text.
- `SectionLabel` — uppercase mono eyebrow with letter-spacing.
- `MonoLabel` — inline mono label (11sp, 1sp tracking).
- `DisplayText` — italic serif, for scores and screen titles.
- `AnimoButton` — 3 variants (primary/secondary/ghost), 14dp radius.
- `Toggle` — 40x22 pill switch.
- `Sparkline` — area + line, gradient fill, for mini-trends inside cards.
- `Flame` + `MiniFlame` — the fire metaphor. Big flames (≥ 100dp) include a `SparkLayer` overlay — a Canvas-drawn rising-ember particle layer that scales count/brightness with score.
- `AnimoTabBar` — floating 4-tab nav (28dp radius, 14dp shadow elevation, 14dp side margin).
- `InfoChip` (`InfoSheet.kt`) — small (i) icon next to any metric. Tap opens a Material 3 ModalBottomSheet with name + plain-English explanation + formula + how-to-read + research source. Backed by `MetricInfo` data and the `MetricCatalog` registry.
- `PulseDot` — small dot (default 8dp) that pulses on each beat when `bpm > 0`, idle and dim when 0. Used in the Hearth header next to "your hearth" so the screen reads as alive when streaming.
- `LogBindSheet` — first-bind picker for an unrecognised NFC tag. 6 large category cards in a 2-col grid, each ~116dp tall (huge tap target for stressed/rushed users). Glyph in tinted circle + display name + tagline. Tap = bind + dismiss + log in one motion.
- `ScanLoggedPill` — top-floating "X · logged" confirmation. Spring-physics slide-in (low-bouncy damping), 1.4s auto-dismiss for pure-log categories, 3.5s with an optional "Run the exercise →" button when the bound category has a linked intervention.
- `Haptics.hapticBump(weight)` — wrapper around `VibrationEffect.createOneShot`. Three weights: TICK (12ms, breathing phases), TAP (28ms, scan confirms), BUMP (55ms, completions).

## Information disclosure pattern

Every numeric readout on the dashboard has an `InfoChip` next to it. Users never see a number they can't unpack on the spot. This is the contractual answer to "what does this number mean?" — you tap, you read, you trust. New metrics added later must register in `MetricCatalog` *before* showing up on screen. Reject any metric that can't be explained in 3 short paragraphs.

---

## Onboarding flow (Session 4, 2026-05-09)

First-launch sequence is three screens, in order:

1. **OnboardingScreen** (`ui/OnboardingScreen.kt`) — single big input: "What should we call you?" with autofocus + IME `Done` action. Saves to DataStore (`user_name`). No real auth — that lands when the backend does. Mono caption clarifies "Stays on this device. Animo never sends your name anywhere."

2. **IntroScreen** (`ui/IntroScreen.kt`) — 3-card swipeable HorizontalPager, each card centered around a 200dp Flame. Cards: (a) **What it is** — "A fire that knows how you're doing.", (b) **Privacy** — "Yours alone.", (c) **Ready, $name?** — "Pair your sensor." Skip link top-right; primary action says "Continue" / "Pair sensor". Sets `intro_seen = true` in DataStore on completion. Skipped entirely in demo mode.

3. **ConnectScreen** (existing) — BLE pair / scan / continue without sensor / try demo.

Returning users skip 1 + 2 (DataStore reads `user_name` and `intro_seen` and routes straight to Connect or MainShell).

## NFC log scanning (Session 4, 2026-05-09)

The wooden logs from the physical fireplace each carry an NTAG-class NFC chip. Tapping a log to the phone is the user's "ritual gesture" for self-care.

- **First scan of a tag:** `LogBindSheet` slides up. User picks one of six categories (💧 Water · 🌳 Air · 👋 Talk · 🪑 Sit · 🌬 Breath · 🧘 Ground). Bind is saved to DataStore + the scan is recorded.
- **Subsequent scans of the same tag:** No sheet. `ScanLoggedPill` slides down from the top with the category glyph + label, then auto-dismisses. Haptic on every scan.
- **Categories that link to an intervention:** Breath → physiological sigh, Ground → 5-4-3-2-1 grounding. The pill grows a "Run the exercise →" button (3.5s window). Tap = jumps to Tend tab + opens the intervention. The wooden log is the meditation prompt — no menus.
- **Hearth surface:** "today's logs" glass card under the across-shift / pulse row. 6 chips in a row showing today's category counts. Tap → Insights.
- **Insights surface:** "log book" card listing recent scans with category + tagline + relative time.

Designed for stressed/rushed users: huge tap targets, spring physics, single-motion bind, auto-dismiss everywhere, forgiving (re-scan to undo by re-binding), zero menus on the fast path.

## Demo mode

`ConnectScreen` exposes a third entry path — **"Try demo →"** — beneath "Continue without sensor". It bypasses BLE entirely and swaps the live `SensorState` for a hardcoded one (`data/models/DemoData.kt::demoSensorState()`): stress 9 / ember 91, HR 64 bpm, RMSSD 58 ms, paced 6 br/min, signal 94%, battery 87%, device id `B12C9F4A`, sample count 1247.

Tapping **Disconnect** on Ember while in demo mode returns to the Connect screen (rather than going through the real BLE disconnect). Tapping **Connect** also exits demo mode.

Use this for screenshots, partner-company demos, and stakeholder reviews where you want every screen lit up with realistic numbers without 25s of PPI warmup. Trends in `HearthScreen` and `EmberScreen` scale relative to current ember, so the curves remain coherent for any score the demo state is set to.

---

## Still TBD

- Real PPG channel from `PolarManager` so `PulseScreen` can drop its synthetic waveform
- Real 7-day trend series (Ember sparkline still mock until enough persisted history accumulates)
- Real pattern card on Insights — wired to AI coach summary once backend + Claude API exist
- Onboarding flow expansion: real auth (email/password) + age/role/privacy consent (currently just name + intro carousel + Connect)
- Haptic feedback on stress-band transitions (have it on breathing phases + scans + completions; band crossings still TODO)
- Reduced-motion handling for flame flicker + spark layer
- Notification bell icon in screen headers (since Signals tab is gone)
- AI coach chat UI (placeholder card on Insights right now)
- Stress-pattern predictor (heuristic — needs ~14d of data)
- HRV-keyed flicker variability (Flame.kt uses fixed cadences; could pull from `signalQuality` + `sdnn` to add live variability)

---

## Accessibility

- Color is not the only indicator — the fire metaphor provides shape/motion/size cues
- Text contrast on warm background: the palette's `ink` (#2A1810) on `bgWarm` (#FAF3E8) is ~12:1 — AA/AAA comfortable
- The `emberDeep` on `bgWarm` is ~8:1 — passes AA for body text
- Still TODO: confirm the flame's animation respects `prefers-reduced-motion` equivalent on Android
