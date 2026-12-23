package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        AdminRecordEntity::class,
        FarmerEntity::class,
        LandParcelEntity::class,
        ParticipationAgreementEntity::class,
        TubeWellEntity::class,
        IrrigationRequestEntity::class,
        AgriculturalSeasonEntity::class,
        CropRecordEntity::class,
        HarvestRecordEntity::class,
        UshrPolicyEntity::class,
        UshrAssessmentEntity::class,
        ContributionTransactionEntity::class,
        ReceiptEntity::class,
        StorageFacilityEntity::class,
        InventoryMovementEntity::class,
        FinancialTransactionEntity::class,
        AuditLogEntity::class,
        SyncQueueEntity::class,
        MadrasaStudentEntity::class,
        AnnouncementEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AwiemsDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun adminRecordDao(): AdminRecordDao
    abstract fun farmerDao(): FarmerDao
    abstract fun landParcelDao(): LandParcelDao
    abstract fun agreementDao(): AgreementDao
    abstract fun tubeWellDao(): TubeWellDao
    abstract fun irrigationDao(): IrrigationDao
    abstract fun agricultureDao(): AgricultureDao
    abstract fun ushrDao(): UshrDao
    abstract fun receiptDao(): ReceiptDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun financeDao(): FinanceDao
    abstract fun auditDao(): AuditDao
    abstract fun syncQueueDao(): SyncQueueDao
    abstract fun announcementDao(): AnnouncementDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `admin_records` (
                        `userId` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `active` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `announcements` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `message` TEXT NOT NULL,
                        `priority` TEXT NOT NULL,
                        `active` INTEGER NOT NULL,
                        `createdByUid` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_announcements_active` ON `announcements` (`active`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_announcements_updatedAtMillis` ON `announcements` (`updatedAtMillis`)")
            }
        }

        @Volatile
        private var INSTANCE: AwiemsDatabase? = null

        fun getInstance(context: Context): AwiemsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AwiemsDatabase::class.java,
                    "awiems_offline.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

