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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminSettings
import com.example.data.model.PremiumSubscription
import com.example.data.model.UserDevice
import com.example.data.model.UserPrivateSecurity
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.util.DeviceSecurityHelper
import com.example.data.util.ImageUtils
import com.example.ui.components.PremiumBadgeChip
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatTimeShort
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    privateSecurity: UserPrivateSecurity?,
    userRole: UserRole?,
    device: UserDevice?,
    adminSettings: AdminSettings,
    subscription: PremiumSubscription?,
    isVerifiedAdminEmail: Boolean,
    deviceFingerprint: String,
    onUpdateProfile: (String, String, String, String?, String?, String?) -> Unit,
    onUpdateRecoveryNote: (String) -> Unit,
    onOpenPremium: () -> Unit,
    onOpenHelpCenter: () -> Unit,
    onOpenSecretAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var secretTapCount by remember { mutableIntStateOf(0) }

    val isBackendVerifiedAdmin = isVerifiedAdminEmail &&
        privateSecurity?.email == DeviceSecurityHelper.ADMIN_EMAIL &&
        userRole?.role == "ADMIN"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card (Exclusive styling when Premium is active)
        item {
            val borderBrush = if (profile.premiumActive) {
                Brush.linearGradient(listOf(GoldPremium, CrimsonPrimary, GoldPremium))
            } else {
                Brush.linearGradient(listOf(SubtleBorder, SubtleBorder))
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(if (profile.premiumActive) 2.dp else 1.dp, borderBrush, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    UserAvatar(
                        photoUrlOrBase64 = profile.photoUrl,
                        contentDescription = profile.displayName,
                        size = 84.dp,
                        premiumActive = profile.premiumActive,
                        accentKey = profile.profileAccent
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(profile.displayName, style = MaterialTheme.typography.headlineSmall, color = PureWhite)
                        if (profile.premiumActive) {
                            PremiumBadgeChip(profile.customBadge.ifBlank { "PREMIUM" })
                        }
                    }
                    Text("@${profile.username}", style = MaterialTheme.typography.bodyLarge, color = MutedSilver)
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.border(1.dp, SubtleBorder, RoundedCornerShape(8.dp))
                    ) {
                        Text(
                            text = "ID Unik: ${profile.uniqueId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (profile.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(profile.followersCount.toString(), style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
                            Text("Pengikut", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(profile.followingCount.toString(), style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
                            Text("Mengikuti", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${device?.accountCount ?: 1}/${adminSettings.maxAccountsPerDevice}",
                                style = MaterialTheme.typography.titleLarge,
                                color = EmeraldFree,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Slot Akun", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("edit_profile_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (profile.premiumActive) "Edit Profil & Personalisasi VIP" else "Edit Profil",
                            color = PureWhite
                        )
                    }
                }
            }
        }

        // Upgrade Premium Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GoldPremium.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenPremium)
                    .testTag("open_premium_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(GoldPremium.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = GoldPremium, modifier = Modifier.size(26.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (profile.premiumActive) "Status Akun: PREMIUM AKTIF" else "Upgrade ke Akun PREMIUM",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (profile.premiumActive) GoldPremium else PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (profile.premiumActive && subscription != null) {
                                "${subscription.planName} • Berlaku s/d ${formatTimeShort(subscription.expiresAtEpochMs)}"
                            } else {
                                "Badge eksklusif, bingkai profil VIP, & personalisasi melalui QRIS resmi."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MutedSilver)
                }
            }
        }

        // Menu Options
        item {
            ProfileMenuRow(
                icon = Icons.Default.Security,
                title = "Pengaturan Akun & Keamanan Perangkat",
                subtitle = "Slot perangkat (${device?.accountCount ?: 1}/${adminSettings.maxAccountsPerDevice}), IP & pemulihan akun",
                onClick = { showSecurityDialog = true },
                modifier = Modifier.testTag("account_security_button")
            )
        }

        item {
            ProfileMenuRow(
                icon = Icons.Default.SupportAgent,
                title = "PUSAT BANTUAN & Banding",
                subtitle = "Ajukan banding pemblokiran, lacak tiket, & lihat kebijakan",
                onClick = onOpenHelpCenter,
                modifier = Modifier.testTag("help_center_button")
            )
        }

        // Hidden Admin Portal (NEVER visible to ordinary users!)
        if (isBackendVerifiedAdmin) {
            item {
                ProfileMenuRow(
                    icon = Icons.Default.AdminPanelSettings,
                    title = "Panel Administrator Rahasia",
                    subtitle = "Terverifikasi: ${DeviceSecurityHelper.ADMIN_EMAIL}",
                    accentColor = CrimsonPrimary,
                    onClick = onOpenSecretAdmin,
                    modifier = Modifier.testTag("secret_admin_button")
                )
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("logout_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseDanger)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Keluar Akun (Logout)", fontWeight = FontWeight.Bold)
            }
        }

        // Discreet footer
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        secretTapCount++
                        if (secretTapCount >= 5) {
                            secretTapCount = 0
                            if (isBackendVerifiedAdmin) {
                                onOpenSecretAdmin()
                            }
                        }
                    }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${adminSettings.appName} v1.0 • Build Aman",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver.copy(alpha = 0.5f)
                )
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(profile.displayName) }
        var username by remember { mutableStateOf(profile.username) }
        var bio by remember { mutableStateOf(profile.bio) }
        var photoBase64 by remember { mutableStateOf<String?>(null) }
        var accent by remember { mutableStateOf(profile.profileAccent) }
        var badge by remember { mutableStateOf(profile.customBadge) }

        val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                ImageUtils.uriToCompressedBase64(context, uri, maxDimension = 360, quality = 72, maxBytes = 150_000)
                    ?.let { photoBase64 = it }
            }
        }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            title = { Text("Edit Profil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = CrimsonPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (photoBase64 == null) "Ganti Foto Profil" else "Foto Baru Dipilih ✓", color = PureWhite)
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Tampilan") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Bio") },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    if (profile.premiumActive) {
                        Text("Personalisasi Premium", style = MaterialTheme.typography.labelLarge, color = GoldPremium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("CRIMSON", "GOLD").forEach { opt ->
                                FilterChip(
                                    selected = accent == opt,
                                    onClick = { accent = opt },
                                    label = { Text("Bingkai $opt") }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = badge,
                            onValueChange = { badge = it },
                            label = { Text("Judul Badge Eksklusif") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(
                            name,
                            username,
                            bio,
                            photoBase64,
                            if (profile.premiumActive) accent else null,
                            if (profile.premiumActive) badge else null
                        )
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite)
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Batal", color = MutedSilver) }
            }
        )
    }

    if (showSecurityDialog) {
        var recoveryNote by remember(privateSecurity) { mutableStateOf(privateSecurity?.recoveryNote ?: "") }
        AlertDialog(
            onDismissRequest = { showSecurityDialog = false },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            title = { Text("Keamanan & Pemulihan Akun") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Email Terhubung: ${privateSecurity?.email ?: "-"}", color = PureWhite)
                    Text("ID Unik Akun: ${profile.uniqueId}", style = MaterialTheme.typography.labelSmall, color = EmeraldFree)
                    Text("Perangkat: ${device?.modelName ?: DeviceSecurityHelper.getDeviceModelLabel()}", color = MutedSilver)
                    Text("Fingerprint: ${deviceFingerprint.take(20)}...", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                    Text("IP Terakhir: ${privateSecurity?.ipAddress ?: "-"}", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                    Text(
                        "Akun Terdaftar di Perangkat Ini: ${device?.accountCount ?: 1} / ${adminSettings.maxAccountsPerDevice} maksimal",
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = recoveryNote,
                        onValueChange = { recoveryNote = it },
                        label = { Text("Catatan / Kontak Pemulihan Cadangan") },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateRecoveryNote(recoveryNote)
                        showSecurityDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite)
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSecurityDialog = false }) { Text("Tutup", color = MutedSilver) }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accentColor: androidx.compose.ui.graphics.Color = PureWhite,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GraphiteCard,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = accentColor)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MutedSilver)
        }
    }
}
