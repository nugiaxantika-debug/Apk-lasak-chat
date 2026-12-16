package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.UiState
import com.example.data.repository.AuthAndSecurityRepository
import com.example.data.repository.LiveStreamRepository
import com.example.data.repository.PremiumAndAdminRepository
import com.example.data.util.DeviceSecurityHelper
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.RestrictedGateScreen
import com.example.ui.auth.signOutCleanly
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HelpCenterScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HostDashboardScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.LiveRoomScreen
import com.example.ui.screens.PremiumScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.LasakChatTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.LiveRoomViewModel
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

object LasakRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val LIVE = "live"
    const val INBOX = "inbox"
    const val PROFILE = "profile"
    const val WATCH = "watch/{sessionId}"
    const val PREMIUM = "premium"
    const val HELP = "help"
    const val ADMIN_SECRET = "admin_secret"

    fun watchRoute(sessionId: String): String = "watch/$sessionId"
}

private data class TopTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val MAIN_TABS = listOf(
    TopTabItem(LasakRoutes.HOME, "HOME", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopTabItem(LasakRoutes.EXPLORE, "EXPLORE", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    TopTabItem(LasakRoutes.LIVE, "LIVE", Icons.Filled.LiveTv, Icons.Outlined.LiveTv, "nav_live"),
    TopTabItem(LasakRoutes.INBOX, "INBOX", Icons.Filled.Inbox, Icons.Outlined.Inbox, "nav_inbox"),
    TopTabItem(LasakRoutes.PROFILE, "PROFILE", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LasakChatTheme {
                LasakAppRoot()
            }
        }
    }
}

@Composable
private fun LasakAppRoot() {
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedLasakShell(firebaseUser = user)
        }
    }
}

