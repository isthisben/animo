"""Meta endpoints — health and root."""


def test_health_ok(client):
    r = client.get("/health")
    assert r.status_code == 200
    assert r.json() == {"ok": True}


def test_root_points_at_docs(client):
    r = client.get("/")
    assert r.status_code == 200
    assert r.json()["health"] == "/health"
