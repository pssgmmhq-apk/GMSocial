// PSSGMM Environment A <-> Environment B (Laravel Admin Web) Management API Edge Function
// Preserves complete account separation: Environment B (Admin Laravel + Admin Supabase Account)
// communicates exclusively over HMAC-SHA256 + timestamp (+-300s) + cryptographic nonce replay protection.
// Secrets (`PSSGMM_ADMIN_HMAC_SECRET`, `SUPABASE_SERVICE_ROLE_KEY`) live only in Supabase Secrets.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const encoder = new TextEncoder();

async function verifyHmacSha256(secret: string, message: string, providedHex: string): Promise<boolean> {
  const key = await crypto.subtle.importKey(
    "raw",
    encoder.encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const sigBuffer = await crypto.subtle.sign("HMAC", key, encoder.encode(message));
  const expectedHex = Array.from(new Uint8Array(sigBuffer))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
  if (expectedHex.length !== providedHex.length) return false;
  let diff = 0;
  for (let i = 0; i < expectedHex.length; i++) {
    diff |= expectedHex.charCodeAt(i) ^ providedHex.charCodeAt(i);
  }
  return diff === 0;
}

function generateOpaqueToken(): string {
  const bytes = new Uint8Array(24);
  crypto.getRandomValues(bytes);
  return "pssgmm_" + Array.from(bytes).map((b) => b.toString(16).padStart(2, "0")).join("");
}

Deno.serve(async (req: Request) => {
  const correlationId = crypto.randomUUID();
  const signature = req.headers.get("X-PSSGMM-Signature") ?? "";
  const timestampStr = req.headers.get("X-PSSGMM-Timestamp") ?? "";
  const nonce = req.headers.get("X-PSSGMM-Nonce") ?? "";
  const idempotencyKey = req.headers.get("X-Idempotency-Key") ?? nonce;
  const adminRef = req.headers.get("X-PSSGMM-Admin-Ref") ?? "laravel_admin_env_b";

  const signingSecret = Deno.env.get("PSSGMM_ADMIN_HMAC_SECRET");
  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");

  if (!signingSecret || !supabaseUrl || !serviceRoleKey) {
    return Response.json({ error: "Server integration secrets not configured", correlationId }, { status: 503 });
  }

  const ts = Number(timestampStr);
  const nowSec = Math.floor(Date.now() / 1000);
  if (!Number.isFinite(ts) || Math.abs(nowSec - ts) > 300) {
    return Response.json({ error: "Timestamp outside allowed 300s drift window", correlationId }, { status: 401 });
  }
  if (!nonce || nonce.length < 16) {
    return Response.json({ error: "Missing or weak cryptographic nonce", correlationId }, { status: 401 });
  }

  const rawBody = await req.text();
  const url = new URL(req.url);
  const canonicalMessage = `${req.method}\n${url.pathname}\n${timestampStr}\n${nonce}\n${rawBody}`;

  const isValidSig = await verifyHmacSha256(signingSecret, canonicalMessage, signature.toLowerCase());
  if (!isValidSig) {
    return Response.json({ error: "Invalid HMAC signature", correlationId }, { status: 401 });
  }

  const supabase = createClient(supabaseUrl, serviceRoleKey);

  // Replay protection
  const { error: replayError } = await supabase
    .from("idempotency_records")
    .insert({ nonce_key: idempotencyKey, endpoint: url.pathname });
  if (replayError) {
    return Response.json({ error: "Replay or duplicate idempotency key rejected", correlationId }, { status: 409 });
  }

  await supabase.from("security_audit_events").insert({
    actor_type: "admin_environment_b",
    actor_ref: adminRef,
    action: `${req.method}:${url.pathname}`,
    correlation_id: correlationId,
    metadata: { nonce }
  });

  const subPath = url.pathname.replace(/^.*\/admin-integration/, "") || "/";
  const body = rawBody.trim().length > 0 ? JSON.parse(rawBody) : {};

  // Health & Quota Telemetry
  if (req.method === "GET" && subPath === "/health") {
    return Response.json({ status: "ok", environment: "A", mfaTemporarilyDisabled: true, correlationId });
  }

  if (req.method === "GET" && subPath === "/usage") {
    const [{ count: memberCount }, { count: appCount }, { count: msgCount }] = await Promise.all([
      supabase.from("memberships").select("*", { count: "exact", head: true }),
      supabase.from("membership_applications").select("*", { count: "exact", head: true }),
      supabase.from("messages").select("*", { count: "exact", head: true })
    ]);
    return Response.json({
      correlationId,
      environment: "A",
      counts: { memberships: memberCount ?? 0, applications: appCount ?? 0, messages: msgCount ?? 0 }
    });
  }

  // List members & pending applications for Laravel Admin dashboard
  if (req.method === "GET" && subPath === "/members") {
    const statusFilter = url.searchParams.get("status");
    let query = supabase
      .from("memberships")
      .select("id, user_id, membership_number, status, issued_at, valid_until, legacy_laravel_member_id, profiles(full_name, email, phone)")
      .order("issued_at", { ascending: false })
      .limit(100);
    if (statusFilter) query = query.eq("status", statusFilter);
    const { data, error } = await query;
    if (error) return Response.json({ error: error.message, correlationId }, { status: 500 });
    return Response.json({ members: data ?? [], correlationId });
  }

  // Approve membership application -> creates membership + opaque QR card token
  const approveMatch = subPath.match(/^\/membership-applications\/([0-9a-fA-F-]+)\/approve$/);
  if (req.method === "POST" && approveMatch) {
    const appId = approveMatch[1];
    const { data: appRow, error: fetchErr } = await supabase
      .from("membership_applications")
      .select("*")
      .eq("id", appId)
      .single();
    if (fetchErr || !appRow) {
      return Response.json({ error: "Application not found", correlationId }, { status: 404 });
    }

    const membershipNumber = body.membership_number ?? `PSG-${new Date().getFullYear()}-${String(Math.floor(1000 + Math.random() * 9000))}`;
    const validUntil = body.valid_until ?? new Date(Date.now() + 365 * 24 * 3600 * 1000).toISOString();

    await supabase
      .from("membership_applications")
      .update({ status: "approved", reviewed_at: new Date().toISOString() })
      .eq("id", appId);

    const { data: membershipRow, error: memErr } = await supabase
      .from("memberships")
      .upsert(
        {
          user_id: appRow.user_id,
          membership_number: membershipNumber,
          category_id: appRow.category_id,
          branch_id: appRow.branch_id,
          status: "approved",
          valid_until: validUntil
        },
        { onConflict: "user_id" }
      )
      .select()
      .single();
    if (memErr || !membershipRow) {
      return Response.json({ error: memErr?.message ?? "Failed to create membership", correlationId }, { status: 500 });
    }

    const opaqueToken = generateOpaqueToken();
    await supabase.from("membership_cards").upsert(
      {
        membership_id: membershipRow.id,
        opaque_verification_token: opaqueToken,
        revoked_at: null,
        last_rotated_at: new Date().toISOString()
      },
      { onConflict: "membership_id" }
    );

    await supabase.from("membership_status_history").insert({
      membership_id: membershipRow.id,
      application_id: appId,
      previous_status: appRow.status,
      new_status: "approved",
      changed_by_admin_ref: adminRef,
      reason: body.reason ?? "Approved by Environment B Admin"
    });

    return Response.json({
      status: "approved",
      membership_id: membershipRow.id,
      membership_number: membershipNumber,
      opaque_verification_token: opaqueToken,
      correlationId
    });
  }

  // Reject or request correction on application
  const rejectOrCorrectMatch = subPath.match(/^\/membership-applications\/([0-9a-fA-F-]+)\/(reject|request-correction)$/);
  if (req.method === "POST" && rejectOrCorrectMatch) {
    const appId = rejectOrCorrectMatch[1];
    const action = rejectOrCorrectMatch[2];
    const targetStatus = action === "reject" ? "rejected" : "correction_required";
    const { error } = await supabase
      .from("membership_applications")
      .update({
        status: targetStatus,
        correction_notes: body.reason ?? null,
        reviewed_at: new Date().toISOString()
      })
      .eq("id", appId);
    if (error) return Response.json({ error: error.message, correlationId }, { status: 500 });
    await supabase.from("membership_status_history").insert({
      application_id: appId,
      new_status: targetStatus,
      changed_by_admin_ref: adminRef,
      reason: body.reason ?? null
    });
    return Response.json({ status: targetStatus, application_id: appId, correlationId });
  }

  // Suspend / reinstate / expire member and optionally revoke QR card
  const memberStatusMatch = subPath.match(/^\/members\/([0-9a-fA-F-]+)\/status$/);
  if (req.method === "POST" && memberStatusMatch) {
    const memberId = memberStatusMatch[1];
    const newStatus = body.status;
    if (!["approved", "suspended", "expired"].includes(newStatus)) {
      return Response.json({ error: "Invalid membership status", correlationId }, { status: 400 });
    }
    const { error } = await supabase
      .from("memberships")
      .update({ status: newStatus })
      .eq("id", memberId);
    if (error) return Response.json({ error: error.message, correlationId }, { status: 500 });

    if (newStatus === "suspended" || newStatus === "expired") {
      await supabase
        .from("membership_cards")
        .update({ revoked_at: new Date().toISOString() })
        .eq("membership_id", memberId);
    }
    await supabase.from("membership_status_history").insert({
      membership_id: memberId,
      new_status: newStatus,
      changed_by_admin_ref: adminRef,
      reason: body.reason ?? null
    });
    return Response.json({ status: newStatus, membership_id: memberId, correlationId });
  }

  // Preserve existing Laravel membership records & password hash bridge during migration
  if (req.method === "POST" && subPath === "/members/migrate-laravel") {
    const records = Array.isArray(body.records) ? body.records : [];
    const results: Array<Record<string, unknown>> = [];
    for (const rec of records) {
      const { error } = await supabase.from("legacy_laravel_migrations").upsert(
        {
          legacy_user_id: String(rec.legacy_user_id),
          legacy_membership_number: rec.legacy_membership_number ?? null,
          email: String(rec.email).toLowerCase(),
          legacy_password_hash: rec.legacy_password_hash ?? null,
          legacy_status: rec.legacy_status ?? "approved",
          payload: rec.payload ?? {}
        },
        { onConflict: "legacy_user_id" }
      );
      results.push({
        legacy_user_id: rec.legacy_user_id,
        status: error ? "error" : "preserved",
        error: error?.message
      });
    }
    return Response.json({ migrated: results.length, results, correlationId });
  }

  // Admin Announcements, Events, Products, Library publishing
  if (req.method === "POST" && subPath === "/announcements") {
    const { data, error } = await supabase.from("community_posts").insert({
      author_id: body.author_id,
      visibility: "admin_announcement",
      title: body.title,
      body: body.body,
      is_pinned: Boolean(body.is_pinned)
    }).select().single();
    if (error) return Response.json({ error: error.message, correlationId }, { status: 400 });
    return Response.json({ announcement: data, correlationId });
  }

  if (req.method === "POST" && subPath === "/events") {
    const { data, error } = await supabase.from("events").upsert(body).select().single();
    if (error) return Response.json({ error: error.message, correlationId }, { status: 400 });
    return Response.json({ event: data, correlationId });
  }

  if (req.method === "POST" && subPath === "/products") {
    const { data, error } = await supabase.from("products").upsert(body).select().single();
    if (error) return Response.json({ error: error.message, correlationId }, { status: 400 });
    return Response.json({ product: data, correlationId });
  }

  const orderStatusMatch = subPath.match(/^\/orders\/([0-9a-fA-F-]+)\/status$/);
  if (req.method === "POST" && orderStatusMatch) {
    const { error } = await supabase
      .from("orders")
      .update({ status: body.status })
      .eq("id", orderStatusMatch[1]);
    if (error) return Response.json({ error: error.message, correlationId }, { status: 400 });
    return Response.json({ order_id: orderStatusMatch[1], status: body.status, correlationId });
  }

  if (req.method === "POST" && subPath === "/library/books") {
    const { data, error } = await supabase.from("books").upsert(body).select().single();
    if (error) return Response.json({ error: error.message, correlationId }, { status: 400 });
    return Response.json({ book: data, correlationId });
  }

  if (req.method === "POST" && subPath === "/audiobooks") {
    const { data, error } = await supabase.from("audiobooks").upsert(body).select().single();
    if (error) return Response.json({ error: error.message, correlationId }, { status: 400 });
    return Response.json({ audiobook: data, correlationId });
  }

  // Targeted Admin Notification Dispatch & Scheduling (Environment B -> Environment A -> FCM HTTP v1)
  if (req.method === "POST" && subPath === "/notifications/send") {
    const targetScope = String(body.target_scope ?? "all_members");
    const targetFilter = (body.target_filter && typeof body.target_filter === "object") ? body.target_filter : {};
    const category = String(body.category ?? "official_announcement");
    const title = String(body.title ?? "").trim();
    const messageBody = String(body.body ?? "").trim();
    const deepLink = body.deep_link ? String(body.deep_link) : null;
    const scheduledFor = body.scheduled_for ? String(body.scheduled_for) : null;

    if (!title || !messageBody) {
      return Response.json({ error: "title and body are required", correlationId }, { status: 400 });
    }

    let targetUserIds: string[] = [];
    if (targetScope === "individual" && Array.isArray(targetFilter.user_ids)) {
      targetUserIds = targetFilter.user_ids.map(String);
    } else if (targetScope === "branch" && targetFilter.branch_id) {
      const { data } = await supabase
        .from("memberships")
        .select("user_id")
        .eq("branch_id", String(targetFilter.branch_id))
        .eq("status", "approved");
      targetUserIds = (data ?? []).map((r) => String(r.user_id));
    } else if (targetScope === "state" && targetFilter.state_id) {
      const { data } = await supabase
        .from("profiles")
        .select("id")
        .eq("state_id", String(targetFilter.state_id));
      targetUserIds = (data ?? []).map((r) => String(r.id));
    } else if (targetScope === "category" && targetFilter.category_id) {
      const { data } = await supabase
        .from("memberships")
        .select("user_id")
        .eq("category_id", String(targetFilter.category_id))
        .eq("status", "approved");
      targetUserIds = (data ?? []).map((r) => String(r.user_id));
    } else if (targetScope === "event" && targetFilter.event_id) {
      const { data } = await supabase
        .from("event_registrations")
        .select("user_id")
        .eq("event_id", String(targetFilter.event_id))
        .eq("status", "confirmed");
      targetUserIds = (data ?? []).map((r) => String(r.user_id));
    } else if (targetScope === "pending_applications") {
      const { data } = await supabase
        .from("membership_applications")
        .select("user_id")
        .in("status", ["pending", "correction_required"]);
      targetUserIds = (data ?? []).map((r) => String(r.user_id));
    } else if (targetScope === "expiring_members") {
      const soonIso = new Date(Date.now() + 30 * 24 * 3600 * 1000).toISOString();
      const { data } = await supabase
        .from("memberships")
        .select("user_id")
        .eq("status", "approved")
        .lte("valid_until", soonIso);
      targetUserIds = (data ?? []).map((r) => String(r.user_id));
    } else {
      const { data } = await supabase.from("profiles").select("id").eq("is_suspended", false);
      targetUserIds = (data ?? []).map((r) => String(r.id));
    }

    targetUserIds = Array.from(new Set(targetUserIds));
    const isFutureSchedule = scheduledFor !== null && new Date(scheduledFor).getTime() > Date.now();

    const { data: campaign, error: campErr } = await supabase
      .from("notification_campaigns")
      .insert({
        created_by_admin_ref: adminRef,
        target_scope: targetScope,
        target_filter: targetFilter,
        category,
        title,
        body: messageBody,
        deep_link: deepLink,
        scheduled_for: scheduledFor,
        status: isFutureSchedule ? "scheduled" : "pending",
        target_user_count: targetUserIds.length
      })
      .select()
      .single();

    if (campErr || !campaign) {
      return Response.json({ error: campErr?.message ?? "Failed to record notification campaign", correlationId }, { status: 400 });
    }

    if (isFutureSchedule || targetUserIds.length === 0) {
      if (!isFutureSchedule && targetUserIds.length === 0) {
        await supabase.from("notification_campaigns").update({ status: "dispatched" }).eq("id", campaign.id);
      }
      return Response.json({
        campaign_id: campaign.id,
        status: isFutureSchedule ? "scheduled" : "no_matching_recipients",
        target_user_count: targetUserIds.length,
        correlationId
      });
    }

    const dispatchResp = await fetch(`${supabaseUrl}/functions/v1/fcm-dispatch`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "X-PSSGMM-Internal-Key": signingSecret
      },
      body: JSON.stringify({
        user_ids: targetUserIds,
        category,
        title,
        body: messageBody,
        deep_link: deepLink,
        campaign_id: campaign.id
      })
    });
    const dispatchJson = await dispatchResp.json();
    const finalStatus = dispatchJson.delivery_status === "deferred_no_credentials"
      ? "deferred_no_credentials"
      : dispatchResp.ok
      ? "dispatched"
      : "failed";

    await supabase
      .from("notification_campaigns")
      .update({
        status: finalStatus,
        dispatched_count: dispatchJson.fcm_dispatched ?? 0,
        failed_count: dispatchJson.fcm_failed ?? 0
      })
      .eq("id", campaign.id);

    return Response.json({
      campaign_id: campaign.id,
      status: finalStatus,
      dispatch_result: dispatchJson,
      correlationId
    });
  }

  if (req.method === "GET" && subPath === "/notifications/campaigns") {
    const { data, error } = await supabase
      .from("notification_campaigns")
      .select("*")
      .order("created_at", { ascending: false })
      .limit(50);
    if (error) return Response.json({ error: error.message, correlationId }, { status: 500 });
    return Response.json({ campaigns: data ?? [], correlationId });
  }

  if (req.method === "GET" && subPath === "/analytics/summary") {
    const [{ count: activeTokens }, { count: sentNotifs }, { count: failedNotifs }, { count: ordersCount }] = await Promise.all([
      supabase.from("device_tokens").select("*", { count: "exact", head: true }).eq("is_active", true),
      supabase.from("notifications").select("*", { count: "exact", head: true }).eq("delivery_status", "sent"),
      supabase.from("notifications").select("*", { count: "exact", head: true }).eq("delivery_status", "failed"),
      supabase.from("orders").select("*", { count: "exact", head: true })
    ]);
    return Response.json({
      correlationId,
      environment: "A",
      fcm_project_id: "pssgmm",
      summary: {
        active_fcm_devices: activeTokens ?? 0,
        notifications_sent: sentNotifs ?? 0,
        notifications_failed: failedNotifs ?? 0,
        total_orders: ordersCount ?? 0
      }
    });
  }

  return Response.json({ error: `Unsupported admin route: ${subPath}`, correlationId }, { status: 404 });
});
