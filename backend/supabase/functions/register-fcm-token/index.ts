// PSSGMM Authenticated FCM Device Token Registration, Rotation & Deactivation Edge Function

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
import { verifyAppCheckHeader } from "../_shared/app_check.ts";

Deno.serve(async (req: Request) => {
  if (req.method !== "POST" && req.method !== "DELETE") {
    return Response.json({ error: "Method not allowed" }, { status: 405 });
  }

  const appCheck = verifyAppCheckHeader(req);
  if (!appCheck.ok) {
    return Response.json({ error: appCheck.result.reason }, { status: appCheck.status ?? 401 });
  }

  const authHeader = req.headers.get("Authorization");
  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY");

  if (!supabaseUrl || !anonKey) {
    return Response.json({ error: "Supabase secrets not configured" }, { status: 503 });
  }

  const supabase = createClient(supabaseUrl, anonKey, {
    global: { headers: { Authorization: authHeader ?? "" } }
  });
  const { data: { user }, error: authErr } = await supabase.auth.getUser();
  if (authErr || !user) return Response.json({ error: "Unauthorized" }, { status: 401 });

  const body = await req.json();
  const fcmToken = String(body.fcm_token ?? "").trim();
  if (fcmToken.length < 20) {
    return Response.json({ error: "Invalid FCM device token" }, { status: 400 });
  }

  if (req.method === "DELETE") {
    const { error: delErr } = await supabase
      .from("device_tokens")
      .update({
        is_active: false,
        invalidated_reason: "user_logout_or_revoked",
        updated_at: new Date().toISOString()
      })
      .eq("user_id", user.id)
      .eq("fcm_token", fcmToken);

    if (delErr) return Response.json({ error: delErr.message }, { status: 400 });
    return Response.json({ deactivated: true, user_id: user.id });
  }

  const previousToken = String(body.previous_token ?? "").trim();
  const installationId = String(body.installation_id ?? "").trim() || null;
  const packageName = String(body.package_name ?? "my.pssgmm.app").trim();
  const appNickname = String(body.app_nickname ?? "GMSocial").trim();
  const fcmProjectId = String(body.fcm_project_id ?? "pssgmm").trim();
  const nowIso = new Date().toISOString();

  if (previousToken && previousToken !== fcmToken) {
    await supabase
      .from("device_tokens")
      .update({
        is_active: false,
        invalidated_reason: "token_rotated",
        updated_at: nowIso
      })
      .eq("user_id", user.id)
      .eq("fcm_token", previousToken);
  }

  const { error: upsertErr } = await supabase.from("device_tokens").upsert(
    {
      user_id: user.id,
      fcm_token: fcmToken,
      installation_id: installationId,
      platform: "android",
      package_name: packageName,
      app_nickname: appNickname,
      fcm_project_id: fcmProjectId,
      is_active: true,
      invalidated_reason: null,
      last_seen_at: nowIso,
      updated_at: nowIso
    },
    { onConflict: "fcm_token" }
  );

  if (upsertErr) return Response.json({ error: upsertErr.message }, { status: 400 });
  return Response.json({
    registered: true,
    rotated: Boolean(previousToken && previousToken !== fcmToken),
    user_id: user.id,
    app_check: appCheck.result
  });
});
