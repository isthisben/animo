"""Metrics routes — uploading computed HRV/stress windows, reading the latest.

The phone only knows the session id. The server derives user_id + shift_id
from the session, so the upload payload carries no identity — a small but
real privacy property.
"""
from __future__ import annotations

import logging

from fastapi import APIRouter, Depends, HTTPException

from app.db import Store, get_store
from app.models import (
    HrvMetric,
    LatestMetricResponse,
    MetricSample,
    MetricsAccepted,
    MetricsBatch,
)

log = logging.getLogger("animo.metrics")
router = APIRouter(prefix="/api", tags=["metrics"])


@router.post("/sessions/{session_id}/metrics", response_model=MetricsAccepted)
def upload_metrics(
    session_id: str, batch: MetricsBatch, store: Store = Depends(get_store)
) -> MetricsAccepted:
    """Receive a batch of computed HRV/stress windows from the phone."""
    session = store.get_session(session_id)
    if session is None:
        raise HTTPException(
            status_code=404, detail=f"Unknown session '{session_id}'."
        )

    rows = [
        HrvMetric(
            session_id=session.id,
            user_id=session.user_id,
            shift_id=session.shift_id,
            timestamp=s.timestamp,
            rmssd=s.rmssd,
            sdnn=s.sdnn,
            heart_rate=s.heart_rate,
            stress_score=s.stress_score,
            signal_quality=s.signal_quality,
        )
        for s in batch.samples
    ]
    accepted = store.add_metrics(rows)
    log.info("session %s — accepted %d metric window(s)", session_id, accepted)
    return MetricsAccepted(session_id=session_id, accepted=accepted)


@router.get("/users/{user_id}/latest", response_model=LatestMetricResponse)
def latest_for_user(
    user_id: str, store: Store = Depends(get_store)
) -> LatestMetricResponse:
    """Latest personal stress state for the app. `metric` is null until the
    first window has been uploaded — a 200 with null is friendlier for a
    polling client than a 404 during warmup."""
    metric = store.latest_metric_for_user(user_id)
    sample = None
    if metric is not None:
        sample = MetricSample(
            timestamp=metric.timestamp,
            rmssd=metric.rmssd,
            sdnn=metric.sdnn,
            heart_rate=metric.heart_rate,
            stress_score=metric.stress_score,
            signal_quality=metric.signal_quality,
        )
    return LatestMetricResponse(user_id=user_id, metric=sample)
