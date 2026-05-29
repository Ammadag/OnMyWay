# Offline-First Strategy

This document outlines the offline-first strategy for the OnMyWay project as per the guidelines in `AGENTS.md`.

## 1. Local Source of Truth
- Room KMP local database is the primary UI source of truth.
- UI components observe local database flows (using Flow/StateFlow).
- Remote responses update the local database, which in turn triggers UI updates.

## 2. Write Operations
- All user writes follow local-first or optimistic patterns.
- For simple writes:
    1. Write to local pending state.
    2. Enqueue in `sync_outbox`.
    3. Background/foreground sync sends to remote.
    4. Success updates local synced state.
- For critical server-authoritative writes:
    1. Create local pending operation.
    2. Call Supabase Edge Function / RPC.
    3. Server validates and returns authoritative state.
    4. Update local DB.

## 3. Sync Metadata
Every syncable entity includes:
- `localId: String` (Primary Key)
- `remoteId: String?`
- `syncStatus: SyncStatus` (SYNCED, PENDING_CREATE, etc.)
- `pendingAction: PendingAction?`
- `version: Long`
- `createdAt: Instant`
- `updatedAt: Instant`
- `lastSyncedAt: Instant?`
- `deletedAt: Instant?`

## 4. Conflict Resolution
- Server wins when the local row is clean/synced.
- Local pending changes are NOT overwritten by remote refresh.
- If both server and local changed after last sync, mark as `CONFLICT`.
- For seat availability and bookings, the server state is authoritative.

## 5. Realtime Updates
- Supabase Realtime is treated as an invalidation/update signal.
- Realtime events trigger a fetch or delta application to the local DB.
- UI updates from the local DB, not directly from Realtime listeners.

## 6. Cache Freshness
- Show cached data immediately.
- Refresh in the background if online.
- Do not block the feed on network unless there is no cache.
