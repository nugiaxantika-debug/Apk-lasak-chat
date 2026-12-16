package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.HostQris
import com.example.data.model.LiveAccess
import com.example.data.model.LiveComment
import com.example.data.model.LiveFrame
import com.example.data.model.LiveSession
import com.example.data.model.LiveViewer
import com.example.data.model.PaymentRequest
import com.example.data.model.UserProfile
import com.example.data.repository.AuthAndSecurityRepository
import com.example.data.repository.LiveStreamRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

class LiveRoomViewModel(
    private val liveRepo: LiveStreamRepository,
    private val authRepo: AuthAndSecurityRepository,
    private val sessionId: String,
    private val currentUserId: String
) : ViewModel() {

    private val frameSeq = AtomicLong(0L)
    private val _roomMessage = MutableStateFlow<String?>(null)
    val roomMessage: StateFlow<String?> = _roomMessage.asStateFlow()

    val session: StateFlow<LiveSession?> = liveRepo.observeLiveSession(sessionId)
        .catch { e -> handleStreamError("session", e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val liveFrame: StateFlow<LiveFrame?> = liveRepo.observeLiveFrame(sessionId)
        .catch { e -> handleStreamError("frame", e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val viewers: StateFlow<List<LiveViewer>> = liveRepo.observeLiveViewers(sessionId)
        .catch { e -> handleStreamError("viewers", e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val comments: StateFlow<List<LiveComment>> = liveRepo.observeLiveComments(sessionId)
        .catch { e -> handleStreamError("comments", e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myAccess: StateFlow<LiveAccess?> = liveRepo.observeMyLiveAccess(sessionId, currentUserId)
        .catch { e -> handleStreamError("access", e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val hostPaymentRequests: StateFlow<List<PaymentRequest>> = liveRepo.observeHostPaymentRequests(currentUserId)
        .catch { e -> handleStreamError("hostPayments", e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myPaymentRequests: StateFlow<List<PaymentRequest>> = liveRepo.observeMyPaymentRequests(currentUserId)
        .catch { e -> handleStreamError("myPayments", e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val approvedAccessList: StateFlow<List<LiveAccess>> = liveRepo.observeSessionApprovedAccesses(sessionId, currentUserId)
        .catch { e -> handleStreamError("approvedAccess", e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myHostQris: StateFlow<HostQris?> = liveRepo.observeHostQris(currentUserId)
        .catch { e -> handleStreamError("hostQris", e) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    fun clearMessage() {
        _roomMessage.value = null
    }

    fun joinRoom(viewerProfile: UserProfile) {
        val currentSession = session.value ?: return
        if (currentSession.hostId == currentUserId) return
        viewModelScope.launch {
            liveRepo.joinAsViewer(currentSession, viewerProfile)
        }
    }

    fun leaveRoom() {
        val currentSession = session.value
        if (currentSession?.hostId == currentUserId) return
        viewModelScope.launch {
            liveRepo.leaveAsViewer(sessionId)
        }
    }

    fun publishCameraFrame(frameBase64: String) {
        viewModelScope.launch {
            liveRepo.publishLiveFrame(sessionId, frameBase64, frameSeq.incrementAndGet())
        }
    }

    fun toggleMic() {
        val s = session.value ?: return
        viewModelScope.launch {
            liveRepo.updateLiveControls(sessionId, micEnabled = !s.micEnabled)
        }
    }

    fun toggleCameraFacing() {
        val s = session.value ?: return
        viewModelScope.launch {
            liveRepo.updateLiveControls(sessionId, cameraFront = !s.cameraFront)
        }
    }

    fun toggleCameraEnabled() {
        val s = session.value ?: return
        viewModelScope.launch {
            liveRepo.updateLiveControls(sessionId, cameraEnabled = !s.cameraEnabled)
        }
    }

    fun togglePrivacy() {
        val s = session.value ?: return
        viewModelScope.launch {
            liveRepo.updateLiveControls(sessionId, privateSession = !s.privateSession)
        }
    }

    fun extendFree(minutes: Int) {
        viewModelScope.launch {
            val res = liveRepo.extendFreeDuration(sessionId, minutes)
            _roomMessage.value = if (res.isSuccess) {
                if (minutes == 0) "Live gratis diperpanjang tanpa batas" else "Live gratis diperpanjang $minutes menit"
            } else {
                res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun switchToLock(lockPrice: Long, lockDurationMinutes: Int, qrisBase64: String, info: String) {
        viewModelScope.launch {
            val res = liveRepo.switchLiveToLockMode(sessionId, lockPrice, lockDurationMinutes, qrisBase64, info)
            _roomMessage.value = if (res.isSuccess) {
                "Mode diubah ke LOCK! Penonton baru wajib membayar QRIS."
            } else {
                res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun endLive(onEnded: () -> Unit = {}) {
        viewModelScope.launch {
            val res = liveRepo.endLiveSession(sessionId)
            if (res.isSuccess) {
                onEnded()
            } else {
                _roomMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun sendComment(author: UserProfile, text: String, replyTo: LiveComment? = null) {
        viewModelScope.launch {
            val res = liveRepo.postComment(sessionId, author, text, replyTo)
            if (res.isFailure) {
                _roomMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            liveRepo.deleteComment(commentId)
        }
    }

    fun muteViewer(targetUserId: String, mute: Boolean) {
        val s = session.value ?: return
        viewModelScope.launch {
            val res = liveRepo.moderateViewer(s, targetUserId, mute = mute)
            _roomMessage.value = if (res.isSuccess) {
                if (mute) "Pengguna dibisukan di chat" else "Bisukan dicabut"
            } else {
                res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun blockViewer(targetUserId: String) {
        val s = session.value ?: return
        viewModelScope.launch {
            val res = liveRepo.moderateViewer(s, targetUserId, block = true)
            _roomMessage.value = if (res.isSuccess) "Pengguna diblokir dari live" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun submitLockPaymentProof(viewer: UserProfile, proofBase64: String, note: String) {
        val s = session.value ?: return
        viewModelScope.launch {
            val res = liveRepo.submitLiveAccessPayment(s, viewer, proofBase64, note)
            _roomMessage.value = if (res.isSuccess) {
                "Bukti pembayaran dikirim! Menunggu verifikasi host."
            } else {
                res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun verifyPaymentRequest(request: PaymentRequest, approve: Boolean, reason: String = "") {
        viewModelScope.launch {
            val res = liveRepo.verifyLivePaymentRequest(request, approve, reason)
            _roomMessage.value = if (res.isSuccess) {
                if (approve) "Akses menonton diberikan!" else "Pembayaran ditolak"
            } else {
                res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun reportAbuse(reporterUsername: String, targetType: String, targetId: String, targetName: String, reason: String, details: String) {
        viewModelScope.launch {
            val res = authRepo.submitReport(reporterUsername, targetType, targetId, targetName, sessionId, reason, details)
            _roomMessage.value = if (res.isSuccess) "Laporan dikirim ke tim moderasi" else res.exceptionOrNull()?.localizedMessage
        }
    }

    private fun handleStreamError(label: String, error: Throwable) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        Log.w("LiveRoomVM", "Stream error ($label)", fsErr ?: error)
    }
}
