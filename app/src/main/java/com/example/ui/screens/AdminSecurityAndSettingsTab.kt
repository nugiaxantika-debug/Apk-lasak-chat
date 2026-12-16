package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminSettings
import com.example.data.model.AppealItem
import com.example.data.model.AuditLog
import com.example.data.model.DeviceRestriction
import com.example.data.model.UserDevice
import com.example.ui.auth.appealStatusLabel
import com.example.ui.components.Base64OrPlaceholderImage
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

@Composable
fun AdminSecurityTab(
    devices: List<UserDevice>,
    restrictions: List<DeviceRestriction>,
    onLiftRestriction: (String) -> Unit
) {
    val activeRestrictions = restrictions.filter { it.status == "RESTRICTED" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Perangkat Diblokir (${activeRestrictions.size})",
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
            Text(
                text = "Deteksi otomatis saat perangkat melebihi batas maksimal akun.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )
        }

        if (activeRestrictions.isEmpty()) {
            item {
                Surface(color = CarbonSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Tidak ada perangkat yang sedang diblokir.",
                        color = MutedSilver,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(activeRestrictions, key = { it.id }) { rest ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RoseDanger.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PhonelinkLock, contentDescription = null, tint = RoseDanger)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Device: ${rest.deviceFingerprint.take(18)}...",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                modifier = Modifier.weight(1f)
                            )
                            Text("RESTRICTED", style = MaterialTheme.typography.labelMedium, color = RoseDanger, fontWeight = FontWeight.Bold)
                        }
                        Text(rest.reason, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        Text(
                            text = "Jumlah Akun Terdeteksi: ${rest.accountCountAtTrigger} • Trigger UID: ${rest.triggeredByUid.take(12)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                        Button(
                            onClick = { onLiftRestriction(rest.deviceFingerprint) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldFree, contentColor = ObsidianBlack),
                            modifier = Modifier.fillMaxWidth().testTag("lift_device_${rest.deviceFingerprint}")
                        ) {
                            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buka Blokir Perangkat", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Semua Perangkat Terdeteksi (${devices.size})",
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
        }

        items(devices, key = { it.id }) { dev ->
            Surface(
                color = CarbonSurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = if (dev.restricted) RoseDanger else EmeraldFree,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${dev.modelName.ifBlank { "Perangkat" }} (Android ${dev.osVersion})",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Text(
                            text = "FP: ${dev.deviceFingerprint.take(16)}... • Akun: ${dev.accountCount}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                        if (dev.restricted) {
                            Text("STATUS: DIBLOKIR", style = MaterialTheme.typography.labelMedium, color = RoseDanger, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (dev.restricted) {
                        OutlinedButton(onClick = { onLiftRestriction(dev.deviceFingerprint) }) {
                            Text("Buka", color = EmeraldFree)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminAppealsTab(
    appeals: List<AppealItem>,
    onProcessAppeal: (AppealItem, String, String) -> Unit
) {
    var inspectingAppeal by remember { mutableStateOf<AppealItem?>(null) }
    var adminNote by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Permohonan Banding & Pemulihan (${appeals.size})",
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
            Text(
                text = "Menyetujui banding otomatis mengaktifkan kembali akun & membuka blokir perangkat terkait.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )
        }

        if (appeals.isEmpty()) {
            item {
                Surface(color = CarbonSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Belum ada permohonan banding masuk.", color = MutedSilver, modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(appeals, key = { it.id }) { appeal ->
                val badgeColor = when (appeal.status) {
                    "APPROVED" -> EmeraldFree
                    "REJECTED" -> RoseDanger
                    else -> AmberPremium
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(appeal.ticketNumber, style = MaterialTheme.typography.labelLarge, color = PureWhite, fontWeight = FontWeight.Bold)
                            Text(appealStatusLabel(appeal.status), style = MaterialTheme.typography.labelMedium, color = badgeColor, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "@${appeal.usernameInput} • ID: ${appeal.accountIdInput} (${appeal.appealType})",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Text(appeal.reason, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        Text(
                            text = "Device FP: ${appeal.deviceFingerprint.take(18)}...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                        if (appeal.adminNote.isNotBlank()) {
                            Text("Catatan Admin: ${appeal.adminNote}", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                        }
                        Button(
                            onClick = {
                                adminNote = appeal.adminNote
                                inspectingAppeal = appeal
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (appeal.status == "PENDING" || appeal.status == "REVIEWING") "Periksa & Putuskan Banding" else "Lihat Detail")
                        }
                    }
                }
            }
        }
    }

    inspectingAppeal?.let { appeal ->
        AlertDialog(
            onDismissRequest = { inspectingAppeal = null },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            title = { Text("Banding ${appeal.ticketNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Akun: @${appeal.usernameInput} (${appeal.accountIdInput})", color = PureWhite)
                    Text("Jenis: ${appeal.appealType}", color = AmberPremium)
                    Text("Alasan:\n${appeal.reason}", color = MutedSilver)
                    if (appeal.evidenceImageBase64.isNotBlank()) {
                        Base64OrPlaceholderImage(
                            base64Data = appeal.evidenceImageBase64,
                            contentDescription = "Lampiran bukti banding",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Fit
                        )
                    }
                    OutlinedTextField(
                        value = adminNote,
                        onValueChange = { adminNote = it },
                        label = { Text("Catatan Keputusan Admin") },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onProcessAppeal(appeal, "APPROVED", adminNote.ifBlank { "Banding disetujui oleh Admin" })
                        inspectingAppeal = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldFree, contentColor = ObsidianBlack)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Setujui & Pulihkan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            onProcessAppeal(appeal, "REJECTED", adminNote.ifBlank { "Bukti belum mencukupi" })
                            inspectingAppeal = null
                        }
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tolak", color = RoseDanger)
                    }
                    TextButton(onClick = { inspectingAppeal = null }) {
                        Text("Tutup", color = MutedSilver)
                    }
                }
            }
        )
    }
}

@Composable
fun AdminSettingsAndAuditTab(
    settings: AdminSettings,
    auditLogs: List<AuditLog>,
    onSaveSettings: (AdminSettings) -> Unit
) {
    var appName by remember(settings.appName) { mutableStateOf(settings.appName) }
    var bannerTitle by remember(settings.bannerTitle) { mutableStateOf(settings.bannerTitle) }
    var announcement by remember(settings.announcement) { mutableStateOf(settings.announcement) }
    var policyText by remember(settings.policyText) { mutableStateOf(settings.policyText) }
    var qrisNote by remember(settings.premiumQrisNote) { mutableStateOf(settings.premiumQrisNote) }
    var maxAccText by remember(settings.maxAccountsPerDevice) { mutableStateOf(settings.maxAccountsPerDevice.toString()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pengaturan Global Aplikasi", style = MaterialTheme.typography.titleLarge, color = PureWhite)

                    OutlinedTextField(
                        value = appName,
                        onValueChange = { appName = it },
                        label = { Text("Nama Aplikasi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = bannerTitle,
                        onValueChange = { bannerTitle = it },
                        label = { Text("Judul Banner Beranda") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = announcement,
                        onValueChange = { announcement = it },
                        label = { Text("Pengumuman Aplikasi") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = maxAccText,
                        onValueChange = { maxAccText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Batas Maksimal Akun per Perangkat") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = qrisNote,
                        onValueChange = { qrisNote = it },
                        label = { Text("Catatan Pembayaran QRIS Premium") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = policyText,
                        onValueChange = { policyText = it },
                        label = { Text("Teks Kebijakan & Moderasi Aplikasi") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )

                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    appName = appName.ifBlank { "LASAK CHAT" },
                                    bannerTitle = bannerTitle,
                                    announcement = announcement,
                                    policyText = policyText,
                                    premiumQrisNote = qrisNote,
                                    maxAccountsPerDevice = (maxAccText.toIntOrNull() ?: 4).coerceIn(1, 20)
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_settings_button")
                    ) {
                        Text("Simpan Pengaturan Aplikasi", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Audit Log Tindakan Admin (${auditLogs.size})",
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
            Text(
                text = "Catatan kronologis permanen (immutable) untuk setiap aksi administrator.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )
        }

        if (auditLogs.isEmpty()) {
            item {
                Surface(color = CarbonSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Belum ada audit log.", color = MutedSilver, modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(auditLogs, key = { it.id }) { log ->
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.action, style = MaterialTheme.typography.labelLarge, color = CrimsonPrimary, fontWeight = FontWeight.Bold)
                            Text(
                                text = formatTimeShort((log.createdAt?.seconds ?: 0L) * 1000L),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                        }
                        Text(
                            text = "${log.targetType}: ${log.targetId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite
                        )
                        if (log.details.isNotBlank()) {
                            Text(log.details, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        }
                    }
                }
            }
        }
    }
}
