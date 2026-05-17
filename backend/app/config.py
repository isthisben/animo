"""Backend configuration — environment-driven via pydantic-settings.

Every field has a safe default, so `uvicorn app.main:app` runs with no .env
file at all: in-memory store, demo-friendly aggregation thresholds.
"""
from __future__ import annotations

from functools import lru_cache

from pydantic_settings import BaseSettings, SettingsConfigDict

# --- Fixed demo identifiers -------------------------------------------------
# Until Supabase Auth lands there is no real account system. The Android app
# and the SQL seed (migrations/002) share these IDs so a single hardcoded
# nurse + shift work end-to-end.
#
# The fireplace endpoint also accepts the literal string "demo" and resolves
# it to DEMO_SHIFT_ID, so ESP32 firmware can poll /api/fireplace/demo/state.
DEMO_USER_ID = "00000000-0000-0000-0000-000000000001"
DEMO_SHIFT_ID = "00000000-0000-0000-0000-000000000010"
DEMO_SHIFT_ALIAS = "demo"


def resolve_shift_id(raw: str) -> str:
    """Map the convenience alias 'demo' to the real demo shift UUID.

    Lets ESP32 firmware and quick curl tests use /api/fireplace/demo/state
    instead of pasting a UUID. Any other value passes through unchanged.
    """
    return DEMO_SHIFT_ID if raw.strip().lower() == DEMO_SHIFT_ALIAS else raw


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )

    # Storage
    store_backend: str = "memory"  # "memory" | "supabase"
    supabase_url: str = ""
    supabase_service_key: str = ""

    # Aggregation
    min_group_size: int = 3
    valid_reading_window_seconds: int = 300
    quality_threshold: float = 0.5
    smoothing_alpha: float = 0.4

    # HTTP
    cors_origins: str = "*"

    @property
    def cors_origin_list(self) -> list[str]:
        return [o.strip() for o in self.cors_origins.split(",") if o.strip()]


@lru_cache
def get_settings() -> Settings:
    """Process-wide singleton. lru_cache so .env is parsed exactly once."""
    return Settings()
