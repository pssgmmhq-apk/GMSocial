// PSSGMM Privileged Server-Side Firebase Cloud Messaging (FCM HTTP v1) Push Dispatcher
// Reads Google Service Account JSON exclusively from Supabase Edge Secret (`FCM_SERVICE_ACCOUNT_JSON`).
// Targets project `pssgmm` (`https://fcm.googleapis.com/v1/projects/pssgmm/messages:send`),
// checks user preferences, automatically invalidates stale/UNREGISTERED tokens, and records exact delivery status.
// Never fabricates successful push delivery when credentials or active tokens are missing.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const encoder = new TextEncoder();

export function mapCategoryToChannel(category: string): { channelId: string; highPriority: boolean; prefColumn: string | null } {
  switch (category) {
    case "incoming_voice_call":
    case "incoming_video_call":
      return { channelId: "pssgmm_calls", highPriority: true, prefColumn: "calls_enabled" };
    case "missed_call":
      return { channelId: "pssgmm_calls", highPriority: false, prefColumn: "calls_enabled" };
    case "private_message":
    case "group_message":
    case "message":
      return { channelId: "pssgmm_messages", highPriority: true, prefColumn: "messages_enabled" };
    case "membership_approval":
    case "membership_rejection":
    case "membership":
      return { channelId: "pssgmm_membership", highPriority: true, prefColumn: "membership_enabled" };
    case "membership_renewal":
      return { channelId: "pssgmm_membership", highPriority: false, prefColumn: "membership_enabled" };
    case "upcoming_activity":
    case "event_registration":
    case "event":
      return { channelId: "pssgmm_events", highPriority: false, prefColumn: "events_enabled" };
    case "order_status":
    case "payment_verification":
    case "shipping_update":
    case "refund_update":
    case "order":
      return { channelId: "pssgmm_orders", highPriority: false, prefColumn: "orders_payments_enabled" };
    case "merch_promotion":
      return { channelId: "pssgmm_promotions", highPriority: false, prefColumn: "promotions_enabled" };
    case "official_announcement":
    case "community_update":
    case "kitab_publication":
    case "audiobook_release":
    default:
      return { channelId: "pssgmm_announcements", highPriority: false, prefColumn: "announcements_enabled" };
  }
}

function base64Url(bytes: Uint8Array): string {
  return btoa(String.fromCharCode(...bytes))
    .replace(/\+/g, "-")
    .replace(/\//g, "_")
    .replace(/=+$/, "");
}

async function getGoogleAccessToken(sa: { client_email: string; private_key: string }): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const header = base64Url(encoder.encode(JSON.stringify({ alg: "RS256", typ: "JWT" })));
  const claim = base64Url(
    encoder.encode(
      JSON.stringify({
        iss: sa.client_email,
        scope: "https://www.googleapis.com/auth/firebase.messaging",
        aud: Deno.env.get("GOOGLE_OAUTH_TOKEN_URL") ?? "https://oauth2.googleapis.com/token",
        iat: now,
        exp: now + 3600
      })
    )
  );
  const pemBody = sa.private_key
    .replace("-----BEGIN PRIVATE KEY-----", "")
    .replace("-----END PRIVATE KEY-----", "")
    .replace(/\s+/g, "");
  const pkcs8 = Uint8Array.from(atob(pemBody), (c) => c.charCodeAt(0));
  const key = await crypto.subtle.importKey(
    "pkcs8",
    pkcs8,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const sig = new Uint8Array(await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, encoder.encode(`${header}.${claim}`)));
  const assertion = `${header}.${claim}.${base64Url(sig)}`;

  const tokenResp = await fetch(Deno.env.get("GOOGLE_OAUTH_TOKEN_URL") ?? "https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion
    })
  });
  const tokenJson = await tokenResp.json();
  if (!tokenResp.ok || !tokenJson.access_token) {
    throw new Error("Failed to exchange Google OAuth2 token for FCM");
  }
  return tokenJson.access_token;
}

