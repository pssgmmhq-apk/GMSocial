-- PSSGMM Environment A (Member Application) Core PostgreSQL Schema
-- Execute via Supabase CLI / SQL migration pipeline. Do not deploy without staging verification.

create extension if not exists "pgcrypto";
create extension if not exists "pg_trgm";
create extension if not exists "vector";

-- Geographical & Organizational Hierarchy
create table if not exists public.states (
    id uuid primary key default gen_random_uuid(),
    code text not null unique,
    name text not null unique
);

create table if not exists public.districts (
    id uuid primary key default gen_random_uuid(),
    state_id uuid not null references public.states(id) on delete restrict,
    name text not null,
    unique(state_id, name)
);

create table if not exists public.branches (
    id uuid primary key default gen_random_uuid(),
    district_id uuid not null references public.districts(id) on delete restrict,
    name text not null,
    address text,
    is_active boolean not null default true,
    created_at timestamptz not null default now()
);

create table if not exists public.membership_categories (
    id uuid primary key default gen_random_uuid(),
    code text not null unique,
    label_ms text not null,
    annual_fee_myr numeric(10, 2) not null default 0
);

-- Member Profiles (1:1 with Supabase Auth users)
create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    full_name text not null,
    email text not null,
    phone text,
    state_id uuid references public.states(id),
    district_id uuid references public.districts(id),
    branch_id uuid references public.branches(id),
    avatar_storage_path text,
    preferred_language text not null default 'ms' check (preferred_language in ('ms', 'en')),
    is_suspended boolean not null default false,
    updated_at timestamptz not null default now()
);

-- Membership Applications & Workflows
create table if not exists public.membership_applications (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    category_id uuid not null references public.membership_categories(id),
    branch_id uuid not null references public.branches(id),
    application_ref text not null unique,
    status text not null default 'pending' check (status in ('pending', 'correction_required', 'approved', 'rejected')),
    correction_notes text,
    consent_accepted boolean not null default false,
    terms_accepted boolean not null default false,
    idempotency_key text not null unique,
    submitted_at timestamptz not null default now(),
    reviewed_at timestamptz
);

create table if not exists public.membership_application_documents (
    id uuid primary key default gen_random_uuid(),
    application_id uuid not null references public.membership_applications(id) on delete cascade,
    document_type text not null,
    storage_path text not null,
    mime_type text not null,
    file_size_bytes bigint not null check (file_size_bytes > 0 and file_size_bytes <= 5242880),
    uploaded_at timestamptz not null default now()
);

create table if not exists public.memberships (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null unique references auth.users(id) on delete cascade,
    membership_number text not null unique,
    category_id uuid not null references public.membership_categories(id),
    branch_id uuid not null references public.branches(id),
    status text not null check (status in ('approved', 'suspended', 'expired')),
    issued_at timestamptz not null default now(),
    valid_until timestamptz not null
);

create table if not exists public.membership_cards (
    id uuid primary key default gen_random_uuid(),
    membership_id uuid not null unique references public.memberships(id) on delete cascade,
    opaque_verification_token text not null unique,
    revoked_at timestamptz,
    last_rotated_at timestamptz not null default now()
);

create table if not exists public.membership_status_history (
    id uuid primary key default gen_random_uuid(),
    membership_id uuid references public.memberships(id) on delete cascade,
    application_id uuid references public.membership_applications(id) on delete cascade,
    previous_status text,
    new_status text not null,
    changed_by_admin_ref text not null,
    reason text,
    created_at timestamptz not null default now()
);

-- Community Platform
create table if not exists public.community_groups (
    id uuid primary key default gen_random_uuid(),
    name text not null,
    branch_id uuid references public.branches(id),
    visibility text not null check (visibility in ('public', 'authenticated', 'approved_only', 'branch_only')),
    description text
);

