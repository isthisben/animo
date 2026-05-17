"""Shift routes — joining a shift, and a debug view of its aggregate."""
from __future__ import annotations

import logging

from fastapi import APIRouter, Depends, HTTPException

from app.aggregation import compute_raw_aggregate
from app.config import get_settings, resolve_shift_id
from app.db import Store, get_store
from app.models import AggregateDetail, JoinShiftRequest, JoinShiftResponse

log = logging.getLogger("animo.shifts")
router = APIRouter(prefix="/api/shifts", tags=["shifts"])


@router.post("/{shift_id}/join", response_model=JoinShiftResponse)
def join_shift(
    shift_id: str, req: JoinShiftRequest, store: Store = Depends(get_store)
) -> JoinShiftResponse:
    """Add a nurse to a shift. `shift_id` accepts a UUID or 'demo'."""
    resolved = resolve_shift_id(shift_id)
    shift = store.get_shift(resolved)
    if shift is None:
        raise HTTPException(status_code=404, detail=f"Unknown shift '{shift_id}'.")

    store.ensure_user(req.user_id, name=req.name)
    member = store.join_shift(resolved, req.user_id)
    log.info("user %s joined shift %s", req.user_id, resolved)
    return JoinShiftResponse(
        shift_id=shift_id,
        user_id=req.user_id,
        joined_at=member.joined_at,
        shift_active=shift.active,
    )


@router.get("/{shift_id}/aggregate", response_model=AggregateDetail)
def shift_aggregate(
    shift_id: str, store: Store = Depends(get_store)
) -> AggregateDetail:
    """Debug view of aggregation internals — never exposed to the fireplace.

    Pure read: does NOT advance the fire EMA (that is the fireplace endpoint's
    job), so polling this freely has no effect on the rendered fire.
    """
    resolved = resolve_shift_id(shift_id)
    if store.get_shift(resolved) is None:
        raise HTTPException(status_code=404, detail=f"Unknown shift '{shift_id}'.")

    raw = compute_raw_aggregate(store, resolved)
    smoothed = store.get_smoothed_score(resolved)
    return AggregateDetail(
        shift_id=shift_id,
        active_nurses=raw.active_nurses,
        min_group_size=get_settings().min_group_size,
        contributing_scores=raw.contributing_scores,
        raw_team_score=raw.raw_score,
        smoothed_team_score=round(smoothed) if smoothed is not None else None,
        privacy_state=raw.privacy_state,
        last_updated=raw.last_updated,
    )
