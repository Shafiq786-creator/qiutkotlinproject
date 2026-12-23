package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.local.AnnouncementEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.AwiemsDatabase
import com.example.data.remote.AnnouncementDto
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AnnouncementRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val database: AwiemsDatabase
) {
    private val validPriorities = setOf("NORMAL", "IMPORTANT", "URGENT")

    private fun requireActorUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before managing announcements.")

    fun observeAll(): Flow<List<AnnouncementEntity>> = database.announcementDao().observeAll()

    fun observeActive(): Flow<List<AnnouncementEntity>> = database.announcementDao().observeActive()

    suspend fun pullAnnouncements(): Result<Unit> {
        if (auth.currentUser == null) return Result.success(Unit)
        return try {
            val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            val docs = db.collection("announcements").get().await().documents
            val items = docs.mapNotNull { doc ->
                doc.toObject(AnnouncementDto::class.java, est)?.let { dto ->
                    val id = dto.id.ifBlank { doc.id }
                    AnnouncementEntity(
                        id = id,
                        title = dto.title,
                        message = dto.message,
                        priority = if (dto.priority in validPriorities) dto.priority else "NORMAL",
                        active = dto.active,
                        createdByUid = dto.createdByUid,
                        createdAtMillis = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = dto.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }
            database.announcementDao().replaceAll(items)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "announcements")
            Result.failure(e)
        }
    }

    suspend fun createAnnouncement(
        title: String,
        message: String,
        priority: String
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanMessage = message.trim()
        val cleanPriority = if (priority in validPriorities) priority else "NORMAL"
        if (cleanTitle.length < 2 || cleanTitle.length > 120) {
            return Result.failure(IllegalArgumentException("Title must be between 2 and 120 characters."))
        }
        if (cleanMessage.length < 2 || cleanMessage.length > 1000) {
            return Result.failure(IllegalArgumentException("Message must be between 2 and 1000 characters."))
        }
        return try {
            val actorUid = requireActorUid()
            val id = "ann-${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.collection("announcements").document(id).set(
                mapOf(
                    "title" to cleanTitle,
                    "message" to cleanMessage,
                    "priority" to cleanPriority,
                    "active" to true,
                    "createdByUid" to actorUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val now = System.currentTimeMillis()
            database.announcementDao().upsert(
                AnnouncementEntity(
                    id = id,
                    title = cleanTitle,
                    message = cleanMessage,
                    priority = cleanPriority,
                    active = true,
                    createdByUid = actorUid,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            logAudit(actorUid, "CREATE_ANNOUNCEMENT", id, "Posted $cleanPriority notice: $cleanTitle")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "announcements")
            Result.failure(e)
        }
    }

    suspend fun updateAnnouncement(
        item: AnnouncementEntity,
        title: String,
        message: String,
        priority: String,
        active: Boolean
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanMessage = message.trim()
        val cleanPriority = if (priority in validPriorities) priority else "NORMAL"
        if (cleanTitle.length < 2 || cleanTitle.length > 120) {
            return Result.failure(IllegalArgumentException("Title must be between 2 and 120 characters."))
        }
        if (cleanMessage.length < 2 || cleanMessage.length > 1000) {
            return Result.failure(IllegalArgumentException("Message must be between 2 and 1000 characters."))
        }
        return try {
            val actorUid = requireActorUid()
            db.collection("announcements").document(item.id).update(
                mapOf(
                    "title" to cleanTitle,
                    "message" to cleanMessage,
                    "priority" to cleanPriority,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            database.announcementDao().upsert(
                item.copy(
                    title = cleanTitle,
                    message = cleanMessage,
                    priority = cleanPriority,
                    active = active,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            logAudit(actorUid, "UPDATE_ANNOUNCEMENT", item.id, "Updated notice: $cleanTitle")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "announcements/${item.id}")
            Result.failure(e)
        }
    }

    suspend fun setAnnouncementActive(item: AnnouncementEntity, active: Boolean): Result<Unit> {
        return try {
            val actorUid = requireActorUid()
            db.collection("announcements").document(item.id).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            database.announcementDao().upsert(
                item.copy(active = active, updatedAtMillis = System.currentTimeMillis())
            )
            val statusLabel = if (active) "published" else "hidden"
            logAudit(actorUid, "TOGGLE_ANNOUNCEMENT", item.id, "Marked notice $statusLabel: ${item.title}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "announcements/${item.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(item: AnnouncementEntity): Result<Unit> {
        return try {
            val actorUid = requireActorUid()
            db.collection("announcements").document(item.id).delete().await()
            database.announcementDao().deleteById(item.id)
            logAudit(actorUid, "DELETE_ANNOUNCEMENT", item.id, "Deleted notice: ${item.title}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "announcements/${item.id}")
            Result.failure(e)
        }
    }

    private suspend fun logAudit(actorUid: String, action: String, entityId: String, summary: String) {
        database.auditDao().insert(
            AuditLogEntity(
                id = "aud-${UUID.randomUUID().toString().take(8)}",
                actorUid = actorUid,
                action = action,
                entityType = "announcement",
                entityId = entityId,
                summary = summary
            )
        )
    }
}
