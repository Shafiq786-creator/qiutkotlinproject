package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val email: String,
    val displayName: String,
    val phone: String = "",
    val role: String = "FARMER",
    val accountStatus: String = "PENDING",
    val preferredLanguage: String = "en",
    val farmerId: String = "",
    val syncStatus: String = "SYNCED",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "admin_records")
data class AdminRecordEntity(
    @PrimaryKey val userId: String,
    val email: String,
    val role: String = "OPERATIONS_ADMIN",
    val active: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "farmers",
    indices = [Index(value = ["farmerCode"], unique = true), Index(value = ["farmerUid"])]
)
data class FarmerEntity(
    @PrimaryKey val id: String,
    val farmerCode: String,
    val farmerUid: String = "",
    val fullName: String,
    val fatherName: String,
    val phone: String,
    val email: String = "",
    val village: String,
    val address: String,
    val category: String = "LANDOWNER",
    val status: String = "ACTIVE",
    val participationStatus: String = "PENDING",
    val verificationStatus: String = "PENDING",
    val createdByUid: String,
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "land_parcels",
    indices = [Index(value = ["farmerId"]), Index(value = ["farmerUid"])]
)
data class LandParcelEntity(
    @PrimaryKey val id: String,
    val landCode: String,
    val farmerId: String,
    val farmerUid: String = "",
    val village: String,
    val description: String,
    val areaValue: Double,
    val areaUnit: String = "ACRE",
    val landownerName: String,
    val cultivatorName: String,
    val ownershipType: String = "OWNED",
    val cropOwnershipArrangement: String,
    val verificationStatus: String = "PENDING",
    val verifiedByUid: String = "",
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "participation_agreements",
    indices = [Index(value = ["farmerId"]), Index(value = ["farmerUid"])]
)
data class ParticipationAgreementEntity(
    @PrimaryKey val id: String,
    val farmerId: String,
    val farmerUid: String = "",
    val version: Int,
    val contentSnapshot: String,
    val status: String = "ISSUED",
    val issuedByUid: String,
    val acceptedByUid: String = "",
    val acceptedAtMillis: Long = 0L,
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "tube_wells")
data class TubeWellEntity(
    @PrimaryKey val id: String,
    val name: String,
    val village: String,
    val solarCapacityKw: Double,
    val status: String = "ACTIVE",
    val commercialRateMinorPerHour: Long,
    val currency: String = "PKR",
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "irrigation_requests",
    indices = [Index(value = ["farmerId"]), Index(value = ["farmerUid"]), Index(value = ["status"])]
)
data class IrrigationRequestEntity(
    @PrimaryKey val id: String,
    val farmerId: String,
    val farmerUid: String = "",
    val landId: String,
    val cropId: String = "",
    val tubeWellId: String,
    val serviceType: String = "FREE_PARTICIPANT",
    val status: String = "REQUESTED",
    val requestedMinutes: Int,
    val actualMinutes: Int = 0,
    val operatorName: String = "",
    val scheduledSlot: String = "",
    val feeMinor: Long = 0L,
    val notes: String = "",
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "agricultural_seasons"
)
data class AgriculturalSeasonEntity(
    @PrimaryKey val id: String,
    val name: String,
    val seasonType: String = "RABI",
    val startDateMillis: Long,
    val endDateMillis: Long,
    val active: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "crop_records",
    indices = [Index(value = ["farmerId"]), Index(value = ["farmerUid"]), Index(value = ["landId"])]
)
data class CropRecordEntity(
    @PrimaryKey val id: String,
    val farmerId: String,
    val farmerUid: String = "",
    val landId: String,
    val seasonName: String,
    val seasonType: String = "RABI",
    val cropName: String,
    val cultivatedArea: Double,
    val areaUnit: String = "ACRE",
    val status: String = "SOWN",
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "harvest_records",
    indices = [Index(value = ["farmerId"]), Index(value = ["cropId"])]
)
data class HarvestRecordEntity(
    @PrimaryKey val id: String,
    val farmerId: String,
    val farmerUid: String = "",
    val cropId: String,
    val cropName: String,
    val quantityDecimal: String,
    val unit: String = "kg",
    val verificationStatus: String = "PENDING",
    val verifiedByUid: String = "",
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ushr_policies")
data class UshrPolicyEntity(
    @PrimaryKey val id: String,
    val version: Int,
    val policyName: String,
    val cropName: String,
    val irrigationClass: String = "ARTIFICIAL_SOLAR",
    val rateBps: Int,
    val approvedByMufti: String,
    val active: Boolean = true,
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ushr_assessments",
    indices = [Index(value = ["farmerId"]), Index(value = ["harvestId"])]
)
data class UshrAssessmentEntity(
    @PrimaryKey val id: String,
    val farmerId: String,
    val farmerUid: String = "",
    val harvestId: String,
    val cropName: String,
    val totalProductionDecimal: String,
    val unit: String,
    val policyId: String,
    val policyVersion: Int,
    val rateBps: Int,
    val assessedQuantityDecimal: String,
    val collectedQuantityDecimal: String = "0.00",
    val status: String = "PENDING_APPROVAL",
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "contribution_transactions",
    indices = [Index(value = ["assessmentId"]), Index(value = ["idempotencyKey"], unique = true)]
)
data class ContributionTransactionEntity(
    @PrimaryKey val id: String,
    val farmerId: String,
    val farmerUid: String = "",
    val assessmentId: String,
    val method: String, // CASH or PRODUCE
    val amountMinor: Long = 0L,
    val currency: String = "PKR",
    val produceQuantityDecimal: String = "0",
    val produceUnit: String = "",
    val receiptId: String,
    val idempotencyKey: String,
    val receivedByUid: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "receipts",
    indices = [Index(value = ["receiptNumber"], unique = true), Index(value = ["idempotencyKey"], unique = true)]
)
data class ReceiptEntity(
    @PrimaryKey val id: String,
    val receiptNumber: String,
    val receiptType: String,
    val farmerId: String,
    val farmerUid: String = "",
    val farmerName: String,
    val amountMinor: Long = 0L,
    val currency: String = "PKR",
    val produceQuantityDecimal: String = "0",
    val produceUnit: String = "",
    val qrVerificationCode: String,
    val status: String = "ISSUED",
    val issuedByUid: String,
    val idempotencyKey: String,
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "storage_facilities")
data class StorageFacilityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val village: String,
    val capacityKg: Double,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "inventory_movements",
    indices = [Index(value = ["facilityName", "cropName", "lotCode"])]
)
data class InventoryMovementEntity(
    @PrimaryKey val id: String,
    val facilityName: String,
    val cropName: String,
    val lotCode: String,
    val grade: String,
    val movementType: String,
    val quantityDeltaDecimal: String,
    val unit: String = "kg",
    val receiptNumber: String = "",
    val recordedByUid: String,
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "financial_transactions",
    indices = [Index(value = ["idempotencyKey"], unique = true), Index(value = ["fundCategory"])]
)
data class FinancialTransactionEntity(
    @PrimaryKey val id: String,
    val debitAccount: String,
    val creditAccount: String,
    val fundCategory: String,
    val restricted: Boolean,
    val amountMinor: Long,
    val currency: String = "PKR",
    val description: String,
    val idempotencyKey: String,
    val recordedByUid: String,
    val syncStatus: String = "PENDING",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val actorUid: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sync_queue",
    indices = [Index(value = ["status"]), Index(value = ["idempotencyKey"], unique = true)]
)
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val collectionName: String,
    val documentId: String,
    val operation: String, // UPSERT or UPDATE
    val payloadJson: String,
    val idempotencyKey: String,
    val retryCount: Int = 0,
    val status: String = "PENDING", // PENDING, FAILED, SYNCED
    val lastError: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

// --- Extensible Future Madrasa Module Placeholder Schema ---
@Entity(tableName = "madrasa_students")
data class MadrasaStudentEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val guardianName: String,
    val className: String,
    val status: String = "ACTIVE",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "announcements",
    indices = [Index(value = ["active"]), Index(value = ["updatedAtMillis"])]
)
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val message: String,
    val priority: String = "NORMAL", // NORMAL, IMPORTANT, URGENT
    val active: Boolean = true,
    val createdByUid: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

