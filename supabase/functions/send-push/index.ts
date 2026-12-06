// OnMyWay · Edge Function "send-push"
//
// Called by a Database Webhook on INSERT into public.notifications.
// Sends the notification to every device of the recipient through Firebase Cloud Messaging (HTTP v1),
// removes device tokens that Firebase reports as no longer valid, and sets notifications.sent_at.
//
// Secrets (Supabase → Edge Functions → Secrets):
//   FCM_SERVICE_ACCOUNT   the whole Firebase service-account JSON
//   PUSH_WEBHOOK_SECRET   a random string; the webhook sends it in the "x-webhook-secret" header
// Provided by Supabase automatically: SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY.
//
// Deploy with "Verify JWT" OFF: the webhook authenticates with PUSH_WEBHOOK_SECRET instead.
// Never log message bodies or tokens.

export interface NotificationRow {
  id: string;
  user_id: string;
  kind: string;
  title: string;
  body: string;
  data: Record<string, unknown> | null;
}

export interface ServiceAccount {
  project_id: string;
  client_email: string;
  private_key: string;
  token_uri?: string;
}

const ANDROID_CHANNEL_ID = "omw_default";

/** Builds the FCM v1 message for one device. All data values must be strings. */
export function buildFcmMessage(row: NotificationRow, token: string): Record<string, unknown> {
  const data: Record<string, string> = { notification_id: row.id, kind: row.kind };
  for (const [key, value] of Object.entries(row.data ?? {})) {
    if (value !== null && value !== undefined) data[key] = String(value);
  }
  const group = data.room_id ?? data.request_id ?? data.booking_id ?? row.id;
  return {
    message: {
      token,
      notification: { title: row.title, body: row.body },
      data,
      android: {
        priority: "HIGH",
        notification: { channel_id: ANDROID_CHANNEL_ID, tag: group },
      },
      apns: {
        headers: { "apns-priority": "10" },
        payload: { aps: { sound: "default", "thread-id": group } },
      },
    },
  };
}

/** True when Firebase says this token will never work again, so it should be deleted. */
export function isDeadToken(status: number, responseBody: string): boolean {
  if (status === 404) return true;
  if (responseBody.includes("UNREGISTERED")) return true;
  return status === 400 && responseBody.includes("INVALID_ARGUMENT") &&
    /registration token/i.test(responseBody);
}

/** Compares secrets without stopping at the first different character. */
export function safeEqual(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

function base64Url(bytes: Uint8Array | string): string {
  const raw = typeof bytes === "string" ? new TextEncoder().encode(bytes) : bytes;
  let bin = "";
  for (const b of raw) bin += String.fromCharCode(b);
  return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function pemToDer(pem: string): Uint8Array<ArrayBuffer> {
  const b64 = pem.replace(/-----[^-]+-----/g, "").replace(/\s+/g, "");
  const bin = atob(b64);
  const out = new Uint8Array(new ArrayBuffer(bin.length));
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

/** Signed JWT that Google exchanges for an access token (RS256, 1 hour). */
export async function signServiceAccountJwt(sa: ServiceAccount, nowSeconds: number): Promise<string> {
  const header = { alg: "RS256", typ: "JWT" };
  const claims = {
    iss: sa.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: sa.token_uri ?? "https://oauth2.googleapis.com/token",
    iat: nowSeconds,
    exp: nowSeconds + 3600,
  };
  const unsigned = `${base64Url(JSON.stringify(header))}.${base64Url(JSON.stringify(claims))}`;
  const key = await crypto.subtle.importKey(
    "pkcs8",
    pemToDer(sa.private_key),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const signature = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(unsigned));
  return `${unsigned}.${base64Url(new Uint8Array(signature))}`;
}

let cachedAccessToken: { value: string; expiresAt: number } | null = null;

async function googleAccessToken(sa: ServiceAccount): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  if (cachedAccessToken && cachedAccessToken.expiresAt - 60 > now) return cachedAccessToken.value;
  const assertion = await signServiceAccountJwt(sa, now);
  const res = await fetch(sa.token_uri ?? "https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion }),
  });
  if (!res.ok) throw new Error(`google_token_failed_${res.status}`);
  const json = await res.json();
  cachedAccessToken = { value: json.access_token, expiresAt: now + Number(json.expires_in ?? 3600) };
  return cachedAccessToken.value;
}

/** Headers for PostgREST with the server key (works with both legacy JWT keys and new "sb_secret_" keys). */
function adminHeaders(): Record<string, string> {
  const key = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
  const headers: Record<string, string> = { apikey: key, "content-type": "application/json" };
  if (key.split(".").length === 3) headers.authorization = `Bearer ${key}`;
  return headers;
}

const rest = (path: string) => `${Deno.env.get("SUPABASE_URL")}/rest/v1/${path}`;

function json(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { "content-type": "application/json" } });
}

export async function handler(req: Request): Promise<Response> {
  if (req.method !== "POST") return json(405, { error: "method_not_allowed" });

  const expected = Deno.env.get("PUSH_WEBHOOK_SECRET") ?? "";
  const given = req.headers.get("x-webhook-secret") ?? "";
  if (!expected || !safeEqual(given, expected)) return json(401, { error: "unauthorized" });

  const payload = await req.json().catch(() => null);
  if (!payload || payload.type !== "INSERT" || payload.table !== "notifications" || !payload.record) {
    return json(200, { skipped: "not a notifications insert" });
  }
  const row = payload.record as NotificationRow;

  const tokensRes = await fetch(
    rest(`device_push_tokens?select=token,platform&user_id=eq.${encodeURIComponent(row.user_id)}`),
    { headers: adminHeaders() },
  );
  if (!tokensRes.ok) return json(500, { error: `tokens_${tokensRes.status}` });
  const tokens: { token: string; platform: string }[] = await tokensRes.json();
  if (tokens.length === 0) return json(200, { sent: 0, devices: 0 });

  const sa: ServiceAccount = JSON.parse(Deno.env.get("FCM_SERVICE_ACCOUNT") ?? "{}");
  if (!sa.project_id || !sa.private_key) return json(500, { error: "fcm_service_account_missing" });
  const accessToken = await googleAccessToken(sa);

  let sent = 0;
  let removed = 0;
  for (const { token } of tokens) {
    const res = await fetch(`https://fcm.googleapis.com/v1/projects/${sa.project_id}/messages:send`, {
      method: "POST",
      headers: { authorization: `Bearer ${accessToken}`, "content-type": "application/json" },
      body: JSON.stringify(buildFcmMessage(row, token)),
    });
    if (res.ok) {
      sent++;
      continue;
    }
    const text = await res.text();
    if (isDeadToken(res.status, text)) {
      await fetch(rest(`device_push_tokens?token=eq.${encodeURIComponent(token)}`), {
        method: "DELETE",
        headers: adminHeaders(),
      });
      removed++;
    } else {
      console.warn(`fcm_send_failed status=${res.status} kind=${row.kind}`);
    }
  }

  if (sent > 0) {
    await fetch(rest(`notifications?id=eq.${encodeURIComponent(row.id)}`), {
      method: "PATCH",
      headers: { ...adminHeaders(), prefer: "return=minimal" },
      body: JSON.stringify({ sent_at: new Date().toISOString() }),
    });
  }
  return json(200, { sent, removed, devices: tokens.length });
}

if (!Deno.env.get("SEND_PUSH_NO_SERVE")) {
  Deno.serve(handler);
}
