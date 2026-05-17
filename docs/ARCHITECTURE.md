# Architecture

**Last updated:** 2026-05-17 (report-alignment implementation plan)

**Direction update (2026-05-17):** the current codebase is still a personal, local-first Android prototype. The next implementation target is the honors-report architecture: multiple nurses upload personal stress windows to a FastAPI/Supabase backend, the backend computes an aggregate active-shift score, and the ESP32 fireplace displays only that aggregate team fire. See `docs/REPORT_ALIGNMENT_IMPLEMENTATION_PLAN.md` for the ordered implementation plan.

Older notes below that say "no team aggregation ever" are historical context from the privacy-first pivot. For new implementation work, preserve privacy by exposing only aggregate fireplace state, not by forbidding team aggregation entirely.

**Backend status (2026-05-17, implemented).** Phases 1–7 of the implementation plan are now built under `backend/`: a FastAPI app with session / metrics / shift / fireplace endpoints, privacy-thresholded aggregation (`aggregation.py`), a fake-nurse simulator, and Supabase SQL migrations. It runs on an in-memory `Store` by default — the Supabase project is still a prereq on Ben — and is verified end-to-end with the simulator. The Android app has a `data/api/` Retrofit upload client. `backend/README.md` + `docs/REPORT_ALIGNMENT_IMPLEMENTATION_PLAN.md` are the authoritative current state; the "Planned" / "NOT STARTED" sections below predate this slice and describe a broader aspiration (raw-PPI upload, server-side HRV, AI coach) the current backend does not implement.

---

## Target Architecture Summary

The implementation target for the next coding sessions is:

```text
Multiple Polar Verity Sense sensors
  -> multiple Android apps
  -> on-device HRV/stress calculation
  -> FastAPI backend
  -> Supabase Postgres
  -> aggregate active-shift stress calculation
  -> ESP32 fireplace polling aggregate fire state over WiFi
```

Privacy boundary:
- Individual HRV/stress remains visible only to the nurse in their own app and private backend rows.
- The backend may compute aggregate shift state.
- The ESP32 fireplace receives only aggregate fire parameters, never names, user IDs, raw PPI, or individual stress scores.

The first implementation slice should upload computed HRV/stress windows from Android. Do not refactor the existing BLE/HRV pipeline to send raw PPI first.

---

## System Overview

```
┌─────────────────────┐
│  Polar Verity Sense │  Optical PPG sensor, worn on forearm
│  (BLE peripheral)   │  Streams: HR, PPI, accelerometer (PPG/ACC plumb-through pending)
└─────────┬───────────┘
          │ Bluetooth LE
          ▼
┌─────────────────────────────────────┐
│   Android App                       │  Kotlin + Jetpack Compose
│   ┌──────────┐                      │  - PolarManager: SDK wrapper (RxJava → Flow)
│   │ BLE Layer│                      │  - HrvCalculator: RMSSD/SDNN + recovery slope
│   ├──────────┤                      │    + RSA respiration + signal quality
│   │ HRV Calc │                      │  - StressScorer: 0-100 from RMSSD vs baseline
│   ├──────────┤                      │  - InfoSheet: every metric explainable on tap
│   │ UI Layer │                      │
│   ├──────────┤                      │  Currently: all processing on-device
│   │  Room  ◄── (planned)            │  Planned: Room write-through cache + Supabase sync
│   └──────────┘                      │
└─────────┬───────────────────────────┘
          │ HTTP (planned)
          ▼
┌─────────────────────────────────────┐
│   FastAPI Backend                   │  SCAFFOLDED — see backend/README.md
│                                     │  - Receives PPI batches from app
│   - /sessions                       │  - Stores in Supabase
│   - /sessions/{id}/ppi              │  - Computes server-side HRV
│   - /users/{id}/stress              │  - Manages baselines
│   - /interventions                  │  - Logs intervention sessions
│   - /mood                           │  - Stores mood-log entries
│   - /coach/chat (Claude proxy)      │  - Routes AI coach traffic
└─────────┬───────────────────────────┘
          │ SQL
          ▼
┌─────────────────────────────────────┐
│   Supabase Postgres                 │  MIGRATIONS WRITTEN — project pending
│                                     │  ALL TABLES HAVE ROW-LEVEL SECURITY:
│   Tables:                           │  user can only see/write their own rows.
│   - users                           │  Auth via Supabase Auth (email + bcrypt password).
│   - sessions                        │
│   - ppi_samples                     │
│   - hrv_metrics                     │
│   - interventions_log               │
│   - mood_log                        │
│   - coach_messages                  │
└─────────┬───────────────────────────┘
          │ HTTP polling (planned)
          ▼
┌─────────────────────┐
│   ESP32 Fireplace   │  HARDWARE PROTOTYPE DONE — WiFi polling planned.
│                     │  Target: display aggregate active-shift fire state.
└─────────────────────┘
```

