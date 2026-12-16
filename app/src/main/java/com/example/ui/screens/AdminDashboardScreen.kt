package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.LockPerson
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AdminSettings
import com.example.data.model.LiveSession
import com.example.data.model.PaymentRequest
import com.example.data.model.PremiumPlan
import com.example.data.model.ReportItem
import com.example.data.model.UserProfile
import com.example.data.util.DeviceSecurityHelper
import com.example.data.util.ImageUtils
import com.example.ui.components.Base64OrPlaceholderImage
import com.example.ui.components.LiveModeBadge
import com.example.ui.components.PremiumBadgeChip
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatRupiah
import com.example.ui.theme.AmberPremium
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldFree
import com.example.ui.theme.GoldPremium
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.SubtleBorder
import com.example.ui.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    isVerifiedAdmin: Boolean,
    viewModel: AdminViewModel?,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    // Strict defense-in-depth route guard: ordinary users cannot access even via direct deep route
    if (!isVerifiedAdmin || viewModel == null) {
        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.LockPerson, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(56.dp))
                    Text("Akses Ditolak (403)", style = MaterialTheme.typography.headlineMedium, color = RoseDanger)
                    Text(
                        "Panel Admin Rahasia hanya dapat diakses oleh akun administrator terverifikasi.",
                        color = MutedSilver
                    )
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite)
                    ) {
                        Text("Kembali")
                    }
                }
            }
        }
        return
    }

    val users by viewModel.users.collectAsStateWithLifecycle()
    val liveSessions by viewModel.liveSessions.collectAsStateWithLifecycle()
    val premiumRequests by viewModel.premiumRequests.collectAsStateWithLifecycle()
    val premiumPlans by viewModel.premiumPlans.collectAsStateWithLifecycle()
    val devices by viewModel.devices.collectAsStateWithLifecycle()
    val restrictions by viewModel.deviceRestrictions.collectAsStateWithLifecycle()
    val appeals by viewModel.appeals.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val adminMsg by viewModel.adminMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(adminMsg) {
        adminMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Pengguna (${users.size})",
        "Live (${liveSessions.count { it.status == "LIVE" }})",
        "Premium (${premiumRequests.count { it.status == "PENDING" }})",
        "Keamanan (${restrictions.count { it.status == "RESTRICTED" }})",
        "Banding (${appeals.count { it.status == "PENDING" }})",
        "Pengaturan & Log"
    )

    Scaffold(
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text("ADMIN RAHASIA • LASAK CHAT", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                            Text(DeviceSecurityHelper.ADMIN_EMAIL, style = MaterialTheme.typography.labelSmall, color = EmeraldFree)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Keluar Admin", tint = PureWhite)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CarbonSurface)
                )
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CarbonSurface,
                    contentColor = PureWhite,
                    edgePadding = 12.dp,
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = CrimsonPrimary
                            )
                        }
                    }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = {
                                Text(
                                    text = title,
                                    color = if (selectedTab == index) PureWhite else MutedSilver,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (selectedTab) {
                0 -> AdminUsersTab(
                    users = users,
                    liveSessions = liveSessions,
                    appeals = appeals,
                    onSetStatus = { uid, st, reason -> viewModel.setUserStatus(uid, st, reason) },
                    onTogglePremium = { uid, enable -> viewModel.toggleUserPremium(uid, enable) },
                    onDeleteUser = { uid -> viewModel.deleteUser(uid) }
                )
                1 -> AdminLivesAndReportsTab(
                    liveSessions = liveSessions,
                    reports = reports,
                    onForceEnd = { sid, hid, block -> viewModel.forceEndLive(sid, hid, block) },
                    onResolveReport = { rid, st, note -> viewModel.resolveReport(rid, st, note) }
                )
                2 -> AdminPremiumTab(
                    settings = settings,
                    plans = premiumPlans,
                    requests = premiumRequests,
                    onUpdateQris = { base64 -> viewModel.saveSettings(settings.copy(premiumQrisBase64 = base64)) },
                    onSavePlan = { id, name, price, days, desc, badge, active, sort ->
                        viewModel.savePremiumPlan(id, name, price, days, desc, badge, active, sort)
                    },
                    onVerifyRequest = { req, ok, reason -> viewModel.verifyPremiumPayment(req, ok, reason) }
                )
                3 -> AdminSecurityTab(
                    devices = devices,
                    restrictions = restrictions,
                    onLiftRestriction = { fp -> viewModel.liftDeviceRestriction(fp) }
                )
                4 -> AdminAppealsTab(
                    appeals = appeals,
                    onProcessAppeal = { ap, st, note -> viewModel.processAppeal(ap, st, note) }
                )
                else -> AdminSettingsAndAuditTab(
                    settings = settings,
                    auditLogs = auditLogs,
                    onSaveSettings = { updated -> viewModel.saveSettings(updated) }
                )
            }
        }
    }
}

