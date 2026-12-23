package com.example.data.sync

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.local.SyncQueueDao
import com.example.data.local.SyncQueueEntity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

class SyncManager(
    private val context: Context,
    private val syncQueueDao: SyncQueueDao,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    val pendingCountFlow: Flow<Int> = syncQueueDao.observePendingCount()
    val recentQueueFlow: Flow<List<SyncQueueEntity>> = syncQueueDao.observeRecentQueue()

    suspend fun enqueueMutation(
        collectionName: String,
        documentId: String,
        operation: String, // "CREATE" or "UPDATE"
        payload: Map<String, Any>,
        idempotencyKey: String = UUID.randomUUID().toString()
    ) {
        val json = JSONObject()
        payload.forEach { (k, v) -> json.put(k, v) }
        val entry = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            collectionName = collectionName,
            documentId = documentId,
            operation = operation,
            payloadJson = json.toString(),
            idempotencyKey = idempotencyKey,
            status = "PENDING"
        )
        syncQueueDao.enqueue(entry)
        scheduleBackgroundSync()
    }

    fun scheduleBackgroundSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(SYNC_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    suspend fun flushPendingQueue(): Result<Int> {
        if (auth.currentUser == null) {
            return Result.success(0)
        }
        val items = syncQueueDao.getPendingItems()
        var syncedCount = 0
        for (item in items) {
            try {
                val map = parseJsonToMap(item.payloadJson)
                val docRef = db.collection(item.collectionName).document(item.documentId)
                if (item.operation == "CREATE") {
                    map["createdAt"] = FieldValue.serverTimestamp()
                    map["updatedAt"] = FieldValue.serverTimestamp()
                    docRef.set(map).await()
                } else {
                    map["updatedAt"] = FieldValue.serverTimestamp()
                    if (map.containsKey("acceptedAt") && map["acceptedAt"] == "__SERVER_TS__") {
                        map["acceptedAt"] = FieldValue.serverTimestamp()
                    }
                    docRef.update(map).await()
                }
                syncQueueDao.updateStatus(item.id, "SYNCED", item.retryCount, "")
                syncedCount++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(
                    e,
                    if (item.operation == "CREATE") OperationType.CREATE else OperationType.UPDATE,
                    "${item.collectionName}/${item.documentId}"
                )
                val nextRetries = item.retryCount + 1
                val nextStatus = if (nextRetries >= 5) "FAILED" else "PENDING"
                syncQueueDao.updateStatus(item.id, nextStatus, nextRetries, e.localizedMessage ?: "Sync error")
                Log.w("SyncManager", "Sync failed for ${item.collectionName}/${item.documentId}: ${e.message}")
            }
        }
        syncQueueDao.clearSynced()
        return Result.success(syncedCount)
    }

    private fun parseJsonToMap(jsonStr: String): MutableMap<String, Any> {
        val obj = JSONObject(jsonStr)
        val result = mutableMapOf<String, Any>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.get(key)
            if (value != JSONObject.NULL) {
                result[key] = when (value) {
                    is Int -> value.toLong()
                    is Long, is Double, is Boolean, is String -> value
                    else -> value.toString()
                }
            }
        }
        return result
    }

    companion object {
        const val SYNC_WORK_NAME = "awiems_pending_sync_work"
    }
}
