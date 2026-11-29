// PSSGMM WebRTC Temporary Cloudflare TURN Credential Generator
// Gated strictly by authenticated Supabase Environment A JWT.
// Keeps CF_TURN_TOKEN_ID and CF_TURN_API_TOKEN exclusively in Supabase Edge Secrets.
// When Cloudflare TURN is unconfigured during development, returns a graceful STUN-only
// fallback descriptor and explicitly marks `relayAvailable: false`.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
import { verifyAppCheckHeader } from "../_shared/app_check.ts";

const STUN_FALLBACK_SERVERS = [{ urls: ["stun:stun.l.google.com:19302"] }];

Deno.serve(async (req: Request) => {
  const appCheck = verifyAppCheckHeader(req);
  if (!appCheck.ok) {
    return Response.json({ error: appCheck.result.reason }, { status: appCheck.status ?? 401 });
  }
  const authHeader = req.headers.get("Authorization");
  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
  const cfTurnTokenId = Deno.env.get("CF_TURN_TOKEN_ID")?.trim();
  const cfTurnApiToken = Deno.env.get("CF_TURN_API_TOKEN")?.trim();

  if (!supabaseUrl || !anonKey) {
    return Response.json(
      {
        iceServers: STUN_FALLBACK_SERVERS,
        relayAvailable: false,
        mode: "stun_fallback",
        detail: "Supabase Environment A environment variables not configured.",
        ttlSeconds: 0
      },
      { status: 503 }
    );
  }

  const supabase = createClient(supabaseUrl, anonKey, {
    global: { headers: { Authorization: authHeader ?? "" } }
  });
  const { data: { user }, error } = await supabase.auth.getUser();
  if (error || !user) {
    return Response.json({ error: "Unauthorized" }, { status: 401 });
  }

  // Allow TURN integration to remain unconfigured during development with explicit fallback
  if (!cfTurnTokenId || !cfTurnApiToken) {
    return Response.json({
      iceServers: STUN_FALLBACK_SERVERS,
      relayAvailable: false,
      mode: "stun_fallback",
      detail: "Cloudflare TURN is unconfigured during development. Relay connectivity is unavailable; using STUN direct fallback only.",
      ttlSeconds: 0
    });
  }

  const ttlSeconds = 3600;
  try {
    const cfResp = await fetch(
      `https://rtc.live.cloudflare.com/v1/turn/keys/${encodeURIComponent(cfTurnTokenId)}/credentials/generate-ice-servers`,
      {
        method: "POST",
        headers: {
          "Authorization": `Bearer ${cfTurnApiToken}`,
          "Content-Type": "application/json"
        },
        body: JSON.stringify({ ttl: ttlSeconds })
      }
    );

    if (!cfResp.ok) {
      return Response.json({
        iceServers: STUN_FALLBACK_SERVERS,
        relayAvailable: false,
        mode: "stun_fallback",
        detail: `Cloudflare TURN credential request returned ${cfResp.status}. Relay connectivity unavailable; using STUN fallback.`,
        ttlSeconds: 0
      });
    }

    const cfJson = await cfResp.json();
    const rawServers = Array.isArray(cfJson?.iceServers)
      ? cfJson.iceServers
      : cfJson?.iceServers
      ? [cfJson.iceServers]
      : [];

    const normalized = rawServers.map((s: Record<string, unknown>) => ({
      urls: Array.isArray(s.urls) ? s.urls : s.urls ? [String(s.urls)] : [],
      username: typeof s.username === "string" ? s.username : undefined,
      credential: typeof s.credential === "string" ? s.credential : undefined
    }));

    return Response.json({
      iceServers: normalized.length > 0 ? normalized : STUN_FALLBACK_SERVERS,
      relayAvailable: normalized.length > 0,
      mode: normalized.length > 0 ? "cloudflare_turn" : "stun_fallback",
      detail: normalized.length > 0
        ? "Temporary Cloudflare TURN ICE credentials issued."
        : "Cloudflare returned empty ICE list; STUN fallback active.",
      ttlSeconds
    });
  } catch {
    return Response.json({
      iceServers: STUN_FALLBACK_SERVERS,
      relayAvailable: false,
      mode: "stun_fallback",
      detail: "Unable to reach Cloudflare TURN API. Relay connectivity unavailable; using STUN fallback.",
      ttlSeconds: 0
    });
  }
});