---

## Privacy Model (updated 2026-05-17)

Animo's target architecture is privacy-preserving, not personal-only. A nurse can see their own data in the app. The shared fireplace may display an aggregate active-shift fire, but it must never expose individual nurse values.

**Architectural enforcement:**
- Every user-owned database table should use Row-Level Security (RLS) so users can read/write only their own rows.
- Android uploads only the authenticated/current nurse's own metrics.
- FastAPI owns shift aggregation and returns only aggregate fireplace state.
- ESP32 fireplace endpoints must not return names, user IDs, raw PPI, or individual stress scores.
- Aggregation should require a minimum group size before showing a live team fire.

**No manager dashboard.** The report-aligned system may have a team fire, but not a managerial analytics surface for monitoring individual nurses.

The `users.privacy_research_share` flag, if implemented later, should control only anonymized research export. It should never expose one user's stress to another user.

---

## Android App — Module Breakdown

### `ble/PolarManager.kt`
Wraps the Polar BLE SDK (v6.16.1). Currently exposes HR + PPI streams. PPG and accelerometer channels exist in the SDK but are not yet plumbed through (next-up for richer waveform / motion classification).

### `hrv/HrvCalculator.kt`
Rolling-window HRV computation. Maintains last 2 minutes of PPI samples (clean + blocked, separately). Returns:
- **RMSSD** — root mean square of successive differences (ms)
- **SDNN** — standard deviation of NN intervals (ms)
- **Mean HR** — derived from mean PPI
- **Recovery slope** — linear regression slope of last 10 min of RMSSD readings (ms/minute)
- **Respiration rate** — DFT in 0.1–0.5 Hz band of resampled PPI series; dominant frequency × 60
- **Signal quality** — share of last 30s samples that weren't motion-blocked (0.0–1.0)

### `hrv/StressScorer.kt`
Converts RMSSD → stress score (0–100, baseline-relative). Currently uses hardcoded baseline (40 ms / 12 ms). Per-user calibration kicks in once 5+ shifts of data exist.

### `ui/components/InfoSheet.kt`
`InfoChip` composable + `MetricInfo` data class + `MetricCatalog` registry. Every numeric metric on screen has a tap-to-expand bottom sheet with what-it-is + formula + how-to-read + research source. New metrics must register here before being displayed.

### `ui/screens/interventions/`
Intervention library. `InterventionMeta` catalog of 12 research-backed exercises across three tiers (Spark/Tend/Hearth). Shared `InterventionScaffold` runs PRE → ACTIVE → POST state machine. Five active-screen runners:
- `PacedBreathingExercise` (5 patterns + biofeedback flag)
- `GroundingExercise` (5-4-3-2-1 sensory inventory)
- `ColdSplashExercise` (timer with cool-blue visual)
- `GuidedSequenceExercise` (4 step-by-step guided practices)

### `ui/AnimoViewModel.kt`
State management. Observes PolarManager state flows, feeds PPI to HrvCalculator, computes stress, exposes `SensorState` to Compose UI. **Does not** own intervention state — that lives in `TendScreen`'s composable scope (will move to ViewModel if cross-screen state becomes needed).

---

## Planned Data Model (Supabase, privacy-first schema)

