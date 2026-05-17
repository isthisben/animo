"""Shared pytest fixtures for the Animo backend tests.

Each test gets a fresh, demo-seeded InMemoryStore via FastAPI's dependency
override — the routes depend on `get_store`, so overriding it isolates every
test from the others and from the process-wide lru_cached store.
"""
import pathlib
import sys
import uuid
from datetime import datetime, timezone

# Make `app` importable however pytest is invoked (conftest loads before tests).
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))

import pytest
from fastapi.testclient import TestClient

from app.db import InMemoryStore, get_store
from app.main import app


@pytest.fixture
def store() -> InMemoryStore:
    """A fresh, demo-seeded in-memory store for one test."""
    s = InMemoryStore()
    s.seed_demo()
    return s


@pytest.fixture
def client(store: InMemoryStore):
    """TestClient wired to the per-test store. The dependency override supplies
    the store, so the real cached store is never touched."""
    app.dependency_overrides[get_store] = lambda: store
    try:
        yield TestClient(app)
    finally:
        app.dependency_overrides.clear()


@pytest.fixture
def sample() -> dict:
    """A single valid MetricSample body."""
    return {
        "timestamp": datetime.now(timezone.utc).isoformat(),
        "rmssd": 44.0,
        "sdnn": 60.0,
        "heart_rate": 75,
        "stress_score": 55,
        "signal_quality": 0.9,
    }


@pytest.fixture
def upload(client: TestClient):
    """Helper: create a session for a nurse and upload one HRV/stress window.

    Returns the nurse's user_id. Pass `user_id` to add another window for an
    existing nurse — a new session with a newer timestamp, so the latest
    reading wins in aggregation.
    """
    def _upload(stress: int, *, signal_quality: float = 0.9,
                ts: datetime | None = None, user_id: str | None = None) -> str:
        user_id = user_id or str(uuid.uuid4())
        ts = ts or datetime.now(timezone.utc)
        session = client.post(
            "/api/sessions", json={"user_id": user_id, "shift_id": "demo"}
        )
        assert session.status_code == 201, session.text
        session_id = session.json()["session_id"]
        metric = client.post(
            f"/api/sessions/{session_id}/metrics",
            json={"samples": [{
                "timestamp": ts.isoformat(),
                "rmssd": 45.0, "sdnn": 60.0, "heart_rate": 75,
                "stress_score": stress, "signal_quality": signal_quality,
            }]},
        )
        assert metric.status_code == 200, metric.text
        return user_id

    return _upload
