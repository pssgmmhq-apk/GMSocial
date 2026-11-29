# Seni Bina Sistem PSSGMM (`GMSocial` — `my.pssgmm.app`)

## 1. Gambaran Keseluruhan Seni Bina Hibrid Supabase-First + Firebase Spark SDKs

1. **Supabase Auth (Persekitaran A):** Log masuk OTP e-mel dan kata laluan tanpa menduplikasi identiti di Firebase Auth. MFA dinyahdayakan sementara (`AppConfig.IS_MFA_TEMPORARILY_DISABLED = true`) kerana aplikasi pengesah belum tersedia.
2. **Supabase PostgreSQL:** Storan data berstruktur dalam `backend/supabase/migrations/001_pssgmm_core_schema.sql`, `002_laravel_migration_and_notifications.sql`, dan `003_fcm_admin_notifications_and_analytics.sql` dengan sokongan pemeliharaan rekod & nombor keahlian Laravel sedia ada (`legacy_laravel_migrations`).
3. **Supabase Realtime:** Saluran peribadi Phoenix WebSocket (`SupabaseRealtimeClient`) untuk mesej peribadi/gelanggang, penjejakan kehadiran ahli (`presence_state` / `presence_diff`), dan isyarat SDP/ICE WebRTC.
4. **Supabase Storage:** Baldi peribadi (`member-documents`, `kitab-content`, `audiobooks`, `chat-attachments`, `official-media`) dicapai melalui pautan bertandatangan sementara (`createSignedStorageUrl`).
5. **Supabase Edge Functions:** Operasi berkeistimewaan (`membership-submit`, `membership-verify`, `rsvp-event`, `create-order`, `register-fcm-token`, `fcm-dispatch`, `turn-credentials`, `admin-integration`).
6. **Row Level Security (RLS):** Polisi tolak-secara-lalai (`002_rls_policies.sql`) diaktifkan pada **semua** jadual awam serta `storage.objects`.
7. **WebRTC Suara & Video:** `WebRtcSignalingManager` menyelaras tawaran/jawapan/calon ICE melalui saluran peribadi Realtime dan disokong notifikasi `CallStyle` Android untuk panggilan masuk.
8. **Penjana Kelayakan Cloudflare TURN Selamat:** Edge Function `turn-credentials` menjana kelayakan sementara daripada `CF_TURN_TOKEN_ID` & `CF_TURN_API_TOKEN` dalam Supabase Secrets. Semasa pembangunan tanpa konfigurasi TURN, pelayan & klien beralih kepada **STUN langsung sahaja** dan melaporkan ketidaktersediaan geganti secara jelas.
9. **Firebase Android SDKs (Projek Spark `pssgmm`, BoM `35.2.0`, Google Services `4.6.0`):**
   - **Firebase Cloud Messaging (`PssgmmFcmService`, `IncomingCallNotificationHelper`):** Pendaftaran & putaran token berbilang peranti (`register-fcm-token`), penghantaran pelayan melalui FCM HTTP v1 (`fcm-dispatch`), pembersihan token tidak sah (`404`/`410`/`UNREGISTERED`), 19 kategori merentasi 7 saluran notifikasi berbadge, sejarah penghantaran Room (`NotificationHistoryEntity`), pautan dalam disahkan, dan privasi skrin kunci.
   - **Firebase App Check:** Debug provider untuk pembangunan/sideload dan Play Integrity untuk keluaran Google Play, dilampirkan melalui pengepala `X-Firebase-AppCheck` dan disahkan oleh `_shared/app_check.ts` tanpa menggantikan Auth/RLS.
   - **Firebase Analytics (`FirebaseTelemetryManager`):** 13 peristiwa operasi tanpa PII dan mematuhi kawalan persetujuan pengguna (`analyticsConsentGranted`).
   - **Firebase Crashlytics (Plugin `3.0.8`):** Penjejakan nahas asli dan pengecualian bukan maut yang ditapis daripada token/e-mel/kata laluan, untuk pembangun sahaja.
   - **Firebase Performance Monitoring (Plugin `2.0.2`):** Pemantauan permulaan aplikasi (`gmsocial_app_startup`), jejak tersuai Kitab/katalog/media dan metrik HTTP `HttpMetric`.
   - **Firebase Remote Config (`FirebaseRemoteConfigManager`):** Konfigurasi UI bukan sensitif (mesej alu-aluan, sepanduk promosi, kemas kini aplikasi) dengan pengesahan XSS dan nilai lalai tempatan yang selamat.
10. **API Pengurusan Pentadbir Laravel (Persekitaran B <-> A):** `admin-integration` membolehkan aplikasi Pentadbir Laravel mengurus kelulusan keahlian, penghijrahan rekod Laravel, acara, produk, pesanan, pustaka, pengumuman, **notifikasi tolak bersasar (`POST /notifications/send`)**, dan **ringkasan analitik (`GET /analytics/summary`)** melalui tandatangan HMAC-SHA256 + cap masa (±300s) + *nonce*.

## 2. Pengasingan Persekitaran & Gerbang Cloudflare Pilihan

- Secara lalai semasa pembangunan, `AppConfig.resolveRestBaseUrl()` menghalakan trafik terus ke `SUPABASE_URL`.
- `CF_API_GATEWAY_URL` dan `TURN_API_BASE_URL` adalah **pilihan sepenuhnya** dan tidak disyaratkan dalam `.env.example`.
