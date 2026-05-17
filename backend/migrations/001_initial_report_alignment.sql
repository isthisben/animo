-- =============================================================================
-- Animo backend — 001 initial schema (report-alignment architecture)
-- =============================================================================
-- Run this in the Supabase dashboard SQL editor (or via psql) before setting
-- STORE_BACKEND=supabase. Then run 002_seed_demo_shift.sql.
--
-- The whole file is idempotent — safe to re-run (CREATE ... IF NOT EXISTS,
-- DROP POLICY IF EXISTS before each CREATE POLICY).
--
-- Schema follows docs/REPORT_ALIGNMENT_IMPLEMENTATION_PLAN.md Phase 2.
-- =============================================================================

-- --- Tables ------------------------------------------------------------------

-- Nurse profiles. `auth_user_id` is null until Supabase Auth is wired.
create table if not exists users (
    id              uuid primary key default gen_random_uuid(),
    auth_user_id    uuid unique,
    email           text unique,
    name            text,
    role            text,
    baseline_rmssd  double precision,
    baseline_std    double precision,
    created_at      timestamptz not null default now()
);

-- A shift = a window of ER work. The fireplace aggregates across one shift.
create table if not exists shifts (
    id          uuid primary key default gen_random_uuid(),
    ward_name   text,
    label       text,
    started_at  timestamptz not null default now(),
    ended_at    timestamptz,
    active      boolean not null default true
);

-- Which nurses belong to which shift. Aggregation keys off recent metrics,
-- but membership records the architectural "nurse joined this shift".
create table if not exists shift_members (
    id         bigserial primary key,
    shift_id   uuid not null references shifts(id) on delete cascade,
    user_id    uuid not null references users(id) on delete cascade,
    joined_at  timestamptz not null default now(),
    left_at    timestamptz
);

-- One monitoring session per BLE connection.
create table if not exists sessions (
    id          uuid primary key default gen_random_uuid(),
    user_id     uuid not null references users(id) on delete cascade,
    shift_id    uuid not null references shifts(id) on delete cascade,
    device_id   text,
    started_at  timestamptz not null default now(),
    ended_at    timestamptz
);

-- Computed HRV/stress windows uploaded by the phone. The phone keeps doing
-- the HRV math on-device; this table stores the already-computed result.
create table if not exists hrv_metrics (
    id              bigserial primary key,
    session_id      uuid not null references sessions(id) on delete cascade,
    user_id         uuid not null references users(id) on delete cascade,
    shift_id        uuid not null references shifts(id) on delete cascade,
    "timestamp"     timestamptz not null,
    rmssd           double precision,
    sdnn            double precision,
    heart_rate      integer,
    stress_score    integer,
    signal_quality  double precision
);

-- Completed intervention sessions (table ready; endpoints land later).
create table if not exists interventions_log (
    id               bigserial primary key,
    user_id          uuid not null references users(id) on delete cascade,
    shift_id         uuid references shifts(id) on delete set null,
    intervention_id  text not null,
    started_at       timestamptz not null default now(),
    completed_at     timestamptz,
    rmssd_before     double precision,
    rmssd_after      double precision
);

-- NFC wooden-log scans (table ready; endpoints land later).
create table if not exists log_scans (
    id          bigserial primary key,
    user_id     uuid not null references users(id) on delete cascade,
    shift_id    uuid references shifts(id) on delete set null,
    category    text not null,
    scanned_at  timestamptz not null default now()
);

-- --- Indexes -----------------------------------------------------------------
-- Aggregation reads recent metrics for a shift; the app reads a user's latest.

create index if not exists idx_hrv_metrics_shift_timestamp
    on hrv_metrics(shift_id, "timestamp" desc);
create index if not exists idx_hrv_metrics_user_timestamp
    on hrv_metrics(user_id, "timestamp" desc);
create index if not exists idx_sessions_user_started
    on sessions(user_id, started_at desc);
create index if not exists idx_shift_members_shift
    on shift_members(shift_id);

-- --- Row-Level Security ------------------------------------------------------
-- These policies reference auth.uid(), which is NULL until Supabase Auth is
-- wired. Effect TODAY:
--   * anon / authenticated roles  -> denied (no rows) — secure default
--   * service_role (FastAPI key)  -> BYPASSES RLS — the backend keeps working
-- When Auth lands, the policies become meaningful with zero further changes:
-- each nurse sees only their own rows. The fireplace never uses client
-- Supabase access — it polls FastAPI, which returns aggregate-only state.

alter table users          enable row level security;
alter table shifts         enable row level security;
alter table shift_members  enable row level security;
alter table sessions       enable row level security;
alter table hrv_metrics    enable row level security;
alter table interventions_log enable row level security;
alter table log_scans      enable row level security;

-- users: a nurse sees only their own profile row.
drop policy if exists "own profile" on users;
create policy "own profile" on users
    for all using (auth_user_id = auth.uid());

-- shifts: a nurse sees a shift they are a member of.
drop policy if exists "member shifts" on shifts;
create policy "member shifts" on shifts
    for select using (
        id in (
            select shift_id from shift_members
            where user_id = (select id from users where auth_user_id = auth.uid())
        )
    );

-- Everything else: ownership by user_id.
drop policy if exists "own rows" on shift_members;
create policy "own rows" on shift_members
    for all using (
        user_id = (select id from users where auth_user_id = auth.uid())
    );

drop policy if exists "own rows" on sessions;
create policy "own rows" on sessions
    for all using (
        user_id = (select id from users where auth_user_id = auth.uid())
    );

drop policy if exists "own rows" on hrv_metrics;
create policy "own rows" on hrv_metrics
    for all using (
        user_id = (select id from users where auth_user_id = auth.uid())
    );

drop policy if exists "own rows" on interventions_log;
create policy "own rows" on interventions_log
    for all using (
        user_id = (select id from users where auth_user_id = auth.uid())
    );

drop policy if exists "own rows" on log_scans;
create policy "own rows" on log_scans
    for all using (
        user_id = (select id from users where auth_user_id = auth.uid())
    );
