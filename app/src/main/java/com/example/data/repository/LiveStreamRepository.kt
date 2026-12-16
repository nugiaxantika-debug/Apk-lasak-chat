package com.example.data.repository

import com.example.data.model.HostQris
import com.example.data.model.LiveAccess
import com.example.data.model.LiveComment
import com.example.data.model.LiveFrame
import com.example.data.model.LiveSession
import com.example.data.model.LiveViewer
import com.example.data.model.PaymentRequest
import com.example.data.model.UserProfile
import com.example.data.util.OperationType
import com.example.data.util.ProfanityFilter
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

class LiveStreamRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Pengguna harus login dengan Google.")

    fun observeActiveLiveSessions(): Flow<List<LiveSession>> = flow {
        val path = "live_sessions"
        emitAll(
            db.collection("live_sessions")
                .whereEqualTo("status", "LIVE")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.viewerCount }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeHostLiveHistory(hostId: String): Flow<List<LiveSession>> = flow {
        val path = "live_sessions"
        emitAll(
            db.collection("live_sessions")
                .whereEqualTo("hostId", hostId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeLiveSession(sessionId: String): Flow<LiveSession?> = flow {
        val path = "live_sessions/$sessionId"
        emitAll(
            db.collection("live_sessions").document(sessionId)
                .snapshots()
                .map { snap -> snap.toObject(LiveSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeLiveFrame(sessionId: String): Flow<LiveFrame?> = flow {
        val path = "live_frames/$sessionId"
        emitAll(
            db.collection("live_frames").document(sessionId)
                .snapshots()
                .map { snap -> snap.toObject(LiveFrame::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeLiveViewers(sessionId: String): Flow<List<LiveViewer>> = flow {
        val path = "live_viewers"
        emitAll(
            db.collection("live_viewers")
                .whereEqualTo("sessionId", sessionId)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap -> snap.toObjects(LiveViewer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeLiveComments(sessionId: String): Flow<List<LiveComment>> = flow {
        val path = "live_comments"
        emitAll(
            db.collection("live_comments")
                .whereEqualTo("sessionId", sessionId)
                .whereEqualTo("deleted", false)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMyLiveAccess(sessionId: String, viewerId: String): Flow<LiveAccess?> = flow {
        val docId = "${sessionId}_${viewerId}"
        val path = "live_access/$docId"
        emitAll(
            db.collection("live_access").document(docId)
                .snapshots()
                .map { snap -> snap.toObject(LiveAccess::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeSessionApprovedAccesses(sessionId: String, hostId: String): Flow<List<LiveAccess>> = flow {
        val path = "live_access"
        emitAll(
            db.collection("live_access")
                .whereEqualTo("hostId", hostId)
                .whereEqualTo("sessionId", sessionId)
                .snapshots()
                .map { snap -> snap.toObjects(LiveAccess::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeHostQris(hostId: String): Flow<HostQris?> = flow {
        val path = "host_qris/$hostId"
        emitAll(
            db.collection("host_qris").document(hostId)
                .snapshots()
                .map { snap -> snap.toObject(HostQris::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeHostPaymentRequests(hostId: String): Flow<List<PaymentRequest>> = flow {
        val path = "payment_requests"
        emitAll(
            db.collection("payment_requests")
                .whereEqualTo("hostId", hostId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMyPaymentRequests(userId: String): Flow<List<PaymentRequest>> = flow {
        val path = "payment_requests"
        emitAll(
            db.collection("payment_requests")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveHostQris(
        qrisImageBase64: String,
        merchantName: String,
        paymentNote: String,
        defaultPrice: Long,
        defaultDurationMinutes: Int
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            require(qrisImageBase64.length >= 10) { "Gambar QRIS wajib diunggah" }
            require(merchantName.trim().isNotEmpty()) { "Nama merchant QRIS wajib diisi" }
            require(defaultPrice >= 0L) { "Harga tidak valid" }
            require(defaultDurationMinutes in 1..1440) { "Durasi akses 1-1440 menit" }
            db.collection("host_qris").document(uid).set(
                mapOf(
                    "hostId" to uid,
                    "qrisImageBase64" to qrisImageBase64.take(480_000),
                    "merchantName" to merchantName.trim().take(80),
                    "paymentNote" to paymentNote.trim().take(300),
                    "defaultPrice" to defaultPrice,
                    "defaultDurationMinutes" to defaultDurationMinutes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "host_qris/$uid")
            Result.failure(e)
        }
    }

    suspend fun startLiveSession(
        hostProfile: UserProfile,
        title: String,
        category: String,
        mode: String,
        freeDurationMinutes: Int,
        lockPrice: Long,
        lockDurationMinutes: Int,
        qrisImageBase64: String,
        qrisPaymentInfo: String,
        privateSession: Boolean
    ): Result<String> {
        val uid = requireUserId()
        return try {
            require(title.trim().length in 1..120) { "Judul live 1-120 karakter" }
            if (mode == "LOCK") {
                require(qrisImageBase64.length >= 10) { "Mode LOCK wajib mengunggah QRIS Host terlebih dahulu" }
                require(lockPrice > 0L) { "Harga akses LOCK harus lebih dari Rp0" }
                require(lockDurationMinutes in 1..1440) { "Durasi akses LOCK 1-1440 menit" }
            }
            // Upgrade role to HOST if currently USER
            db.collection("user_roles").document(uid).get().await().let { snap ->
                if (snap.getString("role") == "USER") {
                    db.collection("user_roles").document(uid).update(
                        mapOf("role" to "HOST", "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            }

            val docRef = db.collection("live_sessions").document()
            docRef.set(
                mapOf(
                    "hostId" to uid,
                    "hostUniqueId" to hostProfile.uniqueId,
                    "hostName" to hostProfile.displayName.ifBlank { hostProfile.username },
                    "hostUsername" to hostProfile.username.ifBlank { "host" },
                    "hostPhotoUrl" to hostProfile.photoUrl.take(480_000),
                    "hostPremiumActive" to hostProfile.premiumActive,
                    "title" to title.trim().take(120),
                    "category" to category.take(40),
                    "mode" to mode,
                    "status" to "LIVE",
                    "freeDurationMinutes" to freeDurationMinutes,
                    "freeStartedAtEpochMs" to System.currentTimeMillis(),
                    "lockPrice" to if (mode == "LOCK") lockPrice else 0L,
                    "lockDurationMinutes" to if (mode == "LOCK") lockDurationMinutes else 60,
                    "qrisImageBase64" to if (mode == "LOCK") qrisImageBase64.take(480_000) else "",
                    "qrisPaymentInfo" to qrisPaymentInfo.trim().take(300),
                    "viewerCount" to 0L,
                    "privateSession" to privateSession,
                    "micEnabled" to true,
                    "cameraFront" to true,
                    "cameraEnabled" to true,
                    "mutedUserIds" to emptyList<String>(),
                    "blockedUserIds" to emptyList<String>(),
                    "endedByAdmin" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("live_comments").document().set(
                mapOf(
                    "sessionId" to docRef.id,
                    "userId" to uid,
                    "username" to hostProfile.username.ifBlank { "host" },
                    "userPhotoUrl" to hostProfile.photoUrl.take(480_000),
                    "premiumActive" to hostProfile.premiumActive,
                    "text" to "Siaran live dimulai! Gunakan komentar atau emoji di bawah untuk berinteraksi.",
                    "type" to "SYSTEM",
                    "deleted" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "live_sessions")
            Result.failure(e)
        }
    }

    suspend fun publishLiveFrame(sessionId: String, frameBase64: String, seq: Long) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("live_frames").document(sessionId).set(
                mapOf(
                    "sessionId" to sessionId,
                    "hostId" to uid,
                    "frameBase64" to frameBase64.take(340_000),
                    "seq" to seq,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Best-effort frame relay
        }
    }

    suspend fun updateLiveControls(
        sessionId: String,
        micEnabled: Boolean? = null,
        cameraFront: Boolean? = null,
        cameraEnabled: Boolean? = null,
        privateSession: Boolean? = null
    ): Result<Unit> {
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            micEnabled?.let { updates["micEnabled"] = it }
            cameraFront?.let { updates["cameraFront"] = it }
            cameraEnabled?.let { updates["cameraEnabled"] = it }
            privateSession?.let { updates["privateSession"] = it }
            db.collection("live_sessions").document(sessionId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "live_sessions/$sessionId")
            Result.failure(e)
        }
    }

    suspend fun extendFreeDuration(sessionId: String, newDurationMinutes: Int): Result<Unit> {
        return try {
            requireUserId()
            db.collection("live_sessions").document(sessionId).update(
                mapOf(
                    "mode" to "FREE",
                    "freeDurationMinutes" to newDurationMinutes,
                    "freeStartedAtEpochMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "live_sessions/$sessionId")
            Result.failure(e)
        }
    }

    suspend fun switchLiveToLockMode(
        sessionId: String,
        lockPrice: Long,
        lockDurationMinutes: Int,
        qrisImageBase64: String,
        qrisPaymentInfo: String
    ): Result<Unit> {
        return try {
            requireUserId()
            require(qrisImageBase64.length >= 10) { "Upload QRIS pribadi terlebih dahulu" }
            require(lockPrice > 0L) { "Harga akses harus lebih dari Rp0" }
            db.collection("live_sessions").document(sessionId).update(
                mapOf(
                    "mode" to "LOCK",
                    "lockPrice" to lockPrice,
                    "lockDurationMinutes" to lockDurationMinutes,
                    "qrisImageBase64" to qrisImageBase64.take(480_000),
                    "qrisPaymentInfo" to qrisPaymentInfo.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "live_sessions/$sessionId")
            Result.failure(e)
        }
    }

    suspend fun endLiveSession(sessionId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("live_sessions").document(sessionId).update(
                mapOf(
                    "status" to "ENDED",
                    "endedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "live_sessions/$sessionId")
            Result.failure(e)
        }
    }

    suspend fun joinAsViewer(session: LiveSession, viewer: UserProfile): Result<Unit> {
        val uid = requireUserId()
        val viewerDocId = "${session.id}_$uid"
        return try {
            val viewerRef = db.collection("live_viewers").document(viewerDocId)
            val existing = viewerRef.get().await()
            val wasActive = existing.exists() && existing.getBoolean("active") == true
            if (!existing.exists()) {
                viewerRef.set(
                    mapOf(
                        "sessionId" to session.id,
                        "hostId" to session.hostId,
                        "userId" to uid,
                        "username" to viewer.username.ifBlank { "penonton" },
                        "displayName" to viewer.displayName.ifBlank { viewer.username },
                        "photoUrl" to viewer.photoUrl.take(480_000),
                        "premiumActive" to viewer.premiumActive,
                        "muted" to false,
                        "blocked" to false,
                        "active" to true,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                viewerRef.update(
                    mapOf(
                        "active" to true,
                        "username" to viewer.username.ifBlank { "penonton" },
                        "displayName" to viewer.displayName.ifBlank { viewer.username },
                        "premiumActive" to viewer.premiumActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (!wasActive) {
                val sessRef = db.collection("live_sessions").document(session.id)
                val sessSnap = sessRef.get().await()
                val curCount = sessSnap.getLong("viewerCount") ?: 0L
                if (sessSnap.getString("status") == "LIVE") {
                    sessRef.update(
                        mapOf(
                            "viewerCount" to (curCount + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                // Join notification comment
                db.collection("live_comments").document().set(
                    mapOf(
                        "sessionId" to session.id,
                        "userId" to uid,
                        "username" to viewer.username.ifBlank { "penonton" },
                        "userPhotoUrl" to viewer.photoUrl.take(480_000),
                        "premiumActive" to viewer.premiumActive,
                        "text" to "bergabung ke live",
                        "type" to "JOIN",
                        "deleted" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "live_viewers/$viewerDocId")
            Result.failure(e)
        }
    }

    suspend fun leaveAsViewer(sessionId: String) {
        val uid = auth.currentUser?.uid ?: return
        val viewerDocId = "${sessionId}_$uid"
        try {
            val viewerRef = db.collection("live_viewers").document(viewerDocId)
            val snap = viewerRef.get().await()
            if (snap.exists() && snap.getBoolean("active") == true) {
                viewerRef.update(
                    mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                val sessRef = db.collection("live_sessions").document(sessionId)
                val sessSnap = sessRef.get().await()
                val cur = sessSnap.getLong("viewerCount") ?: 0L
                if (cur > 0L && sessSnap.getString("status") == "LIVE") {
                    sessRef.update(
                        mapOf("viewerCount" to (cur - 1L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            }
        } catch (_: Exception) {
            // Safe best-effort teardown on leave
        }
    }

    suspend fun postComment(
        sessionId: String,
        author: UserProfile,
        rawText: String,
        replyTo: LiveComment? = null
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            val cleaned = ProfanityFilter.sanitize(rawText.trim())
            require(cleaned.isNotBlank() && cleaned.length <= 400) { "Komentar 1-400 karakter" }
            val payload = mutableMapOf<String, Any>(
                "sessionId" to sessionId,
                "userId" to uid,
                "username" to author.username.ifBlank { "user" },
                "userPhotoUrl" to author.photoUrl.take(480_000),
                "premiumActive" to author.premiumActive,
                "text" to cleaned,
                "type" to "COMMENT",
                "deleted" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (replyTo != null) {
                payload["replyToId"] = replyTo.id.take(128)
                payload["replyToUsername"] = replyTo.username.take(32)
                payload["replyToText"] = replyTo.text.take(200)
            }
            db.collection("live_comments").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "live_comments")
            Result.failure(e)
        }
    }

    suspend fun deleteComment(commentId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("live_comments").document(commentId)
                .update(mapOf("deleted" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "live_comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun moderateViewer(
        session: LiveSession,
        targetUserId: String,
        mute: Boolean? = null,
        block: Boolean? = null
    ): Result<Unit> {
        return try {
            requireUserId()
            val viewerDocId = "${session.id}_$targetUserId"
            val viewerRef = db.collection("live_viewers").document(viewerDocId)
            val viewerUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            mute?.let { viewerUpdates["muted"] = it }
            block?.let {
                viewerUpdates["blocked"] = it
                if (it) viewerUpdates["active"] = false
            }
            if (viewerRef.get().await().exists()) {
                viewerRef.update(viewerUpdates).await()
            }

            val nextMuted = mute?.let { m ->
                if (m) (session.mutedUserIds + targetUserId).distinct().take(200)
                else session.mutedUserIds.filterNot { it == targetUserId }
            } ?: session.mutedUserIds

            val nextBlocked = block?.let { b ->
                if (b) (session.blockedUserIds + targetUserId).distinct().take(200)
                else session.blockedUserIds.filterNot { it == targetUserId }
            } ?: session.blockedUserIds

            db.collection("live_sessions").document(session.id).update(
                mapOf(
                    "mutedUserIds" to nextMuted,
                    "blockedUserIds" to nextBlocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "live_sessions/${session.id}")
            Result.failure(e)
        }
    }

    suspend fun submitLiveAccessPayment(
        session: LiveSession,
        viewer: UserProfile,
        proofImageBase64: String,
        senderNote: String
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            require(proofImageBase64.length >= 10) { "Unggah bukti transfer QRIS" }
            require(session.lockPrice > 0L) { "Nominal pembayaran tidak valid" }
            db.collection("payment_requests").document().set(
                mapOf(
                    "type" to "LIVE_ACCESS",
                    "userId" to uid,
                    "username" to viewer.username.ifBlank { "penonton" },
                    "userDisplayName" to viewer.displayName.ifBlank { viewer.username },
                    "hostId" to session.hostId,
                    "sessionId" to session.id,
                    "planId" to "",
                    "planName" to "Akses Live LOCK (${session.lockDurationMinutes} mnt)",
                    "amount" to session.lockPrice,
                    "durationMinutes" to session.lockDurationMinutes,
                    "durationDays" to 0,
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

    suspend fun verifyLivePaymentRequest(
        request: PaymentRequest,
        approve: Boolean,
        rejectionReason: String = ""
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            require(request.type == "LIVE_ACCESS") { "Tipe permintaan bukan LIVE_ACCESS" }
            require(request.hostId == uid) { "Hanya host pemilik live yang dapat memverifikasi" }
            val nextStatus = if (approve) "APPROVED" else "REJECTED"
            db.collection("payment_requests").document(request.id).update(
                mapOf(
                    "status" to nextStatus,
                    "rejectionReason" to if (approve) "" else rejectionReason.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (approve) {
                val accessDocId = "${request.sessionId}_${request.userId}"
                val durationMin = request.durationMinutes.coerceAtLeast(1)
                val expiresAt = System.currentTimeMillis() + (durationMin * 60_000L)
                db.collection("live_access").document(accessDocId).set(
                    mapOf(
                        "sessionId" to request.sessionId,
                        "hostId" to request.hostId,
                        "viewerId" to request.userId,
                        "status" to "APPROVED",
                        "durationMinutes" to durationMin,
                        "expiresAtEpochMs" to expiresAt,
                        "paymentRequestId" to request.id,
                        "grantedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Notify viewer
            db.collection("notifications").document().set(
                mapOf(
                    "userId" to request.userId,
                    "title" to if (approve) "Akses Live Disetujui" else "Pembayaran Live Ditolak",
                    "message" to if (approve) {
                        "Host menyetujui pembayaran Anda. Selamat menonton selama ${request.durationMinutes} menit!"
                    } else {
                        "Bukti pembayaran ditolak: ${rejectionReason.ifBlank { "Bukti tidak sesuai nominal" }}"
                    },
                    "type" to "PAYMENT",
                    "relatedId" to request.sessionId,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "payment_requests/${request.id}")
            Result.failure(e)
        }
    }
}
