-- =============================================================================
-- Animo backend — 003 add mood_log
-- =============================================================================
-- Run after 001. Idempotent — safe to re-run.
--
-- mood_log was not in the REPORT_ALIGNMENT plan's Phase 2 schema (migration
-- 001), but the app has a self-report mood log (it works without the sensor)
-- that should sync alongside interventions_log and log_scans. This adds the
-- matching table. Migrations are append-only — hence a new file rather than
-- editing 001.
-- =============================================================================

create table if not exists mood_log (
    id         bigserial primary key,
    user_id    uuid not null references users(id) on delete cascade,
    rating     integer not null,
    note       text,
    logged_at  timestamptz not null default now()
);

create index if not exists idx_mood_log_user_logged
    on mood_log(user_id, logged_at desc);

-- RLS — same shape as the user-owned tables in 001 (inert until Supabase Auth
-- is wired; service_role bypasses it so the backend keeps working).
alter table mood_log enable row level security;

drop policy if exists "own rows" on mood_log;
create policy "own rows" on mood_log
    for all using (
        user_id = (select id from users where auth_user_id = auth.uid())
    );