@Composable
private fun AuthenticatedLasakShell(firebaseUser: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val db = remember(context) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }
    val authRepo = remember(db) { AuthAndSecurityRepository(db) }
    val liveRepo = remember(db) { LiveStreamRepository(db) }
    val premiumAdminRepo = remember(db) { PremiumAndAdminRepository(db) }

    val deviceFingerprint = remember(context) { DeviceSecurityHelper.getDeviceFingerprint(context) }
    val deviceModel = remember { DeviceSecurityHelper.getDeviceModelLabel() }
    val osVersion = remember { Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT.toString() }

    val mainViewModel: MainViewModel = viewModel(
        key = "main_${firebaseUser.uid}",
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    authRepo = authRepo,
                    liveRepo = liveRepo,
                    premiumAdminRepo = premiumAdminRepo,
                    currentUserId = firebaseUser.uid,
                    deviceFingerprint = deviceFingerprint,
                    deviceModel = deviceModel,
                    osVersion = osVersion
                )
            }
        }
    )

    LaunchedEffect(firebaseUser.uid) {
        mainViewModel.initializeSession(firebaseUser)
    }

    val myProfileState by mainViewModel.myProfile.collectAsStateWithLifecycle()
    val myPrivateSecurity by mainViewModel.myPrivateSecurity.collectAsStateWithLifecycle()
    val myRole by mainViewModel.myRole.collectAsStateWithLifecycle()
    val myDevice by mainViewModel.myDevice.collectAsStateWithLifecycle()
    val deviceRestriction by mainViewModel.deviceRestriction.collectAsStateWithLifecycle()
    val adminSettings by mainViewModel.adminSettings.collectAsStateWithLifecycle()
    val activeLivesState by mainViewModel.activeLives.collectAsStateWithLifecycle()
    val activeUsers by mainViewModel.activeUsers.collectAsStateWithLifecycle()
    val notifications by mainViewModel.notifications.collectAsStateWithLifecycle()
    val myHostQris by mainViewModel.myHostQris.collectAsStateWithLifecycle()
    val myLiveHistory by mainViewModel.myLiveHistory.collectAsStateWithLifecycle()
    val incomingHostPayments by mainViewModel.incomingHostPayments.collectAsStateWithLifecycle()
    val myPaymentRequests by mainViewModel.myPaymentRequests.collectAsStateWithLifecycle()
    val myAppeals by mainViewModel.myAppeals.collectAsStateWithLifecycle()
    val premiumPlans by mainViewModel.premiumPlans.collectAsStateWithLifecycle()
    val mySubscription by mainViewModel.mySubscription.collectAsStateWithLifecycle()
    val bootstrapError by mainViewModel.bootstrapError.collectAsStateWithLifecycle()
    val actionMessage by mainViewModel.actionMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearMessage()
        }
    }

    val signOutAction = {
        signOutCleanly(credentialManager = credentialManager, scope = scope)
    }

    val profile = (myProfileState as? UiState.Success)?.data
    val isStrictAdmin = mainViewModel.isVerifiedAdminEmail &&
        myPrivateSecurity?.email == DeviceSecurityHelper.ADMIN_EMAIL &&
        myRole?.role == "ADMIN"

    // Device or account restriction gate (admin account exempt)
    val isAccountBanned = profile != null && (profile.status == "BANNED" || profile.status == "SUSPENDED")
    val isDeviceLocked = deviceRestriction?.status == "RESTRICTED"
    if (!mainViewModel.isVerifiedAdminEmail && (isAccountBanned || isDeviceLocked)) {
        var showAppealHelp by remember { mutableStateOf(false) }
        if (showAppealHelp) {
            BackHandler { showAppealHelp = false }
            HelpCenterScreen(
                profile = profile,
                adminSettings = adminSettings,
                myAppeals = myAppeals,
                onSubmitAppeal = { accId, uname, reason, evBase64, type, onSuccessTicket ->
                    mainViewModel.submitAppeal(accId, uname, reason, evBase64, type, onSuccessTicket)
                },
                onBack = { showAppealHelp = false }
            )
        } else {
            RestrictedGateScreen(
                userProfile = profile,
                deviceRestriction = deviceRestriction,
                deviceFingerprint = deviceFingerprint,
                myAppeals = myAppeals,
                onOpenHelpCenter = { showAppealHelp = true },
                onSignOut = signOutAction
            )
        }
        return
    }

    if (profile == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                bootstrapError != null || myProfileState is UiState.Error -> {
                    val errText = bootstrapError
                        ?: (myProfileState as? UiState.Error)?.message
                        ?: "Terjadi kesalahan memuat akun"
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.widthIn(max = 420.dp)
                    ) {
                        Text("Gagal Memuat Sesi", style = MaterialTheme.typography.headlineSmall, color = RoseDanger)
                        Text(errText, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        Button(
                            onClick = { mainViewModel.initializeSession(firebaseUser) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite)
                        ) {
                            Text("Coba Lagi")
                        }
                        OutlinedButton(onClick = signOutAction) {
                            Text("Keluar Akun", color = PureWhite)
                        }
                    }
                }
                else -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = CrimsonPrimary)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Menyiapkan ruang LASAK CHAT...", style = MaterialTheme.typography.bodyLarge, color = PureWhite)
                    }
                }
            }
        }
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showMainChrome = currentRoute in setOf(
        LasakRoutes.HOME,
        LasakRoutes.EXPLORE,
        LasakRoutes.LIVE,
        LasakRoutes.INBOX,
        LasakRoutes.PROFILE
    )
    val unreadNotifications = notifications.count { !it.read }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useRail = showMainChrome && maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = if (showMainChrome) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showMainChrome && !useRail) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        contentColor = PureWhite
                    ) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    val iconVec = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab.route == LasakRoutes.INBOX && unreadNotifications > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = CrimsonPrimary, contentColor = PureWhite) {
                                                    Text(unreadNotifications.coerceAtMost(99).toString())
                                                }
                                            }
                                        ) {
                                            Icon(iconVec, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(iconVec, contentDescription = tab.label)
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = if (tab.route == LasakRoutes.LIVE) CrimsonPrimary else PureWhite,
                                    selectedTextColor = if (tab.route == LasakRoutes.LIVE) CrimsonPrimary else PureWhite,
                                    indicatorColor = ElevatedSlate,
                                    unselectedIconColor = MutedSilver,
                                    unselectedTextColor = MutedSilver
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = CarbonSurface,
                        contentColor = PureWhite
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    val iconVec = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab.route == LasakRoutes.INBOX && unreadNotifications > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = CrimsonPrimary, contentColor = PureWhite) {
                                                    Text(unreadNotifications.coerceAtMost(99).toString())
                                                }
                                            }
                                        ) {
                                            Icon(iconVec, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(iconVec, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CrimsonPrimary,
                                    selectedTextColor = PureWhite,
                                    indicatorColor = ElevatedSlate,
                                    unselectedIconColor = MutedSilver,
                                    unselectedTextColor = MutedSilver
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = LasakRoutes.HOME,
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    composable(LasakRoutes.HOME) {
                        HomeScreen(
                            myProfile = profile,
                            adminSettings = adminSettings,
                            activeLivesState = activeLivesState,
                            onOpenLive = { session -> navController.navigate(LasakRoutes.watchRoute(session.id)) },
                            onGoLiveTab = { navigateToTab(LasakRoutes.LIVE) }
                        )
                    }

                    composable(LasakRoutes.EXPLORE) {
                        ExploreScreen(
                            myProfile = profile,
                            activeUsers = activeUsers,
                            activeLivesState = activeLivesState,
                            onOpenLive = { session -> navController.navigate(LasakRoutes.watchRoute(session.id)) },
                            onToggleFollow = { hostId -> mainViewModel.toggleFollow(hostId) }
                        )
                    }

                    composable(LasakRoutes.LIVE) {
                        HostDashboardScreen(
                            hostQris = myHostQris,
                            myLiveHistory = myLiveHistory,
                            incomingPayments = incomingHostPayments,
                            onSaveHostQris = { img, merchant, note, price, dur ->
                                mainViewModel.saveHostQris(img, merchant, note, price, dur)
                            },
                            onStartLive = { title, cat, mode, freeDur, lockPrice, lockDur, qrisImg, qrisInfo, priv ->
                                mainViewModel.startLiveSession(
                                    title = title,
                                    category = cat,
                                    mode = mode,
                                    freeDurationMinutes = freeDur,
                                    lockPrice = lockPrice,
                                    lockDurationMinutes = lockDur,
                                    qrisImageBase64 = qrisImg,
                                    qrisPaymentInfo = qrisInfo,
                                    privateSession = priv,
                                    onStarted = { newSessionId ->
                                        navController.navigate(LasakRoutes.watchRoute(newSessionId))
                                    }
                                )
                            },
                            onResumeActiveLive = { sess ->
                                navController.navigate(LasakRoutes.watchRoute(sess.id))
                            },
                            onVerifyPayment = { req, approve, reason ->
                                mainViewModel.verifyHostPayment(req, approve, reason)
                            }
                        )
                    }

                    composable(LasakRoutes.INBOX) {
                        InboxScreen(
                            notifications = notifications,
                            onMarkRead = { notifId -> mainViewModel.markNotificationRead(notifId) }
                        )
                    }

                    composable(LasakRoutes.PROFILE) {
                        ProfileScreen(
                            profile = profile,
                            privateSecurity = myPrivateSecurity,
                            userRole = myRole,
                            device = myDevice,
                            adminSettings = adminSettings,
                            subscription = mySubscription,
                            isVerifiedAdminEmail = mainViewModel.isVerifiedAdminEmail,
                            deviceFingerprint = deviceFingerprint,
                            onUpdateProfile = { name, uname, bio, photo, accent, badge ->
                                mainViewModel.updateProfile(name, uname, bio, photo, accent, badge)
                            },
                            onUpdateRecoveryNote = { note -> mainViewModel.updateRecoveryNote(note) },
                            onOpenPremium = { navController.navigate(LasakRoutes.PREMIUM) },
                            onOpenHelpCenter = { navController.navigate(LasakRoutes.HELP) },
                            onOpenSecretAdmin = {
                                if (isStrictAdmin) {
                                    navController.navigate(LasakRoutes.ADMIN_SECRET)
                                }
                            },
                            onSignOut = signOutAction
                        )
                    }

                    composable(
                        route = LasakRoutes.WATCH,
                        arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
                    ) { backEntry ->
                        val sessionId = backEntry.arguments?.getString("sessionId") ?: ""
                        val roomVm: LiveRoomViewModel = viewModel(
                            key = "room_${firebaseUser.uid}_$sessionId",
                            factory = viewModelFactory {
                                initializer {
                                    LiveRoomViewModel(
                                        liveRepo = liveRepo,
                                        authRepo = authRepo,
                                        sessionId = sessionId,
                                        currentUserId = firebaseUser.uid
                                    )
                                }
                            }
                        )
                        LiveRoomScreen(
                            viewModel = roomVm,
                            myProfile = profile,
                            onToggleFollowHost = { hostId -> mainViewModel.toggleFollow(hostId) },
                            onExit = { navController.popBackStack() }
                        )
                    }

                    composable(LasakRoutes.PREMIUM) {
                        PremiumScreen(
                            profile = profile,
                            adminSettings = adminSettings,
                            plans = premiumPlans,
                            myPayments = myPaymentRequests,
                            onSubmitPremiumPayment = { plan, proofBase64, note ->
                                mainViewModel.submitPremiumPayment(plan, proofBase64, note)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(LasakRoutes.HELP) {
                        HelpCenterScreen(
                            profile = profile,
                            adminSettings = adminSettings,
                            myAppeals = myAppeals,
                            onSubmitAppeal = { accId, uname, reason, evBase64, type, onSuccessTicket ->
                                mainViewModel.submitAppeal(accId, uname, reason, evBase64, type, onSuccessTicket)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(LasakRoutes.ADMIN_SECRET) {
                        val adminVm: AdminViewModel? = if (isStrictAdmin) {
                            viewModel(
                                key = "admin_${firebaseUser.uid}",
                                factory = viewModelFactory {
                                    initializer { AdminViewModel(adminRepo = premiumAdminRepo) }
                                }
                            )
                        } else {
                            null
                        }
                        AdminDashboardScreen(
                            isVerifiedAdmin = isStrictAdmin,
                            viewModel = adminVm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
