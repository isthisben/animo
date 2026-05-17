-- =============================================================================
-- Animo backend — 002 seed demo shift
-- =============================================================================
-- Run after 001. Idempotent — safe to re-run.
--
-- Seeds the fixed demo nurse + demo shift used while there is no real auth.
-- These IDs are mirrored in:
--   * backend/app/config.py        (DEMO_USER_ID / DEMO_SHIFT_ID)
--   * the Android app's BackendConfig
-- The fireplace endpoint also accepts the alias "demo" for the shift id.
--
-- (The backend's SupabaseStore.seed_demo() also upserts these rows on startup,
--  so running this file is belt-and-suspenders. It is kept for SQL-only setup.)
-- =============================================================================

insert into users (id, name, role, created_at)
values (
    '00000000-0000-0000-0000-000000000001',
    'Demo Nurse',
    'RN',
    now()
)
on conflict (id) do nothing;

insert into shifts (id, ward_name, label, started_at, active)
values (
    '00000000-0000-0000-0000-000000000010',
    'ER 4B',
    'Demo shift',
    now(),
    true
)
on conflict (id) do nothing;

-- Demo nurse joins the demo shift (conditional insert — shift_members has no
-- natural unique key, so guard against duplicates explicitly).
insert into shift_members (shift_id, user_id, joined_at)
select
    '00000000-0000-0000-0000-000000000010',
    '00000000-0000-0000-0000-000000000001',
    now()
where not exists (
    select 1 from shift_members
    where shift_id = '00000000-0000-0000-0000-000000000010'
      and user_id  = '00000000-0000-0000-0000-000000000001'
);
