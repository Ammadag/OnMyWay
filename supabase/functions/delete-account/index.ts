// OnMyWay · Edge Function "delete-account"
//
// Called by the app (Profile → Delete account) with the member's own session. It:
//   1. finds out who is calling from the session token (never from the request body),
//   2. runs the clean-up in the database (SQL: delete_account_begin → internal.anonymize_account),
//   3. deletes the member's files in "avatars" and "verification-docs" through the Storage API,
//   4. deletes the login (Auth admin API),
//   5. marks the deletion finished (SQL: finish_account_deletion).
// Every step is safe to repeat. If step 3 or 4 fails, the member still gets "deleted" (their data
// is already gone from the app) and "daily-maintenance" finishes the rest the next night.
//
// Deploy with "Verify JWT" ON: only signed-in members can call it.
// Provided by Supabase automatically: SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY.
// Never log user ids, emails or file paths.

export interface FileRow {
  bucket_id: string;
  path: string;
}

const BATCH = 100;

export function chunk<T>(items: T[], size: number): T[][] {
  const out: T[][] = [];
  for (let i = 0; i < items.length; i += size) out.push(items.slice(i, i + size));
  return out;
}

/** Paths grouped by bucket, each bucket's paths de-duplicated. */
export function byBucket(rows: FileRow[]): Map<string, string[]> {
  const out = new Map<string, Set<string>>();
  for (const r of rows) {
    if (!out.has(r.bucket_id)) out.set(r.bucket_id, new Set());
    out.get(r.bucket_id)!.add(r.path);
  }
  return new Map([...out.entries()].map(([b, s]) => [b, [...s]]));
}

/** Server key headers (works with legacy JWT keys and new "sb_secret_" keys). */
function adminHeaders(): Record<string, string> {
  const key = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
  const headers: Record<string, string> = { apikey: key, "content-type": "application/json" };
  if (key.split(".").length === 3) headers.authorization = `Bearer ${key}`;
  return headers;
}

const base = () => Deno.env.get("SUPABASE_URL") ?? "";

async function rpc(name: string, body: unknown): Promise<unknown> {
  const res = await fetch(`${base()}/rest/v1/rpc/${name}`, {
    method: "POST",
    headers: adminHeaders(),
    body: JSON.stringify(body),
  });
  if (!res.ok) {
    await res.body?.cancel();
    throw new Error(`${name}_${res.status}`);
  }
  const text = await res.text();
  return text ? JSON.parse(text) : null;
}

/** The member behind a session token, or null when the token is not a valid session. */
export async function callerId(authorization: string | null): Promise<string | null> {
  const m = /^Bearer\s+(\S+)$/i.exec(authorization ?? "");
  if (!m) return null;
  const res = await fetch(`${base()}/auth/v1/user`, {
    headers: { apikey: adminHeaders().apikey, authorization: `Bearer ${m[1]}` },
  });
  if (!res.ok) {
    await res.body?.cancel();
    return null;
  }
  const user = await res.json() as { id?: unknown };
  return typeof user.id === "string" && user.id.length > 0 ? user.id : null;
}

/** Deletes the files; returns how many batches failed (0 = all gone). */
export async function deleteFiles(rows: FileRow[]): Promise<{ deleted: number; failed: number }> {
  let deleted = 0, failed = 0;
  for (const [bucket, paths] of byBucket(rows)) {
    for (const part of chunk(paths, BATCH)) {
      const res = await fetch(`${base()}/storage/v1/object/${encodeURIComponent(bucket)}`, {
        method: "DELETE",
        headers: adminHeaders(),
        body: JSON.stringify({ prefixes: part }),
      });
      await res.body?.cancel();
      if (res.ok) deleted += part.length;
      else {
        failed++;
        console.warn(`storage_delete_failed bucket=${bucket} status=${res.status} count=${part.length}`);
      }
    }
  }
  return { deleted, failed };
}

/** Deletes the login. A login that is already gone counts as deleted. */
export async function deleteLogin(userId: string): Promise<boolean> {
  const res = await fetch(`${base()}/auth/v1/admin/users/${encodeURIComponent(userId)}`, {
    method: "DELETE",
    headers: adminHeaders(),
  });
  await res.body?.cancel();
  if (res.ok || res.status === 404) return true;
  console.warn(`auth_delete_failed status=${res.status}`);
  return false;
}

function json(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { "content-type": "application/json" } });
}

export async function handler(req: Request): Promise<Response> {
  if (req.method !== "POST") return json(405, { error: "method_not_allowed" });

  let userId: string | null;
  try {
    userId = await callerId(req.headers.get("authorization"));
  } catch (e) {
    console.error(`delete_account_auth_failed ${(e as Error).message}`);
    return json(502, { error: "auth_unavailable" });
  }
  if (!userId) return json(401, { error: "not_authenticated" });

  try {
    await rpc("delete_account_begin", { p_user: userId });
  } catch (e) {
    console.error(`delete_account_failed ${(e as Error).message}`);
    return json(500, { error: "delete_failed" });
  }

  // From here the account is gone for everyone; the rest is retried nightly if it fails.
  let finished = false;
  try {
    const files = (await rpc("deleted_account_files", { p_user: userId })) as FileRow[] ?? [];
    const { failed } = await deleteFiles(files);
    const loginGone = await deleteLogin(userId);
    if (failed === 0 && loginGone) {
      await rpc("finish_account_deletion", { p_user: userId });
      finished = true;
    }
  } catch (e) {
    console.warn(`delete_account_cleanup_deferred ${(e as Error).message}`);
  }

  return json(200, { deleted: true, finished });
}

if (!Deno.env.get("DELETE_ACCOUNT_NO_SERVE")) {
  Deno.serve(handler);
}
