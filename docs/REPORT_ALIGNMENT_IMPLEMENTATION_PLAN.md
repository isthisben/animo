# Report Alignment Implementation Plan

**Created:** 2026-05-17

This document captures the implementation plan for making the codebase match the architecture described in the honors report: a multi-nurse Animo system where each nurse uses a Polar Verity Sense and Android app, a backend stores private individual data, and the physical fireplace displays only an aggregate team fire.

This plan supersedes older implementation notes that locked Animo as personal-only. The privacy goal remains, but the target architecture now allows a shared ambient fireplace by exposing only aggregate shift state to the ESP32.

---

## Current Codebase State

The repository currently implements:

```text
Polar Verity Sense -> BLE -> Android app -> on-device HRV/stress processing -> local DataStore
```

Working today:
- Android app in Kotlin and Jetpack Compose.
- Polar BLE SDK integration through `PolarManager`.
- HR and PPI streaming from the Polar Verity Sense.
- On-device HRV calculation in `HrvCalculator`.
- Baseline-relative stress scoring in `StressScorer`.
- Personal UI: Hearth, Ember/Me, Pulse, Tend, Insights.
- Local persistence through DataStore for name, onboarding, NFC tag bindings, mood logs, intervention history, and NFC scan history.
- NFC wooden-log scanning on the phone, including Breath/Ground intervention launch.

Not implemented yet:
- FastAPI backend.
- Supabase schema and synchronization.
- Real accounts/auth.
- Shift/session membership.
- Team stress aggregation.
- Android API client/upload pipeline.
- ESP32 WiFi polling against backend.
- Live backend-driven fireplace state.

---

## Target Architecture From The Report

The target system should become:

```text
Multiple nurses
  -> each wears a Polar Verity Sense
  -> each runs the Android app
  -> each app computes HRV/stress locally
  -> each app uploads stress windows to FastAPI
  -> FastAPI stores private individual data in Supabase
  -> FastAPI computes aggregate shift stress
  -> ESP32 fireplace polls FastAPI over WiFi
  -> fireplace displays only the collective team fire
```

Important privacy rule:

```text
Individual nurse data is private.
The app shows a nurse their own data.
The fireplace receives and displays only aggregate shift state.
No manager dashboard.
No individual stress score on the fireplace.
```

---

## Architectural Decisions

### Keep HRV Calculation On Android First

The app already computes HRV reliably enough for the prototype. The first backend implementation should upload computed windows, not raw PPI streams.

Upload this first:

```json
{
  "timestamp": "2026-05-17T12:00:00Z",
  "rmssd": 41.2,
  "sdnn": 55.1,
  "heart_rate": 82,
  "stress_score": 57,
  "signal_quality": 0.91
}
```

Raw PPI storage can be added later if the project needs deeper analysis or recalculation.

### Backend Owns Aggregation

The Android app should never calculate the team state. Each app uploads only its own stress windows. FastAPI determines which nurses are active in a shift and computes the aggregate.

### ESP32 Polls FastAPI, Not Supabase

The ESP32 should call a simple backend endpoint:

```text
GET /api/fireplace/{shift_id}/state
```

It should not connect directly to Supabase. This keeps firmware simple and prevents direct database exposure.

### Use Aggregate Privacy Guardrails

The backend should not return aggregate fire state if too few nurses are active. Use a minimum group size before showing a team fire.

Recommended:
- Require at least 3 active nurses for demo.
- Prefer 5 active nurses for real deployment.
- Return a neutral/default fire state below that threshold.

---

## Phase 1 - Backend Scaffold

Create:

```text
backend/
  pyproject.toml
  README.md
  .env.example
  app/
    __init__.py
    main.py
    db.py
    models.py
    aggregation.py
    routes/
      __init__.py
      sessions.py
      metrics.py
      shifts.py
      fireplace.py
```

Dependencies:

```text
fastapi
uvicorn[standard]
supabase
pydantic
pydantic-settings
python-dotenv
```

`backend/.env` must be gitignored.

Initial `main.py` should:
- Create the FastAPI app.
- Enable permissive CORS for local development.
- Include routers for sessions, metrics, shifts, and fireplace.
- Expose `/health`.

---

## Phase 2 - Supabase Schema

Create SQL migrations under:

```text
backend/migrations/
  001_initial_report_alignment.sql
  002_seed_demo_shift.sql
```

Minimum tables:

