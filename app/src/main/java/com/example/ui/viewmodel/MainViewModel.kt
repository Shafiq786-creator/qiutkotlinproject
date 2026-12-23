package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ConnectivityObserver
import com.example.core.IrrigationRulesConfig
import com.example.core.ModuleControlConfig
import com.example.core.PreferencesManager
import com.example.core.TrustBrandingConfig
import com.example.data.local.*
import com.example.data.repository.AdminRepository
import com.example.data.repository.AnnouncementRepository
import com.example.data.repository.AppSettingsRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.AwiemsRepository
import com.example.data.repository.CloudSettingsUpdate
import com.example.data.sync.SyncManager
import com.example.domain.model.*
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

data class AwiemsSessionUiState(
    val userProfile: UserProfileEntity? = null,
    val isAdmin: Boolean = false,
    val role: UserRole = UserRole.FARMER,
    val isOnline: Boolean = true,
    val pendingSyncCount: Int = 0,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val farmers: List<FarmerEntity> = emptyList(),
    val landParcels: List<LandParcelEntity> = emptyList(),
    val agreements: List<ParticipationAgreementEntity> = emptyList(),
    val tubeWells: List<TubeWellEntity> = emptyList(),
    val irrigationRequests: List<IrrigationRequestEntity> = emptyList(),
    val seasons: List<AgriculturalSeasonEntity> = emptyList(),
    val crops: List<CropRecordEntity> = emptyList(),
    val harvests: List<HarvestRecordEntity> = emptyList(),
    val ushrPolicies: List<UshrPolicyEntity> = emptyList(),
    val ushrAssessments: List<UshrAssessmentEntity> = emptyList(),
    val receipts: List<ReceiptEntity> = emptyList(),
    val facilities: List<StorageFacilityEntity> = emptyList(),
    val inventoryMovements: List<InventoryMovementEntity> = emptyList(),
    val financialTransactions: List<FinancialTransactionEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val allUsers: List<UserProfileEntity> = emptyList(),
    val adminRecords: List<AdminRecordEntity> = emptyList(),
    val announcements: List<AnnouncementEntity> = emptyList(),
    val trustBranding: TrustBrandingConfig = TrustBrandingConfig(),
    val irrigationRules: IrrigationRulesConfig = IrrigationRulesConfig(),
    val moduleControl: ModuleControlConfig = ModuleControlConfig(),
    val settingsCloudSyncedAtMillis: Long = 0L,
    val syncQueue: List<SyncQueueEntity> = emptyList(),
    val inventoryBalances: List<InventoryBalanceSummary> = emptyList(),
    val financeSummary: FinanceSummary = FinanceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0),
    val dashboardStats: AdminDashboardStats = AdminDashboardStats(
        0, 0, 0, 0, 0, 0.0, "Not Configured", 0, 0, 0.0, 0L, 0, 0L, 0.0, 0
    )
)

