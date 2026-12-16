package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LiveComment
import com.example.data.model.LiveSession
import com.example.data.model.PaymentRequest
import com.example.data.model.UserProfile
import com.example.data.util.ImageUtils
import com.example.ui.components.Base64OrPlaceholderImage
import com.example.ui.components.CameraStudioPreview
import com.example.ui.components.LiveModeBadge
import com.example.ui.components.LiveStatusPill
import com.example.ui.components.PremiumBadgeChip
import com.example.ui.components.StudioAudioStage
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatRupiah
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
import com.example.ui.viewmodel.LiveRoomViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveRoomScreen(
    viewModel: LiveRoomViewModel,
    myProfile: UserProfile,
    onToggleFollowHost: (String) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val session by viewModel.session.collectAsStateWithLifecycle()
    val liveFrame by viewModel.liveFrame.collectAsStateWithLifecycle()
    val viewers by viewModel.viewers.collectAsStateWithLifecycle()
    val comments by viewModel.comments.collectAsStateWithLifecycle()
    val myAccess by viewModel.myAccess.collectAsStateWithLifecycle()
    val hostPayments by viewModel.hostPaymentRequests.collectAsStateWithLifecycle()
    val myPayments by viewModel.myPaymentRequests.collectAsStateWithLifecycle()
    val approvedAccess by viewModel.approvedAccessList.collectAsStateWithLifecycle()
    val hostQris by viewModel.myHostQris.collectAsStateWithLifecycle()
    val roomMsg by viewModel.roomMessage.collectAsStateWithLifecycle()

    var isFullscreen by remember { mutableStateOf(false) }
    var showViewersDialog by remember { mutableStateOf(false) }
    var showHostProfileDialog by remember { mutableStateOf(false) }
    var showPaymentsSheet by remember { mutableStateOf(false) }
    var showFreeExpiredDialog by remember { mutableStateOf(false) }
    var showSwitchToLockDialog by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }
    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    // Ticker for FREE / LOCK expiration countdown
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val currentSession = session
    val isHost = currentSession?.hostId == myProfile.uid

    LaunchedEffect(currentSession?.id, currentSession?.hostId) {
        val s = currentSession ?: return@LaunchedEffect
        if (s.hostId != myProfile.uid && s.status == "LIVE") {
            viewModel.joinRoom(myProfile)
        } else if (s.hostId == myProfile.uid) {
            if (!hasCameraPermission) {
                cameraPermLauncher.launch(Manifest.permission.CAMERA)
            }
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.leaveRoom()
        }
    }

    BackHandler {
        viewModel.leaveRoom()
        onExit()
    }

    if (currentSession == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(ObsidianBlack),
            contentAlignment = Alignment.Center
        ) {
            Text("Memuat ruang live...", color = PureWhite)
        }
        return
    }

    // Check if host FREE duration expired
    val freeRemainingSec = if (currentSession.mode == "FREE" && currentSession.freeDurationMinutes > 0) {
        val endMs = currentSession.freeStartedAtEpochMs + (currentSession.freeDurationMinutes * 60_000L)
        ((endMs - nowMs) / 1000L).coerceAtLeast(0L)
    } else -1L

    LaunchedEffect(freeRemainingSec, isHost, currentSession.mode, currentSession.status) {
        if (isHost && currentSession.status == "LIVE" && currentSession.mode == "FREE" && freeRemainingSec == 0L) {
            showFreeExpiredDialog = true
        }
    }

    // Check if viewer is blocked or stream ended
    val isBlockedFromRoom = !isHost && (myProfile.uid in currentSession.blockedUserIds)
    val isMutedInRoom = !isHost && (myProfile.uid in currentSession.mutedUserIds)

    // Check LOCK access for viewer
    val accessRemainingSec = if (currentSession.mode == "LOCK" && !isHost) {
        val acc = myAccess
        if (acc != null && acc.status == "APPROVED" && acc.expiresAtEpochMs > nowMs) {
            ((acc.expiresAtEpochMs - nowMs) / 1000L).coerceAtLeast(0L)
        } else {
            0L
        }
    } else -1L

    val hasLockAccess = isHost || currentSession.mode == "FREE" || accessRemainingSec > 0L

    val sessionPendingPayments = hostPayments.filter { it.sessionId == currentSession.id && it.status == "PENDING" }
    val myLatestSessionPayment = myPayments.firstOrNull { it.sessionId == currentSession.id }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Video / Studio Background Layer
        if (currentSession.status == "ENDED") {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("Siaran Live Telah Berakhir", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (currentSession.endedByAdmin) "Dihentikan oleh Admin" else "Host telah mengakhiri siaran ini.",
                        color = MutedSilver
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onExit,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite)
                    ) {
                        Text("Kembali")
                    }
                }
            }
            return
        }

        if (isBlockedFromRoom) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text("Akses Diblokir Host", style = MaterialTheme.typography.headlineMedium, color = RoseDanger)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Host telah memblokir Anda dari ruang live ini.", color = MutedSilver)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onExit, colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)) {
                        Text("Keluar")
                    }
                }
            }
            return
        }

        // Video Content: Host uses live CameraX Preview or Studio Stage; Viewer uses real-time frame relay when unlocked
        if (isHost) {
            CameraStudioPreview(
                hasCameraPermission = hasCameraPermission,
                useFrontCamera = currentSession.cameraFront,
                cameraEnabled = currentSession.cameraEnabled,
                hostName = currentSession.hostName,
                hostPhotoUrl = currentSession.hostPhotoUrl,
                hostPremiumActive = currentSession.hostPremiumActive,
                micEnabled = currentSession.micEnabled,
                onRequestPermission = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                onToggleCameraEnabled = { viewModel.toggleCameraEnabled() },
                onSwitchCamera = { viewModel.toggleCameraFacing() },
                onFrameCaptured = { frameData -> viewModel.publishCameraFrame(frameData) },
                modifier = Modifier.fillMaxSize()
            )
        } else if (hasLockAccess) {
            val frameBmp = remember(liveFrame?.frameBase64) {
                ImageUtils.decodeBase64ToImageBitmap(liveFrame?.frameBase64)
            }
            if (!currentSession.cameraEnabled) {
                StudioAudioStage(
                    hostName = currentSession.hostName,
                    hostPhotoUrl = currentSession.hostPhotoUrl,
                    hostPremiumActive = currentSession.hostPremiumActive,
                    micEnabled = currentSession.micEnabled,
                    subtitle = "Kamera host nonaktif • Siaran Audio & Chat aktif",
                    modifier = Modifier.fillMaxSize()
                )
            } else if (frameBmp != null) {
                Image(
                    bitmap = frameBmp,
                    contentDescription = "Siaran Live ${currentSession.hostName}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                StudioAudioStage(
                    hostName = currentSession.hostName,
                    hostPhotoUrl = currentSession.hostPhotoUrl,
                    hostPremiumActive = currentSession.hostPremiumActive,
                    micEnabled = currentSession.micEnabled,
                    subtitle = "Menghubungkan kamera host...",
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top & Bottom scrim for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBlack.copy(alpha = 0.72f),
                            Color.Transparent,
                            ObsidianBlack.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        // LOCK PAYWALL OVERLAY (for viewers without active approved access)
        if (!hasLockAccess) {
            LockPaywallOverlay(
                session = currentSession,
                latestPayment = myLatestSessionPayment,
                onSubmitProof = { proof, note -> viewModel.submitLockPaymentProof(myProfile, proof, note) },
                onExit = onExit
            )
            return
        }

        // Fullscreen toggle button (always accessible)
        if (isFullscreen) {
            IconButton(
                onClick = { isFullscreen = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(12.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ObsidianBlack.copy(alpha = 0.7f))
            ) {
                Icon(Icons.Default.FullscreenExit, contentDescription = "Keluar Fullscreen", tint = PureWhite)
            }
            return
        }

        // Interactive Overlay UI
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // TOP BAR
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Host Pill
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(24.dp),
                        onClick = { showHostProfileDialog = true },
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                photoUrlOrBase64 = currentSession.hostPhotoUrl,
                                contentDescription = currentSession.hostName,
                                size = 34.dp,
                                premiumActive = currentSession.hostPremiumActive
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = currentSession.hostName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PureWhite,
                                        maxLines = 1
                                    )
                                    if (currentSession.hostPremiumActive) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        PremiumBadgeChip("VIP")
                                    }
                                }
                                Text(
                                    text = currentSession.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedSilver,
                                    maxLines = 1
                                )
                            }
                            if (!isHost) {
                                val following = currentSession.hostId in myProfile.followingIds
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = if (following) ElevatedSlateColor else CrimsonPrimary,
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = { onToggleFollowHost(currentSession.hostId) }
                                ) {
                                    Text(
                                        text = if (following) "Mengikuti" else "Ikuti",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(14.dp),
                            onClick = { showViewersDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.People, contentDescription = "Penonton", tint = PureWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(currentSession.viewerCount.toString(), style = MaterialTheme.typography.labelLarge, color = PureWhite)
                            }
                        }

                        IconButton(
                            onClick = {
                                if (isHost) viewModel.endLive(onEnded = onExit) else {
                                    viewModel.leaveRoom()
                                    onExit()
                                }
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isHost) CrimsonPrimary else ObsidianBlack.copy(alpha = 0.72f))
                                .testTag("live_close_or_end_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = if (isHost) "Akhiri Live" else "Keluar", tint = PureWhite)
                        }
                    }
                }

                // Status Badges & Action Controls Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        LiveStatusPill(viewerCount = currentSession.viewerCount)
                        LiveModeBadge(mode = currentSession.mode, lockPrice = currentSession.lockPrice)
                        if (freeRemainingSec > 0L) {
                            TimerChip(seconds = freeRemainingSec, color = EmeraldFree)
                        }
                        if (accessRemainingSec > 0L) {
                            TimerChip(seconds = accessRemainingSec, color = AmberPremium)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { isFullscreen = true },
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(ObsidianBlack.copy(alpha = 0.65f))
                        ) {
                            Icon(Icons.Default.Fullscreen, contentDescription = "Mode Fullscreen", tint = PureWhite, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Tonton Live ${currentSession.hostName} di LASAK CHAT: \"${currentSession.title}\" (Kode Room: ${currentSession.id})"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Link Live"))
                            },
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(ObsidianBlack.copy(alpha = 0.65f))
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Bagikan link live", tint = PureWhite, modifier = Modifier.size(18.dp))
                        }
                        if (!isHost) {
                            IconButton(
                                onClick = {
                                    reportTarget = Triple("LIVE", currentSession.id, currentSession.title)
                                },
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(ObsidianBlack.copy(alpha = 0.65f))
                            ) {
                                Icon(Icons.Default.Flag, contentDescription = "Laporkan Live", tint = RoseDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Host Studio Hardware & Mode Controls Bar
                if (isHost) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.toggleCameraFacing() },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(CarbonSurface.copy(alpha = 0.85f))
                                .testTag("live_switch_camera_button")
                        ) {
                            Icon(Icons.Default.Cameraswitch, contentDescription = "Ganti Kamera", tint = PureWhite)
                        }
                        IconButton(
                            onClick = { viewModel.toggleCameraEnabled() },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (currentSession.cameraEnabled) EmeraldFree.copy(alpha = 0.25f) else RoseDanger.copy(alpha = 0.35f))
                                .testTag("live_toggle_camera_button")
                        ) {
                            Icon(
                                if (currentSession.cameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                                contentDescription = if (currentSession.cameraEnabled) "Matikan Kamera" else "Nyalakan Kamera",
                                tint = PureWhite
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleMic() },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (currentSession.micEnabled) EmeraldFree.copy(alpha = 0.25f) else RoseDanger.copy(alpha = 0.35f))
                                .testTag("live_toggle_mic_button")
                        ) {
                            Icon(
                                if (currentSession.micEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                                contentDescription = "Mikrofon",
                                tint = PureWhite
                            )
                        }
                        Button(
                            onClick = { showPaymentsSheet = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (sessionPendingPayments.isNotEmpty()) CrimsonPrimary else CarbonSurface.copy(alpha = 0.85f),
                                contentColor = PureWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bayar (${sessionPendingPayments.size})")
                        }
                        if (currentSession.mode == "FREE") {
                            OutlinedButton(
                                onClick = { showSwitchToLockDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = AmberPremium, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ubah LOCK", color = AmberPremium, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                if (roomMsg != null) {
                    Surface(
                        color = CrimsonPrimary.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(10.dp),
                        onClick = { viewModel.clearMessage() }
                    ) {
                        Text(
                            text = roomMsg ?: "",
                            color = PureWhite,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // FLEXIBLE MIDDLE + PINNED BOTTOM LIVE CHAT
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                LiveChatPanel(
                    comments = comments,
                    isHost = isHost,
                    isMuted = isMutedInRoom,
                    session = currentSession,
                    onSendComment = { text, replyTo -> viewModel.sendComment(myProfile, text, replyTo) },
                    onDeleteComment = { id -> viewModel.deleteComment(id) },
                    onMuteUser = { uid, mute -> viewModel.muteViewer(uid, mute) },
                    onBlockUser = { uid -> viewModel.blockViewer(uid) },
                    onReportComment = { c ->
                        reportTarget = Triple("COMMENT", c.id, "@${c.username}: ${c.text}")
                    }
                )
            }
        }
    }

    if (showViewersDialog) {
        ViewersListDialog(
            viewers = viewers,
            isHost = isHost,
            mutedIds = currentSession.mutedUserIds,
            onMuteToggle = { uid, mute -> viewModel.muteViewer(uid, mute) },
            onBlock = { uid -> viewModel.blockViewer(uid) },
            onDismiss = { showViewersDialog = false }
        )
    }

    if (showHostProfileDialog) {
        val following = currentSession.hostId in myProfile.followingIds
        AlertDialog(
            onDismissRequest = { showHostProfileDialog = false },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            title = { Text("Profil Host") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    UserAvatar(
                        photoUrlOrBase64 = currentSession.hostPhotoUrl,
                        contentDescription = currentSession.hostName,
                        size = 72.dp,
                        premiumActive = currentSession.hostPremiumActive
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(currentSession.hostName, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    Text("@${currentSession.hostUsername} • ${currentSession.hostUniqueId}", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                    if (currentSession.hostPremiumActive) {
                        Spacer(modifier = Modifier.height(6.dp))
                        PremiumBadgeChip("HOST VIP")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Kategori Live: ${currentSession.category}", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                }
            },
            confirmButton = {
                if (!isHost) {
                    Button(
                        onClick = { onToggleFollowHost(currentSession.hostId) },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite)
                    ) {
                        Text(if (following) "Berhenti Ikuti" else "Ikuti Host")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showHostProfileDialog = false }) { Text("Tutup", color = MutedSilver) }
            }
        )
    }

    if (showFreeExpiredDialog && isHost) {
        AlertDialog(
            onDismissRequest = { showFreeExpiredDialog = false },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            title = { Text("Durasi Live Gratis Berakhir") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pilih untuk memperpanjang live gratis atau ubah ke Mode LOCK menggunakan QRIS pribadi Anda:", color = MutedSilver)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60, 0).forEach { mins ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    viewModel.extendFree(mins)
                                    showFreeExpiredDialog = false
                                },
                                label = { Text(if (mins == 0) "Tanpa Batas" else "+$mins mnt") },
                                colors = FilterChipDefaults.filterChipColors(containerColor = GraphiteCard, labelColor = EmeraldFree)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFreeExpiredDialog = false
                        showSwitchToLockDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberPremium, contentColor = ObsidianBlack)
                ) {
                    Text("Ubah ke LOCK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFreeExpiredDialog = false; viewModel.endLive(onEnded = onExit) }) {
                    Text("Akhiri Live", color = RoseDanger)
                }
            }
        )
    }

    if (showSwitchToLockDialog && isHost) {
        var priceStr by remember { mutableStateOf((hostQris?.defaultPrice ?: 15000L).toString()) }
        var durStr by remember { mutableStateOf((hostQris?.defaultDurationMinutes ?: 60).toString()) }
        AlertDialog(
            onDismissRequest = { showSwitchToLockDialog = false },
            containerColor = CarbonSurface,
            titleContentColor = PureWhite,
            title = { Text("Ubah Siaran ke Mode LOCK") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (hostQris == null || hostQris?.qrisImageBase64.isNullOrBlank()) {
                        Text(
                            "Anda belum mengunggah QRIS Host! Unggah QRIS di tab LIVE -> Kelola QRIS Pribadi terlebih dahulu.",
                            color = RoseDanger
                        )
                    } else {
                        Text("Menggunakan QRIS Host: ${hostQris?.merchantName}", color = EmeraldFree)
                        OutlinedTextField(
                            value = priceStr,
                            onValueChange = { priceStr = it.filter { c -> c.isDigit() } },
                            label = { Text("Harga Akses (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                        )
                        OutlinedTextField(
                            value = durStr,
                            onValueChange = { durStr = it.filter { c -> c.isDigit() } },
                            label = { Text("Durasi Akses (Menit)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                        )
                    }
                }
            },
            confirmButton = {
                if (hostQris?.qrisImageBase64?.isNotBlank() == true) {
                    Button(
                        onClick = {
                            viewModel.switchToLock(
                                lockPrice = priceStr.toLongOrNull() ?: 15000L,
                                lockDurationMinutes = (durStr.toIntOrNull() ?: 60).coerceIn(1, 1440),
                                qrisBase64 = hostQris!!.qrisImageBase64,
                                info = hostQris!!.paymentNote
                            )
                            showSwitchToLockDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberPremium, contentColor = ObsidianBlack)
                    ) {
                        Text("Aktifkan LOCK", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSwitchToLockDialog = false }) { Text("Batal", color = MutedSilver) }
            }
        )
    }

    if (showPaymentsSheet && isHost) {
        HostSessionPaymentsDialog(
            pending = sessionPendingPayments,
            approvedCount = approvedAccess.count { it.status == "APPROVED" && it.expiresAtEpochMs > nowMs },
            onApprove = { req -> viewModel.verifyPaymentRequest(req, true) },
            onReject = { req -> viewModel.verifyPaymentRequest(req, false, "Bukti transfer tidak sesuai") },
            onDismiss = { showPaymentsSheet = false }
        )
    }

    reportTarget?.let { (type, id, name) ->
        ReportAbuseDialog(
            targetLabel = type,
            onSubmit = { reason, details ->
                viewModel.reportAbuse(myProfile.username, type, id, name, reason, details)
            },
            onDismiss = { reportTarget = null }
        )
    }
}

private val ElevatedSlateColor = Color(0xFF22222D)

@Composable
private fun TimerChip(seconds: Long, color: Color) {
    val mins = seconds / 60L
    val secs = seconds % 60L
    Surface(
        color = ObsidianBlack.copy(alpha = 0.72f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.border(1.dp, color, RoundedCornerShape(8.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Timer, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = String.format("%02d:%02d", mins, secs),
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LockPaywallOverlay(
    session: LiveSession,
    latestPayment: PaymentRequest?,
    onSubmitProof: (String, String) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    var proofBase64 by remember { mutableStateOf("") }
    var senderNote by remember { mutableStateOf("") }

    val proofPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            ImageUtils.uriToCompressedBase64(context, uri, maxDimension = 720, quality = 75, maxBytes = 240_000)
                ?.let { proofBase64 = it }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack.copy(alpha = 0.94f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExit) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = PureWhite)
            }
            LiveModeBadge(mode = "LOCK", lockPrice = session.lockPrice)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Icon(Icons.Default.Lock, contentDescription = null, tint = AmberPremium, modifier = Modifier.size(44.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text("Live Eksklusif Terkunci (LOCK)", style = MaterialTheme.typography.headlineSmall, color = PureWhite, textAlign = TextAlign.Center)
        Text(
            text = "Scan QRIS milik @${session.hostUsername} untuk menonton selama ${session.lockDurationMinutes} menit.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSilver,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = GraphiteCard),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, AmberPremium.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("QRIS Resmi Host", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Base64OrPlaceholderImage(
                    base64Data = session.qrisImageBase64,
                    contentDescription = "QRIS Pembayaran Host",
                    modifier = Modifier
                        .size(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PureWhite)
                        .padding(6.dp),
                    contentScale = ContentScale.Fit
                )
                Text(
                    text = formatRupiah(session.lockPrice),
                    style = MaterialTheme.typography.headlineMedium,
                    color = AmberPremium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Masa Akses: ${session.lockDurationMinutes} Menit",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldFree
                )
                if (session.qrisPaymentInfo.isNotBlank()) {
                    Text(
                        text = session.qrisPaymentInfo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (latestPayment != null && latestPayment.status == "PENDING") {
            Surface(
                color = AmberPremium.copy(alpha = 0.16f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, AmberPremium, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = AmberPremium, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Bukti Pembayaran Sedang Diperiksa Host", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Text(
                        "Akses terbuka otomatis segera setelah host memverifikasi transfer Anda.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            if (latestPayment?.status == "REJECTED") {
                Surface(
                    color = RoseDanger.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    Text(
                        text = "Pembayaran sebelumnya ditolak: ${latestPayment.rejectionReason}. Silakan unggah bukti yang valid.",
                        color = RoseDanger,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = { proofPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upload_lock_proof_button")
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, tint = CrimsonPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (proofBase64.isBlank()) "Unggah Bukti Transfer QRIS" else "Ganti Bukti Transfer",
                    color = PureWhite
                )
            }

            if (proofBase64.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Base64OrPlaceholderImage(
                    base64Data = proofBase64,
                    contentDescription = "Preview bukti transfer",
                    modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = senderNote,
                onValueChange = { senderNote = it },
                label = { Text("Catatan (nama pengirim / bank / e-wallet)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { onSubmitProof(proofBase64, senderNote) },
                enabled = proofBase64.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_lock_payment_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Ajukan Konfirmasi Pembayaran", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HostSessionPaymentsDialog(
    pending: List<PaymentRequest>,
    approvedCount: Int,
    onApprove: (PaymentRequest) -> Unit,
    onReject: (PaymentRequest) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        titleContentColor = PureWhite,
        title = { Text("Verifikasi Pembayaran ($approvedCount Aktif)") },
        text = {
            if (pending.isEmpty()) {
                Text("Tidak ada permintaan pembayaran baru untuk sesi ini.", color = MutedSilver)
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pending.forEach { req ->
                        Surface(color = GraphiteCard, shape = RoundedCornerShape(12.dp)) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("@${req.username} • ${formatRupiah(req.amount)}", color = PureWhite, fontWeight = FontWeight.Bold)
                                Base64OrPlaceholderImage(
                                    base64Data = req.proofImageBase64,
                                    contentDescription = "Bukti transfer",
                                    modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Fit
                                )
                                if (req.senderNote.isNotBlank()) {
                                    Text(req.senderNote, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onApprove(req) },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldFree, contentColor = ObsidianBlack),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Setujui", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { onReject(req) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Tolak", color = RoseDanger)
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
