package com.example

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.core.designsystem.OfflineStatusBanner
import com.example.core.designsystem.PssgmmTheme
import com.example.core.navigation.PssgmmRoute
import com.example.core.security.BiometricUnlockHelper
import com.example.core.security.DeepLinkTarget
import com.example.core.security.DeepLinkValidator
import com.example.core.security.DeviceIntegritySignal
import com.example.features.activities.ActivitiesScreen
import com.example.features.auth.AuthScreen
import com.example.features.community.CommunityScreen
import com.example.features.dashboard.DashboardScreen
import com.example.features.library.AudiobookPlayerScreen
import com.example.features.library.KitabReaderScreen
import com.example.features.library.LibraryScreen
import com.example.features.main.MainViewModel
import com.example.features.membership.DigitalMembershipCardScreen
import com.example.features.membership.MembershipRegistrationScreen
import com.example.features.membership.QrVerificationScannerScreen
import com.example.features.messaging.ChatThreadScreen
import com.example.features.messaging.ConversationsScreen
import com.example.features.messaging.VoiceVideoCallScreen
import com.example.features.profile.InfrastructureDiagnosticsScreen
import com.example.features.profile.NotificationsScreen
import com.example.features.profile.ProfileScreen
import com.example.features.profile.SettingsScreen

private data class TopNavItem(
    val route: PssgmmRoute,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun PssgmmAppRoot(
    viewModel: MainViewModel,
    initialDeepLink: DeepLinkTarget?,
    onDeepLinkConsumed: () -> Unit = {},
    activity: FragmentActivity?
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val authSession by viewModel.authSession.collectAsStateWithLifecycle()
    val memberProfile by viewModel.memberProfile.collectAsStateWithLifecycle()
    val cachedCard by viewModel.cachedCard.collectAsStateWithLifecycle()
    val activeDraft by viewModel.activeDraft.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val readingProgress by viewModel.readingProgress.collectAsStateWithLifecycle()
    val notificationHistory by viewModel.notificationHistory.collectAsStateWithLifecycle()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val remoteUiConfig by viewModel.remoteUiConfig.collectAsStateWithLifecycle()
    val authUi by viewModel.authUi.collectAsStateWithLifecycle()
    val actionBanner by viewModel.actionBanner.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val bookmarkedPostIds by viewModel.bookmarkedPostIds.collectAsStateWithLifecycle()
    val blockedAuthorIds by viewModel.blockedAuthorIds.collectAsStateWithLifecycle()
    val qrVerifyResult by viewModel.qrVerifyResult.collectAsStateWithLifecycle()
    val playerState by viewModel.playbackManager.state.collectAsStateWithLifecycle()
    val realtimeState by viewModel.realtimeClient.connectionState.collectAsStateWithLifecycle()
    val callState by viewModel.webRtcManager.callState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isOnline = remember { isDeviceOnline(context) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            viewModel.syncFcmTokenNow()
        } else {
            viewModel.showBanner("Kebenaran notifikasi ditolak. Anda masih boleh melihat hebahan di Pusat Notifikasi.")
        }
    }

    val topNavItems = remember {
        listOf(
            TopNavItem(PssgmmRoute.Utama, R.string.nav_utama, Icons.Filled.Home, Icons.Outlined.Home, "nav_utama"),
            TopNavItem(PssgmmRoute.Komuniti, R.string.nav_komuniti, Icons.Filled.Groups, Icons.Outlined.Groups, "nav_komuniti"),
            TopNavItem(PssgmmRoute.Pustaka, R.string.nav_pustaka, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_pustaka"),
            TopNavItem(PssgmmRoute.Aktiviti, R.string.nav_aktiviti, Icons.Filled.Event, Icons.Outlined.Event, "nav_aktiviti"),
            TopNavItem(PssgmmRoute.Profil, R.string.nav_profil, Icons.Filled.Person, Icons.Outlined.Person, "nav_profil")
        )
    }

    val isTopLevelRoute = topNavItems.any { item ->
        currentDestination?.hasRoute(item.route::class) == true
    }

    LaunchedEffect(Unit) {
        viewModel.onAppFirstFrameRendered()
    }

    LaunchedEffect(actionBanner) {
        actionBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    fun navigateToTarget(target: DeepLinkTarget) {
        when (target) {
            is DeepLinkTarget.VerifyMembership -> {
                viewModel.verifyScannedQr(target.opaqueRef)
                navController.navigate(PssgmmRoute.QrVerificationScanner)
            }
            is DeepLinkTarget.EventDetail -> {
                navController.navigate(PssgmmRoute.Aktiviti)
            }
            is DeepLinkTarget.Conversation -> {
                navController.navigate(PssgmmRoute.ChatThread(target.conversationId, "Perbualan Ahli"))
            }
            is DeepLinkTarget.IncomingCall -> {
                viewModel.startWebRtcCall(target.peerId, "Panggilan Ahli", target.isVideo)
                navController.navigate(
                    PssgmmRoute.VoiceVideoCall(target.peerId, "Panggilan Ahli", target.isVideo)
                )
            }
            is DeepLinkTarget.MembershipSection -> {
                if (target.tab == "register") {
                    navController.navigate(PssgmmRoute.MembershipRegistration)
                } else {
                    navController.navigate(PssgmmRoute.DigitalMembershipCard)
                }
            }
            is DeepLinkTarget.AnnouncementDetail -> {
                viewModel.onAnnouncementOpened(target.announcementId)
                navController.navigate(PssgmmRoute.Notifications)
            }
            is DeepLinkTarget.OrderSection -> {
                navController.navigate(PssgmmRoute.Aktiviti)
            }
            is DeepLinkTarget.MerchandiseSection -> {
                navController.navigate(PssgmmRoute.Aktiviti)
            }
            DeepLinkTarget.NotificationsCenter -> {
                navController.navigate(PssgmmRoute.Notifications)
            }
        }
    }

    LaunchedEffect(initialDeepLink) {
        if (initialDeepLink != null) {
            navigateToTarget(initialDeepLink)
            onDeepLinkConsumed()
        }
    }

    fun navigateTopTab(route: PssgmmRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    PssgmmTheme(themeMode = preferences.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (isTopLevelRoute && !useNavigationRail) {
                        NavigationBar {
                            topNavItems.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                val label = stringResource(id = item.labelResId)
                                val showBadge = item.route == PssgmmRoute.Profil && unreadNotificationCount > 0
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(item.route) },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (showBadge) {
                                                    Badge {
                                                        Text(
                                                            if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString()
                                                        )
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = label
                                            )
                                        }
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(item.testTag)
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
                    if (isTopLevelRoute && useNavigationRail) {
                        NavigationRail {
                            topNavItems.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                val label = stringResource(id = item.labelResId)
                                val showBadge = item.route == PssgmmRoute.Profil && unreadNotificationCount > 0
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(item.route) },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (showBadge) {
                                                    Badge {
                                                        Text(
                                                            if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString()
                                                        )
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = label
                                            )
                                        }
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                        OfflineStatusBanner(visible = !isOnline)
                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = PssgmmRoute.Utama
                            ) {
                                composable<PssgmmRoute.Utama> {
                                    DashboardScreen(
                                        session = authSession,
                                        profile = memberProfile,
                                        readingProgress = readingProgress,
                                        unreadNotificationCount = unreadNotificationCount,
                                        language = preferences.language,
                                        remoteUiConfig = remoteUiConfig,
                                        onOpenAuth = { navController.navigate(PssgmmRoute.Auth) },
                                        onOpenDigitalCard = { navController.navigate(PssgmmRoute.DigitalMembershipCard) },
                                        onOpenMembershipForm = { navController.navigate(PssgmmRoute.MembershipRegistration) },
                                        onOpenQrScanner = { navController.navigate(PssgmmRoute.QrVerificationScanner) },
                                        onOpenMessages = { navController.navigate(PssgmmRoute.Conversations) },
                                        onOpenNotifications = { navController.navigate(PssgmmRoute.Notifications) },
                                        onOpenBook = { bookId -> navController.navigate(PssgmmRoute.KitabReader(bookId)) },
                                        onOpenAudiobook = { audId -> navController.navigate(PssgmmRoute.AudiobookPlayer(audId)) },
                                        onOpenActivities = { navigateTopTab(PssgmmRoute.Aktiviti) },
                                        onAnnouncementClick = { annId ->
                                            viewModel.onAnnouncementOpened(annId)
                                            navController.navigate(PssgmmRoute.Notifications)
                                        }
                                    )
                                }

                                composable<PssgmmRoute.Komuniti> {
                                    CommunityScreen(
                                        session = authSession,
                                        likedPostIds = likedPostIds,
                                        bookmarkedPostIds = bookmarkedPostIds,
                                        blockedAuthorIds = blockedAuthorIds,
                                        onToggleLike = viewModel::togglePostLike,
                                        onToggleBookmark = viewModel::togglePostBookmark,
                                        onBlockAuthor = viewModel::blockAuthor,
                                        onOpenAuth = { navController.navigate(PssgmmRoute.Auth) },
                                        onShowMessage = viewModel::showBanner
                                    )
                                }

                                composable<PssgmmRoute.Pustaka> {
                                    LibraryScreen(
                                        readingProgress = readingProgress,
                                        playerState = playerState,
                                        onOpenBook = { bookId -> navController.navigate(PssgmmRoute.KitabReader(bookId)) },
                                        onOpenAudiobook = { audId -> navController.navigate(PssgmmRoute.AudiobookPlayer(audId)) },
                                        onToggleMiniPlayPause = viewModel.playbackManager::togglePlayPause
                                    )
                                }

                                composable<PssgmmRoute.Aktiviti> {
                                    ActivitiesScreen(
                                        cartItems = cartItems,
                                        onRsvpEvent = viewModel::rsvpEvent,
                                        onProductViewed = viewModel::onProductViewed,
                                        onAddToCart = viewModel::addToCart,
                                        onRemoveFromCart = viewModel::removeFromCart,
                                        onSubmitOrder = viewModel::submitOrder
                                    )
                                }

                                composable<PssgmmRoute.Profil> {
                                    ProfileScreen(
                                        session = authSession,
                                        profile = memberProfile,
                                        unreadNotificationCount = unreadNotificationCount,
                                        onOpenAuth = { navController.navigate(PssgmmRoute.Auth) },
                                        onSignOut = viewModel::signOut,
                                        onOpenDigitalCard = { navController.navigate(PssgmmRoute.DigitalMembershipCard) },
                                        onOpenRegistration = { navController.navigate(PssgmmRoute.MembershipRegistration) },
                                        onOpenQrScanner = { navController.navigate(PssgmmRoute.QrVerificationScanner) },
                                        onOpenMessages = { navController.navigate(PssgmmRoute.Conversations) },
                                        onOpenNotifications = { navController.navigate(PssgmmRoute.Notifications) },
                                        onOpenSettings = { navController.navigate(PssgmmRoute.Settings) },
                                        onOpenDiagnostics = { navController.navigate(PssgmmRoute.InfrastructureDiagnostics) }
                                    )
                                }

                                composable<PssgmmRoute.Auth> {
                                    AuthScreen(
                                        authUi = authUi,
                                        envStatus = viewModel.repository.getEnvironmentStatus(),
                                        onEmailChange = viewModel::updateAuthEmail,
                                        onPasswordChange = viewModel::updateAuthPassword,
                                        onOtpChange = viewModel::updateAuthOtp,
                                        onSendOtp = viewModel::sendOtp,
                                        onVerifyOtp = viewModel::verifyOtp,
                                        onPasswordSignIn = viewModel::signInWithPassword,
                                        onBiometricUnlockClick = {
                                            if (activity != null && BiometricUnlockHelper.isBiometricAvailable(activity)) {
                                                BiometricUnlockHelper.promptUnlock(
                                                    activity = activity,
                                                    onSuccess = { navController.popBackStack() },
                                                    onCancelledOrError = {}
                                                )
                                            }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<PssgmmRoute.MembershipRegistration> {
                                    MembershipRegistrationScreen(
                                        existingDraft = activeDraft,
                                        initialEmail = authSession?.email.orEmpty(),
                                        onSaveDraft = viewModel::saveMembershipDraft,
                                        onSubmitApplication = viewModel::submitMembershipApplication,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<PssgmmRoute.DigitalMembershipCard> {
                                    DigitalMembershipCardScreen(
                                        profile = memberProfile,
                                        cachedCard = cachedCard,
                                        onOpenRegistration = { navController.navigate(PssgmmRoute.MembershipRegistration) },
                                        onOpenQrScanner = { navController.navigate(PssgmmRoute.QrVerificationScanner) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<PssgmmRoute.QrVerificationScanner> {
                                    QrVerificationScannerScreen(
                                        verificationResult = qrVerifyResult,
                                        onVerifyQr = viewModel::verifyScannedQr,
                                        onClearResult = viewModel::clearQrResult,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<PssgmmRoute.KitabReader> { entry ->
                                    val route = entry.toRoute<PssgmmRoute.KitabReader>()
                                    val bookmarks by viewModel.repository.observeBookmarks(route.bookId)
                                        .collectAsStateWithLifecycle(initialValue = emptyList())
                                    val notes by viewModel.repository.observeNotes(route.bookId)
                                        .collectAsStateWithLifecycle(initialValue = emptyList())
                                    KitabReaderScreen(
                                        bookId = route.bookId,
                                        initialChapterIndex = readingProgress[route.bookId] ?: 0,
                                        fontSizeSp = preferences.kitabFontSizeSp,
                                        readingTheme = preferences.kitabReadingTheme,
                                        bookmarks = bookmarks,
                                        notes = notes,
                                        onFontSizeChange = viewModel::setKitabFontSize,
                                        onReadingThemeChange = viewModel::setKitabTheme,
                                        onBookOpened = { viewModel.onKitabOpened(route.bookId) },
                                        onChapterChanged = { idx ->
                                            viewModel.saveReadingProgress(route.bookId, idx)
                                            viewModel.onChapterOpened(route.bookId, idx + 1)
                                        },
                                        onAddBookmark = { ch -> viewModel.addBookmark(route.bookId, ch) },
                                        onAddNote = { chId, text -> viewModel.addReaderNote(route.bookId, chId, text) },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<PssgmmRoute.AudiobookPlayer> { entry ->
                                    val route = entry.toRoute<PssgmmRoute.AudiobookPlayer>()
                                    AudiobookPlayerScreen(
                                        audiobookId = route.audiobookId,
                                        playerState = playerState,
                                        onPlayTrack = { idx -> viewModel.playAudiobook(route.audiobookId, idx) },
                                        onTogglePlayPause = viewModel.playbackManager::togglePlayPause,
                                        onSeekBack15s = viewModel.playbackManager::seekBack15s,
                                        onSeekForward30s = viewModel.playbackManager::seekForward30s,
                                        onSeekTo = viewModel.playbackManager::seekTo,
                                        onSpeedChange = viewModel.playbackManager::setPlaybackSpeed,
                                        onSleepTimerSelect = viewModel.playbackManager::setSleepTimer,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<PssgmmRoute.Conversations> {
                                    ConversationsScreen(
                                        realtimeState = realtimeState,
                                        onOpenThread = { conv ->
                                            navController.navigate(PssgmmRoute.ChatThread(conv.id, conv.title))
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<PssgmmRoute.ChatThread> { entry ->
                                    val route = entry.toRoute<PssgmmRoute.ChatThread>()
                                    val messages by viewModel.repository.observeConversationMessages(route.conversationId)
                                        .collectAsStateWithLifecycle(initialValue = emptyList())
                                    ChatThreadScreen(
                                        conversationId = route.conversationId,
                                        title = route.title,
                                        messages = messages,
                                        onSendMessage = { text, reply ->
                                            viewModel.sendChatMessage(route.conversationId, text, reply)
                                        },
                                        onRetryMessage = viewModel::retryChatMessage,
                                        onStartAudioCall = {
                                            viewModel.startWebRtcCall(route.conversationId, route.title, isVideo = false)
                                            navController.navigate(
                                                PssgmmRoute.VoiceVideoCall(route.conversationId, route.title, isVideo = false)
                                            )
                                        },
                                        onStartVideoCall = {
                                            viewModel.startWebRtcCall(route.conversationId, route.title, isVideo = true)
                                            navController.navigate(
                                                PssgmmRoute.VoiceVideoCall(route.conversationId, route.title, isVideo = true)
                                            )
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<PssgmmRoute.VoiceVideoCall> {
                                    VoiceVideoCallScreen(
                                        callState = callState,
                                        onToggleMic = viewModel.webRtcManager::toggleMic,
                                        onToggleSpeaker = viewModel.webRtcManager::toggleSpeaker,
                                        onToggleCamera = viewModel.webRtcManager::toggleCamera,
                                        onEndCall = {
                                            viewModel.webRtcManager.endCall()
                                            navController.popBackStack()
                                        }
                                    )
                                }

                                composable<PssgmmRoute.Notifications> {
                                    NotificationsScreen(
                                        notifications = notificationHistory,
                                        hasNotificationPermission = hasNotificationPermission,
                                        onRequestNotificationPermission = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        },
                                        onMarkAllRead = viewModel::markAllNotificationsRead,
                                        onNotificationClick = { item ->
                                            viewModel.markNotificationRead(item.id)
                                            viewModel.onNotificationOpened(item.category)
                                            val parsed = item.deepLinkRoute?.let { raw ->
                                                runCatching { DeepLinkValidator.parse(Uri.parse(raw)) }.getOrNull()
                                            }
                                            if (parsed != null && parsed != DeepLinkTarget.NotificationsCenter) {
                                                navigateToTarget(parsed)
                                            }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<PssgmmRoute.Settings> {
                                    SettingsScreen(
                                        preferences = preferences,
                                        isBiometricHardwareAvailable = BiometricUnlockHelper.isBiometricAvailable(context),
                                        onLanguageChange = viewModel::setLanguage,
                                        onThemeModeChange = viewModel::setThemeMode,
                                        onBiometricChange = viewModel::setBiometricUnlock,
                                        onHideLockscreenPreviewChange = viewModel::setHideLockscreenPreview,
                                        onAnalyticsConsentChange = viewModel::setAnalyticsConsent,
                                        onNotifyCallsChange = viewModel::setNotifyCalls,
                                        onNotifyMessagesChange = viewModel::setNotifyMessages,
                                        onNotifyMembershipChange = viewModel::setNotifyMembership,
                                        onNotifyAnnouncementsChange = viewModel::setNotifyAnnouncements,
                                        onNotifyEventsChange = viewModel::setNotifyEvents,
                                        onNotifyOrdersChange = viewModel::setNotifyOrdersAndPayments,
                                        onNotifyPromotionsChange = viewModel::setNotifyPromotions,
                                        onSyncFcmTokenNow = viewModel::syncFcmTokenNow,
                                        onClearCache = viewModel::clearLocalCache,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<PssgmmRoute.InfrastructureDiagnostics> {
                                    val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
                                    val container = (context.applicationContext as PssgmmApplication).container
                                    InfrastructureDiagnosticsScreen(
                                        envStatus = viewModel.repository.getEnvironmentStatus(),
                                        firebaseStatus = viewModel.repository.getFirebaseInfraStatus(),
                                        remoteUiConfig = remoteUiConfig,
                                        deviceRisk = DeviceIntegritySignal.evaluate(isDebuggable),
                                        hasStoredVaultSession = container.sessionVault.hasStoredSession(),
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isDeviceOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