```sql
-- Nurse profiles (bound 1:1 to Supabase Auth)
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    auth_user_id UUID UNIQUE REFERENCES auth.users(id) ON DELETE CASCADE,
    email TEXT UNIQUE NOT NULL,
    name TEXT,
    age INT,
    sex TEXT,                 -- HRV norms differ; optional
    role TEXT,                -- e.g. "RN", "Charge", "Triage"
    baseline_rmssd DOUBLE PRECISION,
    baseline_std DOUBLE PRECISION,
    baseline_calibrated_at TIMESTAMPTZ,
    privacy_research_share BOOLEAN DEFAULT false,  -- aggregate-only research export
    created_at TIMESTAMPTZ DEFAULT now()
);

-- Monitoring sessions (one per BLE connection)
CREATE TABLE sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    started_at TIMESTAMPTZ NOT NULL,
    ended_at TIMESTAMPTZ,
    device_id TEXT
);

-- Raw PPI samples
CREATE TABLE ppi_samples (
    id BIGSERIAL PRIMARY KEY,
    session_id UUID REFERENCES sessions(id) ON DELETE CASCADE,
    timestamp TIMESTAMPTZ NOT NULL,
    ppi_ms INTEGER NOT NULL,
    hr INTEGER,
    error_estimate INTEGER,
    blocker_bit BOOLEAN
);
CREATE INDEX idx_ppi_session_ts ON ppi_samples(session_id, timestamp);

-- Computed HRV per window
CREATE TABLE hrv_metrics (
    id BIGSERIAL PRIMARY KEY,
    session_id UUID REFERENCES sessions(id) ON DELETE CASCADE,
    window_end TIMESTAMPTZ NOT NULL,
    rmssd DOUBLE PRECISION,
    sdnn DOUBLE PRECISION,
    mean_hr DOUBLE PRECISION,
    stress_score INTEGER,
    recovery_slope DOUBLE PRECISION,
    respiration_rate DOUBLE PRECISION,
    signal_quality DOUBLE PRECISION
);
CREATE INDEX idx_hrv_session_window ON hrv_metrics(session_id, window_end);

-- Intervention sessions + outcomes
CREATE TABLE interventions_log (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    intervention_id TEXT NOT NULL,    -- 'physiological_sigh', 'coherent_breath', etc.
    started_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    completed BOOLEAN DEFAULT true,
    rmssd_before DOUBLE PRECISION,
    rmssd_after DOUBLE PRECISION,
    hr_before INT,
    hr_after INT,
    user_rating INT,                  -- self-report 1-5, nullable
    user_note TEXT
);
CREATE INDEX idx_interventions_user_started ON interventions_log(user_id, started_at);

-- Self-report mood entries (work without sensor)
CREATE TABLE mood_log (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    logged_at TIMESTAMPTZ DEFAULT now(),
    rating INT NOT NULL,              -- 1-5
    note TEXT
);
CREATE INDEX idx_mood_user_logged ON mood_log(user_id, logged_at);

-- AI coach conversations
CREATE TABLE coach_messages (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    conversation_id UUID NOT NULL,
    role TEXT CHECK (role IN ('user', 'assistant')),
    content TEXT NOT NULL,
    created_at TIMESTAMPTZ DEFAULT now()
);
CREATE INDEX idx_coach_user_conversation ON coach_messages(user_id, conversation_id, created_at);

-- NFC log scans from physical fireplace
-- Local schema (DataStore JSON, today): { tag_uid, category_name, scanned_at_ms }
-- Cloud schema (Supabase, when backend lands): same fields + user_id
CREATE TABLE log_scans (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    tag_uid TEXT NOT NULL,
    category TEXT NOT NULL,    -- 'WATER' | 'AIR' | 'TALK' | 'SIT' | 'BREATH' | 'GROUND'
    scanned_at TIMESTAMPTZ DEFAULT now()
);
CREATE INDEX idx_log_scans_user_scanned ON log_scans(user_id, scanned_at);

-- Persistent tag → category bindings (one row per tag the user has ever bound)
-- Local schema (DataStore): JSON Map<String, String>
-- Cloud schema (Supabase): rows below
CREATE TABLE tag_bindings (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    tag_uid TEXT NOT NULL,
    category TEXT NOT NULL,
    bound_at TIMESTAMPTZ DEFAULT now(),
    UNIQUE (user_id, tag_uid)
);
```

### Row-Level Security policies

Every user-owned table gets the same shape:

```sql
ALTER TABLE sessions ENABLE ROW LEVEL SECURITY;
CREATE POLICY "users access own sessions" ON sessions
    FOR ALL
    USING (user_id = (SELECT id FROM users WHERE auth_user_id = auth.uid()));

ALTER TABLE ppi_samples ENABLE ROW LEVEL SECURITY;
CREATE POLICY "users access own ppi" ON ppi_samples
    FOR ALL
    USING (
        session_id IN (
            SELECT id FROM sessions
            WHERE user_id = (SELECT id FROM users WHERE auth_user_id = auth.uid())
        )
    );

-- Same shape applied to: hrv_metrics, interventions_log, mood_log, coach_messages, log_scans
```

