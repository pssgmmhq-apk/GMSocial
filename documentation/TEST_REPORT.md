# Laporan Ujian PSSGMM (`GMSocial`)

## 1. Binaan & Kompilasi Android
- **Alat:** `compile_applet` (Gradle debug build dengan Google Services `4.6.0`, Firebase BoM `35.2.0`, Crashlytics `3.0.8`, Perf `2.0.2`)
- **Status:** Lulus tanpa ralat (`Build succeeded`).

## 2. Ujian Unit JVM & Penghantaran HTTP Sebenar (15/15 Lulus)
- **Arahan:** `gradle :app:testDebugUnitTest --tests "com.example.ExampleUnitTest" --tests "com.example.SecurityAndConfigUnitTest" --tests "com.example.NotificationDeliveryTest" --rerun`
- **Status:** `BUILD SUCCESSFUL` — 15 ujian lulus (`ExampleUnitTest`: 6/6, `SecurityAndConfigUnitTest`: 6/6, `NotificationDeliveryTest`: 3/3, 0 gagal, 0 dilangkau).
- **Liputan Disahkan:**
  - `ExampleUnitTest` (6 ujian): Seni bina Supabase-first (`resolveRestBaseUrl()`), pilihan gateway/TURN kosong semasa pembangunan, `IS_MFA_TEMPORARILY_DISABLED = true`, fallback STUN (`relayAvailable = false`), penolakan OTP/pengesahan palsu, serta teks teras Jawi (`براني`, `امانه`, `اخلاص`).
  - `SecurityAndConfigUnitTest` (6 ujian): Identiti Firebase `GMSocial`/`pssgmm`/`my.pssgmm.app`, pengesahan semua laluan `DeepLinkValidator` + penolakan `javascript://` & traversal laluan, penapisan token JWT Bearer & e-mel oleh `FirebaseTelemetryManager`, penyekatan muatan skrip/XSS dalam `FirebaseRemoteConfigManager`, dan penghuraian kelayakan Cloudflare TURN.
  - `NotificationDeliveryTest` (3 ujian): Ujian TCP/HTTP `HttpServer` sebenar melalui `SupabaseClient` untuk pendaftaran token FCM berbilang peranti (termasuk `package_name = "my.pssgmm.app"` & `fcm_project_id = "pssgmm"`), putaran token, penyegerakan keutamaan 7 saluran, dan penyahaktifan token semasa log keluar; pemetaan semua 19 kategori notifikasi kepada 7 saluran dan pautan dalam; serta penguatkuasaan pilihan langganan dan penutupan skrin kunci.

## 3. Ujian Penghantaran FCM HTTP v1 & Jambatan Pentadbir Node (2/2 Lulus)
- **Arahan:** `node --test backend/supabase/tests/fcm_dispatch_test.mjs`
- **Status:** 2/2 lulus (0 gagal).
- **Liputan Disahkan:**
  - Penghantaran ke titik akhir `https://fcm.googleapis.com/v1/projects/pssgmm/messages:send` dengan token OAuth2 RS256 serta pembersihan automatik token tidak sah (`404 UNREGISTERED`).
  - Pengesahan tandatangan HMAC-SHA256 + timestamp + nonce pada `admin-integration` serta pengendalian jujur apabila `FCM_SERVICE_ACCOUNT_JSON` belum ditetapkan.

## 4. Audit Keselamatan Sumber Klien
- **Arahan:** Imbasan `grep` ke atas `app/src` dan `.env.example` mengesahkan tiada `SERVICE_ROLE`, `FCM_SERVICE_ACCOUNT_JSON`, `PSSGMM_ADMIN_HMAC_SECRET`, `CF_TURN_API_TOKEN`, atau kunci peribadi PKCS#8 disimpan dalam kod klien.

## 5. Had Persekitaran Kotak Pasir
- `ExampleRobolectricTest` ditulis untuk ujian `Room` dan penjana QR `ZXing`; pelaksanaan `RobolectricTestRunner` di persekitaran terpencil memerlukan akses rangkaian untuk memuat turun artifak Maven `android-all`.
- Penghantaran notifikasi tolak langsung daripada pelayan Google FCM ke peranti fizikal/emulator masih memerlukan konfigurasi `SUPABASE_ANON_KEY`, penggunaan migrasi `003` + Edge Functions, dan penetapan `FCM_SERVICE_ACCOUNT_JSON` pada projek Supabase langsung.
