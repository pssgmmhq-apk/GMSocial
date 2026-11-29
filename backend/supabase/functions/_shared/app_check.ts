// PSSGMM Firebase App Check Verification Helper for Supabase Edge Functions
// Never replaces Supabase Auth or PostgreSQL Row Level Security.
// Runs in advisory mode by default so direct APK sideloading/development builds work cleanly,
// and enforces HTTP 401 rejection when ENFORCE_APP_CHECK=true in production Supabase secrets.

export interface AppCheckResult {
  present: boolean;
  validStructure: boolean;
  enforced: boolean;
  reason: string;
}

const EXPECTED_PROJECT_NUMBER = Deno.env.get("FCM_PROJECT_NUMBER") ?? "888431380882";

function decodeJwtPayload(token: string): Record<string, unknown> | null {
  try {
    const parts = token.split(".");
    if (parts.length !== 3) return null;
    const base64 = parts[1].replace(/-/g, "+").replace(/_/g, "/");
    const padded = base64 + "=".repeat((4 - (base64.length % 4)) % 4);
    const json = atob(padded);
    return JSON.parse(json) as Record<string, unknown>;
  } catch {
    return null;
  }
}

export function verifyAppCheckHeader(req: Request): { ok: boolean; status?: number; result: AppCheckResult } {
  const enforce = String(Deno.env.get("ENFORCE_APP_CHECK") ?? "false").toLowerCase() === "true";
  const token = req.headers.get("X-Firebase-AppCheck")?.trim() ?? "";

  if (!token) {
    const res: AppCheckResult = {
      present: false,
      validStructure: false,
      enforced: enforce,
      reason: "X-Firebase-AppCheck header missing"
    };
    return enforce ? { ok: false, status: 401, result: res } : { ok: true, result: res };
  }

  const payload = decodeJwtPayload(token);
  const exp = typeof payload?.exp === "number" ? payload.exp : 0;
  const aud = Array.isArray(payload?.aud) ? payload.aud.map(String) : [];
  const matchesProject = aud.some((a) => a.includes(EXPECTED_PROJECT_NUMBER));
  const notExpired = exp > Math.floor(Date.now() / 1000) - 60;
  const validStructure = Boolean(payload && matchesProject && notExpired);

  const res: AppCheckResult = {
    present: true,
    validStructure,
    enforced: enforce,
    reason: validStructure ? "App Check token verified structurally" : "App Check token expired or project mismatch"
  };

  if (enforce && !validStructure) {
    return { ok: false, status: 401, result: res };
  }
  return { ok: true, result: res };
}
