# ESP32 Fireplace — Firmware Contract

**Created:** 2026-05-17 · pairs with the backend in `backend/`

This is the contract between the Animo backend and the ESP32 fireplace
firmware. The firmware does **one thing**: poll the backend for an aggregate
fire state and render it on the LED matrix. It does not connect to Supabase,
does not see individual nurse data, and does no aggregation itself.

If you implement the firmware to this document, it will work against the
backend as built — no backend changes needed.

---

## Role in the system

```
nurse phones ──▶ FastAPI backend ──┐
                                   │  computes aggregate active-shift fire
ESP32 fireplace ──poll every 10s──▶┘  GET /api/fireplace/{shift_id}/state
        │
        └─▶ MAX7219 LED matrix renders the team fire
```

The fireplace is a **shared, ambient** object. It shows the *team's* fire, not
any one nurse's. That is the whole privacy design: individual stress stays in
each nurse's app; only the aggregate ever reaches this device.

---

## The one endpoint

```
GET  http://<backend-host>:8000/api/fireplace/{shift_id}/state
```

- `{shift_id}` — use the literal `demo` for the demo shift, or a shift UUID.
  So in practice: `GET http://<host>:8000/api/fireplace/demo/state`
- Poll every **10 seconds** (anything in 5–15 s is fine).
- No auth header, no body. Plain HTTP GET.

### Example

```
$ curl http://192.168.1.42:8000/api/fireplace/demo/state
{
  "shift_id": "demo",
  "active_nurses": 5,
  "team_stress_score": 54,
  "fire_level": 2,
  "brightness": 0.568,
  "animation_speed": 0.595,
  "privacy_state": "aggregate",
  "last_updated": "2026-05-17T10:23:15.837136Z"
}
```

### Response fields

| Field              | Type            | Range / values            | Firmware uses it for                         |
|--------------------|-----------------|---------------------------|----------------------------------------------|
| `shift_id`         | string          | echoes the request        | ignore (sanity only)                         |
| `active_nurses`    | int             | 0..N                      | optional — small "N on shift" indicator      |
| `team_stress_score`| int or **null** | 0..100, null if no aggregate | optional — debug readout; **may be null**  |
| `fire_level`       | int             | 1..4 (`2` when neutral)   | **primary** — flame height / intensity tier  |
| `brightness`       | float           | 0.2..1.0 (`0.5` neutral)  | **LED intensity** (PWM / MAX7219 intensity)  |
| `animation_speed`  | float           | 0.25..1.0 (`0.5` neutral) | **flicker frame rate**                       |
| `privacy_state`    | string          | `aggregate` \| `insufficient_data` | informational only                  |
| `last_updated`     | string (ISO-8601)| UTC timestamp            | optional — staleness cross-check             |

**The firmware only needs three numbers: `fire_level`, `brightness`,
`animation_speed`.** Everything else is informational. Render those three and
the fireplace is correct.

`team_stress_score` is `null` whenever `privacy_state` is `insufficient_data`
— parse it as nullable. When that happens the backend has *already* set
`fire_level`/`brightness`/`animation_speed` to neutral values, so the firmware
needs no special branch: just render what it received.

---

## Fire mapping

The backend already did the stress → fire math. The firmware maps the three
fire fields onto the hardware:

```
fire_level (1..4)       -> flame height tier on the matrix
                           4 = tall, lively   3 = steady
                           2 = dimming        1 = low embers

brightness (0.2..1.0)   -> MAX7219 intensity register (0..15)
                           intensity = round(brightness * 15)

animation_speed (0.25..1.0) -> flicker frame delay
                           frame_delay_ms = round(190 - speed * 150)
                           (speed 1.0 -> ~40ms/frame, speed 0.25 -> ~150ms)
```

Calm team → tall, bright, lively fire. Stressed team → low, dim, slow fire.
That is the Animo metaphor: **more fire = the team is recovered.**

---

## Failure & staleness handling

The backend can be unreachable (WiFi drop, backend restart, laptop asleep).
The fire must degrade gracefully, never freeze on a hard error or go dark.

