package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.HostQris
import com.example.data.model.LiveSession
import com.example.data.model.PaymentRequest
import com.example.data.util.ImageUtils
import com.example.ui.components.Base64OrPlaceholderImage
import com.example.ui.components.LiveModeBadge
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.AmberPremium
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldFree
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.SubtleBorder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HostDashboardScreen(
    hostQris: HostQris?,
    myLiveHistory: List<LiveSession>,
    incomingPayments: List<PaymentRequest>,
    onSaveHostQris: (String, String, String, Long, Int) -> Unit,
    onStartLive: (
        title: String,
        category: String,
        mode: String,
        freeDurationMinutes: Int,
        lockPrice: Long,
        lockDurationMinutes: Int,
        qrisImageBase64: String,
        qrisPaymentInfo: String,
        privateSession: Boolean
    ) -> Unit,
    onResumeActiveLive: (LiveSession) -> Unit,
    onVerifyPayment: (PaymentRequest, Boolean, String) -> Unit
) {
    val context = LocalContext.current

    var liveTitle by remember { mutableStateOf("") }
    var liveCategory by remember { mutableStateOf("Obrolan") }
    var selectedMode by remember { mutableStateOf("FREE") }
    var freeMinutes by remember { mutableIntStateOf(30) }
    var privateSession by remember { mutableStateOf(false) }

    var lockPriceText by remember { mutableStateOf((hostQris?.defaultPrice ?: 15000L).toString()) }
    var lockDurationText by remember { mutableStateOf((hostQris?.defaultDurationMinutes ?: 60).toString()) }

    // QRIS Editor state
    var showQrisEditor by remember { mutableStateOf(false) }
    var qrisMerchant by remember(hostQris) { mutableStateOf(hostQris?.merchantName ?: "") }
    var qrisNote by remember(hostQris) { mutableStateOf(hostQris?.paymentNote ?: "Scan QRIS lalu unggah bukti transfer") }
    var qrisImageBase64 by remember(hostQris) { mutableStateOf(hostQris?.qrisImageBase64 ?: "") }
    var qrisDefaultPriceText by remember(hostQris) { mutableStateOf((hostQris?.defaultPrice ?: 15000L).toString()) }
    var qrisDefaultDurText by remember(hostQris) { mutableStateOf((hostQris?.defaultDurationMinutes ?: 60).toString()) }

    var inspectingRequest by remember { mutableStateOf<PaymentRequest?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    LaunchedEffect(hostQris) {
        if (hostQris != null) {
            if (lockPriceText == "15000" && hostQris.defaultPrice > 0L) lockPriceText = hostQris.defaultPrice.toString()
            if (lockDurationText == "60" && hostQris.defaultDurationMinutes > 0) lockDurationText = hostQris.defaultDurationMinutes.toString()
        }
    }

    val qrisPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = ImageUtils.uriToCompressedBase64(context, uri, maxDimension = 720, quality = 78, maxBytes = 250_000)
            if (encoded != null) {
                qrisImageBase64 = encoded
            }
        }
    }

    val activeHostSession = myLiveHistory.firstOrNull { it.status == "LIVE" }
    val pendingPayments = incomingPayments.filter { it.status == "PENDING" }
    val totalViewersAllLives = myLiveHistory.sumOf { it.viewerCount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "STUDIO & DASHBOARD HOST",
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Kelola siaran FREE/LOCK, QRIS pribadi, verifikasi bukti transfer, & statistik penonton.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )
        }

        // Resume active live banner if host already has a LIVE session
        if (activeHostSession != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CrimsonPrimary.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, CrimsonPrimary, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anda Sedang LIVE Sekarang!", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("${activeHostSession.title} • ${activeHostSession.viewerCount} Penonton", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        }
                        Button(
                            onClick = { onResumeActiveLive(activeHostSession) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite)
                        ) {
                            Text("Buka Studio")
                        }
                    }
                }
            }
        }

        // Host Stats Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HostStatTile(
                    icon = Icons.Default.History,
                    label = "Total Siaran",
                    value = myLiveHistory.size.toString(),
                    modifier = Modifier.weight(1f)
                )
                HostStatTile(
                    icon = Icons.Default.Analytics,
                    label = "Total Penonton",
                    value = totalViewersAllLives.toString(),
                    modifier = Modifier.weight(1f)
                )
                HostStatTile(
                    icon = Icons.Default.Payments,
                    label = "Perlu Verifikasi",
                    value = pendingPayments.size.toString(),
                    highlight = pendingPayments.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Start Live Configurator Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SubtleBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Siapkan Siaran Baru", style = MaterialTheme.typography.titleLarge, color = PureWhite)

                    OutlinedTextField(
                        value = liveTitle,
                        onValueChange = { liveTitle = it },
                        label = { Text("Judul Live Streaming") },
                        placeholder = { Text("Contoh: Ngobrol Santai & Akustik Malam") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CrimsonPrimary,
                            unfocusedBorderColor = SubtleBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_title_input")
                    )

                    Text("Kategori", style = MaterialTheme.typography.labelLarge, color = MutedSilver)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Obrolan", "Musik", "Gaming", "Edukasi", "Lifestyle").forEach { cat ->
                            FilterChip(
                                selected = liveCategory == cat,
                                onClick = { liveCategory = cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonPrimary,
                                    selectedLabelColor = PureWhite,
                                    containerColor = CarbonSurface,
                                    labelColor = MutedSilver
                                )
                            )
                        }
                    }

                    Text("Mode Siaran", style = MaterialTheme.typography.labelLarge, color = MutedSilver)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ModeSelectorCard(
                            title = "MODE FREE",
                            subtitle = "Gratis & atur durasi",
                            icon = Icons.Default.LockOpen,
                            selected = selectedMode == "FREE",
                            accent = EmeraldFree,
                            onClick = { selectedMode = "FREE" },
                            modifier = Modifier.weight(1f).testTag("mode_free_button")
                        )
                        ModeSelectorCard(
                            title = "MODE LOCK",
                            subtitle = "Kunci via QRIS Host",
                            icon = Icons.Default.Lock,
                            selected = selectedMode == "LOCK",
                            accent = AmberPremium,
                            onClick = { selectedMode = "LOCK" },
                            modifier = Modifier.weight(1f).testTag("mode_lock_button")
                        )
                    }

                    if (selectedMode == "FREE") {
                        Text("Durasi Gratis", style = MaterialTheme.typography.labelLarge, color = MutedSilver)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 30, 60, 0).forEach { mins ->
                                FilterChip(
                                    selected = freeMinutes == mins,
                                    onClick = { freeMinutes = mins },
                                    label = { Text(if (mins == 0) "Tanpa Batas" else "$mins mnt") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldFree,
                                        selectedLabelColor = ObsidianBlack,
                                        containerColor = CarbonSurface,
                                        labelColor = PureWhite
                                    )
                                )
                            }
                        }
                    } else {
                        // LOCK mode settings
                        if (hostQris == null || hostQris.qrisImageBase64.isBlank()) {
                            Surface(
                                color = AmberPremium.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = AmberPremium)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Mode LOCK wajib mengunggah gambar QRIS pribadi Anda terlebih dahulu di bawah.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PureWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { showQrisEditor = true }) {
                                        Text("Upload", color = AmberPremium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = lockPriceText,
                                onValueChange = { lockPriceText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Harga Akses (Rp)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("lock_price_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AmberPremium,
                                    unfocusedBorderColor = SubtleBorder,
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite
                                )
                            )
                            OutlinedTextField(
                                value = lockDurationText,
                                onValueChange = { lockDurationText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Durasi (Menit)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("lock_duration_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AmberPremium,
                                    unfocusedBorderColor = SubtleBorder,
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite
                                )
                            )
                        }
                    }

                    // Privacy toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Privasi Live (Khusus Pengikut)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("Jika aktif, hanya pengikut yang melihat live di beranda", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        }
                        Switch(
                            checked = privateSession,
                            onCheckedChange = { privateSession = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = CrimsonPrimary)
                        )
                    }

                    Button(
                        onClick = {
                            val titleToUse = liveTitle.trim().ifBlank { "Live Seru @${myLiveHistory.firstOrNull()?.hostUsername ?: "host"}" }
                            val price = lockPriceText.toLongOrNull() ?: 15000L
                            val dur = (lockDurationText.toIntOrNull() ?: 60).coerceIn(1, 1440)
                            onStartLive(
                                titleToUse,
                                liveCategory,
                                selectedMode,
                                freeMinutes,
                                price,
                                dur,
                                hostQris?.qrisImageBase64 ?: "",
                                hostQris?.paymentNote ?: "Scan QRIS Host dan unggah bukti transfer",
                                privateSession
                            )
                        },
                        enabled = selectedMode == "FREE" || (hostQris?.qrisImageBase64?.isNotBlank() == true),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_live_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite)
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("MULAI LIVE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Personal Host QRIS Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SubtleBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = AmberPremium)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("QRIS Pribadi Host", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        }
                        OutlinedButton(
                            onClick = { showQrisEditor = true },
                            modifier = Modifier.testTag("edit_host_qris_button")
                        ) {
                            Text(if (hostQris == null) "Upload QRIS" else "Edit QRIS", color = PureWhite)
                        }
                    }

                    if (hostQris != null && hostQris.qrisImageBase64.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Base64OrPlaceholderImage(
                                base64Data = hostQris.qrisImageBase64,
                                contentDescription = "QRIS Host",
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(PureWhite),
                                contentScale = ContentScale.Fit
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(hostQris.merchantName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text("Default: ${formatRupiah(hostQris.defaultPrice)} / ${hostQris.defaultDurationMinutes} mnt", style = MaterialTheme.typography.bodyMedium, color = EmeraldFree)
                                Text(hostQris.paymentNote, style = MaterialTheme.typography.bodyMedium, color = MutedSilver, maxLines = 2)
                            }
                        }
                    } else {
                        Text(
                            text = "Belum ada QRIS Host. Unggah gambar QRIS pribadi Anda untuk menerima pembayaran akses Live LOCK langsung tanpa perantara.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                }
            }
        }

        // Incoming Payment Requests Verification
        item {
            Text(
                text = "Permintaan Pembayaran Live LOCK (${incomingPayments.size})",
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
        }

        if (incomingPayments.isEmpty()) {
            item {
                Surface(color = CarbonSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Belum ada bukti pembayaran masuk dari penonton.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(incomingPayments, key = { it.id }) { req ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Base64OrPlaceholderImage(
                            base64Data = req.proofImageBase64,
                            contentDescription = "Bukti transfer ${req.username}",
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { inspectingRequest = req },
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("@${req.username} • ${formatRupiah(req.amount)}", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("${req.planName} • Status: ${req.status}", style = MaterialTheme.typography.bodyMedium, color = when (req.status) {
                                "APPROVED" -> EmeraldFree
                                "REJECTED" -> RoseDanger
                                else -> AmberPremium
                            })
                            if (req.senderNote.isNotBlank()) {
                                Text("Catatan: ${req.senderNote}", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                            }
                        }
                        if (req.status == "PENDING") {
                            Button(
                                onClick = { inspectingRequest = req },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Periksa")
                            }
                        }
                    }
                }
            }
        }

        // Live History
        item {
            Text(
                text = "Riwayat Live Host",
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(myLiveHistory.take(10), key = { it.id }) { item ->
            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onResumeActiveLive(item) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text(
                            text = "${item.status} • ${item.viewerCount} Penonton • ${formatTimeShort((item.createdAt?.seconds ?: 0L) * 1000L)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                    LiveModeBadge(mode = item.mode, lockPrice = item.lockPrice)
                }
            }
        }
    }

    // QRIS Editor Dialog
    if (showQrisEditor) {
        AlertDialog(
            onDismissRequest = { showQrisEditor = false },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            title = { Text("Kelola QRIS Pribadi Host") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { qrisPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = CrimsonPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (qrisImageBase64.isBlank()) "Pilih Gambar QRIS dari Galeri" else "Ganti Gambar QRIS", color = PureWhite)
                    }
                    if (qrisImageBase64.isNotBlank()) {
                        Base64OrPlaceholderImage(
                            base64Data = qrisImageBase64,
                            contentDescription = "Preview QRIS",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PureWhite),
                            contentScale = ContentScale.Fit
                        )
                    }
                    OutlinedTextField(
                        value = qrisMerchant,
                        onValueChange = { qrisMerchant = it },
                        label = { Text("Nama Merchant / Pemilik QRIS") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = qrisNote,
                        onValueChange = { qrisNote = it },
                        label = { Text("Info Pembayaran untuk Penonton") },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qrisDefaultPriceText,
                            onValueChange = { qrisDefaultPriceText = it.filter { c -> c.isDigit() } },
                            label = { Text("Harga Default") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                        )
                        OutlinedTextField(
                            value = qrisDefaultDurText,
                            onValueChange = { qrisDefaultDurText = it.filter { c -> c.isDigit() } },
                            label = { Text("Durasi (Mnt)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveHostQris(
                            qrisImageBase64,
                            qrisMerchant.ifBlank { "Host Lasak Chat" },
                            qrisNote,
                            qrisDefaultPriceText.toLongOrNull() ?: 15000L,
                            (qrisDefaultDurText.toIntOrNull() ?: 60).coerceIn(1, 1440)
                        )
                        showQrisEditor = false
                    },
                    enabled = qrisImageBase64.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite)
                ) {
                    Text("Simpan QRIS")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQrisEditor = false }) { Text("Batal", color = MutedSilver) }
            }
        )
    }

    // Inspect Payment Proof Dialog
    inspectingRequest?.let { req ->
        AlertDialog(
            onDismissRequest = { inspectingRequest = null; rejectReason = "" },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            title = { Text("Verifikasi Bukti Pembayaran") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Dari: @${req.username} (${req.userDisplayName})", color = PureWhite)
                    Text("Nominal: ${formatRupiah(req.amount)} • Durasi: ${req.durationMinutes} menit", color = EmeraldFree, fontWeight = FontWeight.Bold)
                    if (req.senderNote.isNotBlank()) {
                        Text("Catatan pengirim: ${req.senderNote}", color = MutedSilver)
                    }
                    Base64OrPlaceholderImage(
                        base64Data = req.proofImageBase64,
                        contentDescription = "Bukti transfer",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                    if (req.status == "PENDING") {
                        OutlinedTextField(
                            value = rejectReason,
                            onValueChange = { rejectReason = it },
                            label = { Text("Alasan penolakan (jika ditolak)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                        )
                    }
                }
            },
            confirmButton = {
                if (req.status == "PENDING") {
                    Button(
                        onClick = {
                            onVerifyPayment(req, true, "")
                            inspectingRequest = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldFree, contentColor = ObsidianBlack)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Setujui Akses", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                Row {
                    if (req.status == "PENDING") {
                        TextButton(
                            onClick = {
                                onVerifyPayment(req, false, rejectReason.ifBlank { "Bukti pembayaran belum valid" })
                                inspectingRequest = null
                                rejectReason = ""
                            }
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tolak", color = RoseDanger)
                        }
                    }
                    TextButton(onClick = { inspectingRequest = null; rejectReason = "" }) {
                        Text("Tutup", color = MutedSilver)
                    }
                }
            }
        )
    }
}

@Composable
private fun HostStatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (highlight) CrimsonPrimary.copy(alpha = 0.16f) else GraphiteCard,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, if (highlight) CrimsonPrimary else SubtleBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = if (highlight) CrimsonPrimary else MutedSilver, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MutedSilver)
        }
    }
}

@Composable
private fun ModeSelectorCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.16f) else CarbonSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .border(1.5.dp, if (selected) accent else SubtleBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = if (selected) accent else MutedSilver, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, color = PureWhite, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MutedSilver)
        }
    }
}
