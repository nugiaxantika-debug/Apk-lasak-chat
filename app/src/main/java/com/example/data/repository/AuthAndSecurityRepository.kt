package com.example.data.repository

import com.example.data.model.AppealItem
import com.example.data.model.DeviceRestriction
import com.example.data.model.NotificationItem
import com.example.data.model.ReportItem
import com.example.data.model.UserDevice
import com.example.data.model.UserPrivateSecurity
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.util.DeviceSecurityHelper
import com.example.data.util.OperationType
import com.example.data.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class AuthAndSecurityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Pengguna harus login dengan Google.")

    fun isVerifiedAdminUser(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(DeviceSecurityHelper.ADMIN_EMAIL, ignoreCase = false) &&
            user.isEmailVerified
    }

    suspend fun bootstrapAccountAndDeviceSecurity(
        firebaseUser: FirebaseUser,
        deviceFingerprint: String,
        deviceModel: String,
        osVersion: String,
        ipAddress: String
    ): Result<UserProfile> {
        val uid = firebaseUser.uid
        return try {
            val settingsSnap = try {
                db.collection("admin_settings").document("global").get().await()
            } catch (_: Exception) {
                null
            }
            val maxAccounts = (settingsSnap?.getLong("maxAccountsPerDevice") ?: 4L).toInt().coerceIn(1, 20)

            val deviceRef = db.collection("user_devices").document(deviceFingerprint)
            val deviceSnap = deviceRef.get().await()
            val restrictionSnap = db.collection("device_restrictions").document(deviceFingerprint).get().await()

            val isAdminAccount = firebaseUser.email == DeviceSecurityHelper.ADMIN_EMAIL && firebaseUser.isEmailVerified

            val existingUids: List<String> = if (deviceSnap.exists()) {
                @Suppress("UNCHECKED_CAST")
                (deviceSnap.get("accountUids") as? List<String>) ?: emptyList()
            } else {
                emptyList()
            }

            val alreadyRegisteredOnDevice = uid in existingUids
            val restrictionStatus = restrictionSnap.getString("status") ?: ""
            val isDeviceCurrentlyRestricted = (deviceSnap.getBoolean("restricted") == true) ||
                (restrictionStatus == "RESTRICTED")

            // Check if device limit is exceeded for a NEW account on this device (admin exempt from lockout)
            if (!alreadyRegisteredOnDevice && !isAdminAccount && existingUids.size >= maxAccounts) {
                val updatedUids = (existingUids + uid).distinct().take(20)
                val ipHash = DeviceSecurityHelper.sha256(ipAddress)
                if (deviceSnap.exists()) {
                    deviceRef.update(
                        mapOf(
                            "accountUids" to updatedUids,
                            "accountCount" to updatedUids.size.toLong(),
                            "restricted" to true,
                            "restrictionReason" to "Melebihi batas maksimal $maxAccounts akun pada satu perangkat.",
                            "ipHash" to ipHash,
                            "modelName" to deviceModel,
                            "osVersion" to osVersion,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (!restrictionSnap.exists() || restrictionStatus != "RESTRICTED") {
                    db.collection("device_restrictions").document(deviceFingerprint).set(
                        mapOf(
                            "deviceFingerprint" to deviceFingerprint,
                            "reason" to "Deteksi pembuatan akun berlebihan ($maxAccounts+ akun pada perangkat ini).",
                            "status" to "RESTRICTED",
                            "accountCountAtTrigger" to updatedUids.size,
                            "triggeredByUid" to uid,
                            "liftedBy" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (!isDeviceCurrentlyRestricted) {
                val ipHash = DeviceSecurityHelper.sha256(ipAddress)
                if (!deviceSnap.exists()) {
                    deviceRef.set(
                        mapOf(
                            "deviceFingerprint" to deviceFingerprint,
                            "modelName" to deviceModel,
                            "osVersion" to osVersion,
                            "ipHash" to ipHash,
                            "accountUids" to listOf(uid),
                            "accountCount" to 1L,
                            "restricted" to false,
                            "restrictionReason" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (!alreadyRegisteredOnDevice) {
                    val updatedUids = (existingUids + uid).distinct().take(20)
                    deviceRef.update(
                        mapOf(
                            "accountUids" to updatedUids,
                            "accountCount" to updatedUids.size.toLong(),
                            "ipHash" to ipHash,
                            "modelName" to deviceModel,
                            "osVersion" to osVersion,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    deviceRef.update(
                        mapOf(
                            "ipHash" to ipHash,
                            "modelName" to deviceModel,
                            "osVersion" to osVersion,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Ensure user_roles document exists and matches verified role
            val roleRef = db.collection("user_roles").document(uid)
            val roleSnap = roleRef.get().await()
            val targetRole = if (isAdminAccount) "ADMIN" else (roleSnap.getString("role") ?: "USER").let {
                if (it == "ADMIN" && !isAdminAccount) "USER" else it
            }
            if (!roleSnap.exists() || roleSnap.getString("role") != targetRole) {
                roleRef.set(
                    mapOf(
                        "userId" to uid,
                        "role" to targetRole,
                        "email" to (firebaseUser.email ?: ""),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Ensure users/{uid} profile exists
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val profile: UserProfile
            if (!userSnap.exists()) {
                val rawName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                    ?: firebaseUser.email?.substringBefore("@")
                    ?: "Pengguna Lasak"
                val baseUsername = rawName.lowercase(Locale.US)
                    .replace(Regex("[^a-z0-9_]"), "_")
                    .trim('_')
                    .take(20)
                    .ifBlank { "user_${uid.take(6)}" }
                val uniqueId = DeviceSecurityHelper.generateUniqueUserId(uid)
                val payload = mapOf(
                    "uid" to uid,
                    "uniqueId" to uniqueId,
                    "displayName" to rawName.take(60),
                    "username" to baseUsername.take(32),
                    "bio" to "Halo! Saya aktif di LASAK CHAT.",
                    "photoUrl" to (firebaseUser.photoUrl?.toString() ?: ""),
                    "status" to "ACTIVE",
                    "premiumActive" to false,
                    "premiumExpiresAtEpochMs" to 0L,
                    "profileAccent" to "CRIMSON",
                    "customBadge" to "",
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "followingIds" to emptyList<String>(),
                    "blockedUserIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
                profile = userRef.get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(uid = uid, uniqueId = uniqueId, displayName = rawName, username = baseUsername)
            } else {
                profile = userSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(uid = uid)
            }

            // Update private PII & security subcollection
            val privateRef = userRef.collection("private").document("account")
            privateRef.set(
                mapOf(
                    "uid" to uid,
                    "email" to (firebaseUser.email ?: "unknown@gmail.com"),
                    "deviceFingerprint" to deviceFingerprint,
                    "ipAddress" to ipAddress,
                    "recoveryNote" to (privateRef.get().await().getString("recoveryNote") ?: ""),
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    fun observeMyProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeMyPrivateSecurity(uid: String): Flow<UserPrivateSecurity?> = flow {
        val path = "users/$uid/private/account"
        emitAll(
            db.collection("users").document(uid).collection("private").document("account")
                .snapshots()
                .map { snap -> snap.toObject(UserPrivateSecurity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeMyRole(uid: String): Flow<UserRole?> = flow {
        val path = "user_roles/$uid"
        emitAll(
            db.collection("user_roles").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(UserRole::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeDevice(deviceFingerprint: String): Flow<UserDevice?> = flow {
        val path = "user_devices/$deviceFingerprint"
        emitAll(
            db.collection("user_devices").document(deviceFingerprint)
                .snapshots()
                .map { snap -> snap.toObject(UserDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeDeviceRestriction(deviceFingerprint: String): Flow<DeviceRestriction?> = flow {
        val path = "device_restrictions/$deviceFingerprint"
        emitAll(
            db.collection("device_restrictions").document(deviceFingerprint)
                .snapshots()
                .map { snap -> snap.toObject(DeviceRestriction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeActiveUsers(): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> = flow {
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMyAppeals(uid: String): Flow<List<AppealItem>> = flow {
        val path = "appeals"
        emitAll(
            db.collection("appeals")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppealItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        photoBase64OrUrl: String?,
        profileAccent: String?,
        customBadge: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum login"))
        return try {
            require(displayName.trim().length in 1..60) { "Nama tampil 1-60 karakter" }
            val cleanUsername = username.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "_")
            require(cleanUsername.length in 2..32) { "Username 2-32 karakter (huruf/angka/_)" }
            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName.trim().take(60),
                "username" to cleanUsername.take(32),
                "bio" to bio.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoBase64OrUrl != null) {
                updates["photoUrl"] = photoBase64OrUrl.take(480_000)
            }
            if (profileAccent != null) {
                updates["profileAccent"] = profileAccent.take(32)
            }
            if (customBadge != null) {
                updates["customBadge"] = customBadge.trim().take(40)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateRecoveryNote(note: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum login"))
        return try {
            db.collection("users").document(uid).collection("private").document("account")
                .update(
                    mapOf(
                        "recoveryNote" to note.trim().take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/private/account")
            Result.failure(e)
        }
    }

    suspend fun toggleFollowHost(hostId: String, myProfile: UserProfile): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum login"))
        if (uid == hostId) return Result.failure(IllegalArgumentException("Tidak bisa mengikuti diri sendiri"))
        return try {
            val currentlyFollowing = hostId in myProfile.followingIds
            val newFollowing = if (currentlyFollowing) {
                myProfile.followingIds.filterNot { it == hostId }
            } else {
                (myProfile.followingIds + hostId).distinct().take(500)
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "followingIds" to newFollowing,
                    "followingCount" to newFollowing.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val delta = if (currentlyFollowing) -1L else 1L
            val hostSnap = db.collection("users").document(hostId).get().await()
            val currentFollowers = hostSnap.getLong("followersCount") ?: 0L
            val nextFollowers = (currentFollowers + delta).coerceAtLeast(0L)
            if (nextFollowers != currentFollowers) {
                db.collection("users").document(hostId).update(
                    mapOf(
                        "followersCount" to nextFollowers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (!currentlyFollowing) {
                createNotification(
                    targetUserId = hostId,
                    title = "Pengikut Baru",
                    message = "@${myProfile.username} mulai mengikuti Anda.",
                    type = "FOLLOW",
                    relatedId = uid
                )
            }
            Result.success(!currentlyFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$hostId")
            Result.failure(e)
        }
    }

    suspend fun submitAppeal(
        accountIdInput: String,
        usernameInput: String,
        deviceFingerprint: String,
        reason: String,
        evidenceImageBase64: String,
        appealType: String
    ): Result<String> {
        val uid = requireUserId()
        return try {
            require(accountIdInput.isNotBlank()) { "ID Akun wajib diisi" }
            require(usernameInput.isNotBlank()) { "Username wajib diisi" }
            require(reason.trim().length >= 5) { "Alasan banding minimal 5 karakter" }

            val ticket = DeviceSecurityHelper.generateAppealTicketNumber()
            val docRef = db.collection("appeals").document()
            docRef.set(
                mapOf(
                    "ticketNumber" to ticket,
                    "userId" to uid,
                    "accountIdInput" to accountIdInput.trim().take(64),
                    "usernameInput" to usernameInput.trim().take(64),
                    "deviceFingerprint" to deviceFingerprint.take(128),
                    "reason" to reason.trim().take(1000),
                    "evidenceImageBase64" to evidenceImageBase64.take(480_000),
                    "status" to "PENDING",
                    "adminNote" to "",
                    "appealType" to appealType,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ticket)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "appeals")
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        reporterUsername: String,
        targetType: String,
        targetId: String,
        targetName: String,
        sessionId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            require(reason.trim().length >= 2) { "Alasan laporan wajib diisi" }
            db.collection("reports").document().set(
                mapOf(
                    "reporterId" to uid,
                    "reporterUsername" to reporterUsername.take(32),
                    "targetType" to targetType,
                    "targetId" to targetId.take(128),
                    "targetName" to targetName.take(80),
                    "sessionId" to sessionId.take(128),
                    "reason" to reason.trim().take(120),
                    "details" to details.trim().take(600),
                    "status" to "OPEN",
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("notifications").document(notifId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notifId")
            Result.failure(e)
        }
    }

    suspend fun createNotification(
        targetUserId: String,
        title: String,
        message: String,
        type: String,
        relatedId: String = ""
    ) {
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "userId" to targetUserId,
                    "title" to title.take(100),
                    "message" to message.take(400),
                    "type" to type,
                    "relatedId" to relatedId.take(128),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking notification helper
        }
    }
}
