package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val phone: String = "",
    val role: String = "FARMER",
    val accountStatus: String = "PENDING",
    val preferredLanguage: String = "en",
    val farmerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRecordDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val role: String = "OPERATIONS_ADMIN",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FarmerDto(
    @DocumentId val id: String = "",
    val farmerCode: String = "",
    val farmerUid: String = "",
    val fullName: String = "",
    val fatherName: String = "",
    val phone: String = "",
    val email: String = "",
    val village: String = "",
    val address: String = "",
    val category: String = "LANDOWNER",
    val status: String = "ACTIVE",
    val participationStatus: String = "PENDING",
    val verificationStatus: String = "PENDING",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LandParcelDto(
    @DocumentId val id: String = "",
    val landCode: String = "",
    val farmerId: String = "",
    val farmerUid: String = "",
    val village: String = "",
    val description: String = "",
    val areaValue: Double = 0.0,
    val areaUnit: String = "ACRE",
    val landownerName: String = "",
    val cultivatorName: String = "",
    val ownershipType: String = "OWNED",
    val cropOwnershipArrangement: String = "",
    val verificationStatus: String = "PENDING",
    val verifiedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ParticipationAgreementDto(
    @DocumentId val id: String = "",
    val farmerId: String = "",
    val farmerUid: String = "",
    val version: Long = 1L,
    val contentSnapshot: String = "",
    val status: String = "ISSUED",
    val issuedByUid: String = "",
    val acceptedByUid: String = "",
    val acceptedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TubeWellDto(
    @DocumentId val id: String = "",
    val name: String = "",
    val village: String = "",
    val solarCapacityKw: Double = 0.0,
    val status: String = "ACTIVE",
    val commercialRateMinorPerHour: Long = 0L,
    val currency: String = "PKR",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IrrigationRequestDto(
    @DocumentId val id: String = "",
    val farmerId: String = "",
    val farmerUid: String = "",
    val landId: String = "",
    val cropId: String = "",
    val tubeWellId: String = "",
    val serviceType: String = "FREE_PARTICIPANT",
    val status: String = "REQUESTED",
    val requestedMinutes: Long = 60L,
    val actualMinutes: Long = 0L,
    val operatorName: String = "",
    val scheduledSlot: String = "",
    val feeMinor: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CropRecordDto(
    @DocumentId val id: String = "",
    val farmerId: String = "",
    val farmerUid: String = "",
    val landId: String = "",
    val seasonName: String = "",
    val seasonType: String = "RABI",
    val cropName: String = "",
    val cultivatedArea: Double = 0.0,
    val areaUnit: String = "ACRE",
    val status: String = "SOWN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HarvestRecordDto(
    @DocumentId val id: String = "",
    val farmerId: String = "",
    val farmerUid: String = "",
    val cropId: String = "",
    val cropName: String = "",
    val quantityDecimal: String = "0",
    val unit: String = "kg",
    val verificationStatus: String = "PENDING",
    val verifiedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UshrPolicyDto(
    @DocumentId val id: String = "",
    val version: Long = 1L,
    val policyName: String = "",
    val cropName: String = "",
    val irrigationClass: String = "ARTIFICIAL_SOLAR",
    val rateBps: Long = 0L,
    val approvedByMufti: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UshrAssessmentDto(
    @DocumentId val id: String = "",
    val farmerId: String = "",
    val farmerUid: String = "",
    val harvestId: String = "",
    val cropName: String = "",
    val totalProductionDecimal: String = "0",
    val unit: String = "kg",
    val policyId: String = "",
    val policyVersion: Long = 1L,
    val rateBps: Long = 0L,
    val assessedQuantityDecimal: String = "0",
    val collectedQuantityDecimal: String = "0",
    val status: String = "PENDING_APPROVAL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReceiptDto(
    @DocumentId val id: String = "",
    val receiptNumber: String = "",
    val receiptType: String = "USHR_CASH",
    val farmerId: String = "",
    val farmerUid: String = "",
    val farmerName: String = "",
    val amountMinor: Long = 0L,
    val currency: String = "PKR",
    val produceQuantityDecimal: String = "0",
    val produceUnit: String = "",
    val qrVerificationCode: String = "",
    val status: String = "ISSUED",
    val issuedByUid: String = "",
    val idempotencyKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryMovementDto(
    @DocumentId val id: String = "",
    val facilityName: String = "",
    val cropName: String = "",
    val lotCode: String = "",
    val grade: String = "A",
    val movementType: String = "RECEIVE",
    val quantityDeltaDecimal: String = "0",
    val unit: String = "kg",
    val receiptNumber: String = "",
    val recordedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinancialTransactionDto(
    @DocumentId val id: String = "",
    val debitAccount: String = "",
    val creditAccount: String = "",
    val fundCategory: String = "USHR_CASH",
    val restricted: Boolean = true,
    val amountMinor: Long = 0L,
    val currency: String = "PKR",
    val description: String = "",
    val idempotencyKey: String = "",
    val recordedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnnouncementDto(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val priority: String = "NORMAL",
    val active: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

