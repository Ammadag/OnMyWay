// OnMyWay · Edge Function "daily-maintenance"
//
// Run once a day by a Supabase Cron job (Integrations → Cron). It:
//   1. sends licence-expiry reminders and expires lapsed licences (SQL: run_verification_expiry),
//   2. deletes verification photos 30 days after the review decision, and files no verification
//      points at any more, through the Storage API (SQL: verification_docs_due,
//      mark_verification_docs_deleted). Files must go through the Storage API, not SQL.
//   3. account deletion (migration 18): deletes files left in deleted members' folders, finishes
//      deletions that stopped half-way (login still there), and 30 days after a deletion removes
//      the sealed contact and the reports by or about the member (SQL: deleted_account_files,
//      unfinished_account_deletions, finish_account_deletion, purge_deleted_accounts).
//
// Secrets (Supabase → Edge Functions → Secrets):
//   CRON_SECRET   a random string; the cron job sends it in the "x-cron-secret" header
// Provided by Supabase automatically: SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY.
//
// Deploy with "Verify JWT" OFF: the cron job authenticates with CRON_SECRET instead.
// Never log file paths (they contain member ids).

export interface FileRow {
  bucket_id: string;
  path: string;
}

export interface DueRow {
  verification_id: string | null;
  path: string;
}

const BUCKET = "verification-docs";
const BATCH = 100;

export function safeEqual(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

export function chunk<T>(items: T[], size: number): T[][] {
  const out: T[][] = [];
  for (let i = 0; i < items.length; i += size) out.push(items.slice(i, i + size));
  return out;
}

/** Verifications whose every listed file was deleted; only these get their paths cleared. */
export function fullyDeleted(rows: DueRow[], deleted: Set<string>): string[] {
  const byId = new Map<string, boolean>();
  for (const r of rows) {
    if (!r.verification_id) continue;
    const ok = deleted.has(r.path);
    byId.set(r.verification_id, (byId.get(r.verification_id) ?? true) && ok);
  }
  return [...byId.entries()].filter(([, ok]) => ok).map(([id]) => id);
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

/** Paths grouped by bucket, each bucket's paths de-duplicated. */
export function byBucket(rows: FileRow[]): Map<string, string[]> {
  const out = new Map<string, Set<string>>();
  for (const r of rows) {
    if (!out.has(r.bucket_id)) out.set(r.bucket_id, new Set());
    out.get(r.bucket_id)!.add(r.path);
  }
  return new Map([...out.entries()].map(([b, s]) => [b, [...s]]));
}

/** Deletes files in batches. Returns how many were deleted and how many batches failed. */
async function deleteFiles(bucket: string, paths: string[]): Promise<{ deleted: string[]; failed: number }> {
  const deleted: string[] = [];
  let failed = 0;
  for (const part of chunk(paths, BATCH)) {
    const res = await fetch(`${base()}/storage/v1/object/${encodeURIComponent(bucket)}`, {
      method: "DELETE",
      headers: adminHeaders(),
      body: JSON.stringify({ prefixes: part }),
    });
    await res.body?.cancel();
    // Missing files count as deleted: the goal is that none remain.
    if (res.ok) deleted.push(...part);
    else {
      failed++;
      console.warn(`storage_delete_failed bucket=${bucket} status=${res.status} count=${part.length}`);
    }
  }
  return { deleted, failed };
}

/** Account deletions (migration 18). Never throws for one member: the others still get done. */
async function finishAccountDeletions(): Promise<Record<string, unknown>> {
  const files = ((await rpc("deleted_account_files", {})) as FileRow[] | null) ?? [];
  let filesDeleted = 0, failedBatches = 0;
  for (const [bucket, paths] of byBucket(files)) {
    const r = await deleteFiles(bucket, paths);
    filesDeleted += r.deleted.length;
    failedBatches += r.failed;
  }

  let finished = 0, loginFailures = 0;
  const unfinished = ((await rpc("unfinished_account_deletions", {})) as string[] | null) ?? [];
  if (failedBatches === 0) {
    for (const userId of unfinished) {
      const res = await fetch(`${base()}/auth/v1/admin/users/${encodeURIComponent(userId)}`, {
        method: "DELETE",
        headers: adminHeaders(),
      });
      await res.body?.cancel();
      if (res.ok || res.status === 404) {
        await rpc("finish_account_deletion", { p_user: userId });
        finished++;
      } else {
        loginFailures++;
        console.warn(`auth_delete_failed status=${res.status}`);
      }
    }
  }

  const purged = await rpc("purge_deleted_accounts", {});
  return {
    files_deleted: filesDeleted,
    failed_batches: failedBatches,
    finished,
    still_unfinished: unfinished.length - finished,
    login_failures: loginFailures,
    purged,
  };
}

function json(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { "content-type": "application/json" } });
}

export async function handler(req: Request): Promise<Response> {
  if (req.method !== "POST") return json(405, { error: "method_not_allowed" });
  const expected = Deno.env.get("CRON_SECRET") ?? "";
  const given = req.headers.get("x-cron-secret") ?? "";
  if (!expected || !safeEqual(given, expected)) return json(401, { error: "unauthorized" });

  try {
    const expiry = await rpc("run_verification_expiry", {});

    const due = (await rpc("verification_docs_due", {})) as DueRow[];
    const docs = await deleteFiles(BUCKET, [...new Set(due.map((r) => r.path))]);
    const deleted = new Set<string>(docs.deleted);
    const failedBatches = docs.failed;

    const ids = fullyDeleted(due, deleted);
    const cleared = ids.length > 0 ? await rpc("mark_verification_docs_deleted", { p_ids: ids }) : 0;

    // A failure here must not hide the work above; it is retried tomorrow.
    let accounts: Record<string, unknown>;
    try {
      accounts = await finishAccountDeletions();
    } catch (e) {
      console.error(`account_cleanup_failed ${(e as Error).message}`);
      accounts = { error: (e as Error).message };
    }

    return json(200, {
      expiry,
      files_deleted: deleted.size,
      verifications_cleared: cleared,
      failed_batches: failedBatches,
      accounts,
    });
  } catch (e) {
    console.error(`daily_maintenance_failed ${(e as Error).message}`);
    return json(500, { error: (e as Error).message });
  }
}

if (!Deno.env.get("DAILY_MAINTENANCE_NO_SERVE")) {
  Deno.serve(handler);
}
