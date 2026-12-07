// Run: DAILY_MAINTENANCE_NO_SERVE=1 deno test --allow-env supabase/functions/daily-maintenance/
function assertEquals(actual: unknown, expected: unknown) {
  const a = JSON.stringify(actual), e = JSON.stringify(expected);
  if (a !== e) throw new Error(`expected ${e}\n     got ${a}`);
}

Deno.env.set("DAILY_MAINTENANCE_NO_SERVE", "1");
const mod = await import("./index.ts");

Deno.test("chunk splits into batches", () => {
  assertEquals(mod.chunk([1, 2, 3, 4, 5], 2), [[1, 2], [3, 4], [5]]);
});

Deno.test("only verifications with every file deleted are cleared", () => {
  const rows = [
    { verification_id: "v1", path: "a" },
    { verification_id: "v1", path: "b" },
    { verification_id: "v2", path: "c" },
    { verification_id: null, path: "orphan" },
  ];
  assertEquals(mod.fullyDeleted(rows, new Set(["a", "c", "orphan"])), ["v2"]);
  assertEquals(mod.fullyDeleted(rows, new Set(["a", "b", "c"])), ["v1", "v2"]);
});

Deno.test("rejects a missing or wrong secret", async () => {
  Deno.env.set("CRON_SECRET", "s3cret");
  const res = await mod.handler(new Request("http://x", { method: "POST", headers: { "x-cron-secret": "nope" } }));
  assertEquals(res.status, 401);
  const res2 = await mod.handler(new Request("http://x", { method: "GET" }));
  assertEquals(res2.status, 405);
});

Deno.test("runs expiry, deletes due files in batches and clears fully deleted rows", async () => {
  Deno.env.set("CRON_SECRET", "s3cret");
  Deno.env.set("SUPABASE_URL", "https://proj.supabase.co");
  Deno.env.set("SUPABASE_SERVICE_ROLE_KEY", "sb_secret_test");

  const due = [
    { verification_id: "v1", path: "u1/cnic/a.jpg" },
    { verification_id: "v1", path: "u1/cnic/b.jpg" },
    { verification_id: null, path: "u2/licence/old.jpg" },
  ];
  const calls: { url: string; method: string; body: unknown }[] = [];
  const realFetch = globalThis.fetch;
  globalThis.fetch = ((input: string | URL | Request, init?: RequestInit) => {
    const url = String(input);
    const body = init?.body ? JSON.parse(String(init.body)) : null;
    calls.push({ url, method: init?.method ?? "GET", body });
    const reply = (v: unknown) => Promise.resolve(new Response(JSON.stringify(v), { status: 200 }));
    if (url.endsWith("/rpc/run_verification_expiry")) return reply({ reminded: 1, expired: 0 });
    if (url.endsWith("/rpc/verification_docs_due")) return reply(due);
    if (url.endsWith("/storage/v1/object/verification-docs")) return reply([]);
    if (url.endsWith("/rpc/mark_verification_docs_deleted")) return reply(1);
    if (url.endsWith("/rpc/deleted_account_files")) return reply([]);
    if (url.endsWith("/rpc/unfinished_account_deletions")) return reply([]);
    if (url.endsWith("/rpc/purge_deleted_accounts")) return reply({ reports: 0, contacts: 0 });
    return Promise.resolve(new Response("not found", { status: 404 }));
  }) as typeof fetch;

  try {
    const res = await mod.handler(new Request("http://x", { method: "POST", headers: { "x-cron-secret": "s3cret" } }));
    assertEquals(res.status, 200);
    assertEquals(await res.json(), {
      expiry: { reminded: 1, expired: 0 },
      files_deleted: 3,
      verifications_cleared: 1,
      failed_batches: 0,
      accounts: {
        files_deleted: 0, failed_batches: 0, finished: 0, still_unfinished: 0, login_failures: 0,
        purged: { reports: 0, contacts: 0 },
      },
    });
    const del = calls.find((c) => c.method === "DELETE")!;
    assertEquals(del.body, { prefixes: ["u1/cnic/a.jpg", "u1/cnic/b.jpg", "u2/licence/old.jpg"] });
    const mark = calls.find((c) => c.url.endsWith("mark_verification_docs_deleted"))!;
    assertEquals(mark.body, { p_ids: ["v1"] });
  } finally {
    globalThis.fetch = realFetch;
  }
});

