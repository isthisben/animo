"""Animo backend entrypoint.

Receives computed HRV/stress windows from nurse phones, stores them, and
serves an aggregate team fire state to the ESP32 fireplace. Individual nurse
data never reaches the fireplace — see app/aggregation.py.

Run:  uvicorn app.main:app --reload
"""
from __future__ import annotations

import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.config import get_settings
from app.db import get_store
from app.models import HealthResponse
from app.routes import fireplace, metrics, personal, sessions, shifts

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s %(levelname)s %(name)s: %(message)s",
)
log = logging.getLogger("animo")


@asynccontextmanager
async def lifespan(_app: FastAPI):
    settings = get_settings()
    store = get_store()
    store.seed_demo()
    log.info(
        "Animo backend up — store=%s, min_group_size=%d, reading_window=%ds",
        settings.store_backend,
        settings.min_group_size,
        settings.valid_reading_window_seconds,
    )
    yield


app = FastAPI(
    title="Animo Backend",
    version="0.1.0",
    description=(
        "Aggregate shift stress for the Animo fireplace. "
        "Individual nurse data stays private — the fireplace only ever "
        "receives an aggregate fire state."
    ),
    lifespan=lifespan,
)

_settings = get_settings()
app.add_middleware(
    CORSMiddleware,
    allow_origins=_settings.cors_origin_list,
    # Clients are an Android app and an ESP32 — neither uses cookie creds, and
    # credentials=True is invalid alongside origins=["*"].
    allow_credentials=False,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(sessions.router)
app.include_router(metrics.router)
app.include_router(shifts.router)
app.include_router(fireplace.router)
app.include_router(personal.router)


@app.get("/health", response_model=HealthResponse, tags=["meta"])
def health() -> HealthResponse:
    """Liveness probe. ESP32 + Android hit this to confirm reachability."""
    return HealthResponse(ok=True)


@app.get("/", tags=["meta"])
def root() -> dict:
    return {"name": "Animo Backend", "docs": "/docs", "health": "/health"}
