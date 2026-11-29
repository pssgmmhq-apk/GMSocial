# Panduan Pemasangan & Konfigurasi Persekitaran PSSGMM (`GMSocial`)

## 1. Persekitaran A (Supabase Free — Aplikasi Ahli)
1. Projek Supabase Persekitaran A: `https://ywgdenzxvqdqcthxoacd.supabase.co`.
2. Jalankan skrip migrasi secara berturutan:
   - `backend/supabase/migrations/001_pssgmm_core_schema.sql`
   - `backend/supabase/migrations/002_laravel_migration_and_notifications.sql`
   - `backend/supabase/migrations/003_fcm_admin_notifications_and_analytics.sql`
   - `backend/supabase/policies/002_rls_policies.sql`
3. Pasang semua Edge Functions dalam `backend/supabase/functions/`:
   - `admin-integration`
   - `turn-credentials`
   - `membership-submit`
   - `membership-verify`
   - `rsvp-event`
   - `create-order`
   - `register-fcm-token`
   - `fcm-dispatch`
4. Tetapkan rahsia pelayan dalam **Supabase Edge Secrets** (jangan letak dalam `.env` klien):
   - `PSSGMM_ADMIN_HMAC_SECRET` — Rahsia HMAC dikongsi pelayan-ke-pelayan dengan Pentadbir Laravel (Environment B)
   - `FCM_SERVICE_ACCOUNT_JSON` — Akaun perkhidmatan Google Firebase HTTP v1 bagi projek `pssgmm` (`https://fcm.googleapis.com/v1/projects/pssgmm/messages:send`)
   - `FCM_PROJECT_ID=pssgmm`, `FCM_PROJECT_NUMBER=888431380882`
   - `ENFORCE_APP_CHECK=false` semasa pengedaran awal APK sideload; tetapkan `true` apabila Play Integrity dikuatkuasakan di gedung rasmi
   - `CF_TURN_TOKEN_ID` & `CF_TURN_API_TOKEN` *(pilihan semasa pembangunan)* — Token API Cloudflare Calls/TURN untuk kelayakan sementara WebRTC
5. Dalam **panel Secrets AI Studio** untuk klien Android, masukkan hanya:
   - `SUPABASE_URL` (`https://ywgdenzxvqdqcthxoacd.supabase.co`)
   - `SUPABASE_ANON_KEY` (kunci awam `anon` Environment A)
   - *(Pilihan apabila dilancarkan kelak)* `CF_API_GATEWAY_URL`, `TURN_API_BASE_URL`

## 2. Persekitaran B (Pentadbir Web Laravel Berasingan)
- Kekalkan akaun Supabase berasingan (`wskffatrjyjpwqwxieaz`) bagi pentadbir Laravel — jangan sekali-kali memasukkannya ke dalam APK.
- Panggil `admin-integration` menggunakan pengepala `X-PSSGMM-Signature`, `X-PSSGMM-Timestamp`, `X-PSSGMM-Nonce`, dan `X-Idempotency-Key`.
- Gunakan `POST /admin-integration/notifications/send` untuk menghantar notifikasi bersasar dan `GET /admin-integration/notifications/campaigns` untuk memantau status penghantaran.

## 3. Firebase Spark SDKs (`my.pssgmm.app`, `GMSocial`, Projek `pssgmm`)
- `app/google-services.json` dipasang untuk `my.pssgmm.app` (Google Services Plugin `4.6.0`, Firebase BoM `35.2.0`, Crashlytics Plugin `3.0.8`, Performance Plugin `2.0.2`).
- App Check menggunakan `DebugAppCheckProviderFactory` dalam binaan debug dan `PlayIntegrityAppCheckProviderFactory` dalam binaan release.
- Jangan naik taraf ke pelan Firebase Blaze tanpa kelulusan; kesemua SDK yang digunakan beroperasi pada peringkat percuma Firebase Spark.
