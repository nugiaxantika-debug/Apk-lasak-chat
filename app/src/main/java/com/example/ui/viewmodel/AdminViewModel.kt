package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminSettings
import com.example.data.model.AppealItem
import com.example.data.model.AuditLog
import com.example.data.model.DeviceRestriction
import com.example.data.model.LiveSession
import com.example.data.model.PaymentRequest
import com.example.data.model.PremiumPlan
import com.example.data.model.ReportItem
import com.example.data.model.UserDevice
import com.example.data.model.UserProfile
import com.example.data.repository.PremiumAndAdminRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminRepo: PremiumAndAdminRepository
) : ViewModel() {

    private val _adminMessage = MutableStateFlow<String?>(null)
    val adminMessage: StateFlow<String?> = _adminMessage.asStateFlow()

    val users: StateFlow<List<UserProfile>> = adminRepo.observeAllUsersAdmin()
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val liveSessions: StateFlow<List<LiveSession>> = adminRepo.observeAllLiveSessionsAdmin()
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val premiumRequests: StateFlow<List<PaymentRequest>> = adminRepo.observeAllPremiumRequestsAdmin()
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val premiumPlans: StateFlow<List<PremiumPlan>> = adminRepo.observePremiumPlans(includeInactive = true)
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val devices: StateFlow<List<UserDevice>> = adminRepo.observeAllDevicesAdmin()
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val deviceRestrictions: StateFlow<List<DeviceRestriction>> = adminRepo.observeAllDeviceRestrictionsAdmin()
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val appeals: StateFlow<List<AppealItem>> = adminRepo.observeAllAppealsAdmin()
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reports: StateFlow<List<ReportItem>> = adminRepo.observeAllReportsAdmin()
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val settings: StateFlow<AdminSettings> = adminRepo.observeAdminSettings()
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminSettings())

    val auditLogs: StateFlow<List<AuditLog>> = adminRepo.observeAuditLogsAdmin()
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun clearMessage() {
        _adminMessage.value = null
    }

    fun setUserStatus(uid: String, status: String, reason: String = "") {
        viewModelScope.launch {
            val res = adminRepo.adminSetUserStatus(uid, status, reason)
            _adminMessage.value = if (res.isSuccess) "Status pengguna diubah -> $status" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteUser(uid: String) {
        viewModelScope.launch {
            val res = adminRepo.adminDeleteUserAccount(uid)
            _adminMessage.value = if (res.isSuccess) "Pengguna dihapus" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun forceEndLive(sessionId: String, hostId: String, blockHost: Boolean) {
        viewModelScope.launch {
            val res = adminRepo.adminForceEndLive(sessionId, hostId, blockHost)
            _adminMessage.value = if (res.isSuccess) "Live dihentikan oleh Admin" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun verifyPremiumPayment(request: PaymentRequest, approve: Boolean, reason: String = "") {
        viewModelScope.launch {
            val res = adminRepo.adminVerifyPremiumPayment(request, approve, reason)
            _adminMessage.value = if (res.isSuccess) {
                if (approve) "Premium pengguna diaktifkan" else "Pembayaran Premium ditolak"
            } else {
                res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun toggleUserPremium(uid: String, enable: Boolean, days: Int = 30) {
        viewModelScope.launch {
            val res = adminRepo.adminToggleUserPremium(uid, enable, days)
            _adminMessage.value = if (res.isSuccess) "Status Premium diperbarui" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun savePremiumPlan(
        planId: String,
        name: String,
        price: Long,
        durationDays: Int,
        description: String,
        badgeLabel: String,
        active: Boolean,
        sortOrder: Int
    ) {
        viewModelScope.launch {
            val res = adminRepo.adminSavePremiumPlan(planId, name, price, durationDays, description, badgeLabel, active, sortOrder)
            _adminMessage.value = if (res.isSuccess) "Paket Premium disimpan" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun saveSettings(updated: AdminSettings) {
        viewModelScope.launch {
            val res = adminRepo.adminSaveGlobalSettings(updated)
            _adminMessage.value = if (res.isSuccess) "Pengaturan aplikasi & QRIS Premium disimpan" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun liftDeviceRestriction(deviceFp: String) {
        viewModelScope.launch {
            val res = adminRepo.adminLiftDeviceRestriction(deviceFp)
            _adminMessage.value = if (res.isSuccess) "Blokir perangkat dibuka" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun processAppeal(appeal: AppealItem, status: String, note: String) {
        viewModelScope.launch {
            val res = adminRepo.adminProcessAppeal(appeal, status, note)
            _adminMessage.value = if (res.isSuccess) "Banding diproses -> $status" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun resolveReport(reportId: String, status: String, note: String) {
        viewModelScope.launch {
            val res = adminRepo.adminResolveReport(reportId, status, note)
            _adminMessage.value = if (res.isSuccess) "Laporan diperbarui -> $status" else res.exceptionOrNull()?.localizedMessage
        }
    }
}