```sql
users (
    id uuid primary key,
    auth_user_id uuid unique,
    email text unique,
    name text,
    role text,
    baseline_rmssd double precision,
    baseline_std double precision,
    created_at timestamptz
)

shifts (
    id uuid primary key,
    ward_name text,
    label text,
    started_at timestamptz,
    ended_at timestamptz,
    active boolean
)

shift_members (
    id bigserial primary key,
    shift_id uuid references shifts(id),
    user_id uuid references users(id),
    joined_at timestamptz,
    left_at timestamptz
)

sessions (
    id uuid primary key,
    user_id uuid references users(id),
    shift_id uuid references shifts(id),
    device_id text,
    started_at timestamptz,
    ended_at timestamptz
)

hrv_metrics (
    id bigserial primary key,
    session_id uuid references sessions(id),
    user_id uuid references users(id),
    shift_id uuid references shifts(id),
    timestamp timestamptz,
    rmssd double precision,
    sdnn double precision,
    heart_rate integer,
    stress_score integer,
    signal_quality double precision
)

interventions_log (
    id bigserial primary key,
    user_id uuid references users(id),
    shift_id uuid references shifts(id),
    intervention_id text,
    started_at timestamptz,
    completed_at timestamptz,
    rmssd_before double precision,
    rmssd_after double precision
)

log_scans (
    id bigserial primary key,
    user_id uuid references users(id),
    shift_id uuid references shifts(id),
    category text,
    scanned_at timestamptz
)
```

Add indexes:

```sql
create index idx_hrv_metrics_shift_timestamp on hrv_metrics(shift_id, timestamp desc);
create index idx_hrv_metrics_user_timestamp on hrv_metrics(user_id, timestamp desc);
create index idx_sessions_user_started on sessions(user_id, started_at desc);
create index idx_shift_members_shift on shift_members(shift_id);
```

RLS goal:
- Users can read/write their own user/session/metric/log/intervention rows.
- Fireplace endpoints do not use direct client Supabase access; FastAPI returns only aggregate state.

For the first demo slice, a fixed demo user and fixed demo shift are acceptable.

---

## Phase 3 - Backend API Contract

Implement these endpoints first:

```text
GET /health
```

Returns:

```json
{ "ok": true }
```

```text
POST /api/shifts/{shift_id}/join
```

Purpose:
- Add the current nurse to an active shift.
- For the first slice, accept a hardcoded `user_id` until auth exists.

```text
POST /api/sessions
```

Purpose:
- Start a monitoring session.

Request:

```json
{
  "user_id": "00000000-0000-0000-0000-000000000001",
  "shift_id": "00000000-0000-0000-0000-000000000010",
  "device_id": "B12C9F4A"
}
```

```text
POST /api/sessions/{session_id}/metrics
```

Purpose:
- Receive computed HRV/stress windows from Android.

Request:

```json
{
  "samples": [
    {
      "timestamp": "2026-05-17T12:00:00Z",
      "rmssd": 41.2,
      "sdnn": 55.1,
      "heart_rate": 82,
      "stress_score": 57,
      "signal_quality": 0.91
    }
  ]
}
```

```text
GET /api/users/{user_id}/latest
```

Purpose:
- Return the latest personal HRV/stress state for the app.

```text
GET /api/shifts/{shift_id}/aggregate
```

Purpose:
- Debug endpoint for aggregate shift state.

```text
GET /api/fireplace/{shift_id}/state
```

Purpose:
- Endpoint polled by ESP32.
- Must return only aggregate state.

Response:

```json
{
  "shift_id": "00000000-0000-0000-0000-000000000010",
  "active_nurses": 6,
  "team_stress_score": 42,
  "fire_level": 3,
  "brightness": 0.78,
  "animation_speed": 0.55,
  "privacy_state": "aggregate",
  "last_updated": "2026-05-17T12:00:00Z"
}
```

---

## Phase 4 - Aggregation Logic

Implement `backend/app/aggregation.py`.

Algorithm:

1. Load active shift members.
2. For each member, load latest HRV/stress metric from the last 2-5 minutes.
3. Ignore stale readings.
4. Ignore readings with poor signal quality.
5. Require minimum active readings before returning real aggregate.
6. Compute median or trimmed mean, not raw simple average.
7. Smooth the score to avoid jumpy fire animations.
8. Map stress score to fire parameters.

Recommended first implementation:

```text
valid_reading_window = 5 minutes
minimum_group_size = 3 for demo, 5 for real deployment
quality_threshold = 0.5
aggregate = median(valid stress scores)
fire_level = inverse stress mapped to 0-4
brightness = inverse stress mapped to 0.2-1.0
animation_speed = inverse stress mapped to 0.25-1.0
```

Mapping:

```text
stress 0-25   -> fire level 4, bright, lively
stress 26-50  -> fire level 3, steady
stress 51-75  -> fire level 2, dimming
stress 76-100 -> fire level 1, low
no aggregate  -> fire level 2, neutral/privacy-preserving default
```

Do not expose individual nurse values in fireplace responses.

---

## Phase 5 - Android API Client

Add Android networking after backend is healthy.

