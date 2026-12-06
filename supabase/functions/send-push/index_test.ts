// Run: SEND_PUSH_NO_SERVE=1 deno test --allow-env supabase/functions/send-push/
// Tiny local asserts (no network imports needed to run the tests).
function assert(cond: unknown, msg = "assertion failed"): asserts cond {
  if (!cond) throw new Error(msg);
}
function assertEquals(actual: unknown, expected: unknown) {
  const a = JSON.stringify(actual), e = JSON.stringify(expected);
  if (a !== e) throw new Error(`expected ${e}\n     got ${a}`);
}

Deno.env.set("SEND_PUSH_NO_SERVE", "1");
const mod = await import("./index.ts");

async function makeServiceAccount() {
  const pair = await crypto.subtle.generateKey(
    { name: "RSASSA-PKCS1-v1_5", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" },
    true,
    ["sign", "verify"],
  );
  const der = new Uint8Array(await crypto.subtle.exportKey("pkcs8", pair.privateKey));
  let bin = "";
  for (const b of der) bin += String.fromCharCode(b);
  const pem = `-----BEGIN PRIVATE KEY-----\n${btoa(bin).match(/.{1,64}/g)!.join("\n")}\n-----END PRIVATE KEY-----\n`;
  return {
    sa: { project_id: "demo-project", client_email: "push@demo.iam.gserviceaccount.com", private_key: pem },
    publicKey: pair.publicKey,
  };
}

const row = {
  id: "n1",
  user_id: "u1",
  kind: "chat_message",
  title: "Hamza R.",
  body: "At the gate",
  data: { type: "chat", room_id: "r1", ignored: null },
};

Deno.test("buildFcmMessage: string data, channel, grouping by room", () => {
  const m = mod.buildFcmMessage(row, "tok") as any;
  assertEquals(m.message.token, "tok");
  assertEquals(m.message.notification, { title: "Hamza R.", body: "At the gate" });
  assertEquals(m.message.data, { notification_id: "n1", kind: "chat_message", type: "chat", room_id: "r1" });
  assertEquals(m.message.android.notification.channel_id, "omw_default");
  assertEquals(m.message.android.notification.tag, "r1");
  assertEquals(m.message.apns.payload.aps["thread-id"], "r1");
});

Deno.test("isDeadToken", () => {
  assert(mod.isDeadToken(404, ""));
  assert(mod.isDeadToken(400, '{"error":{"details":[{"errorCode":"UNREGISTERED"}]}}'));
  assert(mod.isDeadToken(400, '{"error":{"status":"INVALID_ARGUMENT","message":"The registration token is not a valid FCM registration token"}}'));
  assert(!mod.isDeadToken(400, '{"error":{"status":"INVALID_ARGUMENT","message":"bad payload"}}'));
  assert(!mod.isDeadToken(500, "INTERNAL"));
});

Deno.test("safeEqual", () => {
  assert(mod.safeEqual("abc", "abc"));
  assert(!mod.safeEqual("abc", "abd"));
  assert(!mod.safeEqual("abc", "abcd"));
});

Deno.test("signServiceAccountJwt produces a valid RS256 signature", async () => {
  const { sa, publicKey } = await makeServiceAccount();
  const jwt = await mod.signServiceAccountJwt(sa, 1_700_000_000);
  const [h, c, s] = jwt.split(".");
  const fromB64Url = (x: string) => Uint8Array.from(atob(x.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((x.length + 3) % 4)), (ch) => ch.charCodeAt(0));
  const claims = JSON.parse(new TextDecoder().decode(fromB64Url(c)));
  assertEquals(claims.iss, sa.client_email);
  assertEquals(claims.scope, "https://www.googleapis.com/auth/firebase.messaging");
  assertEquals(claims.exp - claims.iat, 3600);
  const ok = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", publicKey, fromB64Url(s), new TextEncoder().encode(`${h}.${c}`));
  assert(ok);
});

Deno.test("handler: rejects a wrong secret", async () => {
  Deno.env.set("PUSH_WEBHOOK_SECRET", "s3cret");
  const res = await mod.handler(new Request("http://x", { method: "POST", headers: { "x-webhook-secret": "nope" }, body: "{}" }));
  assertEquals(res.status, 401);
});

Deno.test("handler: sends to live tokens, deletes dead ones, marks sent", async () => {
  const { sa } = await makeServiceAccount();
  Deno.env.set("PUSH_WEBHOOK_SECRET", "s3cret");
  Deno.env.set("FCM_SERVICE_ACCOUNT", JSON.stringify(sa));
  Deno.env.set("SUPABASE_URL", "https://proj.supabase.co");
  Deno.env.set("SUPABASE_SERVICE_ROLE_KEY", "sb_secret_test");

  const calls: { method: string; url: string; headers: Headers; body?: string }[] = [];
  const realFetch = globalThis.fetch;
  globalThis.fetch = (async (input: string | URL | Request, init?: RequestInit) => {
    const url = String(input);
    const method = init?.method ?? "GET";
    calls.push({ method, url, headers: new Headers(init?.headers), body: init?.body ? String(init.body) : undefined });
    if (url.startsWith("https://oauth2.googleapis.com/token")) {
      return new Response(JSON.stringify({ access_token: "ya29.test", expires_in: 3600 }));
    }
    if (url.includes("/rest/v1/device_push_tokens?select=")) {
      return new Response(JSON.stringify([{ token: "live", platform: "android" }, { token: "dead", platform: "ios" }]));
    }
    if (url.includes("fcm.googleapis.com")) {
      const token = JSON.parse(String(init?.body)).message.token;
      return token === "live"
        ? new Response(JSON.stringify({ name: "projects/demo/messages/1" }))
        : new Response('{"error":{"details":[{"errorCode":"UNREGISTERED"}]}}', { status: 404 });
    }
    return new Response(null, { status: 204 });
  }) as typeof fetch;

  try {
    const res = await mod.handler(new Request("http://x", {
      method: "POST",
      headers: { "x-webhook-secret": "s3cret" },
      body: JSON.stringify({ type: "INSERT", table: "notifications", record: row }),
    }));
    assertEquals(await res.json(), { sent: 1, removed: 1, devices: 2 });

    const fcm = calls.filter((c) => c.url.includes("fcm.googleapis.com"));
    assertEquals(fcm.length, 2);
    assertEquals(fcm[0].url, "https://fcm.googleapis.com/v1/projects/demo-project/messages:send");
    assertEquals(fcm[0].headers.get("authorization"), "Bearer ya29.test");

    const del = calls.find((c) => c.method === "DELETE");
    assert(del && del.url.endsWith("device_push_tokens?token=eq.dead"));
    assertEquals(del.headers.get("apikey"), "sb_secret_test");
    assertEquals(del.headers.get("authorization"), null); // new-style keys are not sent as Bearer

    const patch = calls.find((c) => c.method === "PATCH");
    assert(patch && patch.url.endsWith("notifications?id=eq.n1"));
    assert(JSON.parse(patch.body!).sent_at);
  } finally {
    globalThis.fetch = realFetch;
  }
});