@Composable
private fun AdminUsersTab(
    users: List<UserProfile>,
    liveSessions: List<LiveSession>,
    appeals: List<com.example.data.model.AppealItem>,
    onSetStatus: (String, String, String) -> Unit,
    onTogglePremium: (String, Boolean) -> Unit,
    onDeleteUser: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var inspectingUser by remember { mutableStateOf<UserProfile?>(null) }
    var confirmingDeleteUser by remember { mutableStateOf<UserProfile?>(null) }

    val filtered = users.filter {
        query.isBlank() ||
            it.displayName.contains(query, ignoreCase = true) ||
            it.username.contains(query, ignoreCase = true) ||
            it.uniqueId.contains(query, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari nama, @username, atau ID LSC-...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MutedSilver) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
            )
        }

        items(filtered, key = { it.id }) { user ->
            val statusColor = when (user.status) {
                "ACTIVE" -> EmeraldFree
                "SUSPENDED" -> AmberPremium
                else -> RoseDanger
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
                    .clickable { inspectingUser = user }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(
                            photoUrlOrBase64 = user.photoUrl,
                            contentDescription = user.displayName,
                            size = 44.dp,
                            premiumActive = user.premiumActive
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(user.displayName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                if (user.premiumActive) PremiumBadgeChip("VIP")
                            }
                            Text("@${user.username} • ${user.uniqueId}", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                        }
                        Surface(color = statusColor.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = user.status,
                                color = statusColor,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (user.status == "ACTIVE") {
                            OutlinedButton(
                                onClick = { onSetStatus(user.uid, "SUSPENDED", "Dinonaktifkan oleh Admin") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Nonaktifkan", color = AmberPremium, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { onSetStatus(user.uid, "BANNED", "Diblokir oleh Admin") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Blokir", color = RoseDanger, style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            Button(
                                onClick = { onSetStatus(user.uid, "ACTIVE", "Diaktifkan kembali oleh Admin") },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldFree, contentColor = ObsidianBlack),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Aktifkan Kembali", fontWeight = FontWeight.Bold)
                            }
                        }
                        IconButton(onClick = { onTogglePremium(user.uid, !user.premiumActive) }) {
                            Icon(
                                Icons.Default.WorkspacePremium,
                                contentDescription = "Toggle Premium",
                                tint = if (user.premiumActive) GoldPremium else MutedSilver
                            )
                        }
                        IconButton(onClick = { confirmingDeleteUser = user }) {
                            Icon(Icons.Default.DeleteForever, contentDescription = "Hapus Akun", tint = RoseDanger)
                        }
                    }
                }
            }
        }
    }

    inspectingUser?.let { u ->
        val userLives = liveSessions.filter { it.hostId == u.uid }
        val userAppeals = appeals.filter { it.userId == u.uid }
        AlertDialog(
            onDismissRequest = { inspectingUser = null },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            title = { Text("Profil & Riwayat Aktivitas") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${u.displayName} (@${u.username})", color = PureWhite, fontWeight = FontWeight.Bold)
                    Text("ID Unik: ${u.uniqueId}", style = MaterialTheme.typography.labelSmall, color = EmeraldFree)
                    Text("UID: ${u.uid}", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                    Text("Status: ${u.status} • Premium: ${if (u.premiumActive) "AKTIF" else "TIDAK"}", color = PureWhite)
                    Text("Pengikut: ${u.followersCount} • Mengikuti: ${u.followingCount}", color = MutedSilver)
                    Text("Riwayat Live: ${userLives.size} siaran • Tiket Banding: ${userAppeals.size}", color = AmberPremium)
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectingUser = null }) { Text("Tutup", color = CrimsonPrimary) }
            }
        )
    }

    confirmingDeleteUser?.let { u ->
        AlertDialog(
            onDismissRequest = { confirmingDeleteUser = null },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            title = { Text("Hapus Akun Pengguna?") },
            text = { Text("Akun @${u.username} (${u.uniqueId}) akan dihapus permanen sesuai kebijakan aplikasi.", color = MutedSilver) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUser(u.uid)
                        confirmingDeleteUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger, contentColor = ObsidianBlack)
                ) {
                    Text("Hapus Permanen", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDeleteUser = null }) { Text("Batal", color = MutedSilver) }
            }
        )
    }
}

