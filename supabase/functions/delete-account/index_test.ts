// Run: DELETE_ACCOUNT_NO_SERVE=1 deno test --allow-env supabase/functions/delete-account/
function assertEquals(actual: unknown, expected: unknown) {
  const a = JSON.stringify(actual), e = JSON.stringify(expected);
  if (a !== e) throw new Error(`expected ${e}\n     got ${a}`);
}

Deno.env.set("DELETE_ACCOUNT_NO_SERVE", "1");
Deno.env.set("SUPABASE_URL", "https://proj.supabase.co");
Deno.env.set("SUPABASE_SERVICE_ROLE_KEY", "sb_secret_test");
const mod = await import("./index.ts");

const USER = "55555555-5555-5555-5555-555555555555";

type Call = { url: string; method: string; headers: Record<string, string>; body: unknown };

/** Fake Supabase. `overrides` maps a URL suffix to a status code. */
function fakeSupabase(overrides: Record<string, number> = {}, files = [
  { bucket_id: "avatars", path: `${USER}/a.jpg` },
  { bucket_id: "verification-docs", path: `${USER}/cnic/f.jpg` },
  { bucket_id: "verification-docs", path: `${USER}/cnic/b.jpg` },
]) {
  const calls: Call[] = [];
  const realFetch = globalThis.fetch;
  globalThis.fetch = ((input: string | URL | Request, init?: RequestInit) => {
    const url = String(input);
    const headers = Object.fromEntries(new Headers(init?.headers).entries());
    const body = init?.body ? JSON.parse(String(init.body)) : null;
    calls.push({ url, method: init?.method ?? "GET", headers, body });
    for (const [suffix, status] of Object.entries(overrides)) {
      if (url.endsWith(suffix)) return Promise.resolve(new Response("{}", { status }));
    }
    const reply = (v: unknown) => Promise.resolve(new Response(JSON.stringify(v), { status: 200 }));
    if (url.endsWith("/auth/v1/user")) {
      return headers.authorization === "Bearer good-token"
        ? reply({ id: USER })
        : Promise.resolve(new Response("{}", { status: 401 }));
    }
    if (url.endsWith("/rpc/delete_account_begin")) return Promise.resolve(new Response(null, { status: 204 }));
    if (url.endsWith("/rpc/deleted_account_files")) return reply(files);
    if (url.includes("/storage/v1/object/")) return reply([]);
    if (url.endsWith(`/auth/v1/admin/users/${USER}`)) return reply({});
    if (url.endsWith("/rpc/finish_account_deletion")) return Promise.resolve(new Response(null, { status: 204 }));
    return Promise.resolve(new Response("not found", { status: 404 }));
  }) as typeof fetch;
  return { calls, restore: () => { globalThis.fetch = realFetch; } };
}

const post = (auth?: string, body?: unknown) =>
  new Request("http://x", {
    method: "POST",
    headers: auth ? { authorization: auth } : {},
    body: body ? JSON.stringify(body) : undefined,
  });

Deno.test("groups files by bucket without duplicates", () => {
  const m = mod.byBucket([
    { bucket_id: "a", path: "1" }, { bucket_id: "b", path: "2" }, { bucket_id: "a", path: "1" }, { bucket_id: "a", path: "3" },
  ]);
  assertEquals([...m.entries()], [["a", ["1", "3"]], ["b", ["2"]]]);
});

Deno.test("only POST", async () => {
  assertEquals((await mod.handler(new Request("http://x", { method: "GET" }))).status, 405);
});

Deno.test("no or bad session: 401 and nothing deleted", async () => {
  const f = fakeSupabase();
  try {
    assertEquals((await mod.handler(post())).status, 401);
    assertEquals((await mod.handler(post("Bearer bad-token"))).status, 401);
    assertEquals(f.calls.some((c) => c.url.includes("/rpc/") || c.method === "DELETE"), false);
  } finally {
    f.restore();
  }
});

Deno.test("user id comes from the session, never from the body", async () => {
  const f = fakeSupabase();
  try {
    const res = await mod.handler(post("Bearer good-token", { p_user: "someone-else", user_id: "someone-else" }));
    assertEquals(res.status, 200);
    const begin = f.calls.find((c) => c.url.endsWith("/rpc/delete_account_begin"))!;
    assertEquals(begin.body, { p_user: USER });
    assertEquals(f.calls.some((c) => JSON.stringify(c.body ?? "").includes("someone-else")), false);
  } finally {
    f.restore();
  }
});

Deno.test("full run: clean-up, files per bucket, login, finished — in that order", async () => {
  const f = fakeSupabase();
  try {
    const res = await mod.handler(post("Bearer good-token"));
    assertEquals(res.status, 200);
    assertEquals(await res.json(), { deleted: true, finished: true });
    const steps = f.calls.map((c) => `${c.method} ${c.url.replace("https://proj.supabase.co", "")}`);
    assertEquals(steps, [
      "GET /auth/v1/user",
      "POST /rest/v1/rpc/delete_account_begin",
      "POST /rest/v1/rpc/deleted_account_files",
      "DELETE /storage/v1/object/avatars",
      "DELETE /storage/v1/object/verification-docs",
      `DELETE /auth/v1/admin/users/${USER}`,
      "POST /rest/v1/rpc/finish_account_deletion",
    ]);
    const docs = f.calls.find((c) => c.url.endsWith("/object/verification-docs"))!;
    assertEquals(docs.body, { prefixes: [`${USER}/cnic/f.jpg`, `${USER}/cnic/b.jpg`] });
    // Server key for admin calls, never the member's token.
    const admin = f.calls.find((c) => c.url.includes("/admin/users/"))!;
    assertEquals(admin.headers.apikey, "sb_secret_test");
    assertEquals(admin.headers.authorization, undefined);
  } finally {
    f.restore();
  }
});

Deno.test("database step fails: 500, nothing else touched", async () => {
  const f = fakeSupabase({ "/rpc/delete_account_begin": 500 });
  try {
    const res = await mod.handler(post("Bearer good-token"));
    assertEquals(res.status, 500);
    assertEquals(f.calls.some((c) => c.method === "DELETE"), false);
  } finally {
    f.restore();
  }
});

Deno.test("storage fails: still deleted, but not marked finished (nightly retry)", async () => {
  const f = fakeSupabase({ "/storage/v1/object/verification-docs": 500 });
  try {
    const res = await mod.handler(post("Bearer good-token"));
    assertEquals(res.status, 200);
    assertEquals(await res.json(), { deleted: true, finished: false });
    assertEquals(f.calls.some((c) => c.url.endsWith("/rpc/finish_account_deletion")), false);
  } finally {
    f.restore();
  }
});

Deno.test("login already gone counts as deleted", async () => {
  const f = fakeSupabase({ [`/auth/v1/admin/users/${USER}`]: 404 }, []);
  try {
    const res = await mod.handler(post("Bearer good-token"));
    assertEquals(await res.json(), { deleted: true, finished: true });
    assertEquals(f.calls.some((c) => c.url.includes("/storage/")), false);
  } finally {
    f.restore();
  }
});

Deno.test("login delete fails: not marked finished", async () => {
  const f = fakeSupabase({ [`/auth/v1/admin/users/${USER}`]: 500 });
  try {
    const res = await mod.handler(post("Bearer good-token"));
    assertEquals(await res.json(), { deleted: true, finished: false });
  } finally {
    f.restore();
  }
});
