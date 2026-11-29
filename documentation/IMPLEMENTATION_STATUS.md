# Status Pelaksanaan & Had Konfigurasi Semasa

## Komponen Dilaksanakan Sepenuhnya Dalam Kod

- **Identiti Aplikasi & Firebase (`GMSocial`):** `applicationId` ditetapkan kepada `my.pssgmm.app`, fail konfigurasi `app/google-services.json` dipasang untuk projek Firebase `pssgmm` (`888431380882`), bersama pemalam Gradle Google Services `4.6.0`, Firebase Android BoM `35.2.0`, Crashlytics `3.0.8`, dan Performance Monitoring `2.0.2`.
- **Reka Bentuk Institusi PSSGMM:** Warna rasmi, lambang rasmi `pssgmm_emblem`, ikon pelancar adaptif, serta fon tempatan `Plus Jakarta Sans`, `Noto Serif`, dan `Amiri`.
- **Seni Bina Supabase-First:** Sambungan langsung ke Persekitaran A (`https://ywgdenzxvqdqcthxoacd.supabase.co`) melalui `AppConfig.resolveRestBaseUrl()` tanpa mewajibkan `CF_API_GATEWAY_URL` atau `TURN_API_BASE_URL` semasa pembangunan, sambil mengekalkan pemisahan penuh daripada Persekitaran B Pentadbir Laravel (`wskffatrjyjpwqwxieaz`).
- **Keselamatan & Pengesahan:** Storan sesi disulitkan `Android Keystore` (`AES/GCM/NoPadding`), pembuka kunci biometrik `BiometricPrompt`, pengesah pautan dalam (`DeepLinkValidator`), serta petunjuk jelas bahawa MFA TOTP dinyahdayakan sementara (`AppConfig.IS_MFA_TEMPORARILY_DISABLED = true`). Tiada kunci perkhidmatan Firebase, `service_role`, rahsia HMAC, atau token TURN disimpan di dalam APK atau `.env.example`.
- **Firebase Cloud Messaging (19 Kategori & 7 Saluran):**
  - Pendaftaran token peranti berbilang peranti, putaran token (`onNewToken`), penyahaktifan semasa log keluar, serta pembersihan token tidak sah (`404`/`410`/`UNREGISTERED`).
  - Keizinan runtime `POST_NOTIFICATIONS`, lencana (`BadgedBox` & saluran berkeupayaan lencana), penutupan skrin kunci, pautan dalam yang disahkan, 7 suis keutamaan terperinci, dan sejarah penghantaran tempatan Room (`PssgmmDatabase`).
  - Sokongan panggilan suara/video masuk menggunakan pemberitahuan Android `Notification.CallStyle` (`IncomingCallNotificationHelper` + `CallActionReceiver`).
  - Penghantaran FCM HTTP v1 di pelayan (`fcm-dispatch` ke `https://fcm.googleapis.com/v1/projects/pssgmm/messages:send`) dan penjadualan/sasaran pentadbir melalui jambatan HMAC-SHA256 `admin-integration`.
- **Firebase Spark SDK Lain (Percuma):**
  - **Analytics:** 13 peristiwa operasi yang dikawal keizinan pengguna (`analyticsConsentGranted`) tanpa PII, kandungan mesej, atau token.
  - **Crashlytics:** Pelaporan ralat bukan maut yang ditapis (`FirebaseTelemetryManager.scrubSensitiveText`), kunci tersuai tidak sensitif, dan atribut pemetaan R8 (`SourceFile,LineNumberTable`).
  - **Performance Monitoring:** Jejak `gmsocial_app_startup`, muat Kitab, katalog, dan `HttpMetric` panggilan rangkaian.
  - **App Check:** Pembekal Debug untuk binaan debug dan Play Integrity untuk binaan keluaran dengan pengepala `X-Firebase-AppCheck` ke Edge Functions (`_shared/app_check.ts`, mod nasihat lalai atau ketat apabila `ENFORCE_APP_CHECK=true`).
  - **Remote Config:** Konfigurasi paparan UI yang disanitasi untuk menyekat skrip/XSS dengan nilai sandaran selamat.
- **Teras Aplikasi & WebRTC:** Pangkalan data luar talian Room, `OfflineSyncWorker`, pembaca Kitab dwibahasa Jawi RTL, pemain Buku Audio `Media3`, pengimbas QR `CameraX` + `ML Kit`, klien Realtime, serta fallback STUN langsung apabila Cloudflare TURN belum dikonfigurasi.

## Perkara Yang Memerlukan Konfigurasi Infrastruktur Luar

1. **Persekitaran A Supabase:** Tetapkan `SUPABASE_ANON_KEY` dalam panel Secrets AI Studio serta laksanakan migrasi `001`, `002`, `003` dan semua Edge Functions dalam `backend/supabase/`.
2. **Penghantaran Tolak FCM HTTP v1 Langsung (`pssgmm`):** Tetapkan `FCM_SERVICE_ACCOUNT_JSON` (dan secara pilihan `ENFORCE_APP_CHECK=true` apabila integriti Play Integrity sedia dikuatkuasakan) dalam Supabase Secrets. Tanpa rahsia ini, `fcm-dispatch` melaporkan status `deferred_no_credentials` secara jujur tanpa memalsukan penghantaran.
3. **Ujian Penerimaan Peranti Langsung:** Penerimaan notifikasi tolak hujung-ke-hujung daripada pelayan Google FCM ke peranti/emulator ber-Play Services masih memerlukan peranti sasaran dengan `SUPABASE_ANON_KEY` aktif dan `FCM_SERVICE_ACCOUNT_JSON` yang sah.
4. **Cloudflare TURN & Gerbang API (Pilihan):** Tetapkan `CF_TURN_TOKEN_ID` dan `CF_TURN_API_TOKEN` dalam Supabase Secrets apabila geganti TURN diperlukan; jika tidak, panggilan WebRTC beralih kepada STUN langsung secara automatik.
