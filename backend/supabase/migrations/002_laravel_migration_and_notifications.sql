-- PSSGMM Environment A Migration 002
-- Preserves existing Laravel membership records during migration and adds
-- in-app notification inbox & notification preference storage.

alter table public.profiles
    add column if not exists legacy_laravel_user_id text unique;

alter table public.memberships
    add column if not exists legacy_laravel_member_id text unique;

create table if not exists public.legacy_laravel_migrations (
    id uuid primary key default gen_random_uuid(),
    legacy_user_id text not null unique,
    legacy_membership_number text unique,
    email text not null,
    legacy_password_hash text,
    legacy_status text not null,
    migrated_supabase_user_id uuid references auth.users(id) on delete set null,
    migrated_at timestamptz not null default now(),
    payload jsonb not null default '{}'::jsonb
);

create table if not exists public.notifications (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    category text not null check (category in ('announcement', 'message', 'call', 'event', 'membership', 'order')),
    title text not null,
    body text not null,
    deep_link text,
    is_read boolean not null default false,
    created_at timestamptz not null default now()
);

create index if not exists idx_notifications_user_created on public.notifications(user_id, created_at desc);

create table if not exists public.notification_preferences (
    user_id uuid primary key references auth.users(id) on delete cascade,
    announcements_enabled boolean not null default true,
    messages_enabled boolean not null default true,
    calls_enabled boolean not null default true,
    events_enabled boolean not null default true,
    hide_lockscreen_preview boolean not null default true,
    updated_at timestamptz not null default now()
);
