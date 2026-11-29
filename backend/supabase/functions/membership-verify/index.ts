// PSSGMM Opaque QR Membership Verification Edge Function
// Accepts opaque verification token (`ref`) and returns masked non-PII membership validity status.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

function maskName(fullName: string): string {
  const parts = fullName.trim().split(/\s+/);
  return parts.map((p) => (p.length <= 2 ? p : `${p.slice(0, 2)}${"*".repeat(Math.min(4, p.length - 2))}`)).join(" ");
}

Deno.serve(async (req: Request) => {
  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!supabaseUrl || !serviceRoleKey) {
    return Response.json({ error: "Supabase secrets not configured" }, { status: 503 });
  }

  const url = new URL(req.url);
  const opaqueRef = url.searchParams.get("ref")?.trim() ?? "";
  if (!opaqueRef || !/^[A-Za-z0-9_-]{8,128}$/.test(opaqueRef)) {
    return Response.json({ valid: false, status: "invalid_reference" }, { status: 400 });
  }

  const supabase = createClient(supabaseUrl, serviceRoleKey);
  const { data: card, error } = await supabase
    .from("membership_cards")
    .select("revoked_at, memberships(membership_number, status, valid_until, branches(name), profiles(full_name))")
    .eq("opaque_verification_token", opaqueRef)
    .maybeSingle();

  if (error || !card || !card.memberships) {
    return Response.json({ valid: false, status: "not_found" }, { status: 404 });
  }

  const m = Array.isArray(card.memberships) ? card.memberships[0] : card.memberships;
  const isExpired = new Date(m.valid_until).getTime() <= Date.now();
  const valid = !card.revoked_at && m.status === "approved" && !isExpired;
  const profileObj = Array.isArray(m.profiles) ? m.profiles[0] : m.profiles;
  const branchObj = Array.isArray(m.branches) ? m.branches[0] : m.branches;

  return Response.json({
    valid,
    status: card.revoked_at ? "revoked" : isExpired ? "expired" : m.status,
    membership_number: m.membership_number,
    masked_name: profileObj?.full_name ? maskName(profileObj.full_name) : "Ahli PSSGMM",
    branch_name: branchObj?.name ?? "PSSGMM",
    valid_until: m.valid_until
  });
});
