package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE userId = :uid LIMIT 1")
    fun observeUser(uid: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :uid LIMIT 1")
    suspend fun getById(uid: String): UserProfileEntity?

    @Query("SELECT * FROM user_profiles ORDER BY displayName ASC, email ASC")
    fun observeAll(): Flow<List<UserProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(profiles: List<UserProfileEntity>)
}

@Dao
interface AdminRecordDao {
    @Query("SELECT * FROM admin_records ORDER BY role ASC, email ASC")
    fun observeAll(): Flow<List<AdminRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: AdminRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<AdminRecordEntity>)

    @Query("DELETE FROM admin_records WHERE userId = :userId")
    suspend fun deleteByUserId(userId: String)

    @Query("DELETE FROM admin_records")
    suspend fun clearAll()
}

@Dao
interface FarmerDao {
    @Query("SELECT * FROM farmers ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<FarmerEntity>>

    @Query("SELECT * FROM farmers WHERE farmerUid = :uid ORDER BY createdAtMillis DESC")
    fun observeByUid(uid: String): Flow<List<FarmerEntity>>

    @Query("SELECT * FROM farmers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FarmerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FarmerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<FarmerEntity>)
}

@Dao
interface LandParcelDao {
    @Query("SELECT * FROM land_parcels ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<LandParcelEntity>>

    @Query("SELECT * FROM land_parcels WHERE farmerUid = :uid ORDER BY createdAtMillis DESC")
    fun observeByUid(uid: String): Flow<List<LandParcelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: LandParcelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<LandParcelEntity>)
}

@Dao
interface AgreementDao {
    @Query("SELECT * FROM participation_agreements ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<ParticipationAgreementEntity>>

    @Query("SELECT * FROM participation_agreements WHERE farmerUid = :uid ORDER BY version DESC")
    fun observeByUid(uid: String): Flow<List<ParticipationAgreementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ParticipationAgreementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ParticipationAgreementEntity>)
}

@Dao
interface TubeWellDao {
    @Query("SELECT * FROM tube_wells ORDER BY createdAtMillis ASC")
    fun observeAll(): Flow<List<TubeWellEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TubeWellEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<TubeWellEntity>)
}

@Dao
interface IrrigationDao {
    @Query("SELECT * FROM irrigation_requests ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<IrrigationRequestEntity>>

    @Query("SELECT * FROM irrigation_requests WHERE farmerUid = :uid ORDER BY createdAtMillis DESC")
    fun observeByUid(uid: String): Flow<List<IrrigationRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: IrrigationRequestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<IrrigationRequestEntity>)
}

@Dao
interface AgricultureDao {
    @Query("SELECT * FROM agricultural_seasons ORDER BY startDateMillis DESC")
    fun observeSeasons(): Flow<List<AgriculturalSeasonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSeason(item: AgriculturalSeasonEntity)

    @Query("SELECT * FROM crop_records ORDER BY createdAtMillis DESC")
    fun observeCrops(): Flow<List<CropRecordEntity>>

    @Query("SELECT * FROM crop_records WHERE farmerUid = :uid ORDER BY createdAtMillis DESC")
    fun observeCropsByUid(uid: String): Flow<List<CropRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCrop(item: CropRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCrops(items: List<CropRecordEntity>)

    @Query("SELECT * FROM harvest_records ORDER BY createdAtMillis DESC")
    fun observeHarvests(): Flow<List<HarvestRecordEntity>>

    @Query("SELECT * FROM harvest_records WHERE farmerUid = :uid ORDER BY createdAtMillis DESC")
    fun observeHarvestsByUid(uid: String): Flow<List<HarvestRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHarvest(item: HarvestRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHarvests(items: List<HarvestRecordEntity>)
}

@Dao
interface UshrDao {
    @Query("SELECT * FROM ushr_policies ORDER BY version DESC, createdAtMillis DESC")
    fun observePolicies(): Flow<List<UshrPolicyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPolicy(item: UshrPolicyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPolicies(items: List<UshrPolicyEntity>)

    @Query("SELECT * FROM ushr_assessments ORDER BY createdAtMillis DESC")
    fun observeAssessments(): Flow<List<UshrAssessmentEntity>>

    @Query("SELECT * FROM ushr_assessments WHERE farmerUid = :uid ORDER BY createdAtMillis DESC")
    fun observeAssessmentsByUid(uid: String): Flow<List<UshrAssessmentEntity>>

    @Query("SELECT * FROM ushr_assessments WHERE id = :id LIMIT 1")
    suspend fun getAssessmentById(id: String): UshrAssessmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssessment(item: UshrAssessmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssessments(items: List<UshrAssessmentEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertContribution(tx: ContributionTransactionEntity)

    @Query("SELECT * FROM contribution_transactions ORDER BY createdAtMillis DESC")
    fun observeContributions(): Flow<List<ContributionTransactionEntity>>

    @Query("SELECT * FROM contribution_transactions WHERE farmerUid = :uid ORDER BY createdAtMillis DESC")
    fun observeContributionsByUid(uid: String): Flow<List<ContributionTransactionEntity>>
}

@Dao
interface ReceiptDao {
    @Query("SELECT * FROM receipts ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<ReceiptEntity>>

    @Query("SELECT * FROM receipts WHERE farmerUid = :uid ORDER BY createdAtMillis DESC")
    fun observeByUid(uid: String): Flow<List<ReceiptEntity>>

    @Query("SELECT * FROM receipts WHERE receiptNumber = :code OR qrVerificationCode = :code LIMIT 1")
    suspend fun findByNumberOrQr(code: String): ReceiptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ReceiptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ReceiptEntity>)
}

@Dao
interface InventoryDao {
    @Query("SELECT * FROM storage_facilities ORDER BY createdAtMillis ASC")
    fun observeFacilities(): Flow<List<StorageFacilityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFacility(item: StorageFacilityEntity)

    @Query("SELECT * FROM inventory_movements ORDER BY createdAtMillis DESC")
    fun observeMovements(): Flow<List<InventoryMovementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovement(item: InventoryMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovements(items: List<InventoryMovementEntity>)
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM financial_transactions ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<FinancialTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FinancialTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<FinancialTransactionEntity>)
}

@Dao
interface AuditDao {
    @Query("SELECT * FROM audit_logs ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeRecent(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY createdAtMillis DESC LIMIT 2000")
    fun observeAll(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AuditLogEntity)
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue WHERE status != 'SYNCED' ORDER BY createdAtMillis ASC")
    suspend fun getPendingItems(): List<SyncQueueEntity>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE status != 'SYNCED'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM sync_queue ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeRecentQueue(): Flow<List<SyncQueueEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun enqueue(item: SyncQueueEntity)

    @Query("UPDATE sync_queue SET status = :status, retryCount = :retryCount, lastError = :lastError WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, retryCount: Int, lastError: String)

    @Query("DELETE FROM sync_queue WHERE status = 'SYNCED'")
    suspend fun clearSynced()
}

@Dao
interface AnnouncementDao {
    @Query("SELECT * FROM announcements ORDER BY updatedAtMillis DESC, createdAtMillis DESC")
    fun observeAll(): Flow<List<AnnouncementEntity>>

    @Query("SELECT * FROM announcements WHERE active = 1 ORDER BY CASE priority WHEN 'URGENT' THEN 0 WHEN 'IMPORTANT' THEN 1 ELSE 2 END, updatedAtMillis DESC")
    fun observeActive(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AnnouncementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AnnouncementEntity>)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM announcements")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(items: List<AnnouncementEntity>) {
        clearAll()
        if (items.isNotEmpty()) {
            upsertAll(items)
        }
    }
}

