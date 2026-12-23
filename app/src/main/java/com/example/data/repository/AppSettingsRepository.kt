package com.example.data.repository

import com.example.core.CommercialRateBasis
import com.example.core.IrrigationRulesConfig
import com.example.core.ModuleControlConfig
import com.example.core.OperationType
import com.example.core.PreferencesManager
import com.example.core.TrustBrandingConfig
import com.example.core.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

sealed interface CloudSettingsUpdate {
    data class Branding(val config: TrustBrandingConfig, val updatedAtMillis: Long) : CloudSettingsUpdate
    data class Irrigation(val config: IrrigationRulesConfig, val updatedAtMillis: Long) : CloudSettingsUpdate
    data class Modules(val config: ModuleControlConfig, val updatedAtMillis: Long) : CloudSettingsUpdate
}

class AppSettingsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val preferencesManager: PreferencesManager
) {
    private val collection = "app_settings"
    private val docBranding = "trust_branding"
    private val docIrrigation = "irrigation_rules"
    private val docModules = "module_control"

    private fun requireActorUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before updating cloud settings.")

    fun observeCloudSettings(): Flow<List<CloudSettingsUpdate>> = callbackFlow {
        if (auth.currentUser == null) {
            close()
            return@callbackFlow
        }
        val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        val registration = db.collection(collection).addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, collection)
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            val updates = snapshot.documents.mapNotNull { doc -> parseDoc(doc, est) }
            trySend(updates)
        }
        awaitClose { registration.remove() }
    }

    suspend fun pullAndApplyAll(): Result<Int> {
        if (auth.currentUser == null) return Result.success(0)
        return try {
            val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            val snapshot = db.collection(collection).get().await()
            val updates = snapshot.documents.mapNotNull { doc -> parseDoc(doc, est) }
            applyUpdatesToLocal(updates)
            Result.success(updates.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, collection)
            Result.failure(e)
        }
    }

    suspend fun applyUpdatesToLocal(updates: List<CloudSettingsUpdate>) {
        updates.forEach { update ->
            when (update) {
                is CloudSettingsUpdate.Branding -> preferencesManager.saveTrustBranding(update.config)
                is CloudSettingsUpdate.Irrigation -> preferencesManager.saveIrrigationRules(update.config)
                is CloudSettingsUpdate.Modules -> preferencesManager.saveModuleControl(update.config)
            }
        }
    }

    suspend fun pushTrustBranding(config: TrustBrandingConfig): Result<Unit> {
        val defaults = TrustBrandingConfig()
        return try {
            val actorUid = requireActorUid()
            db.collection(collection).document(docBranding).set(
                mapOf(
                    "trustName" to config.trustName.trim().ifBlank { defaults.trustName }.take(100),
                    "subtitle" to config.subtitle.trim().ifBlank { defaults.subtitle }.take(200),
                    "villageName" to config.villageName.trim().take(120),
                    "helplinePhone" to config.helplinePhone.trim().take(40),
                    "receiptTagline" to config.receiptTagline.trim().ifBlank { defaults.receiptTagline }.take(240),
                    "receiptFooter" to config.receiptFooter.trim().ifBlank { defaults.receiptFooter }.take(300),
                    "updatedByUid" to actorUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$collection/$docBranding")
            Result.failure(e)
        }
    }

    suspend fun pushIrrigationRules(config: IrrigationRulesConfig): Result<Unit> {
        val defaults = IrrigationRulesConfig()
        val safeMin = config.minHoursPerRequest.coerceIn(0.25, 24.0)
        val safeMax = config.maxHoursPerRequest.coerceIn(safeMin, 24.0)
        return try {
            val actorUid = requireActorUid()
            db.collection(collection).document(docIrrigation).set(
                mapOf(
                    "rateBasis" to CommercialRateBasis.safeValueOf(config.rateBasis).key,
                    "defaultCommercialRatePkr" to config.defaultCommercialRatePkr.trim().ifBlank { defaults.defaultCommercialRatePkr }.take(20),
                    "defaultCommercialRatePerBighaPkr" to config.defaultCommercialRatePerBighaPkr.trim().ifBlank { defaults.defaultCommercialRatePerBighaPkr }.take(20),
                    "minHoursPerRequest" to safeMin,
                    "maxHoursPerRequest" to safeMax,
                    "operatingHoursText" to config.operatingHoursText.trim().ifBlank { defaults.operatingHoursText }.take(100),
                    "waterRequestsPaused" to config.waterRequestsPaused,
                    "commercialIrrigationEnabled" to config.commercialIrrigationEnabled,
                    "rotationNote" to config.rotationNote.trim().ifBlank { defaults.rotationNote }.take(400),
                    "updatedByUid" to actorUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$collection/$docIrrigation")
            Result.failure(e)
        }
    }

    suspend fun pushModuleControl(config: ModuleControlConfig): Result<Unit> {
        return try {
            val actorUid = requireActorUid()
            db.collection(collection).document(docModules).set(
                mapOf(
                    "irrigationEnabled" to config.irrigationEnabled,
                    "agricultureEnabled" to config.agricultureEnabled,
                    "ushrEnabled" to config.ushrEnabled,
                    "inventoryEnabled" to config.inventoryEnabled,
                    "financeEnabled" to config.financeEnabled,
                    "receiptsEnabled" to config.receiptsEnabled,
                    "announcementsEnabled" to config.announcementsEnabled,
                    "madrasaPreviewEnabled" to config.madrasaPreviewEnabled,
                    "updatedByUid" to actorUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$collection/$docModules")
            Result.failure(e)
        }
    }

    private fun parseDoc(
        doc: DocumentSnapshot,
        est: DocumentSnapshot.ServerTimestampBehavior
    ): CloudSettingsUpdate? {
        if (!doc.exists()) return null
        val tsMillis = doc.getTimestamp("updatedAt", est)?.toDate()?.time ?: System.currentTimeMillis()
        return when (doc.id) {
            docBranding -> {
                val d = TrustBrandingConfig()
                CloudSettingsUpdate.Branding(
                    config = TrustBrandingConfig(
                        trustName = doc.getString("trustName")?.takeIf { it.isNotBlank() } ?: d.trustName,
                        subtitle = doc.getString("subtitle")?.takeIf { it.isNotBlank() } ?: d.subtitle,
                        villageName = doc.getString("villageName").orEmpty(),
                        helplinePhone = doc.getString("helplinePhone").orEmpty(),
                        receiptTagline = doc.getString("receiptTagline")?.takeIf { it.isNotBlank() } ?: d.receiptTagline,
                        receiptFooter = doc.getString("receiptFooter")?.takeIf { it.isNotBlank() } ?: d.receiptFooter
                    ),
                    updatedAtMillis = tsMillis
                )
            }
            docIrrigation -> {
                val d = IrrigationRulesConfig()
                val minH = (doc.getDouble("minHoursPerRequest") ?: d.minHoursPerRequest).coerceIn(0.25, 24.0)
                val maxH = (doc.getDouble("maxHoursPerRequest") ?: d.maxHoursPerRequest).coerceIn(minH, 24.0)
                CloudSettingsUpdate.Irrigation(
                    config = IrrigationRulesConfig(
                        rateBasis = CommercialRateBasis.safeValueOf(doc.getString("rateBasis")).key,
                        defaultCommercialRatePkr = doc.getString("defaultCommercialRatePkr")?.takeIf { it.isNotBlank() } ?: d.defaultCommercialRatePkr,
                        defaultCommercialRatePerBighaPkr = doc.getString("defaultCommercialRatePerBighaPkr")?.takeIf { it.isNotBlank() } ?: d.defaultCommercialRatePerBighaPkr,
                        minHoursPerRequest = minH,
                        maxHoursPerRequest = maxH,
                        operatingHoursText = doc.getString("operatingHoursText")?.takeIf { it.isNotBlank() } ?: d.operatingHoursText,
                        waterRequestsPaused = doc.getBoolean("waterRequestsPaused") ?: d.waterRequestsPaused,
                        commercialIrrigationEnabled = doc.getBoolean("commercialIrrigationEnabled") ?: d.commercialIrrigationEnabled,
                        rotationNote = doc.getString("rotationNote")?.takeIf { it.isNotBlank() } ?: d.rotationNote
                    ),
                    updatedAtMillis = tsMillis
                )
            }
            docModules -> {
                val d = ModuleControlConfig()
                CloudSettingsUpdate.Modules(
                    config = ModuleControlConfig(
                        irrigationEnabled = doc.getBoolean("irrigationEnabled") ?: d.irrigationEnabled,
                        agricultureEnabled = doc.getBoolean("agricultureEnabled") ?: d.agricultureEnabled,
                        ushrEnabled = doc.getBoolean("ushrEnabled") ?: d.ushrEnabled,
                        inventoryEnabled = doc.getBoolean("inventoryEnabled") ?: d.inventoryEnabled,
                        financeEnabled = doc.getBoolean("financeEnabled") ?: d.financeEnabled,
                        receiptsEnabled = doc.getBoolean("receiptsEnabled") ?: d.receiptsEnabled,
                        announcementsEnabled = doc.getBoolean("announcementsEnabled") ?: d.announcementsEnabled,
                        madrasaPreviewEnabled = doc.getBoolean("madrasaPreviewEnabled") ?: d.madrasaPreviewEnabled
                    ),
                    updatedAtMillis = tsMillis
                )
            }
            else -> null
        }
    }
}
