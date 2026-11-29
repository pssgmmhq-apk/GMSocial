-- PSSGMM Environment A Migration 003
-- Complete GMSocial FCM multi-device token rotation, 19-category notifications,
-- delivery retry/queue state, targeted admin campaigns, and privacy-safe analytics summaries.

alter table public.device_tokens
    add column if not exists installation_id text,
    add column if not exists package_name text not null default 'my.pssgmm.app',
    add column if not exists app_nickname text not null default 'GMSocial',
    add column if not exists fcm_project_id text not null default 'pssgmm',
    add column if not exists is_active boolean not null default true,
    add column if not exists invalidated_reason text,
    add column if not exists last_seen_at timestamptz not null default now();

create index if not exists idx_device_tokens_user_active
    on public.device_tokens(user_id, is_active);

alter table public.notification_preferences
    add column if not exists membership_enabled boolean not null default true,
    add column if not exists orders_payments_enabled boolean not null default true,
    add column if not exists promotions_enabled boolean not null default false;

alter table public.notifications
    drop constraint if exists notifications_category_check;

alter table public.notifications
    add constraint notifications_category_check check (
        category in (
            'incoming_voice_call',
            'incoming_video_call',
            'missed_call',
            'private_message',
            'group_message',
            'membership_approval',
            'membership_rejection',
            'membership_renewal',
            'official_announcement',
            'community_update',
            'upcoming_activity',
            'event_registration',
            'kitab_publication',
            'audiobook_release',
            'merch_promotion',
            'order_status',
            'payment_verification',
            'shipping_update',
            'refund_update',
            -- Legacy short aliases retained for backward compatibility
            'announcement',
            'message',
            'call',
            'event',
            'membership',
            'order'
        )
    );

alter table public.notifications
    add column if not exists channel_id text not null default 'pssgmm_announcements',
    add column if not exists delivery_status text not null default 'queued'
        check (delivery_status in ('queued', 'sent', 'failed', 'skipped_by_preference', 'deferred_no_credentials', 'scheduled')),
    add column if not exists retry_count int not null default 0,
    add column if not exists next_retry_at timestamptz,
    add column if not exists scheduled_for timestamptz,
    add column if not exists fcm_message_id text,
    add column if not exists campaign_id uuid,
    add column if not exists error_detail text;

create table if not exists public.notification_campaigns (
    id uuid primary key default gen_random_uuid(),
    created_by_admin_ref text not null,
    target_scope text not null check (
        target_scope in (
            'all_members',
            'branch',
            'state',
            'category',
            'event',
            'individual',
            'pending_applications',
            'expiring_members'
        )
    ),
    target_filter jsonb not null default '{}'::jsonb,
    category text not null,
    title text not null,
    body text not null,
    deep_link text,
    scheduled_for timestamptz,
    status text not null default 'pending' check (status in ('pending', 'scheduled', 'dispatched', 'deferred_no_credentials', 'failed')),
    target_user_count int not null default 0,
    dispatched_count int not null default 0,
    failed_count int not null default 0,
    created_at timestamptz not null default now()
);

create index if not exists idx_notification_campaigns_created
    on public.notification_campaigns(created_at desc);
