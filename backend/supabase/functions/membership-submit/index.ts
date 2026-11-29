// PSSGMM Authenticated Member Application Submission Edge Function
// Validates JWT, enforces idempotency key, and creates pending application for Environment B review.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
import { verifyAppCheckHeader } from "../_shared/app_check.ts";

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") {
    return Response.json({ error: "Method not allowed" }, { status: 405 });
  }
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
  if (authErr || !user) {
    return Response.json({ error: "Unauthorized" }, { status: 401 });
  }

  const body = await req.json();
  if (!body.consent_accepted || !body.terms_accepted || !body.idempotency_key) {
    return Response.json({ error: "Consent, terms acceptance, and idempotency_key are required" }, { status: 400 });
  }

  const adminClient = createClient(supabaseUrl, serviceRoleKey);

  // Resolve branch and category safely
  const { data: cat } = await adminClient
    .from("membership_categories")
    .select("id")
    .ilike("label_ms", `%${body.category_name ?? "Biasa"}%`)
    .limit(1)
    .maybeSingle();

  const { data: branch } = await adminClient
    .from("branches")
    .select("id")
    .ilike("name", `%${body.branch_name ?? "Bangi"}%`)
    .limit(1)
    .maybeSingle();

  if (!cat || !branch) {
    return Response.json({ error: "Selected branch or membership category not found" }, { status: 400 });
  }

  await adminClient.from("profiles").upsert({
    id: user.id,
    full_name: String(body.full_name ?? "").trim(),
    email: user.email ?? String(body.email ?? "").trim(),
    phone: String(body.phone ?? "").trim()
  });

  const appRef = `APP-${new Date().getFullYear()}-${crypto.randomUUID().slice(0, 8).toUpperCase()}`;
  const { data: created, error: insertErr } = await adminClient
    .from("membership_applications")
    .insert({
      user_id: user.id,
      category_id: cat.id,
      branch_id: branch.id,
      application_ref: appRef,
      status: "pending",
      consent_accepted: true,
      terms_accepted: true,
      idempotency_key: body.idempotency_key
    })
    .select()
    .single();

  if (insertErr) {
    return Response.json({ error: insertErr.message }, { status: 409 });
  }

  return Response.json({
    application_id: created.id,
    application_ref: created.application_ref,
    status: created.status
  });
});
