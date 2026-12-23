package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.local.UserProfileDao
import com.example.data.local.UserProfileEntity
import com.example.data.remote.UserProfileDto
import com.example.domain.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

private const val BOOTSTRAPPED_SUPER_ADMIN_EMAIL = "sandilason786@gmail.com"

class AuthRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
    private val userProfileDao: UserProfileDao
) {
    val currentUserFlow: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun currentUser(): FirebaseUser? = auth.currentUser

    fun observeLocalProfile(uid: String): Flow<UserProfileEntity?> =
        userProfileDao.observeUser(uid)

    suspend fun ensureUserProfileSynced(user: FirebaseUser): Result<UserProfileEntity> {
        val uid = user.uid
        val email = user.email ?: ""
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@").ifBlank { "Member" }
        val isBootstrappedAdmin = email.equals(BOOTSTRAPPED_SUPER_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified

        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val adminSnap = try {
                db.collection("admins").document(uid).get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            val resolvedAdminRole = when {
                isBootstrappedAdmin -> UserRole.SUPER_ADMIN.name
                adminSnap != null && adminSnap.exists() && adminSnap.getBoolean("active") == true ->
                    UserRole.safeValueOf(adminSnap.getString("role")).name
                else -> null
            }

            val entity = if (snap.exists()) {
                val dto = snap.toObject(UserProfileDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                UserProfileEntity(
                    userId = uid,
                    email = dto?.email?.ifBlank { email } ?: email,
                    displayName = dto?.displayName?.ifBlank { displayName } ?: displayName,
                    phone = dto?.phone ?: "",
                    role = resolvedAdminRole ?: dto?.role ?: UserRole.FARMER.name,
                    accountStatus = if (resolvedAdminRole != null) "ACTIVE" else (dto?.accountStatus ?: "PENDING"),
                    preferredLanguage = dto?.preferredLanguage ?: "en",
                    farmerId = dto?.farmerId ?: "",
                    syncStatus = "SYNCED"
                )
            } else {
                val initialRole = resolvedAdminRole ?: UserRole.FARMER.name
                val initialStatus = if (resolvedAdminRole != null) "ACTIVE" else "PENDING"
                val payload = mapOf(
                    "userId" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "role" to initialRole,
                    "accountStatus" to initialStatus,
                    "preferredLanguage" to "en",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
                UserProfileEntity(
                    userId = uid,
                    email = email,
                    displayName = displayName,
                    role = initialRole,
                    accountStatus = initialStatus,
                    preferredLanguage = "en",
                    syncStatus = "SYNCED"
                )
            }
            userProfileDao.upsert(entity)
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            // Offline fallback: save minimal local profile so UI remains usable offline
            val fallbackRole = if (isBootstrappedAdmin) UserRole.SUPER_ADMIN.name else UserRole.FARMER.name
            val fallback = UserProfileEntity(
                userId = uid,
                email = email,
                displayName = displayName,
                role = fallbackRole,
                accountStatus = if (isBootstrappedAdmin) "ACTIVE" else "PENDING",
                preferredLanguage = "en",
                syncStatus = "PENDING"
            )
            userProfileDao.upsert(fallback)
            Result.failure(
                if (e is FirebaseFirestoreException) e else e
            )
        }
    }

    suspend fun updateLanguagePreference(uid: String, langCode: String): Result<Unit> {
        val safeLang = if (langCode == "ur") "ur" else "en"
        return try {
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "preferredLanguage" to safeLang,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }
}
