package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val uniqueId: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val status: String = "ACTIVE",
    val premiumActive: Boolean = false,
    val premiumExpiresAtEpochMs: Long = 0L,
    val profileAccent: String = "CRIMSON",
    val customBadge: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val followingIds: List<String> = emptyList(),
    val blockedUserIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivateSecurity(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val deviceFingerprint: String = "",
    val ipAddress: String = "",
    val recoveryNote: String = "",
    @ServerTimestamp val lastLoginAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserDevice(
    @DocumentId val id: String = "",
    val deviceFingerprint: String = "",
    val modelName: String = "",
    val osVersion: String = "",
    val ipHash: String = "",
    val accountUids: List<String> = emptyList(),
    val accountCount: Long = 0L,
    val restricted: Boolean = false,
    val restrictionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserRole(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "USER",
    val email: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveSession(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostUniqueId: String = "",
    val hostName: String = "",
    val hostUsername: String = "",
    val hostPhotoUrl: String = "",
    val hostPremiumActive: Boolean = false,
    val title: String = "",
    val category: String = "Obrolan",
    val mode: String = "FREE", // FREE or LOCK
    val status: String = "LIVE", // LIVE or ENDED
    val freeDurationMinutes: Int = 0, // 0 = unlimited, or 5,10,15,30,60
    val freeStartedAtEpochMs: Long = 0L,
    val lockPrice: Long = 0L,
    val lockDurationMinutes: Int = 60,
    val qrisImageBase64: String = "",
    val qrisPaymentInfo: String = "",
    val viewerCount: Long = 0L,
    val privateSession: Boolean = false,
    val micEnabled: Boolean = true,
    val cameraFront: Boolean = true,
    val cameraEnabled: Boolean = true,
    val mutedUserIds: List<String> = emptyList(),
    val blockedUserIds: List<String> = emptyList(),
    val endedByAdmin: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val endedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveFrame(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val hostId: String = "",
    val frameBase64: String = "",
    val seq: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveViewer(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val hostId: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val premiumActive: Boolean = false,
    val muted: Boolean = false,
    val blocked: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveComment(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val userId: String = "",
    val username: String = "",
    val userPhotoUrl: String = "",
    val premiumActive: Boolean = false,
    val text: String = "",
    val replyToId: String = "",
    val replyToUsername: String = "",
    val replyToText: String = "",
    val type: String = "COMMENT", // COMMENT, JOIN, SYSTEM
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveAccess(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val hostId: String = "",
    val viewerId: String = "",
    val status: String = "APPROVED", // APPROVED, REVOKED, EXPIRED
    val durationMinutes: Int = 60,
    val expiresAtEpochMs: Long = 0L,
    val paymentRequestId: String = "",
    @ServerTimestamp val grantedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HostQris(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val qrisImageBase64: String = "",
    val merchantName: String = "",
    val paymentNote: String = "",
    val defaultPrice: Long = 15000L,
    val defaultDurationMinutes: Int = 60,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val id: String = "",
    val type: String = "LIVE_ACCESS", // LIVE_ACCESS or PREMIUM
    val userId: String = "",
    val username: String = "",
    val userDisplayName: String = "",
    val hostId: String = "",
    val sessionId: String = "",
    val planId: String = "",
    val planName: String = "",
    val amount: Long = 0L,
    val durationMinutes: Int = 0,
    val durationDays: Int = 0,
    val proofImageBase64: String = "",
    val senderNote: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val rejectionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PremiumPlan(
    @DocumentId val id: String = "",
    val name: String = "",
    val price: Long = 0L,
    val durationDays: Int = 30,
    val description: String = "",
    val badgeLabel: String = "VIP",
    val active: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PremiumSubscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = "",
    val planName: String = "",
    val status: String = "ACTIVE", // ACTIVE, EXPIRED, REVOKED
    val startedAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val paymentRequestId: String = "",
    val approvedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminSettings(
    @DocumentId val id: String = "",
    val appName: String = "LASAK CHAT",
    val announcement: String = "Selamat datang di LASAK CHAT! Gunakan QRIS resmi dengan bijak dan patuhi pedoman komunitas.",
    val policyText: String = "1. Dilarang menyebarkan konten melanggar hukum.\n2. Pembayaran Live LOCK dilakukan langsung ke QRIS Host.\n3. Pembayaran Premium hanya melalui QRIS Resmi Admin.\n4. Maksimal 4 akun per perangkat terdeteksi.",
    val bannerTitle: String = "Siarkan Momenmu Secara Real-Time",
    val premiumQrisBase64: String = "",
    val premiumQrisNote: String = "Scan QRIS resmi LASAK CHAT lalu unggah bukti transfer untuk aktivasi oleh Admin.",
    val maxAccountsPerDevice: Int = 4,
    val publicConfig: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterUsername: String = "",
    val targetType: String = "LIVE", // LIVE, USER, COMMENT
    val targetId: String = "",
    val targetName: String = "",
    val sessionId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN", // OPEN, RESOLVED, DISMISSED
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppealItem(
    @DocumentId val id: String = "",
    val ticketNumber: String = "",
    val userId: String = "",
    val accountIdInput: String = "",
    val usernameInput: String = "",
    val deviceFingerprint: String = "",
    val reason: String = "",
    val evidenceImageBase64: String = "",
    val status: String = "PENDING", // PENDING, REVIEWING, APPROVED, REJECTED
    val adminNote: String = "",
    val appealType: String = "BAN_APPEAL", // BAN_APPEAL or ACCOUNT_RECOVERY
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeviceRestriction(
    @DocumentId val id: String = "",
    val deviceFingerprint: String = "",
    val reason: String = "",
    val status: String = "RESTRICTED", // RESTRICTED, LIFTED
    val accountCountAtTrigger: Int = 0,
    val triggeredByUid: String = "",
    val liftedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "SYSTEM", // PAYMENT, FOLLOW, SYSTEM, APPEAL, SECURITY
    val relatedId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
