"""Fireplace route — the ONLY endpoint the ESP32 polls.

Returns aggregate fire state only. By construction it cannot leak individual
nurse data: it calls aggregation.resolve_fire_state, which collapses readings
to a team median (or a neutral default below MIN_GROUP_SIZE) before this
endpoint ever sees them. No names, user IDs, raw PPI, or per-nurse scores.
"""
from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException

from app.aggregation import resolve_fire_state
from app.config import resolve_shift_id
from app.db import Store, get_store
from app.models import FireplaceState

router = APIRouter(prefix="/api/fireplace", tags=["fireplace"])


@router.get("/{shift_id}/state", response_model=FireplaceState)
def fireplace_state(
    shift_id: str, store: Store = Depends(get_store)
) -> FireplaceState:
    """Aggregate fire state for a shift. `shift_id` accepts a UUID or 'demo'."""
    resolved = resolve_shift_id(shift_id)
    if store.get_shift(resolved) is None:
        raise HTTPException(status_code=404, detail=f"Unknown shift '{shift_id}'.")

    fire = resolve_fire_state(store, resolved)
    return FireplaceState(
        shift_id=shift_id,  # echo what the caller asked for (may be "demo")
        active_nurses=fire.active_nurses,
        team_stress_score=fire.team_stress_score,
        fire_level=fire.fire_level,
        brightness=fire.brightness,
        animation_speed=fire.animation_speed,
        privacy_state=fire.privacy_state,
        last_updated=fire.last_updated,
    )