class MainViewModel(
    private val currentUser: FirebaseUser,
    private val authRepository: AuthRepository,
    private val repository: AwiemsRepository,
    private val adminRepository: AdminRepository,
    private val announcementRepository: AnnouncementRepository,
    private val appSettingsRepository: AppSettingsRepository,
    private val syncManager: SyncManager,
    private val connectivityObserver: ConnectivityObserver,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val uid = currentUser.uid
    private val _isSyncing = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _resolvedAdmin = MutableStateFlow(
        currentUser.email.equals("sandilason786@gmail.com", ignoreCase = true) && currentUser.isEmailVerified
    )
    private val _resolvedRole = MutableStateFlow(
        if (_resolvedAdmin.value) UserRole.SUPER_ADMIN else UserRole.FARMER
    )

    private val _uiState = MutableStateFlow(
        AwiemsSessionUiState(
            isAdmin = _resolvedAdmin.value,
            role = _resolvedRole.value
        )
    )
    val uiState: StateFlow<AwiemsSessionUiState> = _uiState.asStateFlow()

    init {
        bootstrapSession()
        observeConnectivityAndSync()
        observeDataStreams()
    }

    private fun bootstrapSession() {
        viewModelScope.launch {
            val res = authRepository.ensureUserProfileSynced(currentUser)
            res.onSuccess { profile ->
                val role = UserRole.safeValueOf(profile.role)
                _resolvedRole.value = role
                _resolvedAdmin.value = role.isAdmin
                _uiState.update { it.copy(userProfile = profile, role = role, isAdmin = role.isAdmin) }
                refreshFromCloud()
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _errorMessage.value = "Operating offline with cached session profile."
            }
        }
    }

    private fun observeConnectivityAndSync() {
        viewModelScope.launch {
            connectivityObserver.isOnlineFlow.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
                if (online) {
                    syncNow(silent = true)
                }
            }
        }
        viewModelScope.launch {
            syncManager.pendingCountFlow.collect { count ->
                _uiState.update { it.copy(pendingSyncCount = count) }
            }
        }
        viewModelScope.launch {
            syncManager.recentQueueFlow.collect { queue ->
                _uiState.update { it.copy(syncQueue = queue) }
            }
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun observeDataStreams() {
        viewModelScope.launch {
            _resolvedAdmin.flatMapLatest { isAdmin ->
                combine(
                    repository.observeFarmers(isAdmin, uid),
                    repository.observeLandParcels(isAdmin, uid),
                    repository.observeAgreements(isAdmin, uid),
                    repository.observeTubeWells(),
                    repository.observeIrrigationRequests(isAdmin, uid)
                ) { farmers, lands, agreements, wells, requests ->
                    Tuple5(farmers, lands, agreements, wells, requests)
                }
            }.collect { (farmers, lands, agreements, wells, requests) ->
                _uiState.update { state ->
                    val updated = state.copy(
                        farmers = farmers,
                        landParcels = lands,
                        agreements = agreements,
                        tubeWells = wells,
                        irrigationRequests = requests
                    )
                    updated.copy(dashboardStats = computeDashboardStats(updated))
                }
            }
        }

        viewModelScope.launch {
            _resolvedAdmin.flatMapLatest { isAdmin ->
                combine(
                    repository.observeSeasons(),
                    repository.observeCrops(isAdmin, uid),
                    repository.observeHarvests(isAdmin, uid),
                    repository.observeUshrPolicies(),
                    repository.observeUshrAssessments(isAdmin, uid)
                ) { seasons, crops, harvests, policies, assessments ->
                    Tuple5(seasons, crops, harvests, policies, assessments)
                }
            }.collect { (seasons, crops, harvests, policies, assessments) ->
                _uiState.update { state ->
                    val updated = state.copy(
                        seasons = seasons,
                        crops = crops,
                        harvests = harvests,
                        ushrPolicies = policies,
                        ushrAssessments = assessments
                    )
                    updated.copy(dashboardStats = computeDashboardStats(updated))
                }
            }
        }

        viewModelScope.launch {
            _resolvedAdmin.flatMapLatest { isAdmin ->
                combine(
                    repository.observeReceipts(isAdmin, uid),
                    repository.observeFacilities(),
                    repository.observeInventoryMovements(),
                    repository.observeFinancialTransactions(),
                    repository.observeAuditLogs()
                ) { receipts, facilities, movements, finance, audits ->
                    Tuple5(receipts, facilities, movements, finance, audits)
                }
            }.collect { (receipts, facilities, movements, finance, audits) ->
                val invBalances = computeInventoryBalances(movements)
                val finSummary = computeFinanceSummary(finance)
                _uiState.update { state ->
                    val updated = state.copy(
                        receipts = receipts,
                        facilities = facilities,
                        inventoryMovements = movements,
                        financialTransactions = finance,
                        auditLogs = audits,
                        inventoryBalances = invBalances,
                        financeSummary = finSummary
                    )
                    updated.copy(dashboardStats = computeDashboardStats(updated))
                }
            }
        }

        viewModelScope.launch {
            _resolvedAdmin.flatMapLatest { isAdmin ->
                if (isAdmin) {
                    combine(
                        adminRepository.observeAllUsers(),
                        adminRepository.observeAllAdmins()
                    ) { users, admins -> users to admins }
                } else {
                    flowOf(emptyList<UserProfileEntity>() to emptyList<AdminRecordEntity>())
                }
            }.collect { (users, admins) ->
                _uiState.update { it.copy(allUsers = users, adminRecords = admins) }
            }
        }

        viewModelScope.launch {
            _resolvedAdmin.flatMapLatest { isAdmin ->
                if (isAdmin) {
                    announcementRepository.observeAll()
                } else {
                    announcementRepository.observeActive()
                }
            }.collect { items ->
                _uiState.update { it.copy(announcements = items) }
            }
        }

        viewModelScope.launch {
            preferencesManager.trustBrandingFlow.collect { branding ->
                _uiState.update { it.copy(trustBranding = branding) }
            }
        }

        viewModelScope.launch {
            preferencesManager.irrigationRulesFlow.collect { rules ->
                _uiState.update { it.copy(irrigationRules = rules) }
            }
        }

        viewModelScope.launch {
            preferencesManager.moduleControlFlow.collect { mc ->
                _uiState.update { it.copy(moduleControl = mc) }
            }
        }

        // Real-time cloud settings listener: propagates Super Admin branding, rules & modules instantly to all devices.
        viewModelScope.launch {
            appSettingsRepository.observeCloudSettings().collect { updates ->
                if (updates.isNotEmpty()) {
                    appSettingsRepository.applyUpdatesToLocal(updates)
                    val latestTs = updates.maxOfOrNull {
                        when (it) {
                            is CloudSettingsUpdate.Branding -> it.updatedAtMillis
                            is CloudSettingsUpdate.Irrigation -> it.updatedAtMillis
                            is CloudSettingsUpdate.Modules -> it.updatedAtMillis
                        }
                    } ?: System.currentTimeMillis()
                    _uiState.update { it.copy(settingsCloudSyncedAtMillis = latestTs) }
                }
            }
        }

        viewModelScope.launch {
            combine(_isSyncing, _statusMessage, _errorMessage) { syncing, msg, err ->
                Triple(syncing, msg, err)
            }.collect { (syncing, msg, err) ->
                _uiState.update { it.copy(isSyncing = syncing, statusMessage = msg, errorMessage = err) }
            }
        }
    }

    fun clearMessages() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun syncNow(silent: Boolean = false) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val flushed = syncManager.flushPendingQueue().getOrDefault(0)
                val pulled = repository.pullRemoteSnapshot(_resolvedAdmin.value, uid)
                announcementRepository.pullAnnouncements()
                val settingsRes = appSettingsRepository.pullAndApplyAll()
                if (settingsRes.getOrDefault(0) > 0) {
                    _uiState.update { it.copy(settingsCloudSyncedAtMillis = System.currentTimeMillis()) }
                }
                if (_resolvedAdmin.value) {
                    adminRepository.pullUsersAndAdmins()
                }
                if (!silent) {
                    if (pulled.isSuccess) {
                        _statusMessage.value = if (flushed > 0) "Synced $flushed queued updates & refreshed cloud data." else "Cloud data is up to date."
                    } else {
                        _errorMessage.value = "Sync deferred — changes remain safely stored offline."
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!silent) _errorMessage.value = e.localizedMessage ?: "Sync error"
            } finally {
                _isSyncing.value = false
            }
        }
    }

    private suspend fun refreshFromCloud() {
        repository.pullRemoteSnapshot(_resolvedAdmin.value, uid)
        announcementRepository.pullAnnouncements()
        val settingsRes = appSettingsRepository.pullAndApplyAll()
        if (settingsRes.getOrDefault(0) > 0) {
            _uiState.update { it.copy(settingsCloudSyncedAtMillis = System.currentTimeMillis()) }
        }
        if (_resolvedAdmin.value) {
            adminRepository.pullUsersAndAdmins()
        }
    }

    fun syncCloudSettingsNow() {
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val pulled = appSettingsRepository.pullAndApplyAll()
                if (pulled.isFailure) {
                    _errorMessage.value = "Could not sync settings from cloud right now."
                    return@launch
                }
                val count = pulled.getOrDefault(0)
                if (count == 0 && _resolvedRole.value == UserRole.SUPER_ADMIN) {
                    val s = _uiState.value
                    val r1 = appSettingsRepository.pushTrustBranding(s.trustBranding)
                    val r2 = appSettingsRepository.pushIrrigationRules(s.irrigationRules)
                    val r3 = appSettingsRepository.pushModuleControl(s.moduleControl)
                    if (r1.isSuccess && r2.isSuccess && r3.isSuccess) {
                        _uiState.update { it.copy(settingsCloudSyncedAtMillis = System.currentTimeMillis()) }
                        _statusMessage.value = "Current settings uploaded & synced to all devices."
                    } else {
                        _errorMessage.value = "Could not upload settings to cloud."
                    }
                } else {
                    _uiState.update { it.copy(settingsCloudSyncedAtMillis = System.currentTimeMillis()) }
                    _statusMessage.value = if (count > 0) "Cloud settings synced ($count groups)." else "No cloud settings published yet."
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun refreshUsersAndAdmins() = launchAction("Registered users & admins refreshed.") {
        adminRepository.pullUsersAndAdmins()
    }

    fun assignAdminRole(
        targetUid: String,
        targetEmail: String,
        role: UserRole,
        existingUser: UserProfileEntity? = null
    ) = launchAction("Assigned ${role.label} to $targetEmail.") {
        adminRepository.assignAdminRole(targetUid, targetEmail, role, existingUser)
    }

    fun revokeAdminRole(admin: AdminRecordEntity) =
        launchAction("Revoked admin access for ${admin.email}.") {
            adminRepository.revokeAdminRole(admin)
        }

    fun updateUserAccountStatus(user: UserProfileEntity, newStatus: String) =
        launchAction("${user.displayName} marked $newStatus.") {
            adminRepository.updateUserAccountStatus(user, newStatus)
        }

    fun linkUserToFarmer(user: UserProfileEntity, farmer: FarmerEntity) =
        launchAction("Linked ${user.displayName} to ${farmer.fullName} (${farmer.farmerCode}).") {
            adminRepository.linkUserToFarmer(user, farmer)
        }

    fun refreshAnnouncements() = launchAction("Notice Board refreshed.") {
        announcementRepository.pullAnnouncements()
    }

    fun createAnnouncement(title: String, message: String, priority: String) {
        if (_resolvedRole.value != UserRole.SUPER_ADMIN) {
            _errorMessage.value = "Only Super Administrator can post announcements."
            return
        }
        launchAction("Announcement published to Notice Board.") {
            announcementRepository.createAnnouncement(title, message, priority)
        }
    }

    fun updateAnnouncement(
        item: AnnouncementEntity,
        title: String,
        message: String,
        priority: String,
        active: Boolean
    ) {
        if (_resolvedRole.value != UserRole.SUPER_ADMIN) {
            _errorMessage.value = "Only Super Administrator can edit announcements."
            return
        }
        launchAction("Announcement updated.") {
            announcementRepository.updateAnnouncement(item, title, message, priority, active)
        }
    }

    fun toggleAnnouncementActive(item: AnnouncementEntity) {
        if (_resolvedRole.value != UserRole.SUPER_ADMIN) {
            _errorMessage.value = "Only Super Administrator can update announcements."
            return
        }
        val next = !item.active
        launchAction(if (next) "Announcement is now visible to farmers." else "Announcement hidden from farmers.") {
            announcementRepository.setAnnouncementActive(item, next)
        }
    }

    fun deleteAnnouncement(item: AnnouncementEntity) {
        if (_resolvedRole.value != UserRole.SUPER_ADMIN) {
            _errorMessage.value = "Only Super Administrator can delete announcements."
            return
        }
        launchAction("Announcement deleted.") {
            announcementRepository.deleteAnnouncement(item)
        }
    }

    fun setLanguage(langCode: String) {
        viewModelScope.launch {
            preferencesManager.setLanguage(langCode)
            authRepository.updateLanguagePreference(uid, langCode)
        }
    }

    fun setDarkMode(dark: Boolean?) {
        viewModelScope.launch {
            preferencesManager.setDarkMode(dark)
        }
    }

    fun saveTrustBranding(config: TrustBrandingConfig) {
        if (_resolvedRole.value != UserRole.SUPER_ADMIN) {
            _errorMessage.value = "Only Super Administrator can update Trust & Receipt Branding."
            return
        }
        viewModelScope.launch {
            preferencesManager.saveTrustBranding(config)
            val pushed = appSettingsRepository.pushTrustBranding(config)
            repository.recordSettingsAudit(
                action = "UPDATE_BRANDING",
                entityType = "trust_branding",
                entityId = "branding",
                summary = "Updated Trust branding to ${config.trustName}"
            )
            if (pushed.isSuccess) {
                _uiState.update { it.copy(settingsCloudSyncedAtMillis = System.currentTimeMillis()) }
                _statusMessage.value = "Trust & Receipt branding saved & synced to cloud."
            } else {
                _errorMessage.value = "Saved locally — cloud sync failed. Tap Sync Settings when online."
            }
        }
    }

    fun resetTrustBranding() {
        if (_resolvedRole.value != UserRole.SUPER_ADMIN) {
            _errorMessage.value = "Only Super Administrator can reset Trust & Receipt Branding."
            return
        }
        viewModelScope.launch {
            val defaults = TrustBrandingConfig()
            preferencesManager.resetTrustBranding()
            val pushed = appSettingsRepository.pushTrustBranding(defaults)
            repository.recordSettingsAudit(
                action = "RESET_BRANDING",
                entityType = "trust_branding",
                entityId = "branding",
                summary = "Reset Trust & Receipt branding to defaults"
            )
            if (pushed.isSuccess) {
                _uiState.update { it.copy(settingsCloudSyncedAtMillis = System.currentTimeMillis()) }
                _statusMessage.value = "Trust & Receipt branding reset & synced to cloud."
            } else {
                _errorMessage.value = "Reset locally — cloud sync failed."
            }
        }
    }

    fun saveIrrigationRules(config: IrrigationRulesConfig) {
        if (_resolvedRole.value != UserRole.SUPER_ADMIN) {
            _errorMessage.value = "Only Super Administrator can update Global Irrigation Rules."
            return
        }
        viewModelScope.launch {
            preferencesManager.saveIrrigationRules(config)
            val pushed = appSettingsRepository.pushIrrigationRules(config)
            repository.recordSettingsAudit(
                action = "UPDATE_IRRIGATION_RULES",
                entityType = "irrigation_rules",
                entityId = "global_rules",
                summary = "Rules updated (${config.formatHoursRange(false)}, ${config.formatActiveRate(false)}, paused=${config.waterRequestsPaused})"
            )
            if (pushed.isSuccess) {
                _uiState.update { it.copy(settingsCloudSyncedAtMillis = System.currentTimeMillis()) }
                _statusMessage.value = "Global Irrigation Rules saved & synced to cloud."
            } else {
                _errorMessage.value = "Saved locally — cloud sync failed. Tap Sync Settings when online."
            }
        }
    }

    fun resetIrrigationRules() {
        if (_resolvedRole.value != UserRole.SUPER_ADMIN) {
            _errorMessage.value = "Only Super Administrator can reset Global Irrigation Rules."
            return
        }
        viewModelScope.launch {
            val defaults = IrrigationRulesConfig()
            preferencesManager.resetIrrigationRules()
            val pushed = appSettingsRepository.pushIrrigationRules(defaults)
            repository.recordSettingsAudit(
                action = "RESET_IRRIGATION_RULES",
                entityType = "irrigation_rules",
                entityId = "global_rules",
                summary = "Reset Global Irrigation Rules to defaults"
            )
            if (pushed.isSuccess) {
                _uiState.update { it.copy(settingsCloudSyncedAtMillis = System.currentTimeMillis()) }
                _statusMessage.value = "Global Irrigation Rules reset & synced to cloud."
            } else {
                _errorMessage.value = "Reset locally — cloud sync failed."
            }
        }
    }

    fun saveModuleControl(config: ModuleControlConfig) {
        if (_resolvedRole.value != UserRole.SUPER_ADMIN) {
            _errorMessage.value = "Only Super Administrator can update Module Control."
            return
        }
        viewModelScope.launch {
            preferencesManager.saveModuleControl(config)
            val pushed = appSettingsRepository.pushModuleControl(config)
            repository.recordSettingsAudit(
                action = "UPDATE_MODULE_CONTROL",
                entityType = "module_control",
                entityId = "modules",
                summary = "Enabled ${config.enabledCount}/${config.totalCount} modules"
            )
            if (pushed.isSuccess) {
                _uiState.update { it.copy(settingsCloudSyncedAtMillis = System.currentTimeMillis()) }
                _statusMessage.value = "Module Control saved & synced to all devices (${config.enabledCount}/${config.totalCount} active)."
            } else {
                _errorMessage.value = "Saved locally — cloud sync failed. Tap Sync Settings when online."
            }
        }
    }

    fun resetModuleControl() {
        if (_resolvedRole.value != UserRole.SUPER_ADMIN) {
            _errorMessage.value = "Only Super Administrator can reset Module Control."
            return
        }
        viewModelScope.launch {
            val defaults = ModuleControlConfig()
            preferencesManager.resetModuleControl()
            val pushed = appSettingsRepository.pushModuleControl(defaults)
            repository.recordSettingsAudit(
                action = "RESET_MODULE_CONTROL",
                entityType = "module_control",
                entityId = "modules",
                summary = "Re-enabled all 8 optional modules"
            )
            if (pushed.isSuccess) {
                _uiState.update { it.copy(settingsCloudSyncedAtMillis = System.currentTimeMillis()) }
                _statusMessage.value = "All modules re-enabled & synced to cloud."
            } else {
                _errorMessage.value = "Reset locally — cloud sync failed."
            }
        }
    }

    // --- Actions ---
    fun createFarmer(
        fullName: String,
        fatherName: String,
        phone: String,
        email: String,
        village: String,
        address: String,
        category: String,
        participationStatus: String,
        linkedFarmerUid: String
    ) = launchAction("Farmer registered locally & queued for sync.") {
        repository.createFarmer(fullName, fatherName, phone, email, village, address, category, participationStatus, linkedFarmerUid)
    }

    fun verifyFarmer(farmer: FarmerEntity, status: String) =
        launchAction("Farmer verification updated to $status.") {
            repository.verifyFarmer(farmer, status)
        }

    fun createLandParcel(
        farmer: FarmerEntity,
        village: String,
        description: String,
        areaValue: Double,
        areaUnit: String,
        landownerName: String,
        cultivatorName: String,
        ownershipType: String,
        cropOwnershipArrangement: String
    ) = launchAction("Land parcel registered.") {
        repository.createLandParcel(farmer, village, description, areaValue, areaUnit, landownerName, cultivatorName, ownershipType, cropOwnershipArrangement)
    }

    fun verifyLandParcel(land: LandParcelEntity, status: String) =
        launchAction("Land parcel marked $status.") {
            repository.verifyLandParcel(land, status)
        }

    fun issueAgreement(farmer: FarmerEntity, version: Int, snapshot: String) =
        launchAction("Agreement v$version issued to ${farmer.fullName}.") {
            repository.issueParticipationAgreement(farmer, version, snapshot)
        }

    fun acceptAgreement(agreement: ParticipationAgreementEntity) =
        launchAction("Participation agreement v${agreement.version} accepted.") {
            repository.acceptParticipationAgreement(agreement)
        }

    fun registerTubeWell(name: String, village: String, kw: Double, commercialRate: String) =
        launchAction("Solar tube well registered.") {
            repository.registerTubeWell(name, village, kw, commercialRate)
        }

    fun submitIrrigationRequest(
        farmerId: String,
        farmerUid: String,
        landId: String,
        cropId: String,
        tubeWellId: String,
        serviceType: String,
        minutes: Int,
        notes: String
    ) {
        val rules = _uiState.value.irrigationRules
        if (!_resolvedAdmin.value && rules.waterRequestsPaused) {
            _errorMessage.value = "New water requests are currently paused by the administrator."
            return
        }
        if (serviceType == "COMMERCIAL" && !rules.commercialIrrigationEnabled) {
            _errorMessage.value = "Commercial irrigation requests are currently disabled."
            return
        }
        if (minutes < rules.minMinutesPerRequest || minutes > rules.maxMinutesPerRequest) {
            _errorMessage.value = "Requested duration must be between ${rules.formatHoursRange(isUrdu = false)}."
            return
        }
        launchAction("Irrigation request submitted to queue.") {
            repository.submitIrrigationRequest(farmerId, farmerUid, landId, cropId, tubeWellId, serviceType, minutes, notes)
        }
    }

    fun scheduleIrrigation(req: IrrigationRequestEntity, slot: String, operator: String) =
        launchAction("Irrigation scheduled.") {
            repository.scheduleIrrigation(req, slot, operator)
        }

    fun completeIrrigation(req: IrrigationRequestEntity, actualMinutes: Int) {
        val well = _uiState.value.tubeWells.firstOrNull { it.id == req.tubeWellId }
        val farmer = _uiState.value.farmers.firstOrNull { it.id == req.farmerId }
        launchAction("Irrigation session completed.") {
            repository.completeIrrigation(
                req = req,
                actualMinutes = actualMinutes,
                commercialRateMinorPerHour = well?.commercialRateMinorPerHour ?: 0L,
                farmerName = farmer?.fullName ?: "Farmer"
            )
        }
    }

    fun createSeason(name: String, type: String) =
        launchAction("Agricultural season saved.") {
            repository.createSeason(name, type)
        }

    fun registerCrop(
        farmer: FarmerEntity,
        landId: String,
        seasonName: String,
        seasonType: String,
        cropName: String,
        area: Double,
        areaUnit: String
    ) = launchAction("Crop registered.") {
        repository.registerCrop(farmer, landId, seasonName, seasonType, cropName, area, areaUnit)
    }

    fun recordHarvest(crop: CropRecordEntity, qtyText: String, unit: String) =
        launchAction("Harvest recorded.") {
            repository.recordHarvest(crop, qtyText, unit)
        }

    fun verifyHarvest(harvest: HarvestRecordEntity, status: String) =
        launchAction("Harvest marked $status.") {
            repository.verifyHarvest(harvest, status)
        }

    fun createUshrPolicy(
        policyName: String,
        cropName: String,
        irrigationClass: String,
        ratePercentText: String,
        approvedByMufti: String,
        version: Int
    ) = launchAction("Approved Shariah policy v$version saved.") {
        repository.createUshrPolicy(policyName, cropName, irrigationClass, ratePercentText, approvedByMufti, version)
    }

    fun createUshrAssessment(harvest: HarvestRecordEntity, policy: UshrPolicyEntity) =
        launchAction("Ushr assessment generated from policy v${policy.version}.") {
            repository.createUshrAssessment(harvest, policy)
        }

    fun collectCash(assessment: UshrAssessmentEntity, amountText: String) {
        val farmerName = _uiState.value.farmers.firstOrNull { it.id == assessment.farmerId }?.fullName ?: "Farmer"
        launchAction("Cash contribution collected & receipt issued.") {
            repository.collectCashContribution(assessment, farmerName, amountText)
        }
    }

    fun collectProduce(
        assessment: UshrAssessmentEntity,
        qtyText: String,
        facilityName: String,
        grade: String
    ) {
        val farmerName = _uiState.value.farmers.firstOrNull { it.id == assessment.farmerId }?.fullName ?: "Farmer"
        launchAction("Produce stored in inventory & receipt issued.") {
            repository.collectProduceContribution(assessment, farmerName, qtyText, facilityName, grade)
        }
    }

    fun registerFacility(name: String, village: String, capacityKg: Double) =
        launchAction("Storage facility added.") {
            repository.registerFacility(name, village, capacityKg)
        }

    fun recordInventoryMovement(
        facilityName: String,
        cropName: String,
        lotCode: String,
        grade: String,
        movementType: InventoryMovementType,
        qtyText: String,
        unit: String
    ) = launchAction("Inventory movement recorded.") {
        repository.recordInventoryMovement(facilityName, cropName, lotCode, grade, movementType, qtyText, unit)
    }

    fun recordFinancialTransaction(category: FundCategory, amountText: String, description: String) =
        launchAction("Double-entry ledger transaction posted.") {
            repository.recordFinancialTransaction(category, amountText, description)
        }

    fun reverseReceipt(receipt: ReceiptEntity) =
        launchAction("Receipt ${receipt.receiptNumber} reversed.") {
            repository.reverseReceipt(receipt)
        }

    suspend fun verifyReceiptCode(code: String): ReceiptEntity? =
        repository.verifyReceiptCode(code)

    private fun <T> launchAction(successMsg: String, block: suspend () -> Result<T>) {
        viewModelScope.launch {
            val res = block()
            res.onSuccess {
                _statusMessage.value = successMsg
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _errorMessage.value = err.localizedMessage ?: "Operation failed"
            }
        }
    }

    private fun computeInventoryBalances(movements: List<InventoryMovementEntity>): List<InventoryBalanceSummary> {
        return movements.groupBy { Triple(it.facilityName, it.cropName, it.grade) }
            .map { (key, list) ->
                val sum = list.fold(BigDecimal.ZERO) { acc, m ->
                    acc + (m.quantityDeltaDecimal.toBigDecimalOrNull() ?: BigDecimal.ZERO)
                }.setScale(2, RoundingMode.HALF_UP)
                InventoryBalanceSummary(
                    facilityName = key.first,
                    cropName = key.second,
                    grade = key.third,
                    unit = list.firstOrNull()?.unit ?: "kg",
                    totalQuantityDecimal = sum.stripTrailingZeros().toPlainString(),
                    movementCount = list.size
                )
            }
    }

    private fun computeFinanceSummary(entries: List<FinancialTransactionEntity>): FinanceSummary {
        var ushrCash = 0L
        var produceSale = 0L
        var commercial = 0L
        var donations = 0L
        var madrasaExp = 0L
        var maintenanceExp = 0L
        var adminExp = 0L
        var restricted = 0L
        var unrestricted = 0L

        for (e in entries) {
            val cat = FundCategory.safeValueOf(e.fundCategory)
            when (cat) {
                FundCategory.USHR_CASH -> ushrCash += e.amountMinor
                FundCategory.PRODUCE_SALE -> produceSale += e.amountMinor
                FundCategory.COMMERCIAL_IRRIGATION -> commercial += e.amountMinor
                FundCategory.UNRESTRICTED_DONATION -> donations += e.amountMinor
                FundCategory.MADRASA_EXPENSE -> madrasaExp += e.amountMinor
                FundCategory.TUBEWELL_MAINTENANCE -> maintenanceExp += e.amountMinor
                FundCategory.ADMIN_EXPENSE -> adminExp += e.amountMinor
            }
            if (e.restricted) {
                restricted += if (cat.isExpense) -e.amountMinor else e.amountMinor
            } else {
                unrestricted += if (cat.isExpense) -e.amountMinor else e.amountMinor
            }
        }
        return FinanceSummary(
            restrictedBalanceMinor = restricted,
            unrestrictedBalanceMinor = unrestricted,
            ushrCashMinor = ushrCash,
            produceSaleMinor = produceSale,
            commercialRevenueMinor = commercial,
            donationsMinor = donations,
            madrasaExpenseMinor = madrasaExp,
            maintenanceExpenseMinor = maintenanceExp,
            adminExpenseMinor = adminExp
        )
    }

    private fun computeDashboardStats(s: AwiemsSessionUiState): AdminDashboardStats {
        val totalAcres = s.landParcels.sumOf {
            when (AreaUnit.safeValueOf(it.areaUnit)) {
                AreaUnit.ACRE -> it.areaValue
                AreaUnit.KANAL -> it.areaValue / 8.0
                AreaUnit.MARLA -> it.areaValue / 160.0
            }
        }
        val freeHours = s.irrigationRequests
            .filter { it.serviceType == "FREE_PARTICIPANT" && it.status == "COMPLETED" }
            .sumOf { it.actualMinutes } / 60.0
        val produceKg = s.inventoryMovements.sumOf {
            (it.quantityDeltaDecimal.toDoubleOrNull() ?: 0.0)
        }.coerceAtLeast(0.0)

        return AdminDashboardStats(
            totalFarmers = s.farmers.size,
            activeParticipants = s.farmers.count { it.participationStatus == "PARTICIPATING" },
            nonParticipants = s.farmers.count { it.participationStatus == "NON_PARTICIPATING" },
            pendingFarmerVerifications = s.farmers.count { it.verificationStatus == "PENDING" } +
                s.landParcels.count { it.verificationStatus == "PENDING" },
            pendingAgreements = s.agreements.count { it.status == "ISSUED" },
            totalLandAcresEquivalent = totalAcres,
            activeSeasonName = s.seasons.firstOrNull { it.active }?.name ?: "Not Set",
            activeIrrigationRequests = s.irrigationRequests.count {
                it.status in listOf("REQUESTED", "SCHEDULED", "IN_PROGRESS")
            },
            completedIrrigationSessions = s.irrigationRequests.count { it.status == "COMPLETED" },
            totalFreeIrrigationHours = freeHours,
            paidIrrigationRevenueMinor = s.financeSummary.commercialRevenueMinor,
            pendingUshrAssessments = s.ushrAssessments.count {
                it.status in listOf("DRAFT", "PENDING_APPROVAL", "APPROVED", "PARTIALLY_COLLECTED")
            },
            totalCashCollectedMinor = s.financeSummary.ushrCashMinor,
            totalProduceReceivedKg = produceKg,
            pendingSyncCount = s.pendingSyncCount
        )
    }

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