Recommended package:

```text
android/app/src/main/java/com/animo/data/api/
  AnimoApi.kt
  ApiClient.kt
  ApiModels.kt
```

Use Retrofit or Ktor. Retrofit is fastest for the current app.

Add dependencies:

```kotlin
implementation("com.squareup.retrofit2:retrofit:2.11.0")
implementation("com.squareup.retrofit2:converter-moshi:2.11.0")
implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
```

First app behavior:
- Hardcode demo `user_id` and `shift_id` in one config file.
- When Polar connects, create a backend session.
- Every 15 seconds, upload the latest computed HRV/stress window.
- Keep local UI driven by `SensorState`; backend upload must not block UI.
- Log failures; retry later.

Do not replace `HrvCalculator` or `StressScorer` in the first slice.

---

## Phase 6 - Shift Joining

Minimum version:
- Add a simple "Join demo shift" setting or hardcoded join on app start.
- Use one fixed demo shift ID.

Better version:
- Add a QR code on the fireplace.
- Nurse scans QR with app.
- QR contains shift/fireplace ID.
- App calls `POST /api/shifts/{shift_id}/join`.

For the report-alignment implementation, minimum hardcoded shift is enough to prove the architecture.

---

## Phase 7 - ESP32 Fireplace Polling

Firmware should:

1. Connect to WiFi.
2. Poll `GET /api/fireplace/{shift_id}/state` every 5-15 seconds.
3. Parse JSON response.
4. Map `fire_level`, `brightness`, and `animation_speed` to LED/fire output.
5. If polling fails, keep last known state for a short period.
6. If stale too long, fall back to neutral fire.

The ESP32 should not receive:
- User IDs.
- Individual stress scores.
- Names.
- Raw HRV/PPI data.

The ESP32 may receive:
- Aggregate team stress score.
- Fire level.
- Brightness.
- Animation speed.
- Active nurse count.
- Privacy state.

---

## Phase 8 - NFC And Fireplace Interaction

Current phone NFC flow:

```text
wooden log -> phone NFC scan -> category lookup -> log locally -> optional intervention launch
```

Target integrated flow:

```text
wooden log -> phone NFC scan -> category lookup -> log locally and upload to backend
completed exercise/log -> backend records intervention/log
fireplace polls backend -> recent self-care action causes temporary fire boost
```

If the fireplace also has its own NFC reader or weight sensor:

```text
wooden log placed in fireplace -> ESP32 detects placement -> local flare animation -> optional backend log event
```

Keep the app as the source of semantic category meaning, because it already knows tag UID -> category bindings.

---

## Phase 9 - Verification Checklist

Before claiming report-level architecture is implemented, verify:

- Backend starts with `uvicorn app.main:app --reload`.
- `GET /health` returns `{ "ok": true }`.
- Supabase migrations run successfully.
- Android can create a session.
- Android uploads HRV/stress windows every 15 seconds while streaming.
- Supabase receives `hrv_metrics` rows.
- At least one real phone plus several fake/simulated nurses can produce an aggregate.
- `GET /api/fireplace/{shift_id}/state` returns aggregate fire state.
- ESP32 polls the endpoint over WiFi.
- ESP32 updates display from backend state.
- No fireplace endpoint returns individual nurse data.

---

## Minimum Demo Slice

If time is short, implement this smaller version first:

```text
1. FastAPI backend with in-memory or Supabase storage.
2. Android uploads computed stress score every 15 seconds.
3. A simulator script posts fake scores for 4 extra nurses.
4. Backend aggregates real phone + fake nurses.
5. ESP32 polls `/api/fireplace/demo/state`.
6. Fireplace changes fire level based on aggregate score.
```

This is enough to demonstrate the report architecture without full auth, full RLS, multiple real Polar sensors, or long-term production reliability.

---

## Ordered Next Session Plan

Start here in the next coding session:

1. Create `backend/` FastAPI scaffold with `/health`.
2. Add `.env.example`, backend README, and gitignore entries.
3. Add Supabase migration files for users, shifts, shift_members, sessions, hrv_metrics, interventions_log, and log_scans.
4. Implement Pydantic DTOs and Supabase client wrapper.
5. Implement `POST /api/sessions` and `POST /api/sessions/{id}/metrics`.
6. Implement aggregation helper and `GET /api/fireplace/{shift_id}/state`.
7. Add a fake nurse simulator script for aggregate testing.
8. Add Android Retrofit client and hardcoded demo user/shift config.
9. Upload computed HRV/stress windows from the app every 15 seconds.
10. Update ESP32 firmware or create a local firmware contract doc for polling.

Keep the BLE pipeline intact. The first backend slice should consume the app's existing computed metrics instead of refactoring sensor/HRV code.