Deno.test("a failed storage batch keeps the rows so the next run retries", async () => {
  Deno.env.set("CRON_SECRET", "s3cret");
  const realFetch = globalThis.fetch;
  let marked = false;
  globalThis.fetch = ((input: string | URL | Request) => {
    const url = String(input);
    const reply = (v: unknown, status = 200) => Promise.resolve(new Response(JSON.stringify(v), { status }));
    if (url.endsWith("/rpc/run_verification_expiry")) return reply({ reminded: 0, expired: 0 });
    if (url.endsWith("/rpc/verification_docs_due")) return reply([{ verification_id: "v9", path: "p" }]);
    if (url.includes("/storage/")) return reply({ error: "boom" }, 500);
    if (url.endsWith("/rpc/mark_verification_docs_deleted")) { marked = true; return reply(1); }
    return reply({}, 404);
  }) as typeof fetch;
  try {
    const res = await mod.handler(new Request("http://x", { method: "POST", headers: { "x-cron-secret": "s3cret" } }));
    const body = await res.json();
    assertEquals([res.status, body.failed_batches, body.verifications_cleared, marked], [200, 1, 0, false]);
  } finally {
    globalThis.fetch = realFetch;
  }
});

// ── Account deletion (migration 18) ──────────────────────────────────────────

function fakeAccounts(opts: { files?: unknown[]; unfinished?: string[]; storageStatus?: number; authStatus?: number }) {
  const calls: { url: string; method: string; body: unknown }[] = [];
  const realFetch = globalThis.fetch;
  globalThis.fetch = ((input: string | URL | Request, init?: RequestInit) => {
    const url = String(input);
    const body = init?.body ? JSON.parse(String(init.body)) : null;
    calls.push({ url, method: init?.method ?? "GET", body });
    const reply = (v: unknown, status = 200) => Promise.resolve(new Response(JSON.stringify(v), { status }));
    if (url.endsWith("/rpc/run_verification_expiry")) return reply({ reminded: 0, expired: 0 });
    if (url.endsWith("/rpc/verification_docs_due")) return reply([]);
    if (url.endsWith("/rpc/deleted_account_files")) return reply(opts.files ?? []);
    if (url.endsWith("/rpc/unfinished_account_deletions")) return reply(opts.unfinished ?? []);
    if (url.includes("/storage/v1/object/")) return reply([], opts.storageStatus ?? 200);
    if (url.includes("/auth/v1/admin/users/")) return reply({}, opts.authStatus ?? 200);
    if (url.endsWith("/rpc/finish_account_deletion")) return Promise.resolve(new Response(null, { status: 204 }));
    if (url.endsWith("/rpc/purge_deleted_accounts")) return reply({ reports: 2, contacts: 1 });
    return reply({}, 404);
  }) as typeof fetch;
  return { calls, restore: () => { globalThis.fetch = realFetch; } };
}

const run = () => mod.handler(new Request("http://x", { method: "POST", headers: { "x-cron-secret": "s3cret" } }));

Deno.test("accounts: deletes leftover files per bucket, finishes logins, purges", async () => {
  Deno.env.set("CRON_SECRET", "s3cret");
  const f = fakeAccounts({
    files: [
      { bucket_id: "avatars", path: "u1/a.jpg" },
      { bucket_id: "verification-docs", path: "u1/cnic/f.jpg" },
    ],
    unfinished: ["u1", "u2"],
    authStatus: 404, // already gone counts as done
  });
  try {
    const body = await (await run()).json();
    assertEquals(body.accounts, {
      files_deleted: 2, failed_batches: 0, finished: 2, still_unfinished: 0, login_failures: 0,
      purged: { reports: 2, contacts: 1 },
    });
    const deletes = f.calls.filter((c) => c.url.includes("/storage/")).map((c) => [c.url.split("/object/")[1], c.body]);
    assertEquals(deletes, [["avatars", { prefixes: ["u1/a.jpg"] }], ["verification-docs", { prefixes: ["u1/cnic/f.jpg"] }]]);
    const finished = f.calls.filter((c) => c.url.endsWith("/rpc/finish_account_deletion")).map((c) => c.body);
    assertEquals(finished, [{ p_user: "u1" }, { p_user: "u2" }]);
  } finally {
    f.restore();
  }
});

Deno.test("accounts: a failed file batch keeps logins unfinished for tomorrow", async () => {
  Deno.env.set("CRON_SECRET", "s3cret");
  const f = fakeAccounts({ files: [{ bucket_id: "avatars", path: "u1/a.jpg" }], unfinished: ["u1"], storageStatus: 500 });
  try {
    const body = await (await run()).json();
    assertEquals([body.accounts.failed_batches, body.accounts.finished, body.accounts.still_unfinished], [1, 0, 1]);
    assertEquals(f.calls.some((c) => c.url.includes("/auth/v1/admin/users/")), false);
  } finally {
    f.restore();
  }
});

Deno.test("accounts: login delete failure is counted, not finished", async () => {
  Deno.env.set("CRON_SECRET", "s3cret");
  const f = fakeAccounts({ unfinished: ["u1"], authStatus: 500 });
  try {
    const body = await (await run()).json();
    assertEquals([body.accounts.finished, body.accounts.login_failures, body.accounts.still_unfinished], [0, 1, 1]);
    assertEquals(f.calls.some((c) => c.url.endsWith("/rpc/finish_account_deletion")), false);
  } finally {
    f.restore();
  }
});
