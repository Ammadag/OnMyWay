// OnMyWay · Edge Function "daily-maintenance"
//
// Run once a day by a Supabase Cron job (Integrations → Cron). It:
//   1. sends licence-expiry reminders and expires lapsed licences (SQL: run_verification_expiry),
//   2. deletes verification photos 30 days after the review decision, and files no verification
//      points at any more, through the Storage API (SQL: verification_docs_due,
//      mark_verification_docs_deleted). Files must go through the Storage API, not SQL.
//
// Secrets (Supabase → Edge Functions → Secrets):
//   CRON_SECRET   a random string; the cron job sends it in the "x-cron-secret" header
// Provided by Supabase automatically: SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY.
//
// Deploy with "Verify JWT" OFF: the cron job authenticates with CRON_SECRET instead.
// Never log file paths (they contain member ids).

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
  if (!res.ok) throw new Error(`${name}_${res.status}`);
  return await res.json();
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
    const deleted = new Set<string>();
    let failedBatches = 0;
    for (const paths of chunk([...new Set(due.map((r) => r.path))], BATCH)) {
      const res = await fetch(`${base()}/storage/v1/object/${BUCKET}`, {
        method: "DELETE",
        headers: adminHeaders(),
        body: JSON.stringify({ prefixes: paths }),
      });
      if (res.ok) {
        await res.body?.cancel();
        // Missing files count as deleted: the goal is that none remain.
        for (const p of paths) deleted.add(p);
      } else {
        failedBatches++;
        console.warn(`storage_delete_failed status=${res.status} count=${paths.length}`);
        await res.body?.cancel();
      }
    }

    const ids = fullyDeleted(due, deleted);
    const cleared = ids.length > 0 ? await rpc("mark_verification_docs_deleted", { p_ids: ids }) : 0;

    return json(200, { expiry, files_deleted: deleted.size, verifications_cleared: cleared, failed_batches: failedBatches });
  } catch (e) {
    console.error(`daily_maintenance_failed ${(e as Error).message}`);
    return json(500, { error: (e as Error).message });
  }
}

if (!Deno.env.get("DAILY_MAINTENANCE_NO_SERVE")) {
  Deno.serve(handler);
}
