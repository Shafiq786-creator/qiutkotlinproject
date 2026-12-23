package com.example.domain.model

enum class UserRole(val label: String) {
    SUPER_ADMIN("Super Administrator"),
    OPERATIONS_ADMIN("Operations Administrator"),
    FINANCE_ADMIN("Finance & Ushr Administrator"),
    FARMER("Farmer");

    val isAdmin: Boolean
        get() = this != FARMER

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: FARMER
    }
}

enum class AccountStatus {
    ACTIVE, PENDING, DEACTIVATED;

    companion object {
        fun safeValueOf(raw: String?): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class FarmerCategory(val label: String) {
    LANDOWNER("Landowner"),
    TENANT("Tenant"),
    BOTH("Landowner & Tenant");

    companion object {
        fun safeValueOf(raw: String?): FarmerCategory =
            entries.firstOrNull { it.name == raw } ?: LANDOWNER
    }
}

enum class FarmerStatus {
    ACTIVE, INACTIVE;

    companion object {
        fun safeValueOf(raw: String?): FarmerStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ParticipationStatus(val label: String) {
    PARTICIPATING("Participating"),
    NON_PARTICIPATING("Non-Participating"),
    PENDING("Pending Agreement");

    companion object {
        fun safeValueOf(raw: String?): ParticipationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class VerificationStatus(val label: String) {
    PENDING("Pending"),
    VERIFIED("Verified"),
    REJECTED("Rejected");

    companion object {
        fun safeValueOf(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AreaUnit(val label: String) {
    ACRE("Acre"),
    KANAL("Kanal"),
    MARLA("Marla");

    companion object {
        fun safeValueOf(raw: String?): AreaUnit =
            entries.firstOrNull { it.name == raw } ?: ACRE
    }
}

enum class OwnershipType(val label: String) {
    OWNED("Owned"),
    RENTED("Rented / Leased"),
    SHARED("Shared Tenancy");

    companion object {
        fun safeValueOf(raw: String?): OwnershipType =
            entries.firstOrNull { it.name == raw } ?: OWNED
    }
}

enum class AgreementStatus(val label: String) {
    ISSUED("Awaiting Acceptance"),
    ACCEPTED("Accepted"),
    CANCELLED("Cancelled");

    companion object {
        fun safeValueOf(raw: String?): AgreementStatus =
            entries.firstOrNull { it.name == raw } ?: ISSUED
    }
}

enum class TubeWellStatus(val label: String) {
    ACTIVE("Active"),
    MAINTENANCE("Maintenance"),
    OFFLINE("Offline");

    companion object {
        fun safeValueOf(raw: String?): TubeWellStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class IrrigationServiceType(val label: String) {
    FREE_PARTICIPANT("Free (Participant)"),
    COMMERCIAL("Paid (Commercial)");

    companion object {
        fun safeValueOf(raw: String?): IrrigationServiceType =
            entries.firstOrNull { it.name == raw } ?: FREE_PARTICIPANT
    }
}

enum class IrrigationStatus(val label: String) {
    REQUESTED("Requested"),
    SCHEDULED("Scheduled"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun safeValueOf(raw: String?): IrrigationStatus =
            entries.firstOrNull { it.name == raw } ?: REQUESTED
    }
}

enum class SeasonType(val label: String) {
    RABI("Rabi"),
    KHARIF("Kharif"),
    CUSTOM("Custom");

    companion object {
        fun safeValueOf(raw: String?): SeasonType =
            entries.firstOrNull { it.name == raw } ?: RABI
    }
}

enum class CropStatus(val label: String) {
    SOWN("Sown"),
    GROWING("Growing"),
    HARVESTED("Harvested"),
    CLOSED("Closed");

    companion object {
        fun safeValueOf(raw: String?): CropStatus =
            entries.firstOrNull { it.name == raw } ?: SOWN
    }
}

enum class IrrigationClass(val label: String) {
    NATURAL_RAIN("Natural / Rain-fed"),
    ARTIFICIAL_SOLAR("Artificial (Solar Tube Well)"),
    MIXED("Mixed Irrigation"),
    EXEMPT("Exempt (Mufti Ruling)");

    companion object {
        fun safeValueOf(raw: String?): IrrigationClass =
            entries.firstOrNull { it.name == raw } ?: ARTIFICIAL_SOLAR
    }
}

enum class AssessmentStatus(val label: String) {
    DRAFT("Draft"),
    PENDING_APPROVAL("Pending Approval"),
    APPROVED("Approved"),
    PARTIALLY_COLLECTED("Partially Collected"),
    SETTLED("Settled"),
    DISPUTED("Disputed"),
    REVERSED("Reversed");

    companion object {
        fun safeValueOf(raw: String?): AssessmentStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class ReceiptType(val label: String) {
    PARTICIPATION_AUTH("Participation Authorization"),
    USHR_CASH("Ushr Cash Contribution"),
    USHR_PRODUCE("Ushr Produce Contribution"),
    COMMERCIAL_IRRIGATION("Commercial Irrigation Payment");

    companion object {
        fun safeValueOf(raw: String?): ReceiptType =
            entries.firstOrNull { it.name == raw } ?: USHR_CASH
    }
}

enum class ReceiptStatus(val label: String) {
    ISSUED("Issued"),
    REVERSED("Reversed");

    companion object {
        fun safeValueOf(raw: String?): ReceiptStatus =
            entries.firstOrNull { it.name == raw } ?: ISSUED
    }
}

enum class InventoryMovementType(val label: String, val isOutgoing: Boolean) {
    RECEIVE("Receive Stock", false),
    TRANSFER("Internal Transfer", true),
    SALE("Produce Sale", true),
    DISTRIBUTION("Madrasa Distribution", true),
    SPOILAGE("Loss / Spoilage", true),
    ADJUSTMENT("Stock Adjustment", false);

    companion object {
        fun safeValueOf(raw: String?): InventoryMovementType =
            entries.firstOrNull { it.name == raw } ?: RECEIVE
    }
}

enum class FundCategory(val label: String, val defaultRestricted: Boolean, val isExpense: Boolean) {
    USHR_CASH("Ushr Cash Contributions", true, false),
    PRODUCE_SALE("Agricultural Produce Sales", true, false),
    COMMERCIAL_IRRIGATION("Commercial Irrigation Revenue", false, false),
    UNRESTRICTED_DONATION("Unrestricted Donations", false, false),
    MADRASA_EXPENSE("Approved Madrasa Expense", true, true),
    TUBEWELL_MAINTENANCE("Tube-Well Maintenance", false, true),
    ADMIN_EXPENSE("Administrative Expense", false, true);

    companion object {
        fun safeValueOf(raw: String?): FundCategory =
            entries.firstOrNull { it.name == raw } ?: UNRESTRICTED_DONATION
    }
}

enum class SyncStatus {
    SYNCED, PENDING, FAILED;

    companion object {
        fun safeValueOf(raw: String?): SyncStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}
