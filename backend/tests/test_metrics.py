"""POST /api/sessions/{id}/metrics and GET /api/users/{id}/latest."""
from datetime import datetime, timedelta, timezone

from app.config import DEMO_USER_ID


def _new_session(client) -> str:
    r = client.post("/api/sessions", json={
        "user_id": DEMO_USER_ID, "shift_id": "demo",
    })
    assert r.status_code == 201
    return r.json()["session_id"]


def test_upload_metrics_ok(client, sample):
    sid = _new_session(client)
    r = client.post(f"/api/sessions/{sid}/metrics", json={"samples": [sample]})
    assert r.status_code == 200
    body = r.json()
    assert body["accepted"] == 1
    assert body["session_id"] == sid


def test_upload_metrics_batch(client, sample):
    sid = _new_session(client)
    r = client.post(f"/api/sessions/{sid}/metrics",
                    json={"samples": [sample, sample, sample]})
    assert r.status_code == 200
    assert r.json()["accepted"] == 3


def test_upload_metrics_unknown_session_404(client, sample):
    r = client.post("/api/sessions/not-a-real-session/metrics",
                    json={"samples": [sample]})
    assert r.status_code == 404


def test_upload_metrics_rejects_out_of_range_stress(client, sample):
    sid = _new_session(client)
    bad = {**sample, "stress_score": 150}  # > 100
    r = client.post(f"/api/sessions/{sid}/metrics", json={"samples": [bad]})
    assert r.status_code == 422


def test_upload_metrics_rejects_empty_batch(client):
    sid = _new_session(client)
    r = client.post(f"/api/sessions/{sid}/metrics", json={"samples": []})
    assert r.status_code == 422  # MetricsBatch requires min_length=1


def test_latest_is_null_before_any_upload(client):
    r = client.get(f"/api/users/{DEMO_USER_ID}/latest")
    assert r.status_code == 200
    assert r.json()["metric"] is None


def test_latest_returns_newest_window(client):
    sid = _new_session(client)
    now = datetime.now(timezone.utc)
    older = {"timestamp": (now - timedelta(minutes=2)).isoformat(),
             "rmssd": 40.0, "sdnn": 55.0, "heart_rate": 80,
             "stress_score": 60, "signal_quality": 0.9}
    newer = {"timestamp": now.isoformat(),
             "rmssd": 50.0, "sdnn": 65.0, "heart_rate": 70,
             "stress_score": 35, "signal_quality": 0.95}
    client.post(f"/api/sessions/{sid}/metrics", json={"samples": [older, newer]})
    r = client.get(f"/api/users/{DEMO_USER_ID}/latest").json()
    assert r["metric"]["stress_score"] == 35  # the newer window
