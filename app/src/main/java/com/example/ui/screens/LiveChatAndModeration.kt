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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveComment
import com.example.data.model.LiveSession
import com.example.data.model.LiveViewer
import com.example.ui.components.PremiumBadgeChip
import com.example.ui.components.UserAvatar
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

private val QUICK_EMOJIS = listOf("🔥", "❤️", "👏", "😂", "😍", "🙌", "✨", "💯")

@Composable
fun LiveChatPanel(
    comments: List<LiveComment>,
    isHost: Boolean,
    isMuted: Boolean,
    session: LiveSession,
    onSendComment: (String, LiveComment?) -> Unit,
    onDeleteComment: (String) -> Unit,
    onMuteUser: (String, Boolean) -> Unit,
    onBlockUser: (String) -> Unit,
    onReportComment: (LiveComment) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<LiveComment?>(null) }

    LaunchedEffect(comments.size) {
        if (comments.isNotEmpty()) {
            listState.animateScrollToItem(comments.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 190.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            if (comments.isEmpty()) {
                item {
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "💬 Ruang obrolan live siap — kirim emoji atau tulis pesan di bawah.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSilver,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            items(comments, key = { it.id }) { comment ->
                CommentRow(
                    comment = comment,
                    isHost = isHost,
                    hostId = session.hostId,
                    isUserMuted = comment.userId in session.mutedUserIds,
                    onReply = { replyTarget = comment },
                    onDelete = { onDeleteComment(comment.id) },
                    onToggleMute = {
                        val currentlyMuted = comment.userId in session.mutedUserIds
                        onMuteUser(comment.userId, !currentlyMuted)
                    },
                    onBlock = { onBlockUser(comment.userId) },
                    onReport = { onReportComment(comment) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Emoji bar
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(QUICK_EMOJIS) { emoji ->
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.65f),
                    shape = CircleShape,
                    modifier = Modifier
                        .border(1.dp, SubtleBorder, CircleShape)
                        .clickable(enabled = !isMuted) {
                            inputText += emoji
                        }
                ) {
                    Text(
                        text = emoji,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (replyTarget != null) {
            Surface(
                color = CarbonSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .border(1.dp, CrimsonPrimary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = CrimsonPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Membalas @${replyTarget?.username}: ${replyTarget?.text}",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { replyTarget = null },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Batal balas", tint = MutedSilver, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { if (it.length <= 400) inputText = it },
                enabled = !isMuted,
                placeholder = {
                    Text(
                        if (isMuted) "Anda dibisukan oleh host" else "Tulis komentar...",
                        color = MutedSilver
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CrimsonPrimary,
                    unfocusedBorderColor = SubtleBorder,
                    focusedContainerColor = ObsidianBlack.copy(alpha = 0.78f),
                    unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.78f),
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("live_chat_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val trimmed = inputText.trim()
                    if (trimmed.isNotEmpty() && !isMuted) {
                        onSendComment(trimmed, replyTarget)
                        inputText = ""
                        replyTarget = null
                    }
                },
                enabled = !isMuted && inputText.isNotBlank(),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CrimsonPrimary)
                    .testTag("live_chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim komentar", tint = PureWhite)
            }
        }
    }
}

@Composable
private fun CommentRow(
    comment: LiveComment,
    isHost: Boolean,
    hostId: String,
    isUserMuted: Boolean,
    onReply: () -> Unit,
    onDelete: () -> Unit,
    onToggleMute: () -> Unit,
    onBlock: () -> Unit,
    onReport: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    if (comment.type == "SYSTEM") {
        Surface(
            color = CrimsonPrimary.copy(alpha = 0.22f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.border(1.dp, CrimsonPrimary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
        ) {
            Text(
                text = "📢 ${comment.text}",
                style = MaterialTheme.typography.labelMedium,
                color = PureWhite,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
        return
    }

    if (comment.type == "JOIN") {
        Surface(
            color = ObsidianBlack.copy(alpha = 0.52f),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = "✨ @${comment.username} bergabung ke live",
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldFree,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        return
    }

    Box {
        Surface(
            color = if (comment.premiumActive) ObsidianBlack.copy(alpha = 0.75f) else ObsidianBlack.copy(alpha = 0.56f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .border(
                    width = if (comment.premiumActive) 1.dp else 0.dp,
                    color = if (comment.premiumActive) GoldPremium.copy(alpha = 0.6f) else Color.Transparent,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable { showMenu = true }
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                if (comment.replyToUsername.isNotBlank()) {
                    Text(
                        text = "↩ @${comment.replyToUsername}: ${comment.replyToText}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "@${comment.username}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (comment.userId == hostId) CrimsonPrimary else if (comment.premiumActive) GoldPremium else PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    if (comment.userId == hostId) {
                        Surface(color = CrimsonPrimary, shape = RoundedCornerShape(4.dp)) {
                            Text("HOST", style = MaterialTheme.typography.labelMedium, color = PureWhite, modifier = Modifier.padding(horizontal = 4.dp))
                        }
                    } else if (comment.premiumActive) {
                        PremiumBadgeChip("VIP")
                    }
                    Text(
                        text = comment.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite
                    )
                }
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            containerColor = CarbonSurface
        ) {
            DropdownMenuItem(
                text = { Text("Balas Komentar", color = PureWhite) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = PureWhite) },
                onClick = { showMenu = false; onReply() }
            )
            if (isHost && comment.userId != hostId) {
                DropdownMenuItem(
                    text = { Text("Hapus Komentar", color = PureWhite) },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MutedSilver) },
                    onClick = { showMenu = false; onDelete() }
                )
                DropdownMenuItem(
                    text = { Text(if (isUserMuted) "Buka Bisukan" else "Bisukan Pengguna", color = PureWhite) },
                    leadingIcon = {
                        Icon(
                            if (isUserMuted) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = null,
                            tint = PureWhite
                        )
                    },
                    onClick = { showMenu = false; onToggleMute() }
                )
                DropdownMenuItem(
                    text = { Text("Blokir dari Live", color = RoseDanger) },
                    leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = RoseDanger) },
                    onClick = { showMenu = false; onBlock() }
                )
            } else {
                DropdownMenuItem(
                    text = { Text("Laporkan Komentar", color = RoseDanger) },
                    leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null, tint = RoseDanger) },
                    onClick = { showMenu = false; onReport() }
                )
            }
        }
    }
}

@Composable
fun ViewersListDialog(
    viewers: List<LiveViewer>,
    isHost: Boolean,
    mutedIds: List<String>,
    onMuteToggle: (String, Boolean) -> Unit,
    onBlock: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        titleContentColor = PureWhite,
        title = { Text("Penonton Online (${viewers.size})") },
        text = {
            if (viewers.isEmpty()) {
                Text("Belum ada penonton aktif saat ini.", color = MutedSilver)
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(viewers, key = { it.userId }) { viewer ->
                        val isMuted = viewer.userId in mutedIds || viewer.muted
                        Surface(color = GraphiteCard, shape = RoundedCornerShape(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    photoUrlOrBase64 = viewer.photoUrl,
                                    contentDescription = viewer.displayName,
                                    size = 36.dp,
                                    premiumActive = viewer.premiumActive
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(viewer.displayName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text("@${viewer.username}", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                                }
                                if (isHost) {
                                    IconButton(onClick = { onMuteToggle(viewer.userId, !isMuted) }) {
                                        Icon(
                                            if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Mute",
                                            tint = if (isMuted) RoseDanger else PureWhite
                                        )
                                    }
                                    IconButton(onClick = { onBlock(viewer.userId) }) {
                                        Icon(Icons.Default.Block, contentDescription = "Blokir", tint = RoseDanger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup", color = CrimsonPrimary) }
        }
    )
}

@Composable
fun ReportAbuseDialog(
    targetLabel: String,
    onSubmit: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by remember { mutableStateOf("Spam atau Kata Kasar") }
    var details by remember { mutableStateOf("") }
    val reasons = listOf("Spam atau Kata Kasar", "Konten Tidak Pantas", "Penipuan QRIS", "Pelecehan")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        titleContentColor = PureWhite,
        title = { Text("Laporkan $targetLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reasons.forEach { option ->
                    Surface(
                        color = if (reason == option) CrimsonPrimary.copy(alpha = 0.2f) else GraphiteCard,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (reason == option) CrimsonPrimary else SubtleBorder, RoundedCornerShape(10.dp))
                            .clickable { reason = option }
                    ) {
                        Text(option, color = PureWhite, modifier = Modifier.padding(10.dp))
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Detail tambahan (opsional)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(reason, details); onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite)
            ) {
                Text("Kirim Laporan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = MutedSilver) }
        }
    )
}
