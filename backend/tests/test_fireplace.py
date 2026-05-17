"""GET /api/fireplace/{shift_id}/state — the ESP32 endpoint."""
from datetime import datetime, timedelta, timezone

from app.config import DEMO_SHIFT_ID


def test_fireplace_empty_shift_is_neutral(client):
    body = client.get("/api/fireplace/demo/state").json()
    assert body["privacy_state"] == "insufficient_data"
    assert body["team_stress_score"] is None
    assert body["active_nurses"] == 0
    # Neutral default — never leaks that the shift is near-empty.
    assert body["fire_level"] == 2
    assert body["brightness"] == 0.5
    assert body["animation_speed"] == 0.5


def test_fireplace_aggregate_above_threshold(client, upload):
    for _ in range(3):
        upload(40)
    body = client.get("/api/fireplace/demo/state").json()
    assert body["privacy_state"] == "aggregate"
    assert body["team_stress_score"] is not None
    assert body["active_nurses"] == 3
    assert 1 <= body["fire_level"] <= 4


def test_fireplace_calm_team_gets_a_bigger_fire(client, upload):
    for _ in range(3):
        upload(8)  # very calm team
    body = client.get("/api/fireplace/demo/state").json()
    assert body["fire_level"] == 4
    assert body["brightness"] > 0.5


def test_fireplace_stressed_team_gets_a_low_fire(client, upload):
    for _ in range(3):
        upload(90)  # very stressed team
    body = client.get("/api/fireplace/demo/state").json()
    assert body["fire_level"] == 1
    assert body["brightness"] < 0.5


def test_fireplace_ema_smooths_a_jump(client, upload):
    users = [upload(50) for _ in range(3)]
    first = client.get("/api/fireplace/demo/state").json()
    assert first["team_stress_score"] == 50  # first poll: smoothed == raw median

    later = datetime.now(timezone.utc) + timedelta(seconds=2)
    for user_id in users:
        upload(80, user_id=user_id, ts=later)  # the same nurses jump to 80
    second = client.get("/api/fireplace/demo/state").json()
    # EMA with alpha 0.4: 0.4*80 + 0.6*50 = 62 — a smoothed move, not a jump.
    assert second["team_stress_score"] == 62


def test_fireplace_demo_alias_matches_uuid(client, upload):
    for _ in range(3):
        upload(45)
    via_alias = client.get("/api/fireplace/demo/state").json()
    via_uuid = client.get(f"/api/fireplace/{DEMO_SHIFT_ID}/state").json()
    assert via_alias["active_nurses"] == via_uuid["active_nurses"] == 3


def test_fireplace_unknown_shift_404(client):
    r = client.get("/api/fireplace/99999999-9999-9999-9999-999999999999/state")
    assert r.status_code == 404
