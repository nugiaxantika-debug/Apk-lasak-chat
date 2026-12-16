package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.NotificationItem
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.AmberPremium
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldFree
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder

@Composable
fun InboxScreen(
    notifications: List<NotificationItem>,
    onMarkRead: (String) -> Unit
) {
    var selectedType by remember { mutableStateOf("ALL") }
    val filters = listOf(
        "ALL" to "Semua",
        "PAYMENT" to "Pembayaran",
        "FOLLOW" to "Pengikut",
        "APPEAL" to "Banding",
        "SECURITY" to "Keamanan"
    )

    val filtered = if (selectedType == "ALL") notifications else notifications.filter { it.type == selectedType }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "INBOX",
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Notifikasi pembayaran QRIS, pengikut baru, status banding, & keamanan akun.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { (key, label) ->
                    FilterChip(
                        selected = selectedType == key,
                        onClick = { selectedType = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonPrimary,
                            selectedLabelColor = PureWhite,
                            containerColor = GraphiteCard,
                            labelColor = MutedSilver
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, SubtleBorder, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = MutedSilver, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Belum Ada Notifikasi", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text("Aktivitas akun dan verifikasi pembayaran akan muncul di sini.", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val icon = when (item.type) {
                    "PAYMENT" -> Icons.Default.Payments
                    "FOLLOW" -> Icons.Default.PersonAdd
                    "APPEAL" -> Icons.Default.Gavel
                    "SECURITY" -> Icons.Default.Security
                    else -> Icons.Default.Notifications
                }
                val tint = when (item.type) {
                    "PAYMENT" -> EmeraldFree
                    "APPEAL" -> AmberPremium
                    "SECURITY" -> CrimsonPrimary
                    else -> PureWhite
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (item.read) CarbonSurface else GraphiteCard
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (item.read) SubtleBorder else CrimsonPrimary.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { if (!item.read) onMarkRead(item.id) }
                        .testTag("notif_item_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ObsidianBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                if (!item.read) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(CrimsonPrimary)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(item.message, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatTimeShort((item.createdAt?.seconds ?: 0L) * 1000L),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}
