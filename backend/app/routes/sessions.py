"""Session routes — a session is one BLE monitoring connection.

The phone creates a session when the Polar sensor connects, then uploads its
computed HRV/stress windows against that session id (see routes/metrics.py).
"""
from __future__ import annotations

import logging

from fastapi import APIRouter, Depends, HTTPException

from app.config import resolve_shift_id
from app.db import Store, get_store
from app.models import CreateSessionRequest, SessionResponse

log = logging.getLogger("animo.sessions")
router = APIRouter(prefix="/api", tags=["sessions"])


@router.post("/sessions", response_model=SessionResponse, status_code=201)
def create_session(
    req: CreateSessionRequest, store: Store = Depends(get_store)
) -> SessionResponse:
    """Start a monitoring session for a nurse on a shift."""
    shift_id = resolve_shift_id(req.shift_id)

    if store.get_shift(shift_id) is None:
        raise HTTPException(
            status_code=404,
            detail=f"Unknown shift '{req.shift_id}'.",
        )

    # No real auth yet — auto-create a stub user row so the hardcoded demo
    # nurse and the simulator's nurses both work without a separate account
    # step. Real Supabase Auth replaces this later.
    store.ensure_user(req.user_id)

    session = store.create_session(req.user_id, shift_id, req.device_id)
    log.info(
        "session %s started — user=%s shift=%s device=%s",
        session.id, req.user_id, shift_id, req.device_id,
    )
    return SessionResponse(
        session_id=session.id,
        user_id=session.user_id,
        shift_id=session.shift_id,
        device_id=session.device_id,
        started_at=session.started_at,
    )