The FastAPI backend uses the **service role key** for batch writes (bypassing RLS for performance), but every endpoint validates the `user_id` against the JWT before accepting writes.

---

## API Contracts (Planned)

```
# Sessions + raw data
POST /api/sessions                  → start a new monitoring session
POST /api/sessions/{id}/ppi         → push a batch of PPI samples
GET  /api/sessions/{id}/metrics     → get computed HRV metrics
GET  /api/users/me/stress           → current user's latest stress score
GET  /api/users/me/baseline         → current user's calibrated baseline

# Trends + history
GET  /api/users/me/trends/week      → last 7 days of daily ember averages
GET  /api/users/me/trends/today     → today's stress trajectory (15-min buckets)

# Interventions
POST /api/interventions             → log a completed intervention session
GET  /api/interventions/recent      → last N intervention sessions for the user

# Mood log
POST /api/mood                      → log a mood entry (works without sensor)
GET  /api/mood/recent               → last N mood entries

# AI Coach
POST /api/coach/chat                → SSE-streamed Claude response
GET  /api/coach/conversations       → list user's past conversations

# Fireplace
GET  /api/fireplace/{shift_id}/state → ESP32 polls this; returns aggregate fire state only
```

**Privacy boundary:** team/shift endpoints may exist for aggregate fireplace state, but no endpoint should expose one nurse's individual stress to another nurse or to the ESP32.

---

## AI Coach Architecture

The coach runs as a server-side proxy in front of Anthropic's Claude API. The Android app never sees the API key.

```
Android app ── HTTPS + JWT ──► FastAPI /api/coach/chat
                                        │
                                        ├─ pull last 7d HRV summary from Supabase
                                        ├─ pull last 30d intervention log
                                        ├─ pull user profile (age/role/baseline)
                                        │
                                        ├─ build system prompt with cached header
                                        │  + user-specific context (via prompt caching)
                                        │
                                        ├─ stream Claude Sonnet 4.6 response
                                        │
                                        └─ persist both turns to coach_messages
```

**Prompt caching:** the system prompt + 7d HRV summary are heavy and stable; cache them. Only the user's new message + recent conversation are uncached. Expected cache hit rate >90%, dropping per-call cost from ~$0.013 to ~$0.005.

**Privacy:** every Claude call includes only the authenticated user's data. The system prompt explicitly tells Claude this is a single-user context — there is no risk of cross-user leakage because no other user's data is in the prompt.

---

## Local Persistence (built — Session 4, 2026-05-09)

The Android app persists all UI-visible state locally using **DataStore preferences + kotlinx-serialization** for now. Room is deferred until entry counts grow past a few hundred per table — at single-user, single-device scale, JSON blobs are fast enough and avoid the KSP/annotation-processor plugin chain.

```
Compose UI ← collectAsState — Repository — read/write — DataStore (preferences)
                                                             │
                                                             ├─ user_name (String)
                                                             ├─ intro_seen (Boolean)
                                                             ├─ tag_bindings_v1 (JSON: Map<uid, category>)
                                                             ├─ log_scans_v1 (JSON: List<LogScanRecord>)
                                                             ├─ mood_entries_v1 (JSON: List<MoodRecord>)
                                                             └─ intervention_logs_v1 (JSON: List<InterventionRecord>)
```

Repositories live under `data/repo/`:
- `NameRepository` — user_name + intro_seen
- `MoodRepository` — mood entries
- `InterventionRepository` — completed sessions with HRV before/after
- `LogScanRepository` — tag bindings + scan history + today's counts (`Flow<Map<LogCategory, Int>>`)

App-scoped singletons via `AnimoApp.{nameRepo, moodRepo, interventionRepo, logScanRepo}`. Compose composables read `LocalContext.current.applicationContext as AnimoApp` and pull the repo they need.

### Migration to Room — when

When any of the per-key list blobs grows past ~5KB seriously (rough rule of thumb: 500 mood entries or 1000 scans), or when we need cross-table joins (e.g. "interventions that happened within 5 min of a Breath log scan"), migrate to Room. The repository interfaces are stable — only the implementations change.

### Backend sync — later

When the FastAPI/Supabase backend lands, the same repository interfaces gain a sync layer. WorkManager runs a background job that uploads new local entries to Supabase and dedupes on `(user_id, timestamp)`. Supabase remains a multi-device sync target — the local store stays the read source so the UI never reads from network.

