package org.onmyway.project.data.repository

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.common.IdGenerator
import org.onmyway.project.core.database.AppDatabase
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.local.dao.MyCommutePostDao
import org.onmyway.project.data.mapper.toDomain
import org.onmyway.project.data.mapper.toEntities
import org.onmyway.project.data.remote.CommutePostRemoteDataSource
import org.onmyway.project.data.sync.CoalesceResult
import org.onmyway.project.data.sync.OutboxOperation
import org.onmyway.project.data.sync.OutboxWriter
import org.onmyway.project.data.sync.SyncEntityType
import org.onmyway.project.data.sync.SyncScheduler
import org.onmyway.project.domain.model.CommutePost
import org.onmyway.project.domain.model.CommutePostDraft
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.CommutePostRepository

class CommutePostRepositoryImpl(
    private val database: AppDatabase,
    private val dao: MyCommutePostDao,
    private val outboxWriter: OutboxWriter,
    private val remote: CommutePostRemoteDataSource,
    private val authRepository: AuthRepository,
    private val idGenerator: IdGenerator,
    private val syncScheduler: SyncScheduler,
    private val clock: Clock = Clock.System,
) : CommutePostRepository {

    override fun observeMyPosts(): Flow<List<CommutePost>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeMyPost(id: String): Flow<CommutePost?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun createPost(draft: CommutePostDraft): AppResult<String> = try {
        val ownerId = authRepository.currentUserId()
            ?: return AppResult.Error(AppError.Auth("Not signed in"))
        val id = idGenerator.newId()
        val now = clock.now()
        val (postEntity, offerEntity, requestEntity) = draft.toEntities(id, ownerId, now, version = 0L)

        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                dao.upsertPost(postEntity)
                offerEntity?.let { dao.upsertOffer(it) }
                requestEntity?.let { dao.upsertRequest(it) }
                outboxWriter.enqueue(OutboxOperation.CREATE, SyncEntityType.COMMUTE_POST, id, payloadJson = "{}")
            }
        }
        syncScheduler.requestImmediate()
        AppResult.Success(id)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun updatePost(id: String, draft: CommutePostDraft): AppResult<Unit> = try {
        val ownerId = authRepository.currentUserId()
            ?: return AppResult.Error(AppError.Auth("Not signed in"))
        val now = clock.now()

        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                // Read the version inside the write lock so a sync finishing at the same
                // moment can't be overwritten with an older version.
                val currentVersion = dao.getById(id)?.post?.version ?: 0L
                val (postEntity, offerEntity, requestEntity) =
                    draft.toEntities(id, ownerId, now, version = currentVersion)
                dao.upsertPost(postEntity)
                offerEntity?.let { dao.upsertOffer(it) }
                requestEntity?.let { dao.upsertRequest(it) }
                outboxWriter.enqueue(OutboxOperation.UPDATE, SyncEntityType.COMMUTE_POST, id, payloadJson = "{}")
            }
        }
        syncScheduler.requestImmediate()
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun setStatus(id: String, status: CommutePostStatus): AppResult<Unit> = try {
        val now = clock.now()
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                dao.updatePostStatus(id, status, SyncStatus.PENDING, now)
                outboxWriter.enqueue(OutboxOperation.UPDATE, SyncEntityType.COMMUTE_POST, id, payloadJson = "{}")
            }
        }
        syncScheduler.requestImmediate()
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun deletePost(id: String): AppResult<Unit> = try {
        val now = clock.now()
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                dao.markDeleted(id, now, SyncStatus.PENDING)
                val coalesceRes = outboxWriter.enqueue(OutboxOperation.DELETE, SyncEntityType.COMMUTE_POST, id, payloadJson = "{}")
                if (coalesceRes is CoalesceResult.DropBoth) {
                    dao.hardDelete(id)
                }
            }
        }
        syncScheduler.requestImmediate()
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun refreshMyPosts(): AppResult<Unit> = try {
        val dtos = remote.fetchMine()
        val now = clock.now()
        val fetchedIds = dtos.map { it.id }

        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                for (dto in dtos) {
                    val local = dao.getById(dto.id)
                    if (local != null && local.post.syncStatus == SyncStatus.CONFLICT) {
                        // Server wins until a conflict screen exists: drop the stale local edit.
                        database.syncOutboxDao().deleteFailedFor(dto.id)
                    } else if (local != null && local.post.syncStatus != SyncStatus.SYNCED) {
                        // Offline-first: do not overwrite unsynced local pending row
                        continue
                    }
                    val (post, offer, request) = dto.toEntities(now)
                    dao.upsertPost(post)
                    offer?.let { dao.upsertOffer(it) }
                    request?.let { dao.upsertRequest(it) }
                }

                if (fetchedIds.isNotEmpty()) {
                    dao.deleteSyncedNotIn(fetchedIds)
                } else {
                    dao.deleteAllSynced()
                }
            }
        }
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }
}