create table if not exists public.community_group_members (
    group_id uuid not null references public.community_groups(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    role text not null default 'member',
    joined_at timestamptz not null default now(),
    primary key (group_id, user_id)
);

create table if not exists public.community_posts (
    id uuid primary key default gen_random_uuid(),
    author_id uuid not null references auth.users(id) on delete cascade,
    group_id uuid references public.community_groups(id) on delete set null,
    branch_id uuid references public.branches(id) on delete set null,
    visibility text not null check (visibility in ('public', 'authenticated', 'approved_only', 'branch_only', 'admin_announcement')),
    title text not null,
    body text not null,
    is_pinned boolean not null default false,
    is_hidden boolean not null default false,
    created_at timestamptz not null default now()
);

create table if not exists public.community_comments (
    id uuid primary key default gen_random_uuid(),
    post_id uuid not null references public.community_posts(id) on delete cascade,
    author_id uuid not null references auth.users(id) on delete cascade,
    body text not null,
    created_at timestamptz not null default now()
);

create table if not exists public.community_reports (
    id uuid primary key default gen_random_uuid(),
    post_id uuid not null references public.community_posts(id) on delete cascade,
    reporter_id uuid not null references auth.users(id) on delete cascade,
    reason text not null,
    status text not null default 'open' check (status in ('open', 'reviewed', 'dismissed')),
    created_at timestamptz not null default now()
);

create table if not exists public.member_blocks (
    blocker_id uuid not null references auth.users(id) on delete cascade,
    blocked_id uuid not null references auth.users(id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (blocker_id, blocked_id),
    check (blocker_id <> blocked_id)
);

-- Private Messaging & WebRTC Call Sessions
create table if not exists public.conversations (
    id uuid primary key default gen_random_uuid(),
    is_group boolean not null default false,
    title text,
    created_by uuid not null references auth.users(id),
    created_at timestamptz not null default now()
);

create table if not exists public.conversation_members (
    conversation_id uuid not null references public.conversations(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    is_muted boolean not null default false,
    is_pinned boolean not null default false,
    last_read_at timestamptz,
    primary key (conversation_id, user_id)
);

create table if not exists public.messages (
    id uuid primary key default gen_random_uuid(),
    client_message_id uuid not null,
    conversation_id uuid not null references public.conversations(id) on delete cascade,
    sender_id uuid not null references auth.users(id) on delete cascade,
    body text not null,
    reply_to_id uuid references public.messages(id) on delete set null,
    deleted_at timestamptz,
    created_at timestamptz not null default now(),
    unique (sender_id, client_message_id)
);

create index if not exists idx_messages_conv_created on public.messages(conversation_id, created_at desc);

create table if not exists public.call_sessions (
    id uuid primary key default gen_random_uuid(),
    caller_id uuid not null references auth.users(id),
    callee_id uuid not null references auth.users(id),
    is_video boolean not null default false,
    status text not null check (status in ('ringing', 'connected', 'missed', 'rejected', 'ended')),
    started_at timestamptz not null default now(),
    ended_at timestamptz
);

-- Digital Library & Audiobooks
create table if not exists public.books (
    id uuid primary key default gen_random_uuid(),
    title text not null,
    subtitle text,
    author text not null,
    category text not null,
    is_published boolean not null default false,
    created_at timestamptz not null default now()
);

create table if not exists public.book_chapters (
    id uuid primary key default gen_random_uuid(),
    book_id uuid not null references public.books(id) on delete cascade,
    chapter_number int not null,
    title text not null,
    arabic_jawi_text text,
    malay_text text not null,
    source_citation text not null,
    unique(book_id, chapter_number)
);

create table if not exists public.book_embeddings (
    id uuid primary key default gen_random_uuid(),
    chapter_id uuid not null references public.book_chapters(id) on delete cascade,
    chunk_text text not null,
    embedding vector(384)
);

create table if not exists public.audiobooks (
    id uuid primary key default gen_random_uuid(),
    title text not null,
    narrator text not null,
    category text not null,
    is_published boolean not null default false
);

create table if not exists public.audiobook_tracks (
    id uuid primary key default gen_random_uuid(),
    audiobook_id uuid not null references public.audiobooks(id) on delete cascade,
    track_number int not null,
    title text not null,
    duration_seconds int not null,
    storage_path text not null
);

-- Events & Official Merchandise
create table if not exists public.events (
    id uuid primary key default gen_random_uuid(),
    title text not null,
    category text not null,
    venue text not null,
    branch_id uuid references public.branches(id),
    starts_at timestamptz not null,
    capacity int not null check (capacity > 0),
    status text not null default 'published' check (status in ('draft', 'published', 'cancelled', 'rescheduled'))
);

create table if not exists public.event_registrations (
    id uuid primary key default gen_random_uuid(),
    event_id uuid not null references public.events(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    status text not null check (status in ('confirmed', 'waitlisted', 'cancelled')),
    attendance_qr_ref text not null unique,
    checked_in_at timestamptz,
    unique(event_id, user_id)
);

create table if not exists public.products (
    id uuid primary key default gen_random_uuid(),
    name text not null,
    category text not null,
    price_myr numeric(10, 2) not null check (price_myr >= 0),
    is_active boolean not null default true
);

create table if not exists public.product_variants (
    id uuid primary key default gen_random_uuid(),
    product_id uuid not null references public.products(id) on delete cascade,
    size_label text not null,
    stock_qty int not null default 0 check (stock_qty >= 0)
);

create table if not exists public.orders (
    id uuid primary key default gen_random_uuid(),
    order_number text not null unique,
    user_id uuid not null references auth.users(id),
    total_myr numeric(10, 2) not null,
    status text not null default 'awaiting_payment' check (status in ('awaiting_payment', 'payment_verified', 'shipped', 'completed', 'cancelled')),
    shipping_address text not null,
    idempotency_key text not null unique,
    created_at timestamptz not null default now()
);

create table if not exists public.order_items (
    id uuid primary key default gen_random_uuid(),
    order_id uuid not null references public.orders(id) on delete cascade,
    variant_id uuid not null references public.product_variants(id),
    quantity int not null check (quantity > 0),
    unit_price_myr numeric(10, 2) not null
);

-- Notifications, Administrative Outbox, Replay Protection & Security Audit
create table if not exists public.device_tokens (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    fcm_token text not null unique,
    platform text not null default 'android',
    updated_at timestamptz not null default now()
);

create table if not exists public.idempotency_records (
    nonce_key text primary key,
    endpoint text not null,
    created_at timestamptz not null default now()
);

create table if not exists public.security_audit_events (
    id uuid primary key default gen_random_uuid(),
    actor_type text not null,
    actor_ref text not null,
    action text not null,
    target_ref text,
    correlation_id text not null,
    metadata jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);
