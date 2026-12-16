package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdminSettings
import com.example.data.model.PaymentRequest
import com.example.data.model.PremiumPlan
import com.example.data.model.UserProfile
import com.example.data.util.ImageUtils
import com.example.ui.components.Base64OrPlaceholderImage
import com.example.ui.components.PremiumBadgeChip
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumScreen(
    profile: UserProfile,
    adminSettings: AdminSettings,
    plans: List<PremiumPlan>,
    myPayments: List<PaymentRequest>,
    onSubmitPremiumPayment: (PremiumPlan, String, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var selectedPlan by remember(plans) { mutableStateOf(plans.firstOrNull()) }
    var proofBase64 by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            ImageUtils.uriToCompressedBase64(context, uri, maxDimension = 720, quality = 75, maxBytes = 240_000)
                ?.let { proofBase64 = it }
        }
    }

    val latestPremiumReq = myPayments.firstOrNull { it.type == "PREMIUM" }

    Scaffold(
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Upgrade Akun Premium", color = PureWhite) },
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_premium_banner_1797390533923),
                        contentDescription = "Premium VIP",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianBlack.copy(alpha = 0.52f))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        PremiumBadgeChip("LASAK CHAT PREMIUM")
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (profile.premiumActive) "Akun Anda Sudah Premium!" else "Tampil Eksklusif & Prioritas di Live Chat",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (plans.isEmpty()) {
                item {
                    Surface(color = GraphiteCard, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Paket Premium sedang disiapkan oleh Administrator. Silakan cek kembali sebentar lagi.",
                            color = MutedSilver,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                item {
                    Text("1. Pilih Paket Premium", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
                items(plans, key = { it.id }) { plan ->
                    val selected = selectedPlan?.id == plan.id
                    Card(
                        colors = CardDefaults.cardColors(containerColor = if (selected) CrimsonPrimary.copy(alpha = 0.16f) else GraphiteCard),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, if (selected) GoldPremium else SubtleBorder, RoundedCornerShape(16.dp))
                            .clickable { selectedPlan = plan }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = GoldPremium, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.name, style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                                Text("${plan.durationDays} Hari • ${plan.description}", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                            }
                            Text(
                                text = formatRupiah(plan.price),
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldPremium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Admin Official QRIS
            item {
                Text("2. Scan QRIS Resmi Admin LASAK CHAT", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (adminSettings.premiumQrisBase64.isNotBlank()) {
                            Base64OrPlaceholderImage(
                                base64Data = adminSettings.premiumQrisBase64,
                                contentDescription = "QRIS Resmi Premium Admin",
                                modifier = Modifier
                                    .size(210.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(PureWhite)
                                    .padding(6.dp),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Surface(color = CarbonSurface, shape = RoundedCornerShape(12.dp)) {
                                Text(
                                    text = "QRIS Resmi Premium belum diunggah oleh Admin.",
                                    color = AmberPremium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        Text(adminSettings.premiumQrisNote, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                    }
                }
            }

            // Payment proof upload & status
            item {
                Text("3. Unggah Bukti Transfer", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(modifier = Modifier.height(8.dp))

                if (latestPremiumReq != null) {
                    val statusColor = when (latestPremiumReq.status) {
                        "APPROVED" -> EmeraldFree
                        "REJECTED" -> RoseDanger
                        else -> AmberPremium
                    }
                    Surface(
                        color = statusColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = statusColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Pengajuan terakhir (${latestPremiumReq.planName}): ${latestPremiumReq.status}" +
                                    if (latestPremiumReq.rejectionReason.isNotBlank()) " — ${latestPremiumReq.rejectionReason}" else "",
                                color = PureWhite,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("premium_upload_proof_button")
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, tint = GoldPremium)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (proofBase64.isBlank()) "Pilih Gambar Bukti Transfer" else "Ganti Gambar Bukti Transfer", color = PureWhite)
                }

                if (proofBase64.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Base64OrPlaceholderImage(
                        base64Data = proofBase64,
                        contentDescription = "Preview bukti Premium",
                        modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan transfer (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                )
                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        selectedPlan?.let { plan ->
                            onSubmitPremiumPayment(plan, proofBase64, note)
                            proofBase64 = ""
                            note = ""
                        }
                    },
                    enabled = selectedPlan != null && proofBase64.isNotBlank() && adminSettings.premiumQrisBase64.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("premium_submit_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPremium, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Kirim Bukti Pembayaran ke Admin", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
