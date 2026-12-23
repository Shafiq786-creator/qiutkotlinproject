package com.example.domain.model

data class InventoryBalanceSummary(
    val facilityName: String,
    val cropName: String,
    val grade: String,
    val unit: String,
    val totalQuantityDecimal: String,
    val movementCount: Int
)

data class FinanceSummary(
    val restrictedBalanceMinor: Long,
    val unrestrictedBalanceMinor: Long,
    val ushrCashMinor: Long,
    val produceSaleMinor: Long,
    val commercialRevenueMinor: Long,
    val donationsMinor: Long,
    val madrasaExpenseMinor: Long,
    val maintenanceExpenseMinor: Long,
    val adminExpenseMinor: Long
)

data class AdminDashboardStats(
    val totalFarmers: Int,
    val activeParticipants: Int,
    val nonParticipants: Int,
    val pendingFarmerVerifications: Int,
    val pendingAgreements: Int,
    val totalLandAcresEquivalent: Double,
    val activeSeasonName: String,
    val activeIrrigationRequests: Int,
    val completedIrrigationSessions: Int,
    val totalFreeIrrigationHours: Double,
    val paidIrrigationRevenueMinor: Long,
    val pendingUshrAssessments: Int,
    val totalCashCollectedMinor: Long,
    val totalProduceReceivedKg: Double,
    val pendingSyncCount: Int
)
