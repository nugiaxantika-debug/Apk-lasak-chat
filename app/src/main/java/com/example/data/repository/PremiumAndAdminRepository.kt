package com.example.data.repository

import com.example.data.model.AdminSettings
import com.example.data.model.AppealItem
import com.example.data.model.AuditLog
import com.example.data.model.DeviceRestriction
import com.example.data.model.LiveSession
import com.example.data.model.PaymentRequest
import com.example.data.model.PremiumPlan
import com.example.data.model.PremiumSubscription
import com.example.data.model.ReportItem
import com.example.data.model.UserDevice
import com.example.data.model.UserProfile
import com.example.data.util.DeviceSecurityHelper
import com.example.data.util.OperationType
import com.example.data.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class PremiumAndAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireVerifiedAdmin(): Pair<String, String> {
        val user = auth.currentUser ?: throw IllegalStateException("Harus login terlebih dahulu")
        check(user.email == DeviceSecurityHelper.ADMIN_EMAIL && user.isEmailVerified) {
            "Akses ditolak: Hanya administrator terverifikasi yang diizinkan."
        }
        return user.uid to (user.email ?: "")
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Pengguna harus login dengan Google.")

    fun observeAdminSettings(): Flow<AdminSettings> = flow {
        val path = "admin_settings/global"
        emitAll(
            db.collection("admin_settings").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(AdminSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AdminSettings()
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observePremiumPlans(includeInactive: Boolean = false): Flow<List<PremiumPlan>> = flow {
        val path = "premium_plans"
        val query = if (includeInactive) {
            db.collection("premium_plans")
        } else {
            db.collection("premium_plans").whereEqualTo("active", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(PremiumPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMySubscription(userId: String): Flow<PremiumSubscription?> = flow {
        val path = "premium_subscriptions/$userId"
        emitAll(
            db.collection("premium_subscriptions").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(PremiumSubscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun submitPremiumPaymentRequest(
        user: UserProfile,
        plan: PremiumPlan,
        proofImageBase64: String,
        senderNote: String
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            require(proofImageBase64.length >= 10) { "Bukti transfer QRIS wajib diunggah" }
            require(plan.price > 0L) { "Paket Premium tidak valid" }
            db.collection("payment_requests").document().set(
                mapOf(
                    "type" to "PREMIUM",
                    "userId" to uid,
                    "username" to user.username.ifBlank { "user" },
                    "userDisplayName" to user.displayName.ifBlank { user.username },
                    "hostId" to "ADMIN",
                    "sessionId" to "",
                    "planId" to plan.id,
                    "planName" to plan.name,
                    "amount" to plan.price,
                    "durationMinutes" to 0,
                    "durationDays" to plan.durationDays,
                    "proofImageBase64" to proofImageBase64.take(480_000),
                    "senderNote" to senderNote.trim().take(200),
                    "status" to "PENDING",
                    "rejectionReason" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "payment_requests")
            Result.failure(e)
        }
    }

    // --- ADMIN STREAMS (Strictly gated by verified admin email & ADMIN role) ---

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        requireVerifiedAdmin()
        emitAll(
            db.collection("users").snapshots()
                .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )
    }

    fun observeAllLiveSessionsAdmin(): Flow<List<LiveSession>> = flow {
        requireVerifiedAdmin()
        emitAll(
            db.collection("live_sessions").snapshots()
                .map { snap ->
                    snap.toObjects(LiveSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeAllPremiumRequestsAdmin(): Flow<List<PaymentRequest>> = flow {
        requireVerifiedAdmin()
        emitAll(
            db.collection("payment_requests")
                .whereEqualTo("type", "PREMIUM")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeAllDevicesAdmin(): Flow<List<UserDevice>> = flow {
        requireVerifiedAdmin()
        emitAll(
            db.collection("user_devices").snapshots()
                .map { it.toObjects(UserDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )
    }

    fun observeAllDeviceRestrictionsAdmin(): Flow<List<DeviceRestriction>> = flow {
        requireVerifiedAdmin()
        emitAll(
            db.collection("device_restrictions").snapshots()
                .map { snap ->
                    snap.toObjects(DeviceRestriction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeAllAppealsAdmin(): Flow<List<AppealItem>> = flow {
        requireVerifiedAdmin()
        emitAll(
            db.collection("appeals").snapshots()
                .map { snap ->
                    snap.toObjects(AppealItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeAllReportsAdmin(): Flow<List<ReportItem>> = flow {
        requireVerifiedAdmin()
        emitAll(
            db.collection("reports").snapshots()
                .map { snap ->
                    snap.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeAuditLogsAdmin(): Flow<List<AuditLog>> = flow {
        requireVerifiedAdmin()
        emitAll(
            db.collection("audit_logs").snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        )
    }

    // --- ADMIN ACTIONS (Every action records an immutable audit_logs entry) ---

    suspend fun ensureAdminDefaultsSeeded(): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireVerifiedAdmin()
            val settingsRef = db.collection("admin_settings").document("global")
            if (!settingsRef.get().await().exists()) {
                val defaults = AdminSettings()
                settingsRef.set(
                    mapOf(
                        "appName" to defaults.appName,
                        "announcement" to defaults.announcement,
                        "policyText" to defaults.policyText,
                        "bannerTitle" to defaults.bannerTitle,
                        "premiumQrisBase64" to "",
                        "premiumQrisNote" to defaults.premiumQrisNote,
                        "maxAccountsPerDevice" to defaults.maxAccountsPerDevice,
                        "publicConfig" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val plansSnap = db.collection("premium_plans").get().await()
            if (plansSnap.isEmpty) {
                val defaultPlans = listOf(
                    Triple("plan_30", "Premium Bulanan", 49000L to 30),
                    Triple("plan_90", "Premium 3 Bulan", 129000L to 90),
                    Triple("plan_365", "Premium Tahunan", 449000L to 365)
                )
                defaultPlans.forEachIndexed { idx, (id, name, priceDays) ->
                    db.collection("premium_plans").document(id).set(
                        mapOf(
                            "name" to name,
                            "price" to priceDays.first,
                            "durationDays" to priceDays.second,
                            "description" to "Badge VIP eksklusif, frame profil spesial, dan highlight chat prioritas.",
                            "badgeLabel" to if (idx == 2) "VIP PRO" else "PREMIUM",
                            "active" to true,
                            "sortOrder" to idx,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                writeAuditLog(adminUid, adminEmail, "SEED_DEFAULTS", "SYSTEM", "global", "Inisialisasi pengaturan & paket Premium")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admin_settings/global")
            Result.failure(e)
        }
    }

    suspend fun adminSetUserStatus(targetUid: String, newStatus: String, reason: String = ""): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireVerifiedAdmin()
            db.collection("users").document(targetUid).update(
                mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            notifyUser(
                targetUid,
                title = "Pembaruan Status Akun",
                message = "Status akun Anda diubah menjadi $newStatus. ${reason.ifBlank { "" }}".trim(),
                type = "SECURITY",
                relatedId = targetUid
            )
            writeAuditLog(adminUid, adminEmail, "SET_USER_STATUS_$newStatus", "USER", targetUid, reason.ifBlank { "Status -> $newStatus" })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun adminDeleteUserAccount(targetUid: String): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireVerifiedAdmin()
            db.collection("users").document(targetUid).delete().await()
            writeAuditLog(adminUid, adminEmail, "DELETE_USER", "USER", targetUid, "Akun dihapus sesuai kebijakan admin")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun adminForceEndLive(sessionId: String, hostId: String, blockHost: Boolean): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireVerifiedAdmin()
            db.collection("live_sessions").document(sessionId).update(
                mapOf(
                    "status" to "ENDED",
                    "endedByAdmin" to true,
                    "endedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (blockHost) {
                db.collection("users").document(hostId).update(
                    mapOf("status" to "BANNED", "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            notifyUser(
                hostId,
                title = "Live Dihentikan Admin",
                message = if (blockHost) "Live dihentikan dan akun diblokir karena pelanggaran aturan." else "Live Anda dihentikan karena melanggar pedoman komunitas.",
                type = "SECURITY",
                relatedId = sessionId
            )
            writeAuditLog(adminUid, adminEmail, if (blockHost) "END_LIVE_AND_BAN_HOST" else "FORCE_END_LIVE", "LIVE", sessionId, "Host: $hostId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "live_sessions/$sessionId")
            Result.failure(e)
        }
    }

    suspend fun adminVerifyPremiumPayment(
        request: PaymentRequest,
        approve: Boolean,
        rejectionReason: String = ""
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireVerifiedAdmin()
            require(request.type == "PREMIUM") { "Bukan permintaan Premium" }
            val nextStatus = if (approve) "APPROVED" else "REJECTED"
            db.collection("payment_requests").document(request.id).update(
                mapOf(
                    "status" to nextStatus,
                    "rejectionReason" to if (approve) "" else rejectionReason.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (approve) {
                val now = System.currentTimeMillis()
                val days = request.durationDays.coerceAtLeast(1)
                val expiresAt = now + (days * 86_400_000L)
                db.collection("premium_subscriptions").document(request.userId).set(
                    mapOf(
                        "userId" to request.userId,
                        "planId" to request.planId,
                        "planName" to request.planName,
                        "status" to "ACTIVE",
                        "startedAtEpochMs" to now,
                        "expiresAtEpochMs" to expiresAt,
                        "paymentRequestId" to request.id,
                        "approvedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("users").document(request.userId).update(
                    mapOf(
                        "premiumActive" to true,
                        "premiumExpiresAtEpochMs" to expiresAt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            notifyUser(
                request.userId,
                title = if (approve) "Upgrade Premium Aktif!" else "Pembayaran Premium Ditolak",
                message = if (approve) {
                    "Akun Anda sekarang berstatus Premium (${request.planName}) selama ${request.durationDays} hari."
                } else {
                    "Bukti pembayaran Premium ditolak: ${rejectionReason.ifBlank { "Bukti belum valid" }}"
                },
                type = "PAYMENT",
                relatedId = request.id
            )
            writeAuditLog(
                adminUid,
                adminEmail,
                if (approve) "APPROVE_PREMIUM" else "REJECT_PREMIUM",
                "PAYMENT",
                request.id,
                "User ${request.username} - ${request.planName}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "payment_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun adminToggleUserPremium(targetUid: String, enable: Boolean, days: Int = 30): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireVerifiedAdmin()
            val now = System.currentTimeMillis()
            val expiresAt = if (enable) now + (days * 86_400_000L) else 0L
            db.collection("users").document(targetUid).update(
                mapOf(
                    "premiumActive" to enable,
                    "premiumExpiresAtEpochMs" to expiresAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("premium_subscriptions").document(targetUid).set(
                mapOf(
                    "userId" to targetUid,
                    "planId" to "admin_grant",
                    "planName" to if (enable) "Admin Grant ($days Hari)" else "Dinonaktifkan",
                    "status" to if (enable) "ACTIVE" else "REVOKED",
                    "startedAtEpochMs" to now,
                    "expiresAtEpochMs" to expiresAt,
                    "paymentRequestId" to "admin",
                    "approvedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(adminUid, adminEmail, if (enable) "GRANT_PREMIUM" else "REVOKE_PREMIUM", "USER", targetUid, "Days=$days")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun adminSavePremiumPlan(
        planId: String,
        name: String,
        price: Long,
        durationDays: Int,
        description: String,
        badgeLabel: String,
        active: Boolean,
        sortOrder: Int
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireVerifiedAdmin()
            db.collection("premium_plans").document(planId).set(
                mapOf(
                    "name" to name.trim().take(60),
                    "price" to price,
                    "durationDays" to durationDays,
                    "description" to description.trim().take(300),
                    "badgeLabel" to badgeLabel.trim().take(32),
                    "active" to active,
                    "sortOrder" to sortOrder,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(adminUid, adminEmail, "SAVE_PREMIUM_PLAN", "PREMIUM_PLAN", planId, "$name Rp$price / $durationDays hari")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "premium_plans/$planId")
            Result.failure(e)
        }
    }

    suspend fun adminSaveGlobalSettings(settings: AdminSettings): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireVerifiedAdmin()
            db.collection("admin_settings").document("global").set(
                mapOf(
                    "appName" to settings.appName.trim().take(40).ifBlank { "LASAK CHAT" },
                    "announcement" to settings.announcement.trim().take(500),
                    "policyText" to settings.policyText.trim().take(4000),
                    "bannerTitle" to settings.bannerTitle.trim().take(120),
                    "premiumQrisBase64" to settings.premiumQrisBase64.take(480_000),
                    "premiumQrisNote" to settings.premiumQrisNote.trim().take(300),
                    "maxAccountsPerDevice" to settings.maxAccountsPerDevice.coerceIn(1, 20),
                    "publicConfig" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(adminUid, adminEmail, "UPDATE_ADMIN_SETTINGS", "SETTINGS", "global", "AppName=${settings.appName}, MaxAcc=${settings.maxAccountsPerDevice}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admin_settings/global")
            Result.failure(e)
        }
    }

    suspend fun adminLiftDeviceRestriction(deviceFingerprint: String): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireVerifiedAdmin()
            val devRef = db.collection("user_devices").document(deviceFingerprint)
            if (devRef.get().await().exists()) {
                devRef.update(
                    mapOf(
                        "restricted" to false,
                        "restrictionReason" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val restRef = db.collection("device_restrictions").document(deviceFingerprint)
            if (restRef.get().await().exists()) {
                restRef.update(
                    mapOf(
                        "status" to "LIFTED",
                        "liftedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog(adminUid, adminEmail, "LIFT_DEVICE_RESTRICTION", "DEVICE", deviceFingerprint, "Blokir perangkat dibuka")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "device_restrictions/$deviceFingerprint")
            Result.failure(e)
        }
    }

    suspend fun adminProcessAppeal(
        appeal: AppealItem,
        newStatus: String,
        adminNote: String
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireVerifiedAdmin()
            db.collection("appeals").document(appeal.id).update(
                mapOf(
                    "status" to newStatus,
                    "adminNote" to adminNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (newStatus == "APPROVED") {
                if (appeal.userId.isNotBlank()) {
                    val userRef = db.collection("users").document(appeal.userId)
                    if (userRef.get().await().exists()) {
                        userRef.update(
                            mapOf("status" to "ACTIVE", "updatedAt" to FieldValue.serverTimestamp())
                        ).await()
                    }
                }
                if (appeal.deviceFingerprint.isNotBlank()) {
                    adminLiftDeviceRestriction(appeal.deviceFingerprint)
                }
            }

            notifyUser(
                appeal.userId,
                title = "Pembaruan Tiket ${appeal.ticketNumber}",
                message = "Permohonan banding Anda berstatus: $newStatus. ${adminNote.ifBlank { "" }}".trim(),
                type = "APPEAL",
                relatedId = appeal.id
            )
            writeAuditLog(adminUid, adminEmail, "PROCESS_APPEAL_$newStatus", "APPEAL", appeal.id, "Tiket ${appeal.ticketNumber}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "appeals/${appeal.id}")
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(reportId: String, newStatus: String, adminNote: String): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireVerifiedAdmin()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to newStatus,
                    "adminNote" to adminNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(adminUid, adminEmail, "RESOLVE_REPORT_$newStatus", "REPORT", reportId, adminNote.take(120))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    private suspend fun notifyUser(userId: String, title: String, message: String, type: String, relatedId: String) {
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "userId" to userId,
                    "title" to title.take(100),
                    "message" to message.take(400),
                    "type" to type,
                    "relatedId" to relatedId.take(128),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    private suspend fun writeAuditLog(
        adminUid: String,
        adminEmail: String,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        db.collection("audit_logs").document().set(
            mapOf(
                "adminId" to adminUid,
                "adminEmail" to adminEmail,
                "action" to action.take(80),
                "targetType" to targetType.take(40),
                "targetId" to targetId.take(128),
                "details" to details.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
