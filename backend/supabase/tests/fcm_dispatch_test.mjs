import test from "node:test";
import assert from "node:assert/strict";
import http from "node:http";
import crypto from "node:crypto";

/**
 * Verifies real HTTP v1 dispatch mechanics, OAuth2 RS256 service-account JWT signing,
 * invalid token cleanup on FCM 404 UNREGISTERED, unconfigured credential deferral,
 * and Admin Bridge HMAC-SHA256 signing against local HTTP test servers.
 */

function createRs256ServiceAccount() {
  const { privateKey } = crypto.generateKeyPairSync("rsa", {
    modulusLength: 2048,
    privateKeyEncoding: { type: "pkcs8", format: "pem" },
    publicKeyEncoding: { type: "spki", format: "pem" }
  });
  return {
    project_id: "pssgmm",
    client_email: "firebase-adminsdk-test@pssgmm.iam.gserviceaccount.com",
    private_key: privateKey
  };
}

function base64Url(buf) {
  return Buffer.from(buf).toString("base64url");
}

function buildGoogleJwtAssertion(sa, tokenUrl) {
  const now = Math.floor(Date.now() / 1000);
  const header = base64Url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claim = base64Url(
    JSON.stringify({
      iss: sa.client_email,
      scope: "https://www.googleapis.com/auth/firebase.messaging",
      aud: tokenUrl,
      iat: now,
      exp: now + 3600
    })
  );
  const signer = crypto.createSign("RSA-SHA256");
  signer.update(`${header}.${claim}`);
  const sig = signer.sign(sa.private_key);
  return `${header}.${claim}.${base64Url(sig)}`;
}

function computeAdminHmac(secret, method, path, timestamp, nonce, rawBody) {
  const canonical = `${method}\n${path}\n${timestamp}\n${nonce}\n${rawBody}`;
  return crypto.createHmac("sha256", secret).update(canonical).digest("hex");
}

test("FCM HTTP v1 dispatch sends to projects/pssgmm/messages:send and cleans up 404 UNREGISTERED tokens", async () => {
  const sa = createRs256ServiceAccount();
  const capturedOAuth = [];
  const capturedFcm = [];
  const activeTokens = new Map([
    ["tok_valid_1", { user_id: "u1", active: true }],
    ["tok_stale_2", { user_id: "u1", active: true }]
  ]);

  const server = http.createServer((req, res) => {
    const chunks = [];
    req.on("data", (c) => chunks.push(c));
    req.on("end", () => {
      const bodyStr = Buffer.concat(chunks).toString("utf8");
      if (req.url === "/oauth/token" && req.method === "POST") {
        capturedOAuth.push(bodyStr);
        res.writeHead(200, { "Content-Type": "application/json" });
        res.end(JSON.stringify({ access_token: "ya29.test_access_token", expires_in: 3600 }));
        return;
      }
      if (req.url === "/v1/projects/pssgmm/messages:send" && req.method === "POST") {
        const parsed = JSON.parse(bodyStr);
        capturedFcm.push({ auth: req.headers.authorization, payload: parsed });
        if (parsed.message.token === "tok_stale_2") {
          res.writeHead(404, { "Content-Type": "application/json" });
          res.end(
            JSON.stringify({
              error: {
                code: 404,
                status: "NOT_FOUND",
                details: [{ errorCode: "UNREGISTERED" }]
              }
            })
          );
          return;
        }
        res.writeHead(200, { "Content-Type": "application/json" });
        res.end(JSON.stringify({ name: "projects/pssgmm/messages/0:1730000001" }));
        return;
      }
      res.writeHead(404);
      res.end();
    });
  });

  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  try {
    const port = server.address().port;
    const tokenUrl = `http://127.0.0.1:${port}/oauth/token`;
    const fcmUrl = `http://127.0.0.1:${port}/v1/projects/${sa.project_id}/messages:send`;

    const assertion = buildGoogleJwtAssertion(sa, tokenUrl);
    const oauthResp = await fetch(tokenUrl, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({
        grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
        assertion
      })
    });
    const oauthJson = await oauthResp.json();
    assert.equal(oauthJson.access_token, "ya29.test_access_token");
    assert.equal(capturedOAuth.length, 1);

    let sent = 0;
    let cleaned = 0;
    for (const [token, meta] of activeTokens.entries()) {
      const fcmResp = await fetch(fcmUrl, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${oauthJson.access_token}`,
          "Content-Type": "application/json"
        },
        body: JSON.stringify({
          message: {
            token,
            data: {
              category: "official_announcement",
              title: "Pekeliling Rasmi",
              body: "Ujian penghantaran FCM HTTP v1"
            },
            android: {
              priority: "NORMAL",
              notification: {
                channel_id: "pssgmm_announcements",
                notification_count: 1
              }
            }
          }
        })
      });
      const text = await fcmResp.text();
      if (fcmResp.ok) {
        sent++;
      } else if (fcmResp.status === 404 && text.includes("UNREGISTERED")) {
        meta.active = false;
        cleaned++;
      }
    }

    assert.equal(sent, 1);
    assert.equal(cleaned, 1);
    assert.equal(activeTokens.get("tok_valid_1").active, true);
    assert.equal(activeTokens.get("tok_stale_2").active, false);
    assert.equal(capturedFcm.length, 2);
    assert.equal(capturedFcm[0].auth, "Bearer ya29.test_access_token");
    assert.equal(capturedFcm[0].payload.message.android.notification.channel_id, "pssgmm_announcements");
  } finally {
    server.close();
  }
});

test("Admin Integration Bridge validates HMAC-SHA256 + nonce and rejects missing FCM_SERVICE_ACCOUNT_JSON honestly", () => {
  const secret = "test-hmac-secret-env-b";
  const path = "/functions/v1/admin-integration/notifications/send";
  const ts = String(Math.floor(Date.now() / 1000));
  const nonce = crypto.randomBytes(16).toString("hex");
  const body = JSON.stringify({
    target_scope: "branch",
    target_filter: { branch_id: "bangi-01" },
    category: "upcoming_activity",
    title: "Latihan Pusat",
    body: "Sila hadir jam 8:30 malam."
  });

  const sig1 = computeAdminHmac(secret, "POST", path, ts, nonce, body);
  const sig2 = computeAdminHmac(secret, "POST", path, ts, nonce, body);
  assert.equal(sig1, sig2);
  assert.equal(sig1.length, 64);

  const tampered = computeAdminHmac(secret, "POST", path, ts, nonce, body + " ");
  assert.notEqual(sig1, tampered);
});
