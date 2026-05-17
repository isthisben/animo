"""Storage layer.

`Store` is the abstract interface every route depends on. Two implementations:

  - InMemoryStore : DEFAULT. No external services. Data lost on restart.
                    Perfect for local dev, the demo slice, and CI.
  - SupabaseStore : persists to Supabase Postgres. Selected via STORE_BACKEND.

`get_store()` returns the process-wide singleton chosen by config.

Route handlers are plain `def` (not `async def`) so FastAPI runs them in a
worker thread — the blocking Supabase client never stalls the event loop, and
the in-memory store just needs a lock.

Fire-smoothing state (the EMA of the team score) is always kept in-process on
the store instance — it is ephemeral render state, not data worth persisting.
A backend restart simply re-converges the fire over a few polls.
"""
from __future__ import annotations

import logging
import threading
import uuid
from abc import ABC, abstractmethod
from datetime import datetime, timezone
from functools import lru_cache

from app.config import DEMO_SHIFT_ID, DEMO_USER_ID, get_settings
from app.models import (
    HrvMetric,
    InterventionLog,
    LogScan,
    MoodEntry,
    Session,
    Shift,
    ShiftMember,
    User,
)

log = logging.getLogger("animo.db")


def _now() -> datetime:
    return datetime.now(timezone.utc)


def _new_uuid() -> str:
    return str(uuid.uuid4())


# ============================================================================
# Abstract interface
# ============================================================================

class Store(ABC):
    def __init__(self) -> None:
        # Per-shift EMA of the team stress score. Ephemeral render state.
        self._smoothed: dict[str, float] = {}
        self._smoothed_lock = threading.Lock()

    # --- demo seed ----------------------------------------------------------
    @abstractmethod
    def seed_demo(self) -> None:
        """Ensure the demo nurse + demo shift exist. Idempotent."""

    # --- users --------------------------------------------------------------
    @abstractmethod
    def get_user(self, user_id: str) -> User | None: ...

    @abstractmethod
    def ensure_user(
        self, user_id: str, name: str | None = None, role: str | None = None
    ) -> User:
        """Return the user, creating a stub row if absent. Lets the simulator's
        random nurses and the hardcoded demo nurse both work without a separate
        account-creation step (no real auth yet)."""

    # --- shifts -------------------------------------------------------------
    @abstractmethod
    def get_shift(self, shift_id: str) -> Shift | None: ...

    @abstractmethod
    def join_shift(self, shift_id: str, user_id: str) -> ShiftMember: ...

    # --- sessions -----------------------------------------------------------
    @abstractmethod
    def create_session(
        self, user_id: str, shift_id: str, device_id: str | None
    ) -> Session: ...

    @abstractmethod
    def get_session(self, session_id: str) -> Session | None: ...

    # --- metrics ------------------------------------------------------------
    @abstractmethod
    def add_metrics(self, rows: list[HrvMetric]) -> int: ...

    @abstractmethod
    def latest_metric_for_user(self, user_id: str) -> HrvMetric | None: ...

    @abstractmethod
    def recent_metrics_for_shift(
        self, shift_id: str, since: datetime
    ) -> list[HrvMetric]: ...

    # --- personal data (interventions / log scans / mood) -------------------
    @abstractmethod
    def add_intervention(self, entry: InterventionLog) -> int: ...

    @abstractmethod
    def add_log_scan(self, scan: LogScan) -> int: ...

    @abstractmethod
    def add_mood(self, entry: MoodEntry) -> int: ...

    # --- fireplace EMA state (concrete; always in-process) ------------------
    def get_smoothed_score(self, shift_id: str) -> float | None:
        with self._smoothed_lock:
            return self._smoothed.get(shift_id)

    def set_smoothed_score(self, shift_id: str, score: float) -> None:
        with self._smoothed_lock:
            self._smoothed[shift_id] = score


# ============================================================================
# In-memory implementation (default)
# ============================================================================

