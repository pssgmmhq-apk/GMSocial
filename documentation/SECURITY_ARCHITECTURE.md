# Seni Bina Keselamatan PSSGMM (OWASP MASVS & Pertahanan Berlapis)

## 1. Kawalan Keselamatan Klien Android (`GMSocial` — `my.pssgmm.app`)

1. **Storan Sesi Android Keystore (`KeystoreSessionVault`):** Token akses dan token muat semula Supabase Auth disulitkan dengan `AES/GCM/NoPadding` (256-bit) sebelum disimpan secara tempatan. Tiada token atau kod OTP dicatat ke log.
2. **Status MFA Sementara:** TOTP MFA dinyahdayakan sementara (`AppConfig.IS_MFA_TEMPORARILY_DISABLED = true`) kerana aplikasi pengesah belum tersedia; kawalan akses berasaskan JWT + RLS tetap dikuatkuasakan sepenuhnya.
3. **Kunci Biometrik (`BiometricPrompt`):** Pengesahan biometrik melindungi akses tempatan kepada sesi yang telah disahkan sahaja dan tidak sekali-kali menggantikan pengesahan pelayan.
4. **Firebase App Check (`Debug` vs `Play Integrity`):** Dilampirkan pada Edge Function melalui pengepala `X-Firebase-AppCheck` dan disahkan oleh `_shared/app_check.ts` dalam mod nasihat secara lalai (atau dikuatkuasakan apabila `ENFORCE_APP_CHECK=true`), tanpa menggantikan Supabase Auth atau RLS.
5. **Privasi Analitik, Crashlytics & Remote Config:** `FirebaseTelemetryManager` menguatkuasakan persetujuan `analyticsConsentGranted` dan menapis token Bearer/JWT/e-mel sebelum log bukan maut Crashlytics (`scrubSensitiveText`); `FirebaseRemoteConfigManager` hanya membenarkan nilai persembahan UI yang disanitasi (menyekat `<script>`/`javascript:`) dan tidak pernah digunakan untuk kelayakan, harga, pesanan atau kebenaran pentadbir.
6. **Rangkaian HTTPS Sahaja (`network_security_config.xml`):** Trafik teks jelas (`cleartextTrafficPermitted="false"`) disekat sepenuhnya.
7. **Pengesahan Pautan Dalam (`DeepLinkValidator`):** Hanya skema `pssgmm://` atau `https://` dengan hos (`verify`, `event`, `chat`, `call`, `membership`, `announcements`, `orders`, `shop`, `notifications`, `app.pssgmm.my`, `verify.pssgmm.my`) dan format token yang sah diterima.
8. **Kebenaran Prinsip Terhad & Photo Picker:** Pemilihan gambar menggunakan `ActivityResultContracts.PickVisualMedia` tanpa kebenaran storan luas, dan `POST_NOTIFICATIONS` dimohon secara kontekstual pada Android 13+.
9. **Privasi Skrin Kunci FCM (`PssgmmFcmService`):** Apabila `hideNotificationPreviewsOnLockScreen` diaktifkan, notifikasi panggilan, mesej, keahlian dan bayaran menyembunyikan isi kandungan pada skrin kunci (`VISIBILITY_PRIVATE`).

## 2. Kawalan Keselamatan Bahagian Pelayan (Supabase-First)

- **RLS Lengkap Pada Semua Jadual & Storage (`002_rls_policies.sql`):** Semua jadual awam (termasuk `notification_campaigns`) serta 5 baldi Storage peribadi dilindungi RLS tolak-secara-lalai; `is_approved_member()` menyemak keahlian yang diluluskan sahaja.
- **Pengasingan Rahsia Pelayan:** `SUPABASE_SERVICE_ROLE_KEY`, `PSSGMM_ADMIN_HMAC_SECRET`, `CF_TURN_TOKEN_ID`, `CF_TURN_API_TOKEN`, dan `FCM_SERVICE_ACCOUNT_JSON` kekal dalam Supabase Edge Secrets sahaja dan tidak pernah didedahkan kepada klien Android atau `.env.example`.
- **Pengasingan Persekitaran A vs B:** Akaun Supabase ahli (Environment A: `ywgdenzxvqdqcthxoacd`) diasingkan sepenuhnya daripada akaun Supabase pentadbir Laravel (Environment B: `wskffatrjyjpwqwxieaz`); integrasi pelayan-ke-pelayan melalui `admin-integration` disahkan menggunakan HMAC-SHA256 + cap masa (±300s) + *nonce*.
- **Privasi Kad QR:** Kod QR kad keahlian hanya mengandungi rujukan legap (`pssgmm://verify?ref=...`) tanpa nombor kad pengenalan atau maklumat sensitif peribadi.
