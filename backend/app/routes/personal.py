"""Personal-data sync routes — interventions, NFC log scans, mood entries.

These mirror the app's three local DataStore-backed repositories
(InterventionRepository, LogScanRepository, MoodRepository). The data is
personal — it never feeds the aggregate fireplace; uploading it just gives the
backend a cloud copy for multi-device sync and future AI-coach context.

No real auth yet — the user_id comes from the request body, and an unknown
user gets a stub row (same lenient policy as sessions).
"""
from __future__ import annotations

import logging
from datetime import datetime, timezone

from fastapi import APIRouter, Depends

from app.config import resolve_shift_id
from app.db import Store, get_store
from app.models import (
    InterventionLog,
    InterventionUpload,
    LogScan,
    LogScanUpload,
    MoodEntry,
    MoodUpload,
    RecordAccepted,
)

log = logging.getLogger("animo.personal")
router = APIRouter(prefix="/api", tags=["personal"])


def _now() -> datetime:
    return datetime.now(timezone.utc)


@router.post("/interventions", response_model=RecordAccepted, status_code=201)
def log_intervention(
    req: InterventionUpload, store: Store = Depends(get_store)
) -> RecordAccepted:
    """Record a completed intervention session."""
    store.ensure_user(req.user_id)
    entry = InterventionLog(
        user_id=req.user_id,
        shift_id=resolve_shift_id(req.shift_id) if req.shift_id else None,
        intervention_id=req.intervention_id,
        started_at=req.started_at,
        completed_at=req.completed_at,
        rmssd_before=req.rmssd_before,
        rmssd_after=req.rmssd_after,
    )
    new_id = store.add_intervention(entry)
    log.info("intervention logged — user=%s id=%s", req.user_id, new_id)
    return RecordAccepted(kind="intervention", id=new_id)


@router.post("/log-scans", response_model=RecordAccepted, status_code=201)
def log_scan(
    req: LogScanUpload, store: Store = Depends(get_store)
) -> RecordAccepted:
    """Record an NFC wooden-log scan."""
    store.ensure_user(req.user_id)
    entry = LogScan(
        user_id=req.user_id,
        shift_id=resolve_shift_id(req.shift_id) if req.shift_id else None,
        category=req.category,
        scanned_at=req.scanned_at or _now(),
    )
    new_id = store.add_log_scan(entry)
    log.info("log scan recorded — user=%s category=%s id=%s",
             req.user_id, req.category, new_id)
    return RecordAccepted(kind="log_scan", id=new_id)


@router.post("/mood", response_model=RecordAccepted, status_code=201)
def log_mood(
    req: MoodUpload, store: Store = Depends(get_store)
) -> RecordAccepted:
    """Record a self-report mood entry (works without the sensor)."""
    store.ensure_user(req.user_id)
    entry = MoodEntry(
        user_id=req.user_id,
        rating=req.rating,
        note=req.note,
        logged_at=req.logged_at or _now(),
    )
    new_id = store.add_mood(entry)
    log.info("mood logged — user=%s rating=%s id=%s",
             req.user_id, req.rating, new_id)
    return RecordAccepted(kind="mood", id=new_id)
