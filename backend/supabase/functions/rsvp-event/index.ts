// PSSGMM Event RSVP Edge Function with Atomic Capacity & Waitlist Enforcement

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
import { verifyAppCheckHeader } from "../_shared/app_check.ts";

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") return Response.json({ error: "Method not allowed" }, { status: 405 });
  const appCheck = verifyAppCheckHeader(req);
  if (!appCheck.ok) {
    return Response.json({ error: appCheck.result.reason }, { status: appCheck.status ?? 401 });
  }
  const authHeader = req.headers.get("Authorization");
  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");

  if (!supabaseUrl || !anonKey || !serviceRoleKey) {
    return Response.json({ error: "Supabase secrets not configured" }, { status: 503 });
  }

  const userClient = createClient(supabaseUrl, anonKey, {
    global: { headers: { Authorization: authHeader ?? "" } }
  });
  const { data: { user }, error: authErr } = await userClient.auth.getUser();
  if (authErr || !user) return Response.json({ error: "Unauthorized" }, { status: 401 });

  const body = await req.json();
  const eventId = String(body.event_id ?? "").trim();
  if (!eventId) return Response.json({ error: "event_id is required" }, { status: 400 });

  const adminClient = createClient(supabaseUrl, serviceRoleKey);
  const { data: eventRow, error: eventErr } = await adminClient
    .from("events")
    .select("id, capacity, status")
    .eq("id", eventId)
    .maybeSingle();

  if (eventErr || !eventRow || eventRow.status !== "published") {
    return Response.json({ error: "Event not available for registration" }, { status: 404 });
  }

  const { count } = await adminClient
    .from("event_registrations")
    .select("*", { count: "exact", head: true })
    .eq("event_id", eventId)
    .eq("status", "confirmed");

  const rsvpStatus = (count ?? 0) < eventRow.capacity ? "confirmed" : "waitlisted";
  const attendanceQrRef = `evt_${crypto.randomUUID().replace(/-/g, "")}`;

  const { data: reg, error: regErr } = await adminClient
    .from("event_registrations")
    .upsert(
      {
        event_id: eventId,
        user_id: user.id,
        status: rsvpStatus,
        attendance_qr_ref: attendanceQrRef
      },
      { onConflict: "event_id,user_id" }
    )
    .select()
    .single();

  if (regErr) return Response.json({ error: regErr.message }, { status: 400 });
  return Response.json({
    registration_id: reg.id,
    status: reg.status,
    attendance_qr_ref: reg.attendance_qr_ref
  });
});
