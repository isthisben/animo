"""Aggregation — pure fire-mapping functions and the /aggregate debug view."""
from datetime import datetime, timedelta, timezone

from app import aggregation


# --- pure fire-mapping functions --------------------------------------------

def test_fire_level_bands():
    assert aggregation.fire_level_for(0) == 4
    assert aggregation.fire_level_for(25) == 4
    assert aggregation.fire_level_for(26) == 3
    assert aggregation.fire_level_for(50) == 3
    assert aggregation.fire_level_for(51) == 2
    assert aggregation.fire_level_for(75) == 2
    assert aggregation.fire_level_for(76) == 1
    assert aggregation.fire_level_for(100) == 1


def test_brightness_is_inverse_stress():
    assert aggregation.brightness_for(0) == 1.0
    assert aggregation.brightness_for(100) == 0.2
    assert aggregation.brightness_for(0) > aggregation.brightness_for(100)


def test_animation_speed_is_inverse_stress():
    assert aggregation.animation_speed_for(0) == 1.0
    assert aggregation.animation_speed_for(100) == 0.25


def test_median():
    assert aggregation._median([5]) == 5
    assert aggregation._median([3, 1, 2]) == 2
    assert aggregation._median([1, 2, 3, 4]) == 2.5


# --- /aggregate debug endpoint ----------------------------------------------

def test_aggregate_uses_median_not_mean(client, upload):
    now = datetime.now(timezone.utc)
    for stress in (20, 50, 90):
        upload(stress, ts=now)
    body = client.get("/api/shifts/demo/aggregate").json()
    assert body["contributing_scores"] == [20, 50, 90]
    assert body["raw_team_score"] == 50  # median — the mean would be ~53
    assert body["active_nurses"] == 3
    assert body["privacy_state"] == "aggregate"


def test_aggregate_excludes_stale_readings(client, upload):
    now = datetime.now(timezone.utc)
    for _ in range(3):
        upload(40, ts=now)
    upload(40, ts=now - timedelta(minutes=10))  # outside the 5-min window
    body = client.get("/api/shifts/demo/aggregate").json()
    assert body["active_nurses"] == 3  # the stale nurse is not counted


def test_aggregate_excludes_poor_signal(client, upload):
    now = datetime.now(timezone.utc)
    for _ in range(3):
        upload(40, ts=now, signal_quality=0.9)
    upload(40, ts=now, signal_quality=0.3)  # below the 0.5 quality threshold
    body = client.get("/api/shifts/demo/aggregate").json()
    assert body["active_nurses"] == 3


def test_aggregate_below_group_size_is_insufficient(client, upload):
    upload(40)
    upload(40)  # only 2 nurses — MIN_GROUP_SIZE is 3
    body = client.get("/api/shifts/demo/aggregate").json()
    assert body["privacy_state"] == "insufficient_data"
    assert body["raw_team_score"] is None


def test_aggregate_unknown_shift_404(client):
    r = client.get("/api/shifts/99999999-9999-9999-9999-999999999999/aggregate")
    assert r.status_code == 404
