-- PSSGMM Environment A Complete Deny-By-Default Row Level Security & Storage Policies
-- Authentication alone never grants approved membership privileges.
-- Every exposed public schema table and Storage bucket has RLS enabled.

-- 1. Enable RLS on ALL exposed database tables
alter table public.states enable row level security;
alter table public.districts enable row level security;
alter table public.branches enable row level security;
alter table public.membership_categories enable row level security;
alter table public.profiles enable row level security;
alter table public.membership_applications enable row level security;
alter table public.membership_application_documents enable row level security;
alter table public.memberships enable row level security;
alter table public.membership_cards enable row level security;
alter table public.membership_status_history enable row level security;
alter table public.community_groups enable row level security;
alter table public.community_group_members enable row level security;
alter table public.community_posts enable row level security;
alter table public.community_comments enable row level security;
alter table public.community_reports enable row level security;
alter table public.member_blocks enable row level security;
alter table public.conversations enable row level security;
alter table public.conversation_members enable row level security;
alter table public.messages enable row level security;
alter table public.call_sessions enable row level security;
alter table public.books enable row level security;
alter table public.book_chapters enable row level security;
alter table public.book_embeddings enable row level security;
alter table public.audiobooks enable row level security;
alter table public.audiobook_tracks enable row level security;
alter table public.events enable row level security;
alter table public.event_registrations enable row level security;
alter table public.products enable row level security;
alter table public.product_variants enable row level security;
alter table public.orders enable row level security;
alter table public.order_items enable row level security;
alter table public.device_tokens enable row level security;
alter table public.notifications enable row level security;
alter table public.notification_preferences enable row level security;
alter table public.notification_campaigns enable row level security;
alter table public.legacy_laravel_migrations enable row level security;
alter table public.idempotency_records enable row level security;
alter table public.security_audit_events enable row level security;

-- Helper function checking approved, non-suspended membership status
create or replace function public.is_approved_member(uid uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.memberships m
    where m.user_id = uid
      and m.status = 'approved'
      and m.valid_until > now()
  );
$$;

-- 2. Reference Catalogs (Public Read-Only; Admin Environment B mutates via service_role Edge Functions)
create policy "states_public_read" on public.states for select using (true);
create policy "districts_public_read" on public.districts for select using (true);
create policy "branches_public_read" on public.branches for select using (is_active = true);
create policy "categories_public_read" on public.membership_categories for select using (true);
create policy "events_public_read" on public.events for select using (status <> 'draft');
create policy "products_public_read" on public.products for select using (is_active = true);
create policy "variants_public_read" on public.product_variants for select using (
  exists (select 1 from public.products p where p.id = product_id and p.is_active = true)
);

-- 3. Profiles, Applications & Memberships
create policy "profiles_select_own" on public.profiles
  for select using (auth.uid() = id);
create policy "profiles_update_own" on public.profiles
  for update using (auth.uid() = id) with check (auth.uid() = id);

create policy "apps_select_own" on public.membership_applications
  for select using (auth.uid() = user_id);
create policy "apps_insert_own" on public.membership_applications
  for insert with check (auth.uid() = user_id and status = 'pending');

create policy "app_docs_select_own" on public.membership_application_documents
  for select using (
    exists (
      select 1 from public.membership_applications a
      where a.id = application_id and a.user_id = auth.uid()
    )
  );
create policy "app_docs_insert_own" on public.membership_application_documents
  for insert with check (
    exists (
      select 1 from public.membership_applications a
      where a.id = application_id and a.user_id = auth.uid() and a.status in ('pending', 'correction_required')
    )
  );

create policy "memberships_select_own" on public.memberships
  for select using (auth.uid() = user_id);
create policy "cards_select_own" on public.membership_cards
  for select using (
    exists (
      select 1 from public.memberships m
      where m.id = membership_id and m.user_id = auth.uid()
    )
  );
create policy "status_history_select_own" on public.membership_status_history
  for select using (
    exists (
      select 1 from public.memberships m
      where m.id = membership_id and m.user_id = auth.uid()
    )
    or exists (
      select 1 from public.membership_applications a
      where a.id = application_id and a.user_id = auth.uid()
    )
  );

-- 4. Community Platform
create policy "groups_select_by_visibility" on public.community_groups
  for select using (
    visibility = 'public'
    or (visibility = 'authenticated' and auth.uid() is not null)
    or (visibility = 'approved_only' and public.is_approved_member(auth.uid()))
    or (
      visibility = 'branch_only' and exists (
        select 1 from public.memberships m
        where m.user_id = auth.uid() and m.branch_id = community_groups.branch_id and m.status = 'approved'
      )
    )
  );

create policy "group_members_select_own" on public.community_group_members
  for select using (auth.uid() = user_id);
create policy "group_members_join_approved" on public.community_group_members
  for insert with check (auth.uid() = user_id and public.is_approved_member(auth.uid()));
create policy "group_members_leave_own" on public.community_group_members
  for delete using (auth.uid() = user_id);

create policy "posts_select_by_visibility" on public.community_posts
  for select using (
    is_hidden = false and (
      visibility = 'public'
      or (visibility = 'authenticated' and auth.uid() is not null)
      or (visibility in ('approved_only', 'admin_announcement') and public.is_approved_member(auth.uid()))
      or (
        visibility = 'branch_only' and exists (
          select 1 from public.memberships m
          where m.user_id = auth.uid() and m.branch_id = community_posts.branch_id and m.status = 'approved'
        )
      )
    )
    and not exists (
      select 1 from public.member_blocks b
      where b.blocker_id = auth.uid() and b.blocked_id = community_posts.author_id
    )
  );

