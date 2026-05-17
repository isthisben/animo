"""Pydantic models — internal stored entities and HTTP API DTOs.

Section 1 — Stored entities: what the Store persists. For Supabase these map
1:1 to table rows; the in-memory store just holds them in lists/dicts.

Section 2 — API DTOs: request/response bodies for the HTTP layer.
"""
from __future__ import annotations

from datetime import datetime, timezone

from pydantic import BaseModel, Field, field_validator


def _to_utc(v: datetime) -> datetime:
    """Normalise any datetime to a timezone-aware UTC value.

    Phones send ISO-8601 with a `Z` suffix, so this is belt-and-suspenders —
    but a naive timestamp would otherwise blow up `>=` comparisons against the
    timezone-aware `now()` used in aggregation.
    """
    if v.tzinfo is None:
        return v.replace(tzinfo=timezone.utc)
    return v.astimezone(timezone.utc)


# ============================================================================
# 1. Stored entities
# ============================================================================

class User(BaseModel):
    id: str
    auth_user_id: str | None = None
    email: str | None = None
    name: str | None = None
    role: str | None = None
    baseline_rmssd: float | None = None
    baseline_std: float | None = None
    created_at: datetime


class Shift(BaseModel):
    id: str
    ward_name: str | None = None
    label: str | None = None
    started_at: datetime
    ended_at: datetime | None = None
    active: bool = True


class ShiftMember(BaseModel):
    id: int | None = None
    shift_id: str
    user_id: str
    joined_at: datetime
    left_at: datetime | None = None


class Session(BaseModel):
    id: str
    user_id: str
    shift_id: str
    device_id: str | None = None
    started_at: datetime
    ended_at: datetime | None = None


class HrvMetric(BaseModel):
    """One persisted HRV/stress window. `id` is None until stored (the
    in-memory store assigns a sequence; Postgres assigns a bigserial)."""
    id: int | None = None
    session_id: str
    user_id: str
    shift_id: str
    timestamp: datetime
    rmssd: float
    sdnn: float
    heart_rate: int
    stress_score: int
    signal_quality: float


# ============================================================================
# 2. API DTOs
# ============================================================================

class HealthResponse(BaseModel):
    ok: bool


class MetricSample(BaseModel):
    """One computed HRV/stress window — the unit the phone uploads.

    The app keeps computing HRV on-device (HrvCalculator/StressScorer are
    untouched). This is just the already-computed result, shipped upstream.
    """
    timestamp: datetime
    rmssd: float = Field(ge=0)
    sdnn: float = Field(ge=0)
    heart_rate: int = Field(ge=0, le=300)
    stress_score: int = Field(ge=0, le=100)
    signal_quality: float = Field(ge=0.0, le=1.0)

    @field_validator("timestamp")
    @classmethod
    def _normalise_timestamp(cls, v: datetime) -> datetime:
        return _to_utc(v)


class MetricsBatch(BaseModel):
    samples: list[MetricSample] = Field(min_length=1, max_length=1000)


class MetricsAccepted(BaseModel):
    session_id: str
    accepted: int


class CreateSessionRequest(BaseModel):
    user_id: str
    shift_id: str
    device_id: str | None = None


class SessionResponse(BaseModel):
    session_id: str
    user_id: str
    shift_id: str
    device_id: str | None
    started_at: datetime


class JoinShiftRequest(BaseModel):
    user_id: str
    name: str | None = None


class JoinShiftResponse(BaseModel):
    shift_id: str
    user_id: str
    joined_at: datetime
    shift_active: bool


class LatestMetricResponse(BaseModel):
    """Latest personal stress state for the app. `metric` is null until the
    first window has been uploaded (e.g. during the ~25s PPI warmup)."""
    user_id: str
    metric: MetricSample | None = None


class FireplaceState(BaseModel):
    """The ONLY shape the ESP32 ever receives. Aggregate-only by construction:
    no user IDs, no names, no individual stress scores, no raw PPI."""
    shift_id: str
    active_nurses: int
    team_stress_score: int | None
    fire_level: int = Field(ge=0, le=4)
    brightness: float = Field(ge=0.0, le=1.0)
    animation_speed: float = Field(ge=0.0, le=1.0)
    privacy_state: str  # "aggregate" | "insufficient_data"
    last_updated: datetime


class AggregateDetail(BaseModel):
    """Debug view of aggregation internals — for development only, never the
    fireplace. Lists the contributing scores but no identities."""
    shift_id: str
    active_nurses: int
    min_group_size: int
    contributing_scores: list[int]
    raw_team_score: int | None
    smoothed_team_score: int | None
    privacy_state: str
    last_updated: datetime


# ============================================================================
# 3. Personal-data sync — interventions / log scans / mood
# ============================================================================
# Stored entities and upload DTOs for the app's local-only data (intervention
# history, NFC log scans, mood log). This is personal data — it never feeds
# the aggregate fireplace; uploading it gives the backend a cloud copy.

class InterventionLog(BaseModel):
    id: int | None = None
    user_id: str
    shift_id: str | None = None
    intervention_id: str
    started_at: datetime
    completed_at: datetime | None = None
    rmssd_before: float | None = None
    rmssd_after: float | None = None


class LogScan(BaseModel):
    id: int | None = None
    user_id: str
    shift_id: str | None = None
    category: str
    scanned_at: datetime


class MoodEntry(BaseModel):
    id: int | None = None
    user_id: str
    rating: int
    note: str | None = None
    logged_at: datetime


class InterventionUpload(BaseModel):
    user_id: str
    shift_id: str | None = None
    intervention_id: str
    started_at: datetime
    completed_at: datetime | None = None
    rmssd_before: float | None = Field(default=None, ge=0)
    rmssd_after: float | None = Field(default=None, ge=0)

    @field_validator("started_at", "completed_at")
    @classmethod
    def _normalise(cls, v: datetime | None) -> datetime | None:
        return _to_utc(v) if v is not None else v


class LogScanUpload(BaseModel):
    user_id: str
    shift_id: str | None = None
    category: str = Field(min_length=1)
    scanned_at: datetime | None = None  # server fills now() when absent

    @field_validator("scanned_at")
    @classmethod
    def _normalise(cls, v: datetime | None) -> datetime | None:
        return _to_utc(v) if v is not None else v


class MoodUpload(BaseModel):
    user_id: str
    rating: int = Field(ge=1, le=5)
    note: str | None = None
    logged_at: datetime | None = None  # server fills now() when absent

    @field_validator("logged_at")
    @classmethod
    def _normalise(cls, v: datetime | None) -> datetime | None:
        return _to_utc(v) if v is not None else v


class RecordAccepted(BaseModel):
    """Generic ack for a stored personal-data record."""
    kind: str  # "intervention" | "log_scan" | "mood"
    id: int
