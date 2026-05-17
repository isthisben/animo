"""POST /api/sessions."""
from app.config import DEMO_SHIFT_ID, DEMO_USER_ID


def test_create_session_resolves_demo_alias(client):
    r = client.post("/api/sessions", json={
        "user_id": DEMO_USER_ID, "shift_id": "demo", "device_id": "B12C9F4A",
    })
    assert r.status_code == 201
    body = r.json()
    assert body["shift_id"] == DEMO_SHIFT_ID  # "demo" resolved to the real UUID
    assert body["device_id"] == "B12C9F4A"
    assert body["session_id"]
    assert body["started_at"]


def test_create_session_unknown_shift_404(client):
    r = client.post("/api/sessions", json={
        "user_id": DEMO_USER_ID,
        "shift_id": "11111111-1111-1111-1111-111111111111",
    })
    assert r.status_code == 404


def test_create_session_auto_creates_unknown_user(client, store):
    new_user = "abcd1234-0000-0000-0000-000000000099"
    assert store.get_user(new_user) is None
    r = client.post("/api/sessions", json={
        "user_id": new_user, "shift_id": "demo",
    })
    assert r.status_code == 201
    # No real auth yet — an unknown user_id gets a stub row.
    assert store.get_user(new_user) is not None
