"""POST /api/interventions, /api/log-scans, /api/mood — personal-data sync."""
from datetime import datetime, timezone

from app.config import DEMO_USER_ID


def _iso() -> str:
    return datetime.now(timezone.utc).isoformat()


def test_log_intervention_full(client):
    r = client.post("/api/interventions", json={
        "user_id": DEMO_USER_ID,
        "shift_id": "demo",
        "intervention_id": "physiological_sigh",
        "started_at": _iso(),
        "completed_at": _iso(),
        "rmssd_before": 40.0,
        "rmssd_after": 48.5,
    })
    assert r.status_code == 201
    body = r.json()
    assert body["kind"] == "intervention"
    assert body["id"] >= 1


def test_log_intervention_minimal(client):
    # only the required fields — completed_at / rmssd deltas omitted
    r = client.post("/api/interventions", json={
        "user_id": DEMO_USER_ID,
        "intervention_id": "box_breath_3",
        "started_at": _iso(),
    })
    assert r.status_code == 201
    assert r.json()["kind"] == "intervention"


def test_log_scan_ok(client):
    r = client.post("/api/log-scans", json={
        "user_id": DEMO_USER_ID,
        "category": "WATER",
    })
    assert r.status_code == 201
    assert r.json()["kind"] == "log_scan"


def test_log_mood_ok(client):
    r = client.post("/api/mood", json={
        "user_id": DEMO_USER_ID,
        "rating": 4,
        "note": "calmer after the break",
    })
    assert r.status_code == 201
    assert r.json()["kind"] == "mood"


def test_log_mood_rejects_out_of_range_rating(client):
    r = client.post("/api/mood", json={"user_id": DEMO_USER_ID, "rating": 9})
    assert r.status_code == 422


def test_log_scan_auto_creates_unknown_user(client, store):
    new_user = "abcd1234-0000-0000-0000-0000000000aa"
    assert store.get_user(new_user) is None
    r = client.post("/api/log-scans", json={
        "user_id": new_user, "category": "AIR",
    })
    assert r.status_code == 201
    assert store.get_user(new_user) is not None


def test_personal_records_are_stored(client, store):
    client.post("/api/mood", json={"user_id": DEMO_USER_ID, "rating": 3})
    client.post("/api/log-scans",
                json={"user_id": DEMO_USER_ID, "category": "SIT"})
    client.post("/api/interventions", json={
        "user_id": DEMO_USER_ID,
        "intervention_id": "box_breath_3",
        "started_at": _iso(),
    })
    assert len(store._moods) == 1
    assert len(store._log_scans) == 1
    assert len(store._interventions) == 1