create policy "posts_insert_approved" on public.community_posts
  for insert with check (
    auth.uid() = author_id
    and visibility in ('authenticated', 'approved_only', 'branch_only')
    and public.is_approved_member(auth.uid())
  );

create policy "comments_select_visible" on public.community_comments
  for select using (
    exists (select 1 from public.community_posts p where p.id = post_id and p.is_hidden = false)
    and not exists (
      select 1 from public.member_blocks b
      where b.blocker_id = auth.uid() and b.blocked_id = community_comments.author_id
    )
  );
create policy "comments_insert_approved" on public.community_comments
  for insert with check (auth.uid() = author_id and public.is_approved_member(auth.uid()));

create policy "reports_select_own" on public.community_reports
  for select using (auth.uid() = reporter_id);
create policy "reports_insert_authenticated" on public.community_reports
  for insert with check (auth.uid() = reporter_id and status = 'open');

create policy "blocks_own" on public.member_blocks
  for all using (auth.uid() = blocker_id) with check (auth.uid() = blocker_id);

-- 5. Private Messaging & WebRTC Call Sessions
create policy "conv_select_participant" on public.conversations
  for select using (
    exists (
      select 1 from public.conversation_members cm
      where cm.conversation_id = id and cm.user_id = auth.uid()
    )
  );
create policy "conv_insert_approved" on public.conversations
  for insert with check (auth.uid() = created_by and public.is_approved_member(auth.uid()));

create policy "conv_members_select_participant" on public.conversation_members
  for select using (
    user_id = auth.uid() or exists (
      select 1 from public.conversation_members cm
      where cm.conversation_id = conversation_members.conversation_id and cm.user_id = auth.uid()
    )
  );
create policy "conv_members_update_own" on public.conversation_members
  for update using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "messages_select_participant" on public.messages
  for select using (
    exists (
      select 1 from public.conversation_members cm
      where cm.conversation_id = messages.conversation_id and cm.user_id = auth.uid()
    )
  );
create policy "messages_insert_participant" on public.messages
  for insert with check (
    auth.uid() = sender_id
    and exists (
      select 1 from public.conversation_members cm
      where cm.conversation_id = messages.conversation_id and cm.user_id = auth.uid()
    )
  );

create policy "calls_select_participant" on public.call_sessions
  for select using (auth.uid() = caller_id or auth.uid() = callee_id);
create policy "calls_insert_caller" on public.call_sessions
  for insert with check (auth.uid() = caller_id and public.is_approved_member(auth.uid()));

-- 6. Digital Library & Audiobooks
create policy "books_select_published" on public.books
  for select using (is_published = true);
create policy "chapters_select_published" on public.book_chapters
  for select using (
    exists (select 1 from public.books b where b.id = book_id and b.is_published = true)
  );
create policy "embeddings_select_authenticated" on public.book_embeddings
  for select using (
    auth.uid() is not null and exists (
      select 1 from public.book_chapters c
      join public.books b on b.id = c.book_id
      where c.id = chapter_id and b.is_published = true
    )
  );
create policy "audiobooks_select_published" on public.audiobooks
  for select using (is_published = true);
create policy "tracks_select_published" on public.audiobook_tracks
  for select using (
    exists (select 1 from public.audiobooks a where a.id = audiobook_id and a.is_published = true)
  );

-- 7. Orders, Events & Notifications
create policy "event_reg_select_own" on public.event_registrations
  for select using (auth.uid() = user_id);
create policy "orders_select_own" on public.orders
  for select using (auth.uid() = user_id);
create policy "order_items_select_own" on public.order_items
  for select using (
    exists (select 1 from public.orders o where o.id = order_id and o.user_id = auth.uid())
  );
create policy "device_tokens_own" on public.device_tokens
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "notifications_select_update_own" on public.notifications
  for select using (auth.uid() = user_id);
create policy "notifications_mark_read_own" on public.notifications
  for update using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "notification_prefs_own" on public.notification_preferences
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- 8. Private Storage Buckets & storage.objects RLS Policies
insert into storage.buckets (id, name, public)
values
  ('member-documents', 'member-documents', false),
  ('kitab-content', 'kitab-content', false),
  ('audiobooks', 'audiobooks', false),
  ('chat-attachments', 'chat-attachments', false),
  ('official-media', 'official-media', false)
on conflict (id) do nothing;

create policy "storage_member_docs_own" on storage.objects
  for all to authenticated
  using (
    bucket_id = 'member-documents'
    and (storage.foldername(name))[1] = auth.uid()::text
  )
  with check (
    bucket_id = 'member-documents'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

create policy "storage_kitab_approved_read" on storage.objects
  for select to authenticated
  using (bucket_id = 'kitab-content' and public.is_approved_member(auth.uid()));

create policy "storage_audiobooks_approved_read" on storage.objects
  for select to authenticated
  using (bucket_id = 'audiobooks' and public.is_approved_member(auth.uid()));

create policy "storage_chat_attachments_participant" on storage.objects
  for all to authenticated
  using (
    bucket_id = 'chat-attachments'
    and exists (
      select 1 from public.conversation_members cm
      where cm.conversation_id::text = (storage.foldername(name))[1]
        and cm.user_id = auth.uid()
    )
  )
  with check (
    bucket_id = 'chat-attachments'
    and exists (
      select 1 from public.conversation_members cm
      where cm.conversation_id::text = (storage.foldername(name))[1]
        and cm.user_id = auth.uid()
    )
  );

create policy "storage_official_media_auth_read" on storage.objects
  for select to authenticated
  using (bucket_id = 'official-media');
