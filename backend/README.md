# Animo Backend

FastAPI service that receives computed HRV/stress windows from nurse phones,
stores them, and serves an **aggregate team fire state** to the ESP32
fireplace.

```
nurse phones ──POST stress windows──▶ FastAPI ──▶ store (memory | Supabase)
                                         │
                                         ├─ computes aggregate active-shift stress
                                         └─ ESP32 polls GET /api/fireplace/{shift}/state
```

**Privacy boundary:** individual nurse data is private. The fireplace endpoint
returns only an aggregate — never names, user IDs, raw PPI, or one nurse's
stress score. Aggregation also refuses to publish a team fire until a minimum
number of nurses are active (`MIN_GROUP_SIZE`).

---

## Quickstart

Runs with **zero external services** — the default in-memory store needs no
Supabase project.

```bash
cd backend
python -m venv .venv
.venv\Scripts\activate          # Windows;  source .venv/bin/activate on macOS/Linux
pip install -e .
uvicorn app.main:app --reload
```

Then in another terminal:

```bash
curl http://localhost:8000/health        # -> {"ok":true}
```

Interactive API docs: <http://localhost:8000/docs>

### See an aggregate fire come alive

With the server running, start the fake-nurse simulator:

```bash
python simulator.py --count 5 --interval 5
```

It joins 5 fake nurses to the demo shift and posts stress windows. Poll the
fireplace endpoint and watch `fire_level` / `brightness` move:

```bash
curl http://localhost:8000/api/fireplace/demo/state
```

---

## Tests

```bash
pip install -e ".[dev]"
pytest
```

28 tests cover the endpoints and aggregation (median, EMA smoothing, staleness
and signal-quality filtering, the `MIN_GROUP_SIZE` privacy threshold). Each runs
against a fresh in-memory store — no server or network needed.

---

## Storage modes

Set `STORE_BACKEND` in `.env` (copy from `.env.example`):

| Mode       | Use                                  | Extra setup                          |
|------------|--------------------------------------|--------------------------------------|
| `memory`   | Local dev, demo slice, CI (default)  | None. Data is lost on restart.       |
| `supabase` | Real persistence, multi-device       | `pip install -e ".[supabase]"` + keys |

For Supabase, run the SQL in `migrations/` (Supabase dashboard → SQL editor):

1. `001_initial_report_alignment.sql` — tables, indexes, RLS
2. `002_seed_demo_shift.sql` — demo nurse + demo shift
3. `003_mood_log.sql` — mood_log table (added after the Phase 2 schema)

then set `SUPABASE_URL` and `SUPABASE_SERVICE_KEY` and `STORE_BACKEND=supabase`.

---

## API

| Method + path                              | Purpose                                          |
|--------------------------------------------|--------------------------------------------------|
| `GET  /health`                             | Liveness probe                                   |
| `POST /api/shifts/{shift_id}/join`         | Add a nurse to an active shift                   |
| `POST /api/sessions`                        | Start a monitoring session (one BLE connection)  |
| `POST /api/sessions/{session_id}/metrics`  | Upload a batch of computed HRV/stress windows    |
| `GET  /api/users/{user_id}/latest`         | Latest personal stress state (for the app)       |
| `POST /api/interventions`                  | Upload a completed intervention session          |
| `POST /api/log-scans`                      | Upload an NFC wooden-log scan                    |
| `POST /api/mood`                           | Upload a self-report mood entry                  |
| `GET  /api/shifts/{shift_id}/aggregate`    | Debug: raw aggregate detail for a shift          |
| `GET  /api/fireplace/{shift_id}/state`     | **ESP32 polls this** — aggregate fire state only |

`{shift_id}` accepts a UUID or the literal `demo` (resolves to the seeded
demo shift).

---

## Layout

```
backend/
  pyproject.toml          deps + packaging
  .env.example            config template
  simulator.py            fake-nurse load generator
  migrations/             Supabase SQL (schema + seed)
  tests/                  pytest suite (35 tests)
  app/
    main.py               FastAPI app, /health, router wiring
    config.py             pydantic-settings, demo IDs
    models.py             Pydantic DTOs + internal entities
    db.py                 Store ABC + InMemoryStore + SupabaseStore
    aggregation.py         median + privacy threshold + smoothing + fire mapping
    routes/
      sessions.py         POST /api/sessions
      metrics.py          metrics upload + GET latest
      shifts.py           join + aggregate debug
      fireplace.py        ESP32 polling endpoint
      personal.py         interventions / log scans / mood upload
```

See `../docs/REPORT_ALIGNMENT_IMPLEMENTATION_PLAN.md` for the full design and
`../docs/ESP32_FIRMWARE_CONTRACT.md` for the firmware-side contract.
