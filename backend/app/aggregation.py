"""Aggregate active-shift stress -> fire state for the fireplace.

This module is the privacy boundary. It collapses individual nurse readings
into a single team number before anything is exposed to the ESP32, and it
refuses to publish a team fire until MIN_GROUP_SIZE nurses are active — below
that the fireplace gets a neutral default and privacy_state=insufficient_data.

Algorithm (docs/REPORT_ALIGNMENT_IMPLEMENTATION_PLAN.md Phase 4):
  1. Load recent metrics for the shift (within VALID_READING_WINDOW_SECONDS).
  2. Keep only each nurse's latest reading; stale ones are already excluded.
  3. Drop readings below QUALITY_THRESHOLD signal quality.
  4. Require >= MIN_GROUP_SIZE valid readings, else return a neutral default.
  5. Team score = median of valid stress scores (robust to one outlier).
  6. Smooth with an EMA so the fire glides instead of jumping.
  7. Map the smoothed score to fire level / brightness / animation speed.
"""
from __future__ import annotations

import logging
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone

from app.config import get_settings
from app.db import Store
from app.models import HrvMetric

log = logging.getLogger("animo.aggregation")

# privacy_state values
PRIVACY_AGGREGATE = "aggregate"
PRIVACY_INSUFFICIENT = "insufficient_data"

# Neutral fire shown when there is no publishable aggregate.
NEUTRAL_FIRE_LEVEL = 2
NEUTRAL_BRIGHTNESS = 0.5
NEUTRAL_ANIMATION_SPEED = 0.5


@dataclass
class RawAggregate:
    """Pure snapshot of a shift's current readings — no smoothing applied."""
    shift_id: str
    active_nurses: int
    contributing_scores: list[int]
    raw_score: int | None  # median stress; None when below MIN_GROUP_SIZE
    privacy_state: str
    last_updated: datetime


@dataclass
class FireState:
    """Smoothed fire frame — what the fireplace endpoint serves."""
    shift_id: str
    active_nurses: int
    team_stress_score: int | None
    fire_level: int
    brightness: float
    animation_speed: float
    privacy_state: str
    last_updated: datetime


def _median(values: list[float]) -> float:
    ordered = sorted(values)
    n = len(ordered)
    mid = n // 2
    if n % 2 == 1:
        return ordered[mid]
    return (ordered[mid - 1] + ordered[mid]) / 2.0


# --- fire mapping (pure) -----------------------------------------------------
# Inverse stress: calm nurses -> big lively fire, stressed nurses -> low fire.

def fire_level_for(stress: int) -> int:
    """Stress 0-100 -> fire level 4 (calm/bright) .. 1 (stressed/low)."""
    if stress <= 25:
        return 4
    if stress <= 50:
        return 3
    if stress <= 75:
        return 2
    return 1


def brightness_for(stress: int) -> float:
    """Stress 0-100 -> brightness 1.0 (calm) .. 0.2 (stressed)."""
    return round(1.0 - (stress / 100.0) * 0.8, 3)


def animation_speed_for(stress: int) -> float:
    """Stress 0-100 -> animation speed 1.0 (calm/lively) .. 0.25 (stressed)."""
    return round(1.0 - (stress / 100.0) * 0.75, 3)


# --- aggregation -------------------------------------------------------------

def compute_raw_aggregate(store: Store, shift_id: str) -> RawAggregate:
    """Collapse recent per-nurse readings into a team median.

    Pure read — does NOT touch the EMA smoothing state, so it is safe for the
    debug /aggregate endpoint to call on every request.
    """
    settings = get_settings()
    now = datetime.now(timezone.utc)
    since = now - timedelta(seconds=settings.valid_reading_window_seconds)

    recent = store.recent_metrics_for_shift(shift_id, since)

    # Keep only each nurse's most recent reading.
    latest_by_user: dict[str, HrvMetric] = {}
    for m in recent:
        current = latest_by_user.get(m.user_id)
        if current is None or m.timestamp > current.timestamp:
            latest_by_user[m.user_id] = m

    # Drop motion-corrupted / poor-signal readings.
    good = [
        m for m in latest_by_user.values()
        if m.signal_quality >= settings.quality_threshold
    ]
    scores = [m.stress_score for m in good]
    last_updated = max((m.timestamp for m in good), default=now)

    if len(scores) < settings.min_group_size:
        return RawAggregate(
            shift_id=shift_id,
            active_nurses=len(scores),
            contributing_scores=sorted(scores),
            raw_score=None,
            privacy_state=PRIVACY_INSUFFICIENT,
            last_updated=last_updated,
        )

    return RawAggregate(
        shift_id=shift_id,
        active_nurses=len(scores),
        contributing_scores=sorted(scores),
        raw_score=round(_median(scores)),
        privacy_state=PRIVACY_AGGREGATE,
        last_updated=last_updated,
    )


def resolve_fire_state(store: Store, shift_id: str) -> FireState:
    """Compute the current fire frame for the fireplace.

    SIDE EFFECT: advances the per-shift EMA. The fireplace endpoint is the
    fire's clock — each ESP32 poll nudges the smoothed score one step toward
    the live median. The debug /aggregate endpoint deliberately does NOT call
    this, so it stays a pure read.
    """
    settings = get_settings()
    raw = compute_raw_aggregate(store, shift_id)

    if raw.raw_score is None:
        # Not enough nurses — neutral, privacy-preserving default. The EMA
        # state is left untouched so the fire resumes near its last value if
        # the group recovers above the threshold.
        return FireState(
            shift_id=shift_id,
            active_nurses=raw.active_nurses,
            team_stress_score=None,
            fire_level=NEUTRAL_FIRE_LEVEL,
            brightness=NEUTRAL_BRIGHTNESS,
            animation_speed=NEUTRAL_ANIMATION_SPEED,
            privacy_state=raw.privacy_state,
            last_updated=raw.last_updated,
        )

    prev = store.get_smoothed_score(shift_id)
    alpha = settings.smoothing_alpha
    if prev is None:
        smoothed = float(raw.raw_score)
    else:
        smoothed = alpha * raw.raw_score + (1.0 - alpha) * prev
    store.set_smoothed_score(shift_id, smoothed)

    team_score = round(smoothed)
    return FireState(
        shift_id=shift_id,
        active_nurses=raw.active_nurses,
        team_stress_score=team_score,
        fire_level=fire_level_for(team_score),
        brightness=brightness_for(team_score),
        animation_speed=animation_speed_for(team_score),
        privacy_state=raw.privacy_state,
        last_updated=raw.last_updated,
    )
