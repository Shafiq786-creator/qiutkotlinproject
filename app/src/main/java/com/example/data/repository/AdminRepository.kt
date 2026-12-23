package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.local.AdminRecordEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.AwiemsDatabase
import com.example.data.local.FarmerEntity
import com.example.data.local.UserProfileEntity
import com.example.data.remote.AdminRecordDto
import com.example.data.remote.UserProfileDto
import com.example.domain.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.UUID

const val BOOTSTRAPPED_SUPER_ADMIN_EMAIL_VALUE = "sandilason786@gmail.com"

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val database: AwiemsDatabase
) {
    private fun requireActorUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before managing administrators.")

    fun observeAllUsers(): Flow<List<UserProfileEntity>> = database.userProfileDao().observeAll()

    fun observeAllAdmins(): Flow<List<AdminRecordEntity>> = database.adminRecordDao().observeAll()

    suspend fun pullUsersAndAdmins(): Result<Unit> {
        if (auth.currentUser == null) return Result.success(Unit)
        return try {
            val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            val userDocs = db.collection("users").get().await().documents
            val users = userDocs.mapNotNull { doc ->
                doc.toObject(UserProfileDto::class.java, est)?.let { dto ->
                    val uid = dto.userId.ifBlank { dto.id.ifBlank { doc.id } }
                    UserProfileEntity(
                        userId = uid,
                        email = dto.email,
                        displayName = dto.displayName.ifBlank { dto.email.substringBefore("@").ifBlank { "Member" } },
                        phone = dto.phone,
                        role = dto.role,
                        accountStatus = dto.accountStatus,
                        preferredLanguage = dto.preferredLanguage,
                        farmerId = dto.farmerId,
                        syncStatus = "SYNCED",
                        createdAtMillis = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = dto.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }
            if (users.isNotEmpty()) database.userProfileDao().upsertAll(users)

            val adminDocs = db.collection("admins").get().await().documents
            val admins = adminDocs.mapNotNull { doc ->
                doc.toObject(AdminRecordDto::class.java, est)?.let { dto ->
                    val uid = dto.userId.ifBlank { dto.id.ifBlank { doc.id } }
                    AdminRecordEntity(
                        userId = uid,
                        email = dto.email,
                        role = dto.role,
                        active = dto.active,
                        createdAtMillis = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = dto.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            }
            database.adminRecordDao().clearAll()
            if (admins.isNotEmpty()) database.adminRecordDao().upsertAll(admins)

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/admins")
            Result.failure(e)
        }
    }

    suspend fun assignAdminRole(
        targetUid: String,
        targetEmail: String,
        role: UserRole,
        existingUser: UserProfileEntity? = null
    ): Result<Unit> {
        val cleanUid = targetUid.trim()
        val cleanEmail = targetEmail.trim()
        if (cleanUid.isBlank() || !cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid Firebase Auth UID (letters, numbers, _, -)."))
        }
        if (cleanEmail.length < 3 || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter a valid Google email address."))
        }
        if (!role.isAdmin) {
            return Result.failure(IllegalArgumentException("Select an administrator role."))
        }
        return try {
            val actorUid = requireActorUid()
            val adminRef = db.collection("admins").document(cleanUid)
            adminRef.set(
                mapOf(
                    "userId" to cleanUid,
                    "email" to cleanEmail,
                    "role" to role.name,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (existingUser != null) {
                db.collection("users").document(cleanUid).update(
                    mapOf(
                        "role" to role.name,
                        "accountStatus" to "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                database.userProfileDao().upsert(
                    existingUser.copy(
                        role = role.name,
                        accountStatus = "ACTIVE",
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }

            database.adminRecordDao().upsert(
                AdminRecordEntity(
                    userId = cleanUid,
                    email = cleanEmail,
                    role = role.name,
                    active = true
                )
            )
            logAudit(actorUid, "ASSIGN_ADMIN", cleanUid, "Assigned ${role.label} to $cleanEmail")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admins/$cleanUid")
            Result.failure(e)
        }
    }

    suspend fun revokeAdminRole(admin: AdminRecordEntity): Result<Unit> {
        if (admin.email.equals(BOOTSTRAPPED_SUPER_ADMIN_EMAIL_VALUE, ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("The primary bootstrapped Super Administrator cannot be revoked."))
        }
        val actorUid = auth.currentUser?.uid
        if (admin.userId == actorUid) {
            return Result.failure(IllegalArgumentException("You cannot revoke your own active administrator access."))
        }
        return try {
            val verifiedActor = requireActorUid()
            db.collection("admins").document(admin.userId).delete().await()
            database.adminRecordDao().deleteByUserId(admin.userId)
            try {
                db.collection("users").document(admin.userId).update(
                    mapOf(
                        "role" to UserRole.FARMER.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // User profile document may not exist yet if added manually before first sign-in.
            }
            database.userProfileDao().getById(admin.userId)?.let { localUser ->
                database.userProfileDao().upsert(
                    localUser.copy(
                        role = UserRole.FARMER.name,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            logAudit(verifiedActor, "REVOKE_ADMIN", admin.userId, "Revoked admin role for ${admin.email}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "admins/${admin.userId}")
            Result.failure(e)
        }
    }

    suspend fun updateUserAccountStatus(user: UserProfileEntity, newStatus: String): Result<Unit> {
        if (user.email.equals(BOOTSTRAPPED_SUPER_ADMIN_EMAIL_VALUE, ignoreCase = true) && newStatus != "ACTIVE") {
            return Result.failure(IllegalArgumentException("Primary Super Administrator cannot be deactivated."))
        }
        return try {
            val actorUid = requireActorUid()
            db.collection("users").document(user.userId).update(
                mapOf(
                    "accountStatus" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            database.userProfileDao().upsert(
                user.copy(accountStatus = newStatus, updatedAtMillis = System.currentTimeMillis())
            )
            logAudit(actorUid, "USER_STATUS", user.userId, "Set ${user.email} to $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${user.userId}")
            Result.failure(e)
        }
    }

    suspend fun linkUserToFarmer(user: UserProfileEntity, farmer: FarmerEntity): Result<Unit> {
        return try {
            val actorUid = requireActorUid()
            db.collection("users").document(user.userId).update(
                mapOf(
                    "farmerId" to farmer.id,
                    "accountStatus" to "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("farmers").document(farmer.id).update(
                mapOf(
                    "farmerUid" to user.userId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            database.userProfileDao().upsert(
                user.copy(farmerId = farmer.id, accountStatus = "ACTIVE", updatedAtMillis = System.currentTimeMillis())
            )
            database.farmerDao().upsert(
                farmer.copy(farmerUid = user.userId, syncStatus = "SYNCED", updatedAtMillis = System.currentTimeMillis())
            )
            logAudit(actorUid, "LINK_FARMER", farmer.id, "Linked ${user.email} to ${farmer.fullName} (${farmer.farmerCode})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "farmers/${farmer.id}")
            Result.failure(e)
        }
    }

    private suspend fun logAudit(actorUid: String, action: String, entityId: String, summary: String) {
        database.auditDao().insert(
            AuditLogEntity(
                id = "aud-${UUID.randomUUID().toString().take(8)}",
                actorUid = actorUid,
                action = action,
                entityType = "admin_access",
                entityId = entityId,
                summary = summary
            )
        )
    }
}
