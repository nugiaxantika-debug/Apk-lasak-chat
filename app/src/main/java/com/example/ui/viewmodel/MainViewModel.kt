package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminSettings
import com.example.data.model.AppealItem
import com.example.data.model.DeviceRestriction
import com.example.data.model.HostQris
import com.example.data.model.LiveSession
import com.example.data.model.NotificationItem
import com.example.data.model.PaymentRequest
import com.example.data.model.PremiumPlan
import com.example.data.model.PremiumSubscription
import com.example.data.model.UiState
import com.example.data.model.UserDevice
import com.example.data.model.UserPrivateSecurity
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.AuthAndSecurityRepository
import com.example.data.repository.LiveStreamRepository
import com.example.data.repository.PremiumAndAdminRepository
import com.example.data.util.DeviceSecurityHelper
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(
    private val authRepo: AuthAndSecurityRepository,
    private val liveRepo: LiveStreamRepository,
    private val premiumAdminRepo: PremiumAndAdminRepository,
    private val currentUserId: String,
    private val deviceFingerprint: String,
    private val deviceModel: String,
    private val osVersion: String
) : ViewModel() {

    private val _bootstrapError = MutableStateFlow<String?>(null)
    val bootstrapError: StateFlow<String?> = _bootstrapError.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val isVerifiedAdminEmail: Boolean
        get() = authRepo.isVerifiedAdminUser()

    val myProfile: StateFlow<UiState<UserProfile?>> = authRepo.observeMyProfile(currentUserId)
        .asUiState("myProfile")

    val myPrivateSecurity: StateFlow<UserPrivateSecurity?> = authRepo.observeMyPrivateSecurity(currentUserId)
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myRole: StateFlow<UserRole?> = authRepo.observeMyRole(currentUserId)
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myDevice: StateFlow<UserDevice?> = authRepo.observeDevice(deviceFingerprint)
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val deviceRestriction: StateFlow<DeviceRestriction?> = authRepo.observeDeviceRestriction(deviceFingerprint)
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val adminSettings: StateFlow<AdminSettings> = premiumAdminRepo.observeAdminSettings()
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminSettings())

    val activeLives: StateFlow<UiState<List<LiveSession>>> = liveRepo.observeActiveLiveSessions()
        .asUiState("activeLives")

    val activeUsers: StateFlow<List<UserProfile>> = authRepo.observeActiveUsers()
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = authRepo.observeNotifications(currentUserId)
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myHostQris: StateFlow<HostQris?> = liveRepo.observeHostQris(currentUserId)
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myLiveHistory: StateFlow<List<LiveSession>> = liveRepo.observeHostLiveHistory(currentUserId)
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val incomingHostPayments: StateFlow<List<PaymentRequest>> = liveRepo.observeHostPaymentRequests(currentUserId)
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myPaymentRequests: StateFlow<List<PaymentRequest>> = liveRepo.observeMyPaymentRequests(currentUserId)
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myAppeals: StateFlow<List<AppealItem>> = authRepo.observeMyAppeals(currentUserId)
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val premiumPlans: StateFlow<List<PremiumPlan>> = premiumAdminRepo.observePremiumPlans(includeInactive = false)
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mySubscription: StateFlow<PremiumSubscription?> = premiumAdminRepo.observeMySubscription(currentUserId)
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    fun initializeSession(firebaseUser: FirebaseUser) {
        viewModelScope.launch {
            _bootstrapError.value = null
            val ip = withContext(Dispatchers.IO) { DeviceSecurityHelper.getLocalIpAddress() }
            val result = authRepo.bootstrapAccountAndDeviceSecurity(
                firebaseUser = firebaseUser,
                deviceFingerprint = deviceFingerprint,
                deviceModel = deviceModel,
                osVersion = osVersion,
                ipAddress = ip
            )
            if (result.isFailure) {
                _bootstrapError.value = result.exceptionOrNull()?.localizedMessage ?: "Gagal memuat akun"
            } else if (authRepo.isVerifiedAdminUser()) {
                premiumAdminRepo.ensureAdminDefaultsSeeded()
            }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun showMessage(msg: String) {
        _actionMessage.value = msg
    }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        photoBase64OrUrl: String?,
        profileAccent: String?,
        customBadge: String?
    ) {
        viewModelScope.launch {
            val res = authRepo.updateProfile(displayName, username, bio, photoBase64OrUrl, profileAccent, customBadge)
            _actionMessage.value = if (res.isSuccess) "Profil diperbarui" else res.exceptionOrNull()?.localizedMessage ?: "Gagal memperbarui profil"
        }
    }

    fun updateRecoveryNote(note: String) {
        viewModelScope.launch {
            val res = authRepo.updateRecoveryNote(note)
            _actionMessage.value = if (res.isSuccess) "Catatan pemulihan disimpan" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun toggleFollow(hostId: String) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = authRepo.toggleFollowHost(hostId, profile)
            if (res.isFailure) {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun saveHostQris(
        qrisImageBase64: String,
        merchantName: String,
        paymentNote: String,
        defaultPrice: Long,
        defaultDurationMinutes: Int
    ) {
        viewModelScope.launch {
            val res = liveRepo.saveHostQris(qrisImageBase64, merchantName, paymentNote, defaultPrice, defaultDurationMinutes)
            _actionMessage.value = if (res.isSuccess) "QRIS Host berhasil disimpan" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun startLiveSession(
        title: String,
        category: String,
        mode: String,
        freeDurationMinutes: Int,
        lockPrice: Long,
        lockDurationMinutes: Int,
        qrisImageBase64: String,
        qrisPaymentInfo: String,
        privateSession: Boolean,
        onStarted: (String) -> Unit
    ) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = liveRepo.startLiveSession(
                hostProfile = profile,
                title = title,
                category = category,
                mode = mode,
                freeDurationMinutes = freeDurationMinutes,
                lockPrice = lockPrice,
                lockDurationMinutes = lockDurationMinutes,
                qrisImageBase64 = qrisImageBase64,
                qrisPaymentInfo = qrisPaymentInfo,
                privateSession = privateSession
            )
            if (res.isSuccess) {
                onStarted(res.getOrThrow())
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Gagal memulai live"
            }
        }
    }

    fun verifyHostPayment(request: PaymentRequest, approve: Boolean, reason: String = "") {
        viewModelScope.launch {
            val res = liveRepo.verifyLivePaymentRequest(request, approve, reason)
            _actionMessage.value = if (res.isSuccess) {
                if (approve) "Akses menonton disetujui" else "Pembayaran ditolak"
            } else {
                res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun submitPremiumPayment(plan: PremiumPlan, proofBase64: String, note: String) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = premiumAdminRepo.submitPremiumPaymentRequest(profile, plan, proofBase64, note)
            _actionMessage.value = if (res.isSuccess) {
                "Bukti pembayaran Premium dikirim! Menunggu verifikasi Admin."
            } else {
                res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun submitAppeal(
        accountIdInput: String,
        usernameInput: String,
        reason: String,
        evidenceBase64: String,
        appealType: String,
        onSuccessTicket: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = authRepo.submitAppeal(
                accountIdInput = accountIdInput,
                usernameInput = usernameInput,
                deviceFingerprint = deviceFingerprint,
                reason = reason,
                evidenceImageBase64 = evidenceBase64,
                appealType = appealType
            )
            if (res.isSuccess) {
                val ticket = res.getOrThrow()
                _actionMessage.value = "Tiket banding dibuat: $ticket"
                onSuccessTicket(ticket)
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            authRepo.markNotificationRead(notifId)
        }
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("MainVM", "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
}
