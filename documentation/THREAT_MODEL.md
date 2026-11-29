# Model Ancaman & Penilaian Risiko PSSGMM

| Komponen / Aliran | Ancaman Utama | Kawalan Mitigasi | Status |
|---|---|---|---|
| Pengesahan & Sesi APK | Pengekstrakan token daripada peranti | `KeystoreSessionVault` (AES-256-GCM), tiada pengelogan token/OTP, trafik HTTPS sahaja | Dilaksanakan |
| Akses Data Ahli & Cawangan | Akses silang ahli / cawangan tanpa izin | RLS tolak-secara-lalai (`002_rls_policies.sql`), semakan `is_approved_member()` | Skrip SQL Sedia |
| Integrasi Pentadbiran (Env B -> A) | Pemalsuan atau ulangan permintaan admin | Tandatangan HMAC-SHA256, tetingkap masa ±300s, *nonce* dalam `idempotency_records` | Edge Function Sedia |
| Kad Keahlian QR | Kebocoran data sensitif NRIC/telefon dalam QR | QR hanya membawa rujukan kriptografi terhad (`pssgmm://verify?ref=...`) | Dilaksanakan |
| Pautan Dalam (*Deep Links*) | Suntikan skim/hos berniat jahat | `DeepLinkValidator` mengehadkan skema `pssgmm`/`https`, hos dan aksara token | Dilaksanakan |