class InMemoryStore(Store):
    def __init__(self) -> None:
        super().__init__()
        self._lock = threading.RLock()
        self._users: dict[str, User] = {}
        self._shifts: dict[str, Shift] = {}
        self._members: list[ShiftMember] = []
        self._sessions: dict[str, Session] = {}
        self._metrics: list[HrvMetric] = []
        self._interventions: list[InterventionLog] = []
        self._log_scans: list[LogScan] = []
        self._moods: list[MoodEntry] = []
        self._metric_seq = 0
        self._member_seq = 0
        self._intervention_seq = 0
        self._log_scan_seq = 0
        self._mood_seq = 0

    def seed_demo(self) -> None:
        with self._lock:
            if DEMO_USER_ID not in self._users:
                self._users[DEMO_USER_ID] = User(
                    id=DEMO_USER_ID, name="Demo Nurse", role="RN",
                    created_at=_now(),
                )
            if DEMO_SHIFT_ID not in self._shifts:
                self._shifts[DEMO_SHIFT_ID] = Shift(
                    id=DEMO_SHIFT_ID, ward_name="ER 4B", label="Demo shift",
                    started_at=_now(), active=True,
                )
            log.info("InMemoryStore seeded demo shift + demo nurse")

    def get_user(self, user_id: str) -> User | None:
        with self._lock:
            return self._users.get(user_id)

    def ensure_user(
        self, user_id: str, name: str | None = None, role: str | None = None
    ) -> User:
        with self._lock:
            user = self._users.get(user_id)
            if user is None:
                user = User(id=user_id, name=name, role=role, created_at=_now())
                self._users[user_id] = user
            return user

    def get_shift(self, shift_id: str) -> Shift | None:
        with self._lock:
            return self._shifts.get(shift_id)

    def join_shift(self, shift_id: str, user_id: str) -> ShiftMember:
        with self._lock:
            for m in self._members:
                if (m.shift_id == shift_id and m.user_id == user_id
                        and m.left_at is None):
                    return m  # already an open membership — idempotent
            self._member_seq += 1
            member = ShiftMember(
                id=self._member_seq, shift_id=shift_id, user_id=user_id,
                joined_at=_now(),
            )
            self._members.append(member)
            return member

    def create_session(
        self, user_id: str, shift_id: str, device_id: str | None
    ) -> Session:
        with self._lock:
            session = Session(
                id=_new_uuid(), user_id=user_id, shift_id=shift_id,
                device_id=device_id, started_at=_now(),
            )
            self._sessions[session.id] = session
            return session

    def get_session(self, session_id: str) -> Session | None:
        with self._lock:
            return self._sessions.get(session_id)

    def add_metrics(self, rows: list[HrvMetric]) -> int:
        with self._lock:
            for row in rows:
                self._metric_seq += 1
                row.id = self._metric_seq
                self._metrics.append(row)
            return len(rows)

    def latest_metric_for_user(self, user_id: str) -> HrvMetric | None:
        with self._lock:
            mine = [m for m in self._metrics if m.user_id == user_id]
            return max(mine, key=lambda m: m.timestamp) if mine else None

    def recent_metrics_for_shift(
        self, shift_id: str, since: datetime
    ) -> list[HrvMetric]:
        with self._lock:
            return [
                m for m in self._metrics
                if m.shift_id == shift_id and m.timestamp >= since
            ]

    def add_intervention(self, entry: InterventionLog) -> int:
        with self._lock:
            self._intervention_seq += 1
            entry.id = self._intervention_seq
            self._interventions.append(entry)
            return entry.id

    def add_log_scan(self, scan: LogScan) -> int:
        with self._lock:
            self._log_scan_seq += 1
            scan.id = self._log_scan_seq
            self._log_scans.append(scan)
            return scan.id

    def add_mood(self, entry: MoodEntry) -> int:
        with self._lock:
            self._mood_seq += 1
            entry.id = self._mood_seq
            self._moods.append(entry)
            return entry.id


# ============================================================================
# Supabase implementation
# ============================================================================

