package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminSettings
import com.example.data.model.AppealItem
import com.example.data.model.UserProfile
import com.example.data.util.ImageUtils
import com.example.ui.auth.appealStatusLabel
import com.example.ui.components.Base64OrPlaceholderImage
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpCenterScreen(
    profile: UserProfile?,
    adminSettings: AdminSettings,
    myAppeals: List<AppealItem>,
    onSubmitAppeal: (
        accountIdInput: String,
        usernameInput: String,
        reason: String,
        evidenceBase64: String,
        appealType: String,
        onSuccessTicket: (String) -> Unit
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var appealType by remember { mutableStateOf("BAN_APPEAL") }
    var accountId by remember(profile) { mutableStateOf(profile?.uniqueId ?: "") }
    var username by remember(profile) { mutableStateOf(profile?.username ?: "") }
    var reason by remember { mutableStateOf("") }
    var evidenceBase64 by remember { mutableStateOf("") }
    var createdTicket by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            ImageUtils.uriToCompressedBase64(context, uri, maxDimension = 720, quality = 72, maxBytes = 240_000)
                ?.let { evidenceBase64 = it }
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("PUSAT BANTUAN", color = PureWhite, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = PureWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBlack)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Formulir Banding & Pemulihan Akun", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                        Text(
                            "Ajukan banding jika akun atau perangkat Anda diblokir karena kesalahan deteksi, atau minta pemulihan akun.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = appealType == "BAN_APPEAL",
                                onClick = { appealType = "BAN_APPEAL" },
                                label = { Text("Banding Pemblokiran") }
                            )
                            FilterChip(
                                selected = appealType == "ACCOUNT_RECOVERY",
                                onClick = { appealType = "ACCOUNT_RECOVERY" },
                                label = { Text("Pemulihan Akun") }
                            )
                        }

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("appeal_username_input"),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                        )
                        OutlinedTextField(
                            value = accountId,
                            onValueChange = { accountId = it },
                            label = { Text("ID Akun (Contoh: LSC-XXXX)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("appeal_id_input"),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                        )
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("Jelaskan alasan banding / kendala Anda") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("appeal_reason_input"),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                        )

                        OutlinedButton(
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = CrimsonPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (evidenceBase64.isBlank()) "Lampirkan Bukti Pendukung (Opsional)" else "Lampiran Dipilih ✓", color = PureWhite)
                        }

                        if (evidenceBase64.isNotBlank()) {
                            Base64OrPlaceholderImage(
                                base64Data = evidenceBase64,
                                contentDescription = "Bukti banding",
                                modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }

                        Button(
                            onClick = {
                                onSubmitAppeal(accountId, username, reason, evidenceBase64, appealType) { ticket ->
                                    createdTicket = ticket
                                    reason = ""
                                    evidenceBase64 = ""
                                }
                            },
                            enabled = accountId.isNotBlank() && username.isNotBlank() && reason.trim().length >= 5,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_appeal_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Kirim Permohonan Banding", fontWeight = FontWeight.Bold)
                        }

                        createdTicket?.let { ticket ->
                            Surface(
                                color = EmeraldFree.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, EmeraldFree, RoundedCornerShape(12.dp))
                            ) {
                                Text(
                                    text = "Permohonan terkirim! Nomor Tiket Anda: $ticket",
                                    color = EmeraldFree,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Status Permohonan Banding Anda", style = MaterialTheme.typography.titleLarge, color = PureWhite)
            }

            if (myAppeals.isEmpty()) {
                item {
                    Surface(color = CarbonSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("Belum ada tiket banding yang diajukan.", color = MutedSilver, modifier = Modifier.padding(16.dp))
                    }
                }
            } else {
                items(myAppeals, key = { it.id }) { appeal ->
                    val color = when (appeal.status) {
                        "APPROVED" -> EmeraldFree
                        "REJECTED" -> RoseDanger
                        else -> AmberPremium
                    }
                    Surface(
                        color = GraphiteCard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(appeal.ticketNumber, style = MaterialTheme.typography.labelSmall, color = PureWhite, fontWeight = FontWeight.Bold)
                                Text(appealStatusLabel(appeal.status), style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.Bold)
                            }
                            Text(appeal.reason, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                            if (appeal.adminNote.isNotBlank()) {
                                Text("Catatan Admin: ${appeal.adminNote}", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Kebijakan Aplikasi", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text(adminSettings.policyText, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                    }
                }
            }
        }
    }
}
