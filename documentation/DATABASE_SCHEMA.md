# Skema Pangkalan Data & Storan PSSGMM (Environment A)

Skema penuh ditakrifkan dalam:
- `backend/supabase/migrations/001_pssgmm_core_schema.sql`
- `backend/supabase/migrations/002_laravel_migration_and_notifications.sql`
- `backend/supabase/migrations/003_fcm_admin_notifications_and_analytics.sql`
- Polisi RLS lengkap semua jadual & Storage dalam `backend/supabase/policies/002_rls_policies.sql`

## Jadual Domain Utama (Semua Diaktifkan RLS)

- **Organisasi & Keahlian:** `states`, `districts`, `branches`, `membership_categories`, `profiles` (`legacy_laravel_user_id`), `membership_applications`, `membership_application_documents`, `memberships` (`legacy_laravel_member_id`), `membership_cards`, `membership_status_history`
- **Penghijrahan Laravel Sedia Ada:** `legacy_laravel_migrations` (memelihara ID pengguna, nombor keahlian, status asal, dan keserasian hash kata laluan; akses klien disekat sepenuhnya, hanya `service_role`)
- **Komuniti & Keselamatan Sosial:** `community_groups`, `community_group_members`, `community_posts`, `community_comments`, `community_reports`, `member_blocks`
- **Mesej & Panggilan WebRTC:** `conversations`, `conversation_members`, `messages` (indeks `(conversation_id, created_at desc)` & unik `(sender_id, client_message_id)`), `call_sessions`
- **Pustaka & Buku Audio:** `books`, `book_chapters`, `book_embeddings` (`vector(384)`), `audiobooks`, `audiobook_tracks`
- **Acara & Kedai Rasmi:** `events`, `event_registrations`, `products`, `product_variants`, `orders`, `order_items`
- **Notifikasi FCM, Kempen & Tadbir Urus (Migrasi 003):**
  - `device_tokens` — Menyimpan berbilang peranti aktif bagi setiap ahli (`installation_id`, `package_name`, `app_nickname`, `fcm_project_id`, `is_active`, `invalidated_reason`, `last_seen_at`) bagi menyokong putaran token dan pembersihan token tidak sah.
  - `notifications` — Sejarah penghantaran 19 kategori merentasi 7 saluran dengan status penghantaran (`queued`, `sent`, `failed`, `skipped_by_preference`, `deferred_no_credentials`, `scheduled`), `retry_count`, `next_retry_at`, dan `fcm_message_id`.
  - `notification_preferences` — Kawalan pilihan mengikut saluran (`calls_enabled`, `messages_enabled`, `membership_enabled`, `announcements_enabled`, `events_enabled`, `orders_payments_enabled`, `promotions_enabled`, `hide_lockscreen_preview`).
  - `notification_campaigns` — Rekod penghantaran bersasar pentadbir mengikut `all_members`, `branch`, `state`, `category`, `event`, `individual`, `pending_applications`, atau `expiring_members` serta penjadualan `scheduled_for`.
  - `idempotency_records`, `security_audit_events`

## Baldi Supabase Storage Peribadi (`storage.objects` RLS)

- `member-documents` — Dokumen sokongan permohonan (pemilik `auth.uid()` sahaja)
- `kitab-content` — Kandungan kitab & teks Jawi terhad (ahli diluluskan melalui URL bertandatangan)
- `audiobooks` — Fail audio Mp3/M4a buku audio (ahli diluluskan melalui URL bertandatangan)
- `chat-attachments` — Lampiran mesej peribadi (ahli perbualan berkaitan sahaja)
- `official-media` — Media rasmi institusi
