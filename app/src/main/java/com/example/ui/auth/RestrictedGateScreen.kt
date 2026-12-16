package com.example.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LockPerson
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AppealItem
import com.example.data.model.DeviceRestriction
import com.example.data.model.UserProfile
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
fun RestrictedGateScreen(
    userProfile: UserProfile?,
    deviceRestriction: DeviceRestriction?,
    deviceFingerprint: String,
    myAppeals: List<AppealItem>,
    onOpenHelpCenter: () -> Unit,
    onSignOut: () -> Unit
) {
    val isAccountBanned = userProfile?.status == "BANNED" || userProfile?.status == "SUSPENDED"
    val isDeviceRestricted = deviceRestriction?.status == "RESTRICTED"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(CrimsonPrimary.copy(alpha = 0.16f))
                    .border(1.5.dp, CrimsonPrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LockPerson,
                    contentDescription = "Akses Dibatasi",
                    tint = CrimsonPrimary,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = if (isAccountBanned) "Akses Akun Dinonaktifkan" else "Perangkat Sedang Dibatasi",
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = when {
                    isAccountBanned -> "Akun @${userProfile?.username ?: "-"} (${userProfile?.uniqueId ?: "-"}) saat ini berstatus ${userProfile?.status}."
                    isDeviceRestricted -> deviceRestriction?.reason ?: "Perangkat ini melebihi batas maksimal 4 akun dan dikunci sementara untuk pemeriksaan keamanan."
                    else -> "Akses dibatasi oleh sistem keamanan."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MutedSilver,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Detail Pemeriksaan", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Text(
                        text = "ID Akun: ${userProfile?.uniqueId ?: "-"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                    Text(
                        text = "Device ID: ${deviceFingerprint.take(18)}...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                    if (myAppeals.isNotEmpty()) {
                        val latest = myAppeals.first()
                        val badgeColor = when (latest.status) {
                            "APPROVED" -> EmeraldFree
                            "REJECTED" -> RoseDanger
                            else -> AmberPremium
                        }
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Gavel, contentDescription = null, tint = badgeColor, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Tiket ${latest.ticketNumber} • ${appealStatusLabel(latest.status)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = badgeColor
                                    )
                                }
                                if (latest.adminNote.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Catatan Admin: ${latest.adminNote}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onOpenHelpCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("restricted_open_help_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite)
            ) {
                Icon(Icons.Default.SupportAgent, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ajukan Banding di PUSAT BANTUAN", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("restricted_logout_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Keluar / Ganti Akun Google")
            }
        }
    }
}

fun appealStatusLabel(status: String): String = when (status) {
    "PENDING" -> "Menunggu pemeriksaan"
    "REVIEWING" -> "Sedang diperiksa"
    "APPROVED" -> "Disetujui"
    "REJECTED" -> "Ditolak"
    else -> status
}