### When the sensor is disconnected

Mood log, breathing exercises, intervention history, NFC log scans, and intro/onboarding all keep working. Hearth shows a "sensor off · last reading shown" pill plus the user's local history.

---

## NFC Log Scanning (built — Session 4, 2026-05-09)

Wooden logs from the physical fireplace each carry an NFC tag (Type 2 / NTAG-class). Scanning a log to the phone is the user's "ritual gesture" for recording a self-care moment.

```
Tap log → NfcAdapter intent → MainActivity.onNewIntent → NfcLogManager.handleIntent
                                                                  │
                                                                  ├─ extract Tag.id → hex UID
                                                                  └─ emit on _scans SharedFlow
                                                                            │
                                                LaunchedEffect(nfc) collects in AppRoot
                                                                            │
                                                            ┌───────────────┴───────────────┐
                                                            │                               │
                                                  bindings has UID?                     no binding?
                                                            │                               │
                                                            ▼                               ▼
                                            recordScan + show pill              show LogBindSheet
                                                                                            │
                                                                                  user picks category
                                                                                            │
                                                                                  bind + recordScan + pill
```

**Categories** (`LogCategory`):
- 💧 WATER — drank a glass
- 🌳 AIR — stepped outside / window
- 👋 TALK — colleague check-in
- 🪑 SIT — off your feet
- 🌬 BREATH — conscious breath (linked to `physiological_sigh` intervention)
- 🧘 GROUND — sensory anchor (linked to `grounding_54321` intervention)

When a tag bound to BREATH or GROUND is scanned, the floating pill grows a "Run the exercise →" button that, when tapped, requests the matching intervention via `MainShell.pendingInterventionId` — the user lands in `TendScreen` with the exercise pre-launched.

**Storage:** `Map<String tagUid, String LogCategory.name>` for bindings, `List<LogScanRecord>` for the append-only history. Both in DataStore.

**Permissions:** `android.permission.NFC` (declared optional via `uses-feature ... required="false"` so non-NFC devices can still install). `MainActivity` is `singleTop` and listens for `ACTION_TAG_DISCOVERED` + `ACTION_NDEF_DISCOVERED`. Foreground dispatch is set up in `onResume` so in-app scans don't trigger the system chooser.

---

## Multi-Sensor Sync — report-aligned target

The report-aligned architecture reintroduces multi-nurse shift aggregation, but only at the aggregate fireplace layer. Individual nurse data remains private in the app and database.

Target model:
- Each nurse joins an active shift.
- Each app uploads computed HRV/stress windows for that nurse.
- FastAPI computes an aggregate active-shift stress score with privacy thresholds.
- The ESP32 polls only aggregate fire state.

Do not build peer lists, individual nurse stress displays, or manager dashboards as part of this target.

---

## Accounts & Profiles (Planned)

1. **Supabase Auth** — email + password. Passwords are bcrypted server-side and never transit/store as plaintext past TLS. The user's `auth.users.id` is referenced from `users.auth_user_id` (1:1).
2. **Onboarding flow** — replaces the current single-step Connect:
   - Welcome → email/password → name + age + sex + role → privacy consent → optional BLE pair (`Continue without sensor` link already wired).
3. **Me / Profile screen** — currently the `EmberScreen.kt` serves the Me tab; it has sensor controls + a privacy note. When the auth phase lands, this expands with: editable profile fields, sign-out, GDPR data export (signed-URL JSON download), delete-account (CASCADE).
4. **Baseline calibration** — once 5+ shifts (~3 hours each) of clean data exist, replace hardcoded `(40 ms, 12 ms)` with per-user values from a robust estimator (median + MAD on the lowest 30% of RMSSD readings).

---

## Things the Polar Verity Sense can stream that we don't yet expose

- **PPG** — raw optical waveform at 55Hz (`startPpgStreaming`). Plumb through to `PulseScreen` to replace the synthetic waveform.
- **Accelerometer XYZ** — ~50Hz (`startAccStreaming`). Use for activity classification (still / walking / running) and motion-corrupted sample filtering during exercises.
- **Skin contact** — per-sample flag, but Polar docs note it's unreliable on the Verity. Use `blockerBit` instead (already done).

ECG and SpO2 are H10-only, not available on the Verity.
