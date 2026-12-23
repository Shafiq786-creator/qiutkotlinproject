package com.example.data.repository

import com.example.core.MoneyAndDecimal
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.local.*
import com.example.data.remote.*
import com.example.data.sync.SyncManager
import com.example.domain.calculator.UshrCalculator
import com.example.domain.model.FundCategory
import com.example.domain.model.InventoryMovementType
import com.example.util.QrCodeGenerator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.math.BigDecimal
import java.util.UUID

class AwiemsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val database: AwiemsDatabase,
    private val syncManager: SyncManager
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before performing this operation.")

    // --- Reactive Local (Room) Observations (Primary Single Source of Truth) ---
    fun observeFarmers(isAdmin: Boolean, uid: String): Flow<List<FarmerEntity>> =
        if (isAdmin) database.farmerDao().observeAll() else database.farmerDao().observeByUid(uid)

    fun observeLandParcels(isAdmin: Boolean, uid: String): Flow<List<LandParcelEntity>> =
        if (isAdmin) database.landParcelDao().observeAll() else database.landParcelDao().observeByUid(uid)

    fun observeAgreements(isAdmin: Boolean, uid: String): Flow<List<ParticipationAgreementEntity>> =
        if (isAdmin) database.agreementDao().observeAll() else database.agreementDao().observeByUid(uid)

    fun observeTubeWells(): Flow<List<TubeWellEntity>> =
        database.tubeWellDao().observeAll()

    fun observeIrrigationRequests(isAdmin: Boolean, uid: String): Flow<List<IrrigationRequestEntity>> =
        if (isAdmin) database.irrigationDao().observeAll() else database.irrigationDao().observeByUid(uid)

    fun observeSeasons(): Flow<List<AgriculturalSeasonEntity>> =
        database.agricultureDao().observeSeasons()

    fun observeCrops(isAdmin: Boolean, uid: String): Flow<List<CropRecordEntity>> =
        if (isAdmin) database.agricultureDao().observeCrops() else database.agricultureDao().observeCropsByUid(uid)

    fun observeHarvests(isAdmin: Boolean, uid: String): Flow<List<HarvestRecordEntity>> =
        if (isAdmin) database.agricultureDao().observeHarvests() else database.agricultureDao().observeHarvestsByUid(uid)

    fun observeUshrPolicies(): Flow<List<UshrPolicyEntity>> =
        database.ushrDao().observePolicies()

    fun observeUshrAssessments(isAdmin: Boolean, uid: String): Flow<List<UshrAssessmentEntity>> =
        if (isAdmin) database.ushrDao().observeAssessments() else database.ushrDao().observeAssessmentsByUid(uid)

    fun observeReceipts(isAdmin: Boolean, uid: String): Flow<List<ReceiptEntity>> =
        if (isAdmin) database.receiptDao().observeAll() else database.receiptDao().observeByUid(uid)

    fun observeFacilities(): Flow<List<StorageFacilityEntity>> =
        database.inventoryDao().observeFacilities()

    fun observeInventoryMovements(): Flow<List<InventoryMovementEntity>> =
        database.inventoryDao().observeMovements()

    fun observeFinancialTransactions(): Flow<List<FinancialTransactionEntity>> =
        database.financeDao().observeAll()

    fun observeAuditLogs(): Flow<List<AuditLogEntity>> =
        database.auditDao().observeAll()

    // --- Remote Pull / Refresh into Room (Aligned with Firestore Security Rules!) ---
    suspend fun pullRemoteSnapshot(isAdmin: Boolean, uid: String): Result<Unit> {
        if (auth.currentUser == null || uid.isBlank()) return Result.success(Unit)
        return try {
            val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            val farmersQuery = if (isAdmin) db.collection("farmers") else db.collection("farmers").whereEqualTo("farmerUid", uid)
            farmersQuery.get().await().documents.mapNotNull { doc ->
                doc.toObject(FarmerDto::class.java, est)?.let {
                    FarmerEntity(
                        id = it.id.ifBlank { doc.id },
                        farmerCode = it.farmerCode,
                        farmerUid = it.farmerUid,
                        fullName = it.fullName,
                        fatherName = it.fatherName,
                        phone = it.phone,
                        email = it.email,
                        village = it.village,
                        address = it.address,
                        category = it.category,
                        status = it.status,
                        participationStatus = it.participationStatus,
                        verificationStatus = it.verificationStatus,
                        createdByUid = it.createdByUid,
                        syncStatus = "SYNCED",
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }.let { if (it.isNotEmpty()) database.farmerDao().upsertAll(it) }

            val landQuery = if (isAdmin) db.collection("land_parcels") else db.collection("land_parcels").whereEqualTo("farmerUid", uid)
            landQuery.get().await().documents.mapNotNull { doc ->
                doc.toObject(LandParcelDto::class.java, est)?.let {
                    LandParcelEntity(
                        id = it.id.ifBlank { doc.id },
                        landCode = it.landCode,
                        farmerId = it.farmerId,
                        farmerUid = it.farmerUid,
                        village = it.village,
                        description = it.description,
                        areaValue = it.areaValue,
                        areaUnit = it.areaUnit,
                        landownerName = it.landownerName,
                        cultivatorName = it.cultivatorName,
                        ownershipType = it.ownershipType,
                        cropOwnershipArrangement = it.cropOwnershipArrangement,
                        verificationStatus = it.verificationStatus,
                        verifiedByUid = it.verifiedByUid,
                        syncStatus = "SYNCED",
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }.let { if (it.isNotEmpty()) database.landParcelDao().upsertAll(it) }

            val agrQuery = if (isAdmin) db.collection("participation_agreements") else db.collection("participation_agreements").whereEqualTo("farmerUid", uid)
            agrQuery.get().await().documents.mapNotNull { doc ->
                doc.toObject(ParticipationAgreementDto::class.java, est)?.let {
                    ParticipationAgreementEntity(
                        id = it.id.ifBlank { doc.id },
                        farmerId = it.farmerId,
                        farmerUid = it.farmerUid,
                        version = it.version.toInt(),
                        contentSnapshot = it.contentSnapshot,
                        status = it.status,
                        issuedByUid = it.issuedByUid,
                        acceptedByUid = it.acceptedByUid,
                        acceptedAtMillis = it.acceptedAt?.toDate()?.time ?: 0L,
                        syncStatus = "SYNCED",
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }.let { if (it.isNotEmpty()) database.agreementDao().upsertAll(it) }

            db.collection("tube_wells").get().await().documents.mapNotNull { doc ->
                doc.toObject(TubeWellDto::class.java, est)?.let {
                    TubeWellEntity(
                        id = it.id.ifBlank { doc.id },
                        name = it.name,
                        village = it.village,
                        solarCapacityKw = it.solarCapacityKw,
                        status = it.status,
                        commercialRateMinorPerHour = it.commercialRateMinorPerHour,
                        currency = it.currency,
                        syncStatus = "SYNCED",
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }.let { if (it.isNotEmpty()) database.tubeWellDao().upsertAll(it) }

            val irrQuery = if (isAdmin) db.collection("irrigation_requests") else db.collection("irrigation_requests").whereEqualTo("farmerUid", uid)
            irrQuery.get().await().documents.mapNotNull { doc ->
                doc.toObject(IrrigationRequestDto::class.java, est)?.let {
                    IrrigationRequestEntity(
                        id = it.id.ifBlank { doc.id },
                        farmerId = it.farmerId,
                        farmerUid = it.farmerUid,
                        landId = it.landId,
                        cropId = it.cropId,
                        tubeWellId = it.tubeWellId,
                        serviceType = it.serviceType,
                        status = it.status,
                        requestedMinutes = it.requestedMinutes.toInt(),
                        actualMinutes = it.actualMinutes.toInt(),
                        operatorName = it.operatorName,
                        scheduledSlot = it.scheduledSlot,
                        feeMinor = it.feeMinor,
                        notes = it.notes,
                        syncStatus = "SYNCED",
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }.let { if (it.isNotEmpty()) database.irrigationDao().upsertAll(it) }

            val cropQuery = if (isAdmin) db.collection("crop_records") else db.collection("crop_records").whereEqualTo("farmerUid", uid)
            cropQuery.get().await().documents.mapNotNull { doc ->
                doc.toObject(CropRecordDto::class.java, est)?.let {
                    CropRecordEntity(
                        id = it.id.ifBlank { doc.id },
                        farmerId = it.farmerId,
                        farmerUid = it.farmerUid,
                        landId = it.landId,
                        seasonName = it.seasonName,
                        seasonType = it.seasonType,
                        cropName = it.cropName,
                        cultivatedArea = it.cultivatedArea,
                        areaUnit = it.areaUnit,
                        status = it.status,
                        syncStatus = "SYNCED",
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }.let { if (it.isNotEmpty()) database.agricultureDao().upsertCrops(it) }

            val harvestQuery = if (isAdmin) db.collection("harvest_records") else db.collection("harvest_records").whereEqualTo("farmerUid", uid)
            harvestQuery.get().await().documents.mapNotNull { doc ->
                doc.toObject(HarvestRecordDto::class.java, est)?.let {
                    HarvestRecordEntity(
                        id = it.id.ifBlank { doc.id },
                        farmerId = it.farmerId,
                        farmerUid = it.farmerUid,
                        cropId = it.cropId,
                        cropName = it.cropName,
                        quantityDecimal = it.quantityDecimal,
                        unit = it.unit,
                        verificationStatus = it.verificationStatus,
                        verifiedByUid = it.verifiedByUid,
                        syncStatus = "SYNCED",
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }.let { if (it.isNotEmpty()) database.agricultureDao().upsertHarvests(it) }

            db.collection("ushr_policies").get().await().documents.mapNotNull { doc ->
                doc.toObject(UshrPolicyDto::class.java, est)?.let {
                    UshrPolicyEntity(
                        id = it.id.ifBlank { doc.id },
                        version = it.version.toInt(),
                        policyName = it.policyName,
                        cropName = it.cropName,
                        irrigationClass = it.irrigationClass,
                        rateBps = it.rateBps.toInt(),
                        approvedByMufti = it.approvedByMufti,
                        active = it.active,
                        syncStatus = "SYNCED",
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }.let { if (it.isNotEmpty()) database.ushrDao().upsertPolicies(it) }

            val assessQuery = if (isAdmin) db.collection("ushr_assessments") else db.collection("ushr_assessments").whereEqualTo("farmerUid", uid)
            assessQuery.get().await().documents.mapNotNull { doc ->
                doc.toObject(UshrAssessmentDto::class.java, est)?.let {
                    UshrAssessmentEntity(
                        id = it.id.ifBlank { doc.id },
                        farmerId = it.farmerId,
                        farmerUid = it.farmerUid,
                        harvestId = it.harvestId,
                        cropName = it.cropName,
                        totalProductionDecimal = it.totalProductionDecimal,
                        unit = it.unit,
                        policyId = it.policyId,
                        policyVersion = it.policyVersion.toInt(),
                        rateBps = it.rateBps.toInt(),
                        assessedQuantityDecimal = it.assessedQuantityDecimal,
                        collectedQuantityDecimal = it.collectedQuantityDecimal,
                        status = it.status,
                        syncStatus = "SYNCED",
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }.let { if (it.isNotEmpty()) database.ushrDao().upsertAssessments(it) }

            val rcpQuery = if (isAdmin) db.collection("receipts") else db.collection("receipts").whereEqualTo("farmerUid", uid)
            rcpQuery.get().await().documents.mapNotNull { doc ->
                doc.toObject(ReceiptDto::class.java, est)?.let {
                    ReceiptEntity(
                        id = it.id.ifBlank { doc.id },
                        receiptNumber = it.receiptNumber,
                        receiptType = it.receiptType,
                        farmerId = it.farmerId,
                        farmerUid = it.farmerUid,
                        farmerName = it.farmerName,
                        amountMinor = it.amountMinor,
                        currency = it.currency,
                        produceQuantityDecimal = it.produceQuantityDecimal,
                        produceUnit = it.produceUnit,
                        qrVerificationCode = it.qrVerificationCode,
                        status = it.status,
                        issuedByUid = it.issuedByUid,
                        idempotencyKey = it.idempotencyKey,
                        syncStatus = "SYNCED",
                        createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }.let { if (it.isNotEmpty()) database.receiptDao().upsertAll(it) }

            if (isAdmin) {
                db.collection("inventory_movements").get().await().documents.mapNotNull { doc ->
                    doc.toObject(InventoryMovementDto::class.java, est)?.let {
                        InventoryMovementEntity(
                            id = it.id.ifBlank { doc.id },
                            facilityName = it.facilityName,
                            cropName = it.cropName,
                            lotCode = it.lotCode,
                            grade = it.grade,
                            movementType = it.movementType,
                            quantityDeltaDecimal = it.quantityDeltaDecimal,
                            unit = it.unit,
                            receiptNumber = it.receiptNumber,
                            recordedByUid = it.recordedByUid,
                            syncStatus = "SYNCED",
                            createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                }.let { if (it.isNotEmpty()) database.inventoryDao().upsertMovements(it) }

                db.collection("financial_transactions").get().await().documents.mapNotNull { doc ->
                    doc.toObject(FinancialTransactionDto::class.java, est)?.let {
                        FinancialTransactionEntity(
                            id = it.id.ifBlank { doc.id },
                            debitAccount = it.debitAccount,
                            creditAccount = it.creditAccount,
                            fundCategory = it.fundCategory,
                            restricted = it.restricted,
                            amountMinor = it.amountMinor,
                            currency = it.currency,
                            description = it.description,
                            idempotencyKey = it.idempotencyKey,
                            recordedByUid = it.recordedByUid,
                            syncStatus = "SYNCED",
                            createdAtMillis = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            updatedAtMillis = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                }.let { if (it.isNotEmpty()) database.financeDao().upsertAll(it) }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "sync_pull")
            Result.failure(e)
        }
    }

    // Real-time stream example using snapshots() for tube wells (demonstrates live Firestore listeners cleanly)
    fun observeRemoteTubeWellUpdates(): Flow<List<TubeWellDto>> =
        db.collection("tube_wells")
            .snapshots()
            .map { snap -> snap.toObjects(TubeWellDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (fsErr != null && auth.currentUser != null) {
                    handleFirestoreError(fsErr, OperationType.LIST, "tube_wells")
                }
                throw error
            }

    // --- Offline-First Mutations (Write Room immediately + Queue Firestore Sync) ---

    suspend fun createFarmer(
        fullName: String,
        fatherName: String,
        phone: String,
        email: String,
        village: String,
        address: String,
        category: String,
        participationStatus: String,
        linkedFarmerUid: String = ""
    ): Result<FarmerEntity> {
        return try {
            val actorUid = requireUserId()
            val id = "frm-${UUID.randomUUID().toString().take(8)}"
            val code = "FRM-${(1000..9999).random()}"
            val entity = FarmerEntity(
                id = id,
                farmerCode = code,
                farmerUid = linkedFarmerUid.trim(),
                fullName = fullName.trim(),
                fatherName = fatherName.trim(),
                phone = phone.trim(),
                email = email.trim(),
                village = village.trim(),
                address = address.trim(),
                category = category,
                status = "ACTIVE",
                participationStatus = participationStatus,
                verificationStatus = "PENDING",
                createdByUid = actorUid,
                syncStatus = "PENDING"
            )
            database.farmerDao().upsert(entity)
            logAudit(actorUid, "CREATE_FARMER", "farmer", id, "Registered farmer ${entity.fullName} ($code)")
            syncManager.enqueueMutation(
                collectionName = "farmers",
                documentId = id,
                operation = "CREATE",
                payload = mapOf(
                    "farmerCode" to entity.farmerCode,
                    "farmerUid" to entity.farmerUid,
                    "fullName" to entity.fullName,
                    "fatherName" to entity.fatherName,
                    "phone" to entity.phone,
                    "email" to entity.email,
                    "village" to entity.village,
                    "address" to entity.address,
                    "category" to entity.category,
                    "status" to entity.status,
                    "participationStatus" to entity.participationStatus,
                    "verificationStatus" to entity.verificationStatus,
                    "createdByUid" to entity.createdByUid
                ).filterValues { it != "" || it == entity.farmerUid || it == entity.email }
            )
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyFarmer(farmer: FarmerEntity, newStatus: String): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            val updated = farmer.copy(verificationStatus = newStatus, updatedAtMillis = System.currentTimeMillis(), syncStatus = "PENDING")
            database.farmerDao().upsert(updated)
            logAudit(actorUid, "VERIFY_FARMER", "farmer", farmer.id, "${farmer.fullName} marked $newStatus")
            syncManager.enqueueMutation(
                collectionName = "farmers",
                documentId = farmer.id,
                operation = "UPDATE",
                payload = mapOf("verificationStatus" to newStatus)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createLandParcel(
        farmer: FarmerEntity,
        village: String,
        description: String,
        areaValue: Double,
        areaUnit: String,
        landownerName: String,
        cultivatorName: String,
        ownershipType: String,
        cropOwnershipArrangement: String
    ): Result<LandParcelEntity> {
        return try {
            val actorUid = requireUserId()
            val id = "lnd-${UUID.randomUUID().toString().take(8)}"
            val code = "LND-${(100..999).random()}"
            val entity = LandParcelEntity(
                id = id,
                landCode = code,
                farmerId = farmer.id,
                farmerUid = farmer.farmerUid,
                village = village.trim(),
                description = description.trim(),
                areaValue = areaValue,
                areaUnit = areaUnit,
                landownerName = landownerName.trim(),
                cultivatorName = cultivatorName.trim(),
                ownershipType = ownershipType,
                cropOwnershipArrangement = cropOwnershipArrangement.trim(),
                verificationStatus = "PENDING",
                syncStatus = "PENDING"
            )
            database.landParcelDao().upsert(entity)
            logAudit(actorUid, "CREATE_LAND", "land_parcel", id, "Added $code ($areaValue $areaUnit) for ${farmer.fullName}")
            syncManager.enqueueMutation(
                collectionName = "land_parcels",
                documentId = id,
                operation = "CREATE",
                payload = mapOf(
                    "landCode" to entity.landCode,
                    "farmerId" to entity.farmerId,
                    "farmerUid" to entity.farmerUid,
                    "village" to entity.village,
                    "description" to entity.description,
                    "areaValue" to entity.areaValue,
                    "areaUnit" to entity.areaUnit,
                    "landownerName" to entity.landownerName,
                    "cultivatorName" to entity.cultivatorName,
                    "ownershipType" to entity.ownershipType,
                    "cropOwnershipArrangement" to entity.cropOwnershipArrangement,
                    "verificationStatus" to entity.verificationStatus
                )
            )
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyLandParcel(land: LandParcelEntity, status: String): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            database.landParcelDao().upsert(
                land.copy(
                    verificationStatus = status,
                    verifiedByUid = actorUid,
                    updatedAtMillis = System.currentTimeMillis(),
                    syncStatus = "PENDING"
                )
            )
            logAudit(actorUid, "VERIFY_LAND", "land_parcel", land.id, "${land.landCode} marked $status")
            syncManager.enqueueMutation(
                collectionName = "land_parcels",
                documentId = land.id,
                operation = "UPDATE",
                payload = mapOf("verificationStatus" to status, "verifiedByUid" to actorUid)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun issueParticipationAgreement(
        farmer: FarmerEntity,
        version: Int,
        contentSnapshot: String
    ): Result<ParticipationAgreementEntity> {
        return try {
            val actorUid = requireUserId()
            val id = "agr-${UUID.randomUUID().toString().take(8)}"
            val entity = ParticipationAgreementEntity(
                id = id,
                farmerId = farmer.id,
                farmerUid = farmer.farmerUid,
                version = version,
                contentSnapshot = contentSnapshot.trim(),
                status = "ISSUED",
                issuedByUid = actorUid,
                syncStatus = "PENDING"
            )
            database.agreementDao().upsert(entity)
            logAudit(actorUid, "ISSUE_AGREEMENT", "agreement", id, "Issued v$version to ${farmer.fullName}")
            syncManager.enqueueMutation(
                collectionName = "participation_agreements",
                documentId = id,
                operation = "CREATE",
                payload = mapOf(
                    "farmerId" to entity.farmerId,
                    "farmerUid" to entity.farmerUid,
                    "version" to entity.version.toLong(),
                    "contentSnapshot" to entity.contentSnapshot,
                    "status" to entity.status,
                    "issuedByUid" to entity.issuedByUid
                )
            )
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun acceptParticipationAgreement(agreement: ParticipationAgreementEntity): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            val now = System.currentTimeMillis()
            database.agreementDao().upsert(
                agreement.copy(
                    status = "ACCEPTED",
                    acceptedByUid = actorUid,
                    acceptedAtMillis = now,
                    updatedAtMillis = now,
                    syncStatus = "PENDING"
                )
            )
            logAudit(actorUid, "ACCEPT_AGREEMENT", "agreement", agreement.id, "Accepted v${agreement.version}")
            syncManager.enqueueMutation(
                collectionName = "participation_agreements",
                documentId = agreement.id,
                operation = "UPDATE",
                payload = mapOf(
                    "status" to "ACCEPTED",
                    "acceptedByUid" to actorUid,
                    "acceptedAt" to "__SERVER_TS__"
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registerTubeWell(
        name: String,
        village: String,
        solarCapacityKw: Double,
        commercialRateMajorPerHour: String
    ): Result<TubeWellEntity> {
        return try {
            val actorUid = requireUserId()
            val rateMinor = MoneyAndDecimal.parseToMinorUnits(commercialRateMajorPerHour) ?: 0L
            val id = "tw-${UUID.randomUUID().toString().take(8)}"
            val entity = TubeWellEntity(
                id = id,
                name = name.trim(),
                village = village.trim(),
                solarCapacityKw = solarCapacityKw,
                status = "ACTIVE",
                commercialRateMinorPerHour = rateMinor,
                currency = MoneyAndDecimal.DEFAULT_CURRENCY,
                syncStatus = "PENDING"
            )
            database.tubeWellDao().upsert(entity)
            logAudit(actorUid, "REGISTER_TUBEWELL", "tube_well", id, "Registered ${entity.name} (${solarCapacityKw}kW)")
            syncManager.enqueueMutation(
                collectionName = "tube_wells",
                documentId = id,
                operation = "CREATE",
                payload = mapOf(
                    "name" to entity.name,
                    "village" to entity.village,
                    "solarCapacityKw" to entity.solarCapacityKw,
                    "status" to entity.status,
                    "commercialRateMinorPerHour" to entity.commercialRateMinorPerHour,
                    "currency" to entity.currency
                )
            )
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitIrrigationRequest(
        farmerId: String,
        farmerUid: String,
        landId: String,
        cropId: String,
        tubeWellId: String,
        serviceType: String,
        requestedMinutes: Int,
        notes: String
    ): Result<IrrigationRequestEntity> {
        return try {
            val actorUid = requireUserId()
            val id = "irr-${UUID.randomUUID().toString().take(8)}"
            val entity = IrrigationRequestEntity(
                id = id,
                farmerId = farmerId,
                farmerUid = farmerUid.ifBlank { actorUid },
                landId = landId,
                cropId = cropId,
                tubeWellId = tubeWellId,
                serviceType = serviceType,
                status = "REQUESTED",
                requestedMinutes = requestedMinutes,
                actualMinutes = 0,
                feeMinor = 0L,
                notes = notes.trim(),
                syncStatus = "PENDING"
            )
            database.irrigationDao().upsert(entity)
            logAudit(actorUid, "REQUEST_IRRIGATION", "irrigation", id, "Requested ${requestedMinutes}m ($serviceType)")
            syncManager.enqueueMutation(
                collectionName = "irrigation_requests",
                documentId = id,
                operation = "CREATE",
                payload = mapOf(
                    "farmerId" to entity.farmerId,
                    "farmerUid" to entity.farmerUid,
                    "landId" to entity.landId,
                    "cropId" to entity.cropId,
                    "tubeWellId" to entity.tubeWellId,
                    "serviceType" to entity.serviceType,
                    "status" to entity.status,
                    "requestedMinutes" to entity.requestedMinutes.toLong(),
                    "actualMinutes" to 0L,
                    "feeMinor" to 0L,
                    "notes" to entity.notes
                )
            )
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun scheduleIrrigation(
        req: IrrigationRequestEntity,
        scheduledSlot: String,
        operatorName: String
    ): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            database.irrigationDao().upsert(
                req.copy(
                    status = "SCHEDULED",
                    scheduledSlot = scheduledSlot.trim(),
                    operatorName = operatorName.trim(),
                    updatedAtMillis = System.currentTimeMillis(),
                    syncStatus = "PENDING"
                )
            )
            logAudit(actorUid, "SCHEDULE_IRRIGATION", "irrigation", req.id, "Scheduled $scheduledSlot")
            syncManager.enqueueMutation(
                collectionName = "irrigation_requests",
                documentId = req.id,
                operation = "UPDATE",
                payload = mapOf(
                    "status" to "SCHEDULED",
                    "scheduledSlot" to scheduledSlot.trim(),
                    "operatorName" to operatorName.trim()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun completeIrrigation(
        req: IrrigationRequestEntity,
        actualMinutes: Int,
        commercialRateMinorPerHour: Long,
        farmerName: String
    ): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            val feeMinor = if (req.serviceType == "COMMERCIAL") {
                UshrCalculator.computeCommercialIrrigationFeeMinor(actualMinutes, commercialRateMinorPerHour)
            } else 0L
            database.irrigationDao().upsert(
                req.copy(
                    status = "COMPLETED",
                    actualMinutes = actualMinutes,
                    feeMinor = feeMinor,
                    updatedAtMillis = System.currentTimeMillis(),
                    syncStatus = "PENDING"
                )
            )
            logAudit(actorUid, "COMPLETE_IRRIGATION", "irrigation", req.id, "Completed ${actualMinutes}m, fee=${feeMinor}")
            syncManager.enqueueMutation(
                collectionName = "irrigation_requests",
                documentId = req.id,
                operation = "UPDATE",
                payload = mapOf(
                    "status" to "COMPLETED",
                    "actualMinutes" to actualMinutes.toLong(),
                    "feeMinor" to feeMinor
                )
            )
            if (feeMinor > 0L) {
                val idemp = "irr-fee-${req.id}"
                issueReceiptInternal(
                    receiptType = "COMMERCIAL_IRRIGATION",
                    farmerId = req.farmerId,
                    farmerUid = req.farmerUid,
                    farmerName = farmerName,
                    amountMinor = feeMinor,
                    produceQty = "0",
                    produceUnit = "",
                    idempotencyKey = idemp,
                    issuedByUid = actorUid
                )
                recordFinancialEntryInternal(
                    debitAccount = "CASH_UNRESTRICTED",
                    creditAccount = "COMMERCIAL_IRRIGATION_REVENUE",
                    fundCategory = FundCategory.COMMERCIAL_IRRIGATION.name,
                    restricted = false,
                    amountMinor = feeMinor,
                    description = "Commercial irrigation fee (${actualMinutes} min) for $farmerName",
                    idempotencyKey = "fin-$idemp",
                    actorUid = actorUid
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createSeason(name: String, seasonType: String): Result<AgriculturalSeasonEntity> {
        return try {
            val now = System.currentTimeMillis()
            val entity = AgriculturalSeasonEntity(
                id = "sea-${UUID.randomUUID().toString().take(8)}",
                name = name.trim(),
                seasonType = seasonType,
                startDateMillis = now,
                endDateMillis = now + 150L * 24 * 60 * 60 * 1000L,
                active = true
            )
            database.agricultureDao().upsertSeason(entity)
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registerCrop(
        farmer: FarmerEntity,
        landId: String,
        seasonName: String,
        seasonType: String,
        cropName: String,
        cultivatedArea: Double,
        areaUnit: String
    ): Result<CropRecordEntity> {
        return try {
            val actorUid = requireUserId()
            val id = "crp-${UUID.randomUUID().toString().take(8)}"
            val entity = CropRecordEntity(
                id = id,
                farmerId = farmer.id,
                farmerUid = farmer.farmerUid,
                landId = landId,
                seasonName = seasonName.trim(),
                seasonType = seasonType,
                cropName = cropName.trim(),
                cultivatedArea = cultivatedArea,
                areaUnit = areaUnit,
                status = "SOWN",
                syncStatus = "PENDING"
            )
            database.agricultureDao().upsertCrop(entity)
            logAudit(actorUid, "REGISTER_CROP", "crop", id, "Registered $cropName for ${farmer.fullName}")
            syncManager.enqueueMutation(
                collectionName = "crop_records",
                documentId = id,
                operation = "CREATE",
                payload = mapOf(
                    "farmerId" to entity.farmerId,
                    "farmerUid" to entity.farmerUid,
                    "landId" to entity.landId,
                    "seasonName" to entity.seasonName,
                    "seasonType" to entity.seasonType,
                    "cropName" to entity.cropName,
                    "cultivatedArea" to entity.cultivatedArea,
                    "areaUnit" to entity.areaUnit,
                    "status" to entity.status
                )
            )
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordHarvest(
        crop: CropRecordEntity,
        quantityDecimal: String,
        unit: String
    ): Result<HarvestRecordEntity> {
        return try {
            val actorUid = requireUserId()
            val parsed = MoneyAndDecimal.parseDecimalOrNull(quantityDecimal)
                ?: return Result.failure(IllegalArgumentException("Enter a valid positive harvest quantity"))
            require(parsed > BigDecimal.ZERO) { "Harvest quantity must be greater than zero" }
            val id = "hrv-${UUID.randomUUID().toString().take(8)}"
            val entity = HarvestRecordEntity(
                id = id,
                farmerId = crop.farmerId,
                farmerUid = crop.farmerUid,
                cropId = crop.id,
                cropName = crop.cropName,
                quantityDecimal = parsed.toPlainString(),
                unit = unit.trim().ifBlank { "kg" },
                verificationStatus = "PENDING",
                syncStatus = "PENDING"
            )
            database.agricultureDao().upsertHarvest(entity)
            logAudit(actorUid, "RECORD_HARVEST", "harvest", id, "${entity.cropName}: ${entity.quantityDecimal} ${entity.unit}")
            syncManager.enqueueMutation(
                collectionName = "harvest_records",
                documentId = id,
                operation = "CREATE",
                payload = mapOf(
                    "farmerId" to entity.farmerId,
                    "farmerUid" to entity.farmerUid,
                    "cropId" to entity.cropId,
                    "cropName" to entity.cropName,
                    "quantityDecimal" to entity.quantityDecimal,
                    "unit" to entity.unit,
                    "verificationStatus" to entity.verificationStatus
                )
            )
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyHarvest(harvest: HarvestRecordEntity, status: String): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            database.agricultureDao().upsertHarvest(
                harvest.copy(
                    verificationStatus = status,
                    verifiedByUid = actorUid,
                    updatedAtMillis = System.currentTimeMillis(),
                    syncStatus = "PENDING"
                )
            )
            syncManager.enqueueMutation(
                collectionName = "harvest_records",
                documentId = harvest.id,
                operation = "UPDATE",
                payload = mapOf("verificationStatus" to status, "verifiedByUid" to actorUid)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createUshrPolicy(
        policyName: String,
        cropName: String,
        irrigationClass: String,
        ratePercentText: String,
        approvedByMufti: String,
        version: Int
    ): Result<UshrPolicyEntity> {
        return try {
            val actorUid = requireUserId()
            val pct = MoneyAndDecimal.parseDecimalOrNull(ratePercentText)
                ?: return Result.failure(IllegalArgumentException("Enter a valid approved rate percentage"))
            val bps = pct.multiply(BigDecimal(100)).toInt()
            require(bps in 0..10000) { "Rate must be between 0% and 100%" }
            val id = "pol-${UUID.randomUUID().toString().take(8)}"
            val entity = UshrPolicyEntity(
                id = id,
                version = version,
                policyName = policyName.trim(),
                cropName = cropName.trim(),
                irrigationClass = irrigationClass,
                rateBps = bps,
                approvedByMufti = approvedByMufti.trim(),
                active = true,
                syncStatus = "PENDING"
            )
            database.ushrDao().upsertPolicy(entity)
            logAudit(actorUid, "CREATE_USHR_POLICY", "ushr_policy", id, "$policyName v$version (${pct}%) approved by $approvedByMufti")
            syncManager.enqueueMutation(
                collectionName = "ushr_policies",
                documentId = id,
                operation = "CREATE",
                payload = mapOf(
                    "version" to entity.version.toLong(),
                    "policyName" to entity.policyName,
                    "cropName" to entity.cropName,
                    "irrigationClass" to entity.irrigationClass,
                    "rateBps" to entity.rateBps.toLong(),
                    "approvedByMufti" to entity.approvedByMufti,
                    "active" to entity.active
                )
            )
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createUshrAssessment(
        harvest: HarvestRecordEntity,
        policy: UshrPolicyEntity
    ): Result<UshrAssessmentEntity> {
        return try {
            val actorUid = requireUserId()
            val assessed = UshrCalculator.calculateAssessedQuantity(harvest.quantityDecimal, policy.rateBps)
            val id = "asm-${UUID.randomUUID().toString().take(8)}"
            val entity = UshrAssessmentEntity(
                id = id,
                farmerId = harvest.farmerId,
                farmerUid = harvest.farmerUid,
                harvestId = harvest.id,
                cropName = harvest.cropName,
                totalProductionDecimal = harvest.quantityDecimal,
                unit = harvest.unit,
                policyId = policy.id,
                policyVersion = policy.version,
                rateBps = policy.rateBps,
                assessedQuantityDecimal = assessed.toPlainString(),
                collectedQuantityDecimal = "0.00",
                status = "APPROVED",
                syncStatus = "PENDING"
            )
            database.ushrDao().upsertAssessment(entity)
            logAudit(
                actorUid,
                "CREATE_ASSESSMENT",
                "ushr_assessment",
                id,
                "Assessed ${assessed.toPlainString()} ${harvest.unit} using ${policy.policyName} v${policy.version}"
            )
            syncManager.enqueueMutation(
                collectionName = "ushr_assessments",
                documentId = id,
                operation = "CREATE",
                payload = mapOf(
                    "farmerId" to entity.farmerId,
                    "farmerUid" to entity.farmerUid,
                    "harvestId" to entity.harvestId,
                    "cropName" to entity.cropName,
                    "totalProductionDecimal" to entity.totalProductionDecimal,
                    "unit" to entity.unit,
                    "policyId" to entity.policyId,
                    "policyVersion" to entity.policyVersion.toLong(),
                    "rateBps" to entity.rateBps.toLong(),
                    "assessedQuantityDecimal" to entity.assessedQuantityDecimal,
                    "collectedQuantityDecimal" to entity.collectedQuantityDecimal,
                    "status" to entity.status
                )
            )
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun collectCashContribution(
        assessment: UshrAssessmentEntity,
        farmerName: String,
        amountText: String
    ): Result<ReceiptEntity> {
        return try {
            val actorUid = requireUserId()
            val amountMinor = MoneyAndDecimal.parseToMinorUnits(amountText)
                ?: return Result.failure(IllegalArgumentException("Enter a valid monetary amount"))
            require(amountMinor > 0L) { "Amount must be greater than zero" }
            val idemp = "cash-${UUID.randomUUID().toString().take(12)}"
            val receipt = issueReceiptInternal(
                receiptType = "USHR_CASH",
                farmerId = assessment.farmerId,
                farmerUid = assessment.farmerUid,
                farmerName = farmerName,
                amountMinor = amountMinor,
                produceQty = "0",
                produceUnit = "",
                idempotencyKey = idemp,
                issuedByUid = actorUid
            )
            database.ushrDao().insertContribution(
                ContributionTransactionEntity(
                    id = "ctx-${UUID.randomUUID().toString().take(8)}",
                    farmerId = assessment.farmerId,
                    farmerUid = assessment.farmerUid,
                    assessmentId = assessment.id,
                    method = "CASH",
                    amountMinor = amountMinor,
                    receiptId = receipt.id,
                    idempotencyKey = idemp,
                    receivedByUid = actorUid
                )
            )
            recordFinancialEntryInternal(
                debitAccount = "CASH_RESTRICTED_USHR",
                creditAccount = "USHR_CASH_INCOME",
                fundCategory = FundCategory.USHR_CASH.name,
                restricted = true,
                amountMinor = amountMinor,
                description = "Ushr cash contribution (${assessment.cropName}) from $farmerName",
                idempotencyKey = "fin-$idemp",
                actorUid = actorUid
            )
            database.ushrDao().upsertAssessment(
                assessment.copy(
                    status = "SETTLED",
                    updatedAtMillis = System.currentTimeMillis(),
                    syncStatus = "PENDING"
                )
            )
            syncManager.enqueueMutation(
                collectionName = "ushr_assessments",
                documentId = assessment.id,
                operation = "UPDATE",
                payload = mapOf("status" to "SETTLED", "collectedQuantityDecimal" to assessment.collectedQuantityDecimal)
            )
            Result.success(receipt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun collectProduceContribution(
        assessment: UshrAssessmentEntity,
        farmerName: String,
        quantityText: String,
        facilityName: String,
        grade: String
    ): Result<ReceiptEntity> {
        return try {
            val actorUid = requireUserId()
            val qty = MoneyAndDecimal.parseDecimalOrNull(quantityText)
                ?: return Result.failure(IllegalArgumentException("Enter a valid produce quantity"))
            require(qty > BigDecimal.ZERO) { "Produce quantity must be greater than zero" }
            val idemp = "prd-${UUID.randomUUID().toString().take(12)}"
            val receipt = issueReceiptInternal(
                receiptType = "USHR_PRODUCE",
                farmerId = assessment.farmerId,
                farmerUid = assessment.farmerUid,
                farmerName = farmerName,
                amountMinor = 0L,
                produceQty = qty.toPlainString(),
                produceUnit = assessment.unit,
                idempotencyKey = idemp,
                issuedByUid = actorUid
            )
            database.ushrDao().insertContribution(
                ContributionTransactionEntity(
                    id = "ctx-${UUID.randomUUID().toString().take(8)}",
                    farmerId = assessment.farmerId,
                    farmerUid = assessment.farmerUid,
                    assessmentId = assessment.id,
                    method = "PRODUCE",
                    produceQuantityDecimal = qty.toPlainString(),
                    produceUnit = assessment.unit,
                    receiptId = receipt.id,
                    idempotencyKey = idemp,
                    receivedByUid = actorUid
                )
            )
            // Traceable inventory receiving movement
            recordInventoryMovement(
                facilityName = facilityName.ifBlank { "Central Grain Store" },
                cropName = assessment.cropName,
                lotCode = "LOT-${receipt.receiptNumber.takeLast(6)}",
                grade = grade.ifBlank { "A" },
                movementType = InventoryMovementType.RECEIVE,
                quantityText = qty.toPlainString(),
                unit = assessment.unit,
                receiptNumber = receipt.receiptNumber
            )
            val prevCollected = assessment.collectedQuantityDecimal.toBigDecimalOrNull() ?: BigDecimal.ZERO
            val totalCollected = (prevCollected + qty).setScale(2)
            val target = assessment.assessedQuantityDecimal.toBigDecimalOrNull() ?: BigDecimal.ZERO
            val nextStatus = if (totalCollected >= target) "SETTLED" else "PARTIALLY_COLLECTED"
            database.ushrDao().upsertAssessment(
                assessment.copy(
                    collectedQuantityDecimal = totalCollected.toPlainString(),
                    status = nextStatus,
                    updatedAtMillis = System.currentTimeMillis(),
                    syncStatus = "PENDING"
                )
            )
            syncManager.enqueueMutation(
                collectionName = "ushr_assessments",
                documentId = assessment.id,
                operation = "UPDATE",
                payload = mapOf(
                    "collectedQuantityDecimal" to totalCollected.toPlainString(),
                    "status" to nextStatus
                )
            )
            Result.success(receipt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registerFacility(name: String, village: String, capacityKg: Double): Result<Unit> {
        return try {
            database.inventoryDao().upsertFacility(
                StorageFacilityEntity(
                    id = "fac-${UUID.randomUUID().toString().take(8)}",
                    name = name.trim(),
                    village = village.trim(),
                    capacityKg = capacityKg
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordInventoryMovement(
        facilityName: String,
        cropName: String,
        lotCode: String,
        grade: String,
        movementType: InventoryMovementType,
        quantityText: String,
        unit: String,
        receiptNumber: String = ""
    ): Result<InventoryMovementEntity> {
        return try {
            val actorUid = requireUserId()
            val absQty = MoneyAndDecimal.parseDecimalOrNull(quantityText)?.abs()
                ?: return Result.failure(IllegalArgumentException("Enter a valid quantity"))
            require(absQty > BigDecimal.ZERO) { "Quantity must be positive" }
            val signed = if (movementType.isOutgoing) absQty.negate() else absQty
            val id = "mov-${UUID.randomUUID().toString().take(8)}"
            val entity = InventoryMovementEntity(
                id = id,
                facilityName = facilityName.trim(),
                cropName = cropName.trim(),
                lotCode = lotCode.trim(),
                grade = grade.trim(),
                movementType = movementType.name,
                quantityDeltaDecimal = signed.toPlainString(),
                unit = unit.trim().ifBlank { "kg" },
                receiptNumber = receiptNumber,
                recordedByUid = actorUid,
                syncStatus = "PENDING"
            )
            database.inventoryDao().upsertMovement(entity)
            logAudit(actorUid, "INVENTORY_${movementType.name}", "inventory", id, "$cropName ${signed.toPlainString()} $unit @ $facilityName")
            syncManager.enqueueMutation(
                collectionName = "inventory_movements",
                documentId = id,
                operation = "CREATE",
                payload = mapOf(
                    "facilityName" to entity.facilityName,
                    "cropName" to entity.cropName,
                    "lotCode" to entity.lotCode,
                    "grade" to entity.grade,
                    "movementType" to entity.movementType,
                    "quantityDeltaDecimal" to entity.quantityDeltaDecimal,
                    "unit" to entity.unit,
                    "receiptNumber" to entity.receiptNumber,
                    "recordedByUid" to entity.recordedByUid
                )
            )
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordFinancialTransaction(
        fundCategory: FundCategory,
        amountText: String,
        description: String
    ): Result<FinancialTransactionEntity> {
        return try {
            val actorUid = requireUserId()
            val amountMinor = MoneyAndDecimal.parseToMinorUnits(amountText)
                ?: return Result.failure(IllegalArgumentException("Enter a valid amount"))
            require(amountMinor > 0L) { "Amount must be greater than zero" }
            val debit = if (fundCategory.isExpense) fundCategory.name else if (fundCategory.defaultRestricted) "CASH_RESTRICTED" else "CASH_UNRESTRICTED"
            val credit = if (fundCategory.isExpense) (if (fundCategory.defaultRestricted) "CASH_RESTRICTED" else "CASH_UNRESTRICTED") else fundCategory.name
            val entry = recordFinancialEntryInternal(
                debitAccount = debit,
                creditAccount = credit,
                fundCategory = fundCategory.name,
                restricted = fundCategory.defaultRestricted,
                amountMinor = amountMinor,
                description = description.trim(),
                idempotencyKey = "fin-${UUID.randomUUID().toString().take(12)}",
                actorUid = actorUid
            )
            Result.success(entry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reverseReceipt(receipt: ReceiptEntity): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            if (receipt.status == "REVERSED") return Result.success(Unit)
            database.receiptDao().upsert(
                receipt.copy(
                    status = "REVERSED",
                    updatedAtMillis = System.currentTimeMillis(),
                    syncStatus = "PENDING"
                )
            )
            logAudit(actorUid, "REVERSE_RECEIPT", "receipt", receipt.id, "Reversed ${receipt.receiptNumber}")
            syncManager.enqueueMutation(
                collectionName = "receipts",
                documentId = receipt.id,
                operation = "UPDATE",
                payload = mapOf("status" to "REVERSED")
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyReceiptCode(code: String): ReceiptEntity? {
        return database.receiptDao().findByNumberOrQr(code.trim())
    }

    private suspend fun issueReceiptInternal(
        receiptType: String,
        farmerId: String,
        farmerUid: String,
        farmerName: String,
        amountMinor: Long,
        produceQty: String,
        produceUnit: String,
        idempotencyKey: String,
        issuedByUid: String
    ): ReceiptEntity {
        val now = System.currentTimeMillis()
        val id = "rcp-${UUID.randomUUID().toString().take(8)}"
        val number = "AW-${(100000..999999).random()}"
        val qr = QrCodeGenerator.buildVerificationPayload(
            receiptNumber = number,
            receiptType = receiptType,
            farmerCode = farmerId,
            amountOrQty = if (amountMinor > 0L) amountMinor.toString() else "$produceQty$produceUnit",
            issuedAtMillis = now
        )
        val receipt = ReceiptEntity(
            id = id,
            receiptNumber = number,
            receiptType = receiptType,
            farmerId = farmerId,
            farmerUid = farmerUid,
            farmerName = farmerName,
            amountMinor = amountMinor,
            currency = MoneyAndDecimal.DEFAULT_CURRENCY,
            produceQuantityDecimal = produceQty,
            produceUnit = produceUnit,
            qrVerificationCode = qr,
            status = "ISSUED",
            issuedByUid = issuedByUid,
            idempotencyKey = idempotencyKey,
            syncStatus = "PENDING",
            createdAtMillis = now,
            updatedAtMillis = now
        )
        database.receiptDao().upsert(receipt)
        syncManager.enqueueMutation(
            collectionName = "receipts",
            documentId = id,
            operation = "CREATE",
            payload = mapOf(
                "receiptNumber" to receipt.receiptNumber,
                "receiptType" to receipt.receiptType,
                "farmerId" to receipt.farmerId,
                "farmerUid" to receipt.farmerUid,
                "farmerName" to receipt.farmerName,
                "amountMinor" to receipt.amountMinor,
                "currency" to receipt.currency,
                "produceQuantityDecimal" to receipt.produceQuantityDecimal,
                "produceUnit" to receipt.produceUnit,
                "qrVerificationCode" to receipt.qrVerificationCode,
                "status" to receipt.status,
                "issuedByUid" to receipt.issuedByUid,
                "idempotencyKey" to receipt.idempotencyKey
            ),
            idempotencyKey = idempotencyKey
        )
        return receipt
    }

    private suspend fun recordFinancialEntryInternal(
        debitAccount: String,
        creditAccount: String,
        fundCategory: String,
        restricted: Boolean,
        amountMinor: Long,
        description: String,
        idempotencyKey: String,
        actorUid: String
    ): FinancialTransactionEntity {
        val id = "fin-${UUID.randomUUID().toString().take(8)}"
        val entry = FinancialTransactionEntity(
            id = id,
            debitAccount = debitAccount,
            creditAccount = creditAccount,
            fundCategory = fundCategory,
            restricted = restricted,
            amountMinor = amountMinor,
            currency = MoneyAndDecimal.DEFAULT_CURRENCY,
            description = description,
            idempotencyKey = idempotencyKey,
            recordedByUid = actorUid,
            syncStatus = "PENDING"
        )
        database.financeDao().upsert(entry)
        logAudit(actorUid, "LEDGER_ENTRY", "finance", id, "$fundCategory: $amountMinor minor ($description)")
        syncManager.enqueueMutation(
            collectionName = "financial_transactions",
            documentId = id,
            operation = "CREATE",
            payload = mapOf(
                "debitAccount" to entry.debitAccount,
                "creditAccount" to entry.creditAccount,
                "fundCategory" to entry.fundCategory,
                "restricted" to entry.restricted,
                "amountMinor" to entry.amountMinor,
                "currency" to entry.currency,
                "description" to entry.description,
                "idempotencyKey" to entry.idempotencyKey,
                "recordedByUid" to entry.recordedByUid
            ),
            idempotencyKey = idempotencyKey
        )
        return entry
    }

    suspend fun recordSettingsAudit(
        action: String,
        entityType: String,
        entityId: String,
        summary: String
    ) {
        val actorUid = auth.currentUser?.uid ?: "system"
        logAudit(actorUid, action, entityType, entityId, summary)
    }

    private suspend fun logAudit(
        actorUid: String,
        action: String,
        entityType: String,
        entityId: String,
        summary: String
    ) {
        database.auditDao().insert(
            AuditLogEntity(
                id = "aud-${UUID.randomUUID().toString().take(8)}",
                actorUid = actorUid,
                action = action,
                entityType = entityType,
                entityId = entityId,
                summary = summary
            )
        )
    }
}