@Composable
private fun AdminLivesAndReportsTab(
    liveSessions: List<LiveSession>,
    reports: List<ReportItem>,
    onForceEnd: (String, String, Boolean) -> Unit,
    onResolveReport: (String, String, String) -> Unit
) {
    val activeLives = liveSessions.filter { it.status == "LIVE" }
    val openReports = reports.filter { it.status == "OPEN" }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Siaran Live Aktif (${activeLives.size})", style = MaterialTheme.typography.titleLarge, color = PureWhite)
        }

        if (activeLives.isEmpty()) {
            item {
                Surface(color = CarbonSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Tidak ada siaran live aktif saat ini.", color = MutedSilver, modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(activeLives, key = { it.id }) { s ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, CrimsonPrimary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text("@${s.hostUsername} • ${s.viewerCount} Penonton • ${s.category}", color = MutedSilver)
                            }
                            LiveModeBadge(mode = s.mode, lockPrice = s.lockPrice)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onForceEnd(s.id, s.hostId, false) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.StopCircle, contentDescription = null, tint = AmberPremium, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hentikan Paksa", color = AmberPremium)
                            }
                            Button(
                                onClick = { onForceEnd(s.id, s.hostId, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = RoseDanger, contentColor = ObsidianBlack),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hentikan & Blokir", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Laporan Penyalahgunaan (${openReports.size} terbuka)", style = MaterialTheme.typography.titleLarge, color = PureWhite)
        }

        if (reports.isEmpty()) {
            item {
                Surface(color = CarbonSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Belum ada laporan penyalahgunaan.", color = MutedSilver, modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(reports, key = { it.id }) { rep ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${rep.targetType}: ${rep.targetName}", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(rep.status, color = if (rep.status == "OPEN") RoseDanger else EmeraldFree, fontWeight = FontWeight.Bold)
                        }
                        Text("Pelapor: @${rep.reporterUsername} • Alasan: ${rep.reason}", color = AmberPremium)
                        if (rep.details.isNotBlank()) {
                            Text(rep.details, color = MutedSilver)
                        }
                        if (rep.status == "OPEN") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onResolveReport(rep.id, "RESOLVED", "Ditindaklanjuti Admin") },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldFree, contentColor = ObsidianBlack),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Tandai Selesai", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onResolveReport(rep.id, "DISMISSED", "Tidak ditemukan pelanggaran") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Abaikan", color = MutedSilver)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPremiumTab(
    settings: AdminSettings,
    plans: List<PremiumPlan>,
    requests: List<PaymentRequest>,
    onUpdateQris: (String) -> Unit,
    onSavePlan: (String, String, Long, Int, String, String, Boolean, Int) -> Unit,
    onVerifyRequest: (PaymentRequest, Boolean, String) -> Unit
) {
    val context = LocalContext.current
    val qrisPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            ImageUtils.uriToCompressedBase64(context, uri, maxDimension = 720, quality = 78, maxBytes = 250_000)
                ?.let(onUpdateQris)
        }
    }

    var editingPlan by remember { mutableStateOf<PremiumPlan?>(null) }
    var inspectingPayment by remember { mutableStateOf<PaymentRequest?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Official Admin QRIS Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, GoldPremium.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("QRIS Resmi Pembayaran Premium (Admin)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    if (settings.premiumQrisBase64.isNotBlank()) {
                        Base64OrPlaceholderImage(
                            base64Data = settings.premiumQrisBase64,
                            contentDescription = "QRIS Resmi Admin",
                            modifier = Modifier.size(180.dp).clip(RoundedCornerShape(12.dp)).background(PureWhite).padding(6.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Text("Belum ada QRIS Resmi Premium yang diunggah.", color = AmberPremium)
                    }
                    Button(
                        onClick = { qrisPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPremium, contentColor = ObsidianBlack),
                        modifier = Modifier.fillMaxWidth().testTag("admin_upload_premium_qris_button")
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (settings.premiumQrisBase64.isBlank()) "Upload QRIS Resmi Premium" else "Ganti QRIS Resmi Premium", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Premium Packages
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Paket & Harga Premium (${plans.size})", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                OutlinedButton(
                    onClick = {
                        editingPlan = PremiumPlan(
                            id = "plan_${System.currentTimeMillis() / 1000L}",
                            name = "Paket VIP Baru",
                            price = 49000L,
                            durationDays = 30,
                            description = "Badge VIP, bingkai eksklusif, & prioritas chat.",
                            badgeLabel = "PREMIUM",
                            active = true,
                            sortOrder = plans.size
                        )
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = GoldPremium, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah", color = GoldPremium)
                }
            }
        }

        items(plans, key = { it.id }) { plan ->
            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
                    .clickable { editingPlan = plan }
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${plan.name} (${plan.durationDays} hari)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text("${formatRupiah(plan.price)} • ${if (plan.active) "AKTIF" else "NONAKTIF"}", color = GoldPremium)
                    }
                    Text("Edit", color = CrimsonPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Incoming Premium Payments
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Pembayaran Upgrade Premium (${requests.size})", style = MaterialTheme.typography.titleLarge, color = PureWhite)
        }

        if (requests.isEmpty()) {
            item {
                Surface(color = CarbonSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Belum ada permintaan upgrade Premium.", color = MutedSilver, modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(requests, key = { it.id }) { req ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Base64OrPlaceholderImage(
                            base64Data = req.proofImageBase64,
                            contentDescription = "Bukti Premium",
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { inspectingPayment = req },
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("@${req.username} • ${req.planName}", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("${formatRupiah(req.amount)} (${req.durationDays} hr) • ${req.status}", color = when (req.status) {
                                "APPROVED" -> EmeraldFree
                                "REJECTED" -> RoseDanger
                                else -> AmberPremium
                            })
                        }
                        if (req.status == "PENDING") {
                            Button(
                                onClick = { inspectingPayment = req },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPremium, contentColor = ObsidianBlack)
                            ) {
                                Text("Periksa", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    editingPlan?.let { plan ->
        var name by remember(plan) { mutableStateOf(plan.name) }
        var priceText by remember(plan) { mutableStateOf(plan.price.toString()) }
        var daysText by remember(plan) { mutableStateOf(plan.durationDays.toString()) }
        var desc by remember(plan) { mutableStateOf(plan.description) }
        var badge by remember(plan) { mutableStateOf(plan.badgeLabel) }
        var active by remember(plan) { mutableStateOf(plan.active) }

        AlertDialog(
            onDismissRequest = { editingPlan = null },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            title = { Text("Atur Paket Premium") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Paket") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter { c -> c.isDigit() } }, label = { Text("Harga (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite))
                        OutlinedTextField(value = daysText, onValueChange = { daysText = it.filter { c -> c.isDigit() } }, label = { Text("Hari") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite))
                    }
                    OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Label Badge") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite))
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Deskripsi") }, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Paket Aktif", color = PureWhite)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePlan(
                            plan.id,
                            name.ifBlank { "Premium" },
                            (priceText.toLongOrNull() ?: 49000L).coerceAtLeast(1000L),
                            (daysText.toIntOrNull() ?: 30).coerceIn(1, 3650),
                            desc,
                            badge.ifBlank { "PREMIUM" },
                            active,
                            plan.sortOrder
                        )
                        editingPlan = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPremium, contentColor = ObsidianBlack)
                ) {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPlan = null }) { Text("Batal", color = MutedSilver) }
            }
        )
    }

    inspectingPayment?.let { req ->
        AlertDialog(
            onDismissRequest = { inspectingPayment = null; rejectReason = "" },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            title = { Text("Verifikasi Bukti Premium") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("@${req.username} • ${req.planName}", color = PureWhite, fontWeight = FontWeight.Bold)
                    Text("Nominal: ${formatRupiah(req.amount)} (${req.durationDays} hari)", color = GoldPremium)
                    if (req.senderNote.isNotBlank()) Text("Catatan: ${req.senderNote}", color = MutedSilver)
                    Base64OrPlaceholderImage(
                        base64Data = req.proofImageBase64,
                        contentDescription = "Bukti transfer Premium",
                        modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                    if (req.status == "PENDING") {
                        OutlinedTextField(
                            value = rejectReason,
                            onValueChange = { rejectReason = it },
                            label = { Text("Alasan penolakan (opsional)") },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                        )
                    }
                }
            },
            confirmButton = {
                if (req.status == "PENDING") {
                    Button(
                        onClick = {
                            onVerifyRequest(req, true, "")
                            inspectingPayment = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldFree, contentColor = ObsidianBlack)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Aktifkan Premium", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                Row {
                    if (req.status == "PENDING") {
                        TextButton(onClick = {
                            onVerifyRequest(req, false, rejectReason.ifBlank { "Bukti pembayaran belum valid" })
                            inspectingPayment = null
                            rejectReason = ""
                        }) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tolak", color = RoseDanger)
                        }
                    }
                    TextButton(onClick = { inspectingPayment = null; rejectReason = "" }) {
                        Text("Tutup", color = MutedSilver)
                    }
                }
            }
        )
    }
}