class SupabaseStore(Store):
    """Persists to Supabase Postgres via the service-role key.

    Unverified path until Ben creates the Supabase project — the in-memory
    store is the verified default. Run migrations/001 + 002 first, or rely on
    seed_demo() below to self-heal the demo rows.
    """

    def __init__(self) -> None:
        super().__init__()
        from supabase import create_client  # lazy: only when this store is used

        settings = get_settings()
        if not settings.supabase_url or not settings.supabase_service_key:
            raise RuntimeError(
                "STORE_BACKEND=supabase requires SUPABASE_URL and "
                "SUPABASE_SERVICE_KEY (see backend/.env.example)."
            )
        self._client = create_client(
            settings.supabase_url, settings.supabase_service_key
        )

    def seed_demo(self) -> None:
        now = _now().isoformat()
        # Idempotent self-heal in case migrations/002 was not run.
        self._client.table("users").upsert(
            {"id": DEMO_USER_ID, "name": "Demo Nurse", "role": "RN",
             "created_at": now}
        ).execute()
        self._client.table("shifts").upsert(
            {"id": DEMO_SHIFT_ID, "ward_name": "ER 4B", "label": "Demo shift",
             "started_at": now, "active": True}
        ).execute()
        log.info("SupabaseStore ensured demo shift + demo nurse")

    def get_user(self, user_id: str) -> User | None:
        res = (self._client.table("users").select("*")
               .eq("id", user_id).limit(1).execute())
        return User(**res.data[0]) if res.data else None

    def ensure_user(
        self, user_id: str, name: str | None = None, role: str | None = None
    ) -> User:
        existing = self.get_user(user_id)
        if existing:
            return existing
        row: dict = {"id": user_id, "created_at": _now().isoformat()}
        if name:
            row["name"] = name
        if role:
            row["role"] = role
        res = self._client.table("users").insert(row).execute()
        return User(**res.data[0])

    def get_shift(self, shift_id: str) -> Shift | None:
        res = (self._client.table("shifts").select("*")
               .eq("id", shift_id).limit(1).execute())
        return Shift(**res.data[0]) if res.data else None

    def join_shift(self, shift_id: str, user_id: str) -> ShiftMember:
        res = (self._client.table("shift_members").select("*")
               .eq("shift_id", shift_id).eq("user_id", user_id).execute())
        for row in res.data or []:
            if row.get("left_at") is None:
                return ShiftMember(**row)  # already an open membership
        ins = self._client.table("shift_members").insert(
            {"shift_id": shift_id, "user_id": user_id,
             "joined_at": _now().isoformat()}
        ).execute()
        return ShiftMember(**ins.data[0])

    def create_session(
        self, user_id: str, shift_id: str, device_id: str | None
    ) -> Session:
        row: dict = {
            "id": _new_uuid(), "user_id": user_id, "shift_id": shift_id,
            "started_at": _now().isoformat(),
        }
        if device_id:
            row["device_id"] = device_id
        res = self._client.table("sessions").insert(row).execute()
        return Session(**res.data[0])

    def get_session(self, session_id: str) -> Session | None:
        res = (self._client.table("sessions").select("*")
               .eq("id", session_id).limit(1).execute())
        return Session(**res.data[0]) if res.data else None

    def add_metrics(self, rows: list[HrvMetric]) -> int:
        if not rows:
            return 0
        # `id` omitted — Postgres bigserial assigns it.
        payload = [
            {
                "session_id": r.session_id, "user_id": r.user_id,
                "shift_id": r.shift_id, "timestamp": r.timestamp.isoformat(),
                "rmssd": r.rmssd, "sdnn": r.sdnn, "heart_rate": r.heart_rate,
                "stress_score": r.stress_score,
                "signal_quality": r.signal_quality,
            }
            for r in rows
        ]
        res = self._client.table("hrv_metrics").insert(payload).execute()
        return len(res.data) if res.data else 0

    def latest_metric_for_user(self, user_id: str) -> HrvMetric | None:
        res = (self._client.table("hrv_metrics").select("*")
               .eq("user_id", user_id)
               .order("timestamp", desc=True).limit(1).execute())
        return HrvMetric(**res.data[0]) if res.data else None

    def recent_metrics_for_shift(
        self, shift_id: str, since: datetime
    ) -> list[HrvMetric]:
        res = (self._client.table("hrv_metrics").select("*")
               .eq("shift_id", shift_id)
               .gte("timestamp", since.isoformat())
               .order("timestamp", desc=True).execute())
        return [HrvMetric(**row) for row in (res.data or [])]

    def add_intervention(self, entry: InterventionLog) -> int:
        row: dict = {
            "user_id": entry.user_id,
            "intervention_id": entry.intervention_id,
            "started_at": entry.started_at.isoformat(),
        }
        if entry.shift_id:
            row["shift_id"] = entry.shift_id
        if entry.completed_at:
            row["completed_at"] = entry.completed_at.isoformat()
        if entry.rmssd_before is not None:
            row["rmssd_before"] = entry.rmssd_before
        if entry.rmssd_after is not None:
            row["rmssd_after"] = entry.rmssd_after
        res = self._client.table("interventions_log").insert(row).execute()
        return res.data[0]["id"]

    def add_log_scan(self, scan: LogScan) -> int:
        row: dict = {
            "user_id": scan.user_id,
            "category": scan.category,
            "scanned_at": scan.scanned_at.isoformat(),
        }
        if scan.shift_id:
            row["shift_id"] = scan.shift_id
        res = self._client.table("log_scans").insert(row).execute()
        return res.data[0]["id"]

    def add_mood(self, entry: MoodEntry) -> int:
        row: dict = {
            "user_id": entry.user_id,
            "rating": entry.rating,
            "logged_at": entry.logged_at.isoformat(),
        }
        if entry.note:
            row["note"] = entry.note
        res = self._client.table("mood_log").insert(row).execute()
        return res.data[0]["id"]


# ============================================================================
# Factory
# ============================================================================

@lru_cache
def get_store() -> Store:
    """Process-wide singleton store, chosen by STORE_BACKEND."""
    settings = get_settings()
    if settings.store_backend.lower() == "supabase":
        log.info("Storage backend: Supabase")
        return SupabaseStore()
    log.info("Storage backend: in-memory")
    return InMemoryStore()