```
on successful poll:
    update current fire state from the response
    last_good_ms = now()

on failed poll (timeout / non-200 / JSON parse error):
    keep rendering the last known fire state
    do NOT change anything yet

every render frame:
    if now() - last_good_ms > STALE_TIMEOUT_MS (60_000):
        render the NEUTRAL fire instead (see below)
```

**Neutral fire** (also what the backend itself returns when too few nurses are
active — keep the firmware constant identical):

```
fire_level      = 2
brightness      = 0.5
animation_speed = 0.5
```

So there are three regimes: *fresh data* → render it; *brief outage* (< 60 s)
→ hold last fire; *long outage* (> 60 s) → neutral fire. The fireplace is
never blank and never stuck on stale data for long.

---

## Reference firmware loop (pseudocode)

Arduino-framework ESP32, `HTTPClient` + `ArduinoJson`:

```cpp
// --- config ---------------------------------------------------------------
const char* WIFI_SSID   = "...";
const char* WIFI_PASS   = "...";
const char* BACKEND     = "http://192.168.1.42:8000";   // dev laptop LAN IP
const char* SHIFT_ID    = "demo";
const uint32_t POLL_MS          = 10000;   // 10 s
const uint32_t STALE_TIMEOUT_MS = 60000;   // 60 s -> neutral fire

// --- fire state ------------------------------------------------------------
struct Fire { int level; float brightness; float speed; };
Fire   currentFire   = { 2, 0.5f, 0.5f };   // start neutral
uint32_t lastGoodMs  = 0;

// --- poll ------------------------------------------------------------------
bool pollBackend(Fire& out) {
    HTTPClient http;
    http.setConnectTimeout(4000);
    http.begin(String(BACKEND) + "/api/fireplace/" + SHIFT_ID + "/state");
    int code = http.GET();
    if (code != 200) { http.end(); return false; }

    StaticJsonDocument<512> doc;
    DeserializationError err = deserializeJson(doc, http.getString());
    http.end();
    if (err) return false;

    out.level      = doc["fire_level"]      | 2;     // default if missing
    out.brightness = doc["brightness"]      | 0.5f;
    out.speed      = doc["animation_speed"] | 0.5f;
    return true;
}

// --- main loop -------------------------------------------------------------
void loop() {
    if (millis() - lastPollMs >= POLL_MS) {
        lastPollMs = millis();
        Fire fresh;
        if (pollBackend(fresh)) {
            currentFire = fresh;
            lastGoodMs  = millis();
        }
        // on failure: currentFire is left untouched (hold last state)
    }

    Fire toRender = currentFire;
    if (millis() - lastGoodMs > STALE_TIMEOUT_MS) {
        toRender = { 2, 0.5f, 0.5f };   // long outage -> neutral
    }

    renderFlame(toRender);   // MAX7219: height=level, intensity, frame delay
}
```

`renderFlame()` is the existing flame animation — the contract only governs
*what numbers drive it*, not how the flame itself is drawn.

---

## Privacy guarantees

This is enforced by the backend (`backend/app/aggregation.py`), but the
firmware author should know the boundary:

**The ESP32 receives, and may use:**
- aggregate team stress score
- fire level, brightness, animation speed
- active nurse count
- privacy state

**The ESP32 never receives — by construction, the endpoint cannot return them:**
- nurse names or user IDs
- any individual nurse's stress score
- raw HRV / PPI / heart-rate data
- session IDs

The backend also refuses to publish a real team fire until at least
`MIN_GROUP_SIZE` nurses are active (3 for the demo, 5 for real deployment).
Below that it returns `privacy_state: "insufficient_data"` with the neutral
fire — so a single nurse can never be "read" off the fireplace.

Do **not** add code that fetches anything else from the backend or from
Supabase. The single polling endpoint above is the entire firmware ↔ backend
surface.

---

## Future — NFC flare (not in this slice)

`docs/REPORT_ALIGNMENT_IMPLEMENTATION_PLAN.md` Phase 8 sketches a later
addition: when a nurse logs a self-care action (NFC wooden-log scan), the
fireplace briefly flares. If/when that lands, the contract gains either:

- an extra field on this same response (e.g. `recent_selfcare_boost: bool`), or
- the ESP32's own PN532 detecting a log placed *in* the fireplace.

Either way it is additive — the polling contract above does not change.
