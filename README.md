# Animo

> A fireplace that knows how you're doing.

Animo is a stress-monitoring system for ER nurses. It turns heart-rate
variability into an ambient fire — **more fire means relaxed and recovered,
less fire means stressed and burning out** — so a nurse gets calm, glanceable
feedback mid-shift without reading a single number.

Built as a TU/e Honors project (Empowerment for Health & Wellbeing). It pairs a
Polar Verity Sense optical heart-rate sensor with an Android app and a physical
LED fireplace.

## How it works

```
   Polar Verity Sense   ·  optical heart-rate sensor
            │ Bluetooth LE
            ▼
   Android app          ·  computes HRV + a 0-100 stress score on-device
            │ HTTPS
            ▼
   FastAPI backend      ·  aggregates the active shift; individuals stay private
            │
            ▼
   ESP32 LED fireplace  ·  displays only the shared, aggregate team fire
```

Each nurse's app computes HRV metrics (RMSSD, SDNN, recovery slope, respiration)
on-device and turns them into a stress score. Individual data stays private to
that nurse — the shared fireplace only ever shows an **aggregate** team fire,
and the backend refuses to publish one until enough nurses are active to keep it
anonymous.

## What's built

- Live BLE streaming from the Polar Verity Sense; on-device HRV + stress scoring
- Warm "hearth" design system, animated flame, six Jetpack Compose screens
- 12 research-backed interventions in three tiers, with live HRV biofeedback
- NFC wooden-log scanning, local persistence, name-based onboarding
- Foreground service that keeps capture alive through a screen-off shift
- FastAPI backend: metrics upload, privacy-thresholded shift aggregation, an
  ESP32 fireplace endpoint — 35 tests, runs with zero external services
- ESP32 LED fireplace — hardware prototype built; backend polling contract
  specified in [docs/ESP32_FIRMWARE_CONTRACT.md](docs/ESP32_FIRMWARE_CONTRACT.md)

## Repository layout

```
animo/
├── android/      Android app — Kotlin + Jetpack Compose, Polar BLE SDK
├── backend/      FastAPI service — shift aggregation + fireplace API (Python)
├── docs/         Architecture, design system, HRV science
└── inspiration/  HTML/JSX prototype the UI is built from
```

## Quickstart

### Backend

Runs with no external services — an in-memory store by default.

```bash
cd backend
python -m venv .venv
.venv\Scripts\activate          # macOS/Linux: source .venv/bin/activate
pip install -e .
uvicorn app.main:app --reload
```

`curl http://localhost:8000/health` returns `{"ok":true}`. See
[backend/README.md](backend/README.md) for the full API and the fake-nurse
simulator.

### Android app

Open `android/` in Android Studio, let Gradle sync, and run on a device
(minimum SDK 33). The app works without a sensor — there is a "continue without
sensor" path and a demo mode.

## Tech stack

- **App** — Kotlin, Jetpack Compose, Material 3, Polar BLE SDK 6.16, RxJava → Flow
- **Backend** — Python 3.11+, FastAPI, Pydantic; Supabase Postgres (optional)
- **Hardware** — Polar Verity Sense, ESP32 + PN532 NFC + MAX7219 LED matrix

## Documentation

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — system design and data model
- [docs/DESIGN.md](docs/DESIGN.md) — design tokens, screen map, UI decisions
- [docs/HRV.md](docs/HRV.md) — HRV science and the stress-scoring formula
- [docs/REPORT_ALIGNMENT_IMPLEMENTATION_PLAN.md](docs/REPORT_ALIGNMENT_IMPLEMENTATION_PLAN.md) — backend architecture plan

## Status

Active development — a TU/e Honors project. The Android app and the FastAPI
backend both run today; multi-device sync via Supabase and the live
backend-driven fireplace are in progress.

## Team

Ben Bykovski (lead developer) · Natalia · Jeanne · Joshua · Tanya

## License

Released under the MIT License — see [LICENSE](LICENSE).