function isPermanentInvalidTokenError(status: number, bodyText: string): boolean {
  if (status === 404 || status === 410) return true;
  const upper = bodyText.toUpperCase();
  return upper.includes("UNREGISTERED") || upper.includes("SENDER_ID_MISMATCH") || upper.includes("INVALID_ARGUMENT");
}

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") return Response.json({ error: "Method not allowed" }, { status: 405 });
  const internalKey = req.headers.get("X-PSSGMM-Internal-Key") ?? "";
  const expectedKey = Deno.env.get("PSSGMM_ADMIN_HMAC_SECRET") ?? "";
  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  const fcmSaRaw = Deno.env.get("FCM_SERVICE_ACCOUNT_JSON");

  if (!expectedKey || internalKey !== expectedKey) {
    return Response.json({ error: "Unauthorized internal dispatch" }, { status: 401 });
  }
  if (!supabaseUrl || !serviceRoleKey) {
    return Response.json({ error: "Supabase server secrets not configured" }, { status: 503 });
  }

  const body = await req.json();
  const userIds: string[] = Array.from(new Set(Array.isArray(body.user_ids) ? body.user_ids.map(String) : []));
  const category = String(body.category ?? "official_announcement");
  const title = String(body.title ?? "PSSGMM");
  const messageBody = String(body.body ?? "").trim();
  const deepLink = body.deep_link ? String(body.deep_link) : null;
  const targetId = body.target_id ? String(body.target_id) : "latest";
  const conversationId = body.conversation_id ? String(body.conversation_id) : null;
  const callerName = body.caller_name ? String(body.caller_name) : null;
  const campaignId = body.campaign_id ? String(body.campaign_id) : null;

  if (userIds.length === 0 || !messageBody) {
    return Response.json({ error: "user_ids and body are required" }, { status: 400 });
  }

  const meta = mapCategoryToChannel(category);
  const supabase = createClient(supabaseUrl, serviceRoleKey);

  // Load user preferences to respect user opt-outs (except critical calls if default)
  const { data: prefsRows } = await supabase
    .from("notification_preferences")
    .select("*")
    .in("user_id", userIds);

  const prefsMap = new Map<string, Record<string, unknown>>();
  for (const row of prefsRows ?? []) {
    prefsMap.set(String(row.user_id), row);
  }

  const eligibleUserIds: string[] = [];
  const skippedUserIds: string[] = [];
  for (const uid of userIds) {
    const p = prefsMap.get(uid);
    const enabled = p && meta.prefColumn && p[meta.prefColumn] !== undefined ? Boolean(p[meta.prefColumn]) : true;
    if (enabled) {
      eligibleUserIds.push(uid);
    } else {
      skippedUserIds.push(uid);
    }
  }

  const initialStatus = !fcmSaRaw ? "deferred_no_credentials" : "queued";
  const inboxInserts = userIds.map((uid) => ({
    user_id: uid,
    category,
    channel_id: meta.channelId,
    title,
    body: messageBody,
    deep_link: deepLink,
    campaign_id: campaignId,
    delivery_status: skippedUserIds.includes(uid) ? "skipped_by_preference" : initialStatus
  }));

  const { data: insertedNotifs } = await supabase
    .from("notifications")
    .insert(inboxInserts)
    .select("id, user_id");

  if (!fcmSaRaw) {
    return Response.json({
      stored_inbox: userIds.length,
      eligible_users: eligibleUserIds.length,
      skipped_by_preference: skippedUserIds.length,
      fcm_dispatched: 0,
      tokens_cleaned_up: 0,
      delivery_status: "deferred_no_credentials",
      detail: "FCM_SERVICE_ACCOUNT_JSON not configured; notifications queued in Supabase inbox without fabricated push success."
    });
  }

  if (eligibleUserIds.length === 0) {
    return Response.json({
      stored_inbox: userIds.length,
      eligible_users: 0,
      skipped_by_preference: skippedUserIds.length,
      fcm_dispatched: 0,
      tokens_cleaned_up: 0,
      delivery_status: "skipped_by_preference"
    });
  }

  const sa = JSON.parse(fcmSaRaw);
  const projectId = Deno.env.get("FCM_PROJECT_ID") || sa.project_id || "pssgmm";
  const accessToken = await getGoogleAccessToken(sa);

  const { data: tokens } = await supabase
    .from("device_tokens")
    .select("id, user_id, fcm_token")
    .eq("is_active", true)
    .in("user_id", eligibleUserIds);

  const notifByUser = new Map<string, string>();
  for (const n of insertedNotifs ?? []) {
    notifByUser.set(String(n.user_id), String(n.id));
  }

  let sent = 0;
  let failed = 0;
  let cleanedUp = 0;
  const endpointUrl =
    Deno.env.get("FCM_ENDPOINT_OVERRIDE") ??
    `https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`;

  for (const row of tokens ?? []) {
    const notifId = notifByUser.get(String(row.user_id)) ?? crypto.randomUUID();
    const userPrefs = prefsMap.get(String(row.user_id));
    const hidePreview = userPrefs?.hide_lockscreen_preview !== false;
    const fcmPayload = {
      message: {
        token: row.fcm_token,
        data: {
          notification_id: notifId,
          category,
          title,
          body: messageBody,
          target_id: targetId,
          ...(deepLink ? { deep_link: deepLink } : {}),
          ...(conversationId ? { conversation_id: conversationId } : {}),
          ...(callerName ? { caller_name: callerName } : {})
        },
        android: {
          priority: meta.highPriority ? "HIGH" : "NORMAL",
          ttl: meta.highPriority ? "60s" : "86400s",
          notification: meta.channelId === "pssgmm_calls"
            ? undefined
            : {
                channel_id: meta.channelId,
                title,
                body: hidePreview && meta.highPriority ? "Pemberitahuan baharu diterima." : messageBody,
                notification_count: 1
              }
        }
      }
    };

    const resp = await fetch(endpointUrl, {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${accessToken}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify(fcmPayload)
    });

    const respText = await resp.text();
    if (resp.ok) {
      sent++;
      const parsed = (() => {
        try {
          return JSON.parse(respText);
        } catch {
          return {};
        }
      })();
      await supabase
        .from("notifications")
        .update({
          delivery_status: "sent",
          fcm_message_id: parsed?.name ?? null
        })
        .eq("id", notifId);
    } else {
      failed++;
      if (isPermanentInvalidTokenError(resp.status, respText)) {
        cleanedUp++;
        await supabase
          .from("device_tokens")
          .update({
            is_active: false,
            invalidated_reason: `fcm_${resp.status}_unregistered`,
            updated_at: new Date().toISOString()
          })
          .eq("id", row.id);
      }
      await supabase
        .from("notifications")
        .update({
          delivery_status: "failed",
          retry_count: 1,
          next_retry_at: new Date(Date.now() + 5 * 60 * 1000).toISOString(),
          error_detail: respText.slice(0, 300)
        })
        .eq("id", notifId);
    }
  }

  return Response.json({
    project_id: projectId,
    stored_inbox: userIds.length,
    eligible_users: eligibleUserIds.length,
    skipped_by_preference: skippedUserIds.length,
    fcm_dispatched: sent,
    fcm_failed: failed,
    tokens_cleaned_up: cleanedUp,
    delivery_status: sent > 0 ? "sent" : (failed > 0 ? "failed" : "queued_no_active_devices")
  });
});
