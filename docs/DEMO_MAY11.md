# Demo run-book — May 11 (Mon), live to nurses

**Audience:** ER nurses (the actual end users, not partner-company)
**Time:** ~10–15 min walkthrough + Q&A
**Equipment:** phone running latest Animo build · charged Polar Verity Sense · 6 wooden logs (each with an embedded NFC tag)
**Failure mode mitigation:** demo mode (`Try demo →` on Connect) is the fallback if the sensor refuses to pair in front of the room.

---

## Pre-demo checklist (do 30+ min before)

- [ ] Phone charged ≥ 80%
- [ ] Polar sensor charged + flashing yellow (advertising mode). Snug on forearm, not wrist.
- [ ] Latest build installed and run at least once today (so onboarding + intro are dismissed; demo opens straight into Hearth)
- [ ] Pair the sensor once now. PPI takes ~25s — let it warm up before the audience is in the room.
- [ ] Pre-bind the wooden logs. Tap each in turn and assign:
  - log 1 → 💧 Water
  - log 2 → 🌳 Air
  - log 3 → 👋 Talk
  - log 4 → 🪑 Sit
  - log 5 → 🌬 Breath
  - log 6 → 🧘 Ground
  Once bound, every later tap logs instantly without the picker sheet.
- [ ] Do 1–2 throwaway scans of each log to seed the "today's logs" tile so it doesn't read empty in the demo.
- [ ] Run the Coherent Breathing intervention once (Tend → Hearth tier) so RMSSD has stabilized; gives a more dramatic delta when you re-run it during the demo.
- [ ] Have the demo mode link as a one-tap fallback. If anything dies, hit `Disconnect → Try demo` on Connect.
- [ ] Phone on Do Not Disturb — kills notifications mid-screenshare.

## Run order (the actual demo)

### 1. Open on Hearth (15 sec)

> "This is what a nurse sees during a shift. The fire is your stress, right now. Bigger / brighter = recovered. Dimmer = stressed. No charts to read."

Point at:
- Greeting ("Good afternoon, Sarah.")
- Live pulse dot next to the title — it pulses with your actual heart rate
- The big ember score
- The today's logs tile underneath ("These wooden logs are real — coming back to them in a sec")

### 2. Tap a wooden log (40 sec) — **the killer moment**

Pull out the 💧 Water log. Tap it to the phone.
- Floating pill appears at the top: "Water · logged"
- Tally on Hearth ticks up
- Haptic on the tap

> "Each log on the actual fireplace at home is a real, physical reminder. Tap it when you take a moment for yourself — water, fresh air, sitting down for two minutes, talking to a colleague. It records the moment."

Tap the 🌬 Breath log next.
- Pill appears with "Run the exercise →" button
- Tap it → drops into the 1-min physiological sigh

> "The breath log doubles as a launcher — the wooden log is the meditation prompt. Tactile, no menus."

Let the breathing run for ~20s (don't need to complete), then tap ✕ to skip back.

### 3. Open Tend → Coherent breathing with biofeedback (4 min)

Briefly fan through the Spark / Tend / Hearth tiers so they see the variety, then pick **Coherent breathing · 5.5 BPM** (Hearth tier).

- Show the pre-screen with the research source (Lehrer & Gevirtz, 2014)
- Tap Begin
- Live RMSSD shown on screen. Flame brightens as breathing syncs to 5.5 BPM
- Phase-transition haptics so they notice you can do this with eyes closed

End early at 90s. Show the post-screen with the RMSSD before → after delta.

> "This is the only mode where the fire is responding live to your nervous system. The rest of the time it's a slower-moving picture, but here you can watch it."

### 4. Planned stressor + recovery (2 min) — **the second wow moment**

Tell the audience you're going to deliberately stress the score.

Pick **one** of these:
- Held breath (30 sec) — easiest, most reliable
- Climb stairs / walk around briskly for 60s — more visible
- Cold water on the back of the wrist — least visible

Show the score dropping on Hearth (refresh ~30s after the stressor).

> "Now I'm going to use Animo to recover."

Tap the 🌬 Breath log again. Run physiological sigh. Show the score climbing back.

### 5. Show Insights (1 min)

Switch to the Insights tab. Walk through:
- Pattern card ("Your stress climbs around 15:00")
- **Log book** — shows the 💧, 🌬, etc. you just scanned with timestamps
- Recent kindling — shows the breathing exercises you just ran with the HRV deltas
- Mood log — tap "+ Log", do a quick check-in

> "Everything you do builds a picture of what works for you. There's no manager dashboard. None of this is shared. Only you see it."

### 6. Show Ember / Me (30 sec)

> "If a nurse wants to dig in — what's actually driving the score — they can. RMSSD, recovery slope, respiration, signal quality. Each one has a tappable explanation."

Tap an info chip on RMSSD to show the bottom-sheet.

### 7. Q&A

Likely questions to be ready for:
- "Where does my data go?" → On the phone. Local. No cloud yet. When there is one (later this year), it's still RLS-locked to the user.
- "Can my manager see this?" → No. Architecturally impossible — there's no team endpoint, ever.
- "How accurate is the stress score?" → It's relative to your own baseline. Right now it uses a generic 40ms baseline placeholder. After ~5 shifts of data it'll calibrate to you.
- "What if the sensor dies mid-shift?" → Mood log + breathing exercises + log scans all keep working. The fire just shows "sensor off · last reading shown."
- "Is the wooden fireplace real?" → Yes. (Hand it over for them to see.)
- "When can I get one?" → [Ben to fill in based on rollout plan]

## What to *not* show

- The 7-day shift trend on Ember — it's mock; if a nurse asks about a value, you'll be on the back foot.
- The pattern card on Insights — the text is hardcoded, not pattern-detected from data yet.
- The AI coach card — it says "Soon" but if pressed: "Coming with the backend rollout."

## If something breaks

| Break | Fallback |
|---|---|
| Sensor won't pair | Disconnect → Continue without sensor → still show NFC scans + breathing exercises |
| Sensor pairs but no PPI | Wait 25s. If still nothing, restart sensor (long-press until LED flashes). Last resort: `Try demo →` |
| App crash | Reopen. Onboarding + intro are skipped (you saw them earlier). All persisted data still there. |
| NFC tag won't scan | Try a different log — sometimes the read range is narrow. If a tag is dead, fall back to running the linked exercise from the Tend tab manually. |
| Score won't move during stressor | Held breath is the most reliable trigger — if stairs aren't dramatic enough, try a 45-sec held breath after exhale. |

## Post-demo (within 24h)

- [ ] Note which screens drew the most questions
- [ ] Note any feature requests that came up
- [ ] Note any surprise — what landed differently than expected
- [ ] Save those notes to memory or in a session log so the next planning round has them
