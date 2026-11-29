# PSSGMM (`GMSocial`) — Platform Digital Rasmi Institusi & Komuniti (Seni Bina Supabase-First + Firebase Spark SDKs)

Aplikasi Android asli (`my.pssgmm.app`, nama panggilan `GMSocial`, Kotlin + Jetpack Compose + Material Design 3) bagi **Persatuan Seni Silat Gayong Ma'arifat Malaysia (PSSGMM)** menggunakan seni bina **Supabase-first** sebagai backend berwibawa untuk pengesahan, pangkalan data, Realtime dan Storage, bersama **Firebase Android SDK** (`BoM 35.2.0`, projek `pssgmm`) bagi notifikasi tolak FCM, App Check, Remote Config, Analytics, Crashlytics dan Performance Monitoring.

## Seni Bina & Persekitaran

```mermaid
flowchart LR
    APK[GMSocial Android App — my.pssgmm.app<br/>Kotlin + Compose + Room + Media3 + WebRTC + Firebase BoM 35.2.0] -->|HTTPS + JWT + Anon Key + X-Firebase-AppCheck| ENV_A[Persekitaran A: Supabase Free<br/>Auth / PostgreSQL + RLS / Realtime / Storage / Edge Functions]
    ENV_A -->|Realtime Channels + Presence + WebRTC Signalling| APK
    ENV_A -->|Edge Function: turn-credentials| CFTURN[Cloudflare TURN Pilihan<br/>Fallback STUN Jika Belum Dikonfigurasi]
    LARAVEL[Persekitaran B: Pentadbir Web Laravel<br/>Akaun Supabase Bebas] -->|HMAC-SHA256 + Timestamp + Nonce| ADMIN_API[Edge Function: admin-integration]
    ADMIN_API --> ENV_A
    FCM[Firebase Spark: FCM HTTP v1 / App Check / Remote Config / Analytics / Crashlytics / Perf] -->|PssgmmFcmService & SDKs| APK
    ENV_A -->|Edge Function: fcm-dispatch| FCM
```

## Konfigurasi Secrets (AI Studio)

Jangan sesekali meletakkan kunci peribadi (`SUPABASE_SERVICE_ROLE_KEY`, `PSSGMM_ADMIN_HMAC_SECRET`, `CF_TURN_API_TOKEN`, atau `FCM_SERVICE_ACCOUNT_JSON`) di dalam kod sumber atau APK.

Pemboleh ubah pelanggan awam dalam `.env.example` / panel **Secrets AI Studio**:
- `SUPABASE_URL` *(diset kepada URL projek Supabase Persekitaran A)*
- `SUPABASE_ANON_KEY` *(wajib untuk sambungan langsung)* — Kunci awam `anon` Supabase Persekitaran A
- `CF_API_GATEWAY_URL` *(pilihan; tidak diperlukan semasa pembangunan)* — Proksi Gerbang API Cloudflare apabila dilancarkan kelak
- `TURN_API_BASE_URL` *(pilihan; tidak diperlukan semasa pembangunan)* — Titik akhir TURN tersuai (lalai kepada Edge Function `turn-credentials` dengan fallback STUN)

## Nota Dasar Pembangunan Semasa

- **MFA Dinyahdayakan Sementara:** Pengesahan TOTP 2FA dinyahdayakan sementara (`AppConfig.IS_MFA_TEMPORARILY_DISABLED = true`) sehingga aplikasi pengesah rasmi tersedia.
- **Migrasi Rekod Laravel Sedia Ada:** Jadual `legacy_laravel_migrations` dan titik akhir `POST /admin-integration/members/migrate-laravel` memelihara ID ahli Laravel, nombor keahlian, dan keserasian kata laluan semasa penghijrahan.
- **Peringkat Percuma RM0:** Mengutamakan Supabase Free, Firebase Spark (FCM, Analytics, Crashlytics, Performance, Remote Config, App Check), dan Cloudflare Free tanpa mengaktifkan perkhidmatan berbayar.

## Dokumentasi Teknikal

- `documentation/ARCHITECTURE.md` — Seni bina Supabase-first, pengasingan Persekitaran A & B, Firebase Spark SDKs, Media3, FCM dan WebRTC
- `documentation/DATABASE_SCHEMA.md` — Skema PostgreSQL (`001`, `002`, `003`), migrasi Laravel dan storan Storage
- `documentation/SECURITY_ARCHITECTURE.md` — RLS semua jadual & Storage, App Check, Keystore AES-256-GCM, dan pengesahan HMAC
- `documentation/OPENAPI.yaml` — Kontrak API Pengurusan antara Pentadbir Laravel (Persekitaran B) <-> Persekitaran A (termasuk notifikasi bersasar & analitik)
- `documentation/DEPLOYMENT_GUIDE.md` — Panduan pemasangan Supabase Edge Functions, RLS, Secrets dan FCM HTTP v1
- `documentation/IMPLEMENTATION_STATUS.md` — Status pelaksanaan dan mod fallback pembangunan
- `documentation/TEST_REPORT.md` — Keputusan ujian unit, ujian penghantaran HTTP tempatan dan ujian penghantaran FCM HTTP v1
