package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutFromVelo
import com.example.data.CreateFormat
import com.example.data.Post
import com.example.data.PostType
import com.example.data.SoundTrack
import com.example.data.UserProfile
import com.example.data.AdType
import com.example.data.InboxPreferencesStore
import com.example.data.VeloAdminRepository
import com.example.data.VeloApiClient
import com.example.data.VeloBackendConfig
import com.example.data.VeloExtendedRepository
import com.example.data.VeloRepository
import com.example.data.VeloSoundCatalog
import com.example.ui.components.PostManageSheet
import com.example.ui.components.PostShareSheet
import com.example.ui.components.SaveCollectionsSheet
import com.example.ui.components.VeloCommentsDrawer
import com.example.ui.components.VeloNeonAnimatedIcon
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AppOpenAdOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CreateStudioScreen
import com.example.ui.screens.DuetStudioScreen
import com.example.ui.screens.EditProfileSheet
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.InboxSettingsSheet
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfilePostViewerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoundPageScreen
import com.example.ui.screens.SparksScreen
import com.example.ui.screens.StoryViewerScreen
import com.example.ui.screens.SuspendedAccountScreen
import com.example.ui.screens.VerificationDashboardScreen
import com.example.ui.theme.LocalVeloColors
import com.example.ui.theme.VeloTheme
import com.example.viewmodel.VeloViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class VeloTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    SPARKS("Sparks", Icons.Filled.Bolt, Icons.Outlined.Bolt, "nav_sparks"),
    EXPLORE("Explore", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

private sealed interface VeloDestination {
    data object Settings : VeloDestination
    data object Verification : VeloDestination
    data object AdminPanel : VeloDestination
    data object Notifications : VeloDestination
    data object Inbox : VeloDestination
    data class Chat(val recipient: UserProfile, val conversationId: String) : VeloDestination
    data class Sound(val sound: SoundTrack) : VeloDestination
    data class Author(val authorId: String) : VeloDestination
    data class Tab(val tab: VeloTab) : VeloDestination
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VeloRoot()
        }
    }
}

private data class VeloStartupDeps(
    val db: FirebaseFirestore,
    val apiClient: VeloApiClient,
    val inboxPrefsStore: InboxPreferencesStore
)

@Composable
private fun VeloInstantLaunchFrame() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05050B)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            VeloNeonAnimatedIcon(
                size = 112.dp,
                decodePx = 192,
                showEnergyWaves = true
            )
            Text(
                text = "Velo",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                text = "Fast. Smart. Limitless. ⚡",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF38BDF8),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun VeloRoot() {
    var authChecked by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }

    LaunchedEffect(Unit) {
        // Commit the first lightweight frame immediately so SurfaceSyncGroup never hits the 1000ms timeout
        withFrameNanos { }
        withFrameNanos { }
        val user = withContext(Dispatchers.IO) { Firebase.auth.currentUser }
        currentUser = user
        authChecked = true
    }

    DisposableEffect(authChecked) {
        if (!authChecked) return@DisposableEffect onDispose { }
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        !authChecked -> {
            VeloTheme {
                VeloInstantLaunchFrame()
            }
        }
        user == null -> {
            VeloTheme {
                AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            }
        }
        else -> {
            key(user.uid) {
                VeloAuthenticatedLoader(currentUserId = user.uid)
            }
        }
    }
}

@Composable
private fun VeloAuthenticatedLoader(currentUserId: String) {
    val context = LocalContext.current
    var deps by remember(currentUserId) { mutableStateOf<VeloStartupDeps?>(null) }

    LaunchedEffect(currentUserId) {
        val loaded = withContext(Dispatchers.IO) {
            val app = context.applicationContext
            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
            val apiClient = VeloApiClient(
                config = VeloBackendConfig(app),
                auth = Firebase.auth,
                appContext = app
            )
            val inboxStore = InboxPreferencesStore(app)
            VeloStartupDeps(db = db, apiClient = apiClient, inboxPrefsStore = inboxStore)
        }
        deps = loaded
    }

    val readyDeps = deps
    if (readyDeps == null) {
        VeloTheme {
            VeloInstantLaunchFrame()
        }
    } else {
        VeloAuthenticatedShell(currentUserId = currentUserId, deps = readyDeps)
    }
}

@Composable
private fun VeloAuthenticatedShell(currentUserId: String, deps: VeloStartupDeps) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: VeloViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                VeloViewModel(
                    VeloRepository(deps.db, Firebase.auth, deps.apiClient),
                    VeloExtendedRepository(deps.db),
                    VeloAdminRepository(deps.db),
                    currentUserId
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeCommentPostId by viewModel.activeCommentPostId.collectAsStateWithLifecycle()
    val activeComments by viewModel.activeComments.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val backendStatus by viewModel.backendStatus.collectAsStateWithLifecycle()
    val backendConfig by viewModel.backendConfig.collectAsStateWithLifecycle()
    val isTestingBackend by viewModel.isTestingBackend.collectAsStateWithLifecycle()
    val settingsSyncBanner by viewModel.settingsSyncBanner.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val activeAds by viewModel.activeAds.collectAsStateWithLifecycle()
    val myAdLikes by viewModel.myAdLikes.collectAsStateWithLifecycle()
    val myVerificationRequests by viewModel.myVerificationRequests.collectAsStateWithLifecycle()
    val appOpenAdDismissed by viewModel.appOpenAdDismissed.collectAsStateWithLifecycle()
    val allAdsAdmin by viewModel.allAdsAdmin.collectAsStateWithLifecycle()
    val allVerificationRequestsAdmin by viewModel.allVerificationRequestsAdmin.collectAsStateWithLifecycle()
    val allProfilesAdmin by viewModel.allProfilesAdmin.collectAsStateWithLifecycle()
    val allPostsAdmin by viewModel.allPostsAdmin.collectAsStateWithLifecycle()
    val allProblemReportsAdmin by viewModel.allProblemReportsAdmin.collectAsStateWithLifecycle()
    val allModerationReportsAdmin by viewModel.allModerationReportsAdmin.collectAsStateWithLifecycle()

    val isAdmin = viewModel.isAdminUser
    val adsAllowedForUser = viewModel.shouldShowAds(uiState.profile, appConfig)
    val appOpenAd = remember(activeAds, adsAllowedForUser, appOpenAdDismissed) {
        if (!adsAllowedForUser || appOpenAdDismissed) null
        else activeAds.firstOrNull { it.typeEnum == AdType.APP_OPEN }
    }
    val feedAds = remember(activeAds, adsAllowedForUser) {
        if (!adsAllowedForUser) emptyList()
        else activeAds.filter { it.typeEnum == AdType.FEED_CARD || it.typeEnum == AdType.BANNER }
    }

    var currentTab by remember { mutableStateOf(VeloTab.HOME) }
    var showCreateStudio by remember { mutableStateOf(false) }
    var createInitialFormat by remember { mutableStateOf(CreateFormat.SPARK) }
    var createInitialSound by remember { mutableStateOf(VeloSoundCatalog.first()) }
    var viewingStoryGroupIndex by remember { mutableStateOf<Int?>(null) }
    var showQuickEditProfile by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showVerification by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showInbox by remember { mutableStateOf(false) }
    var activeChatTarget by remember { mutableStateOf<UserProfile?>(null) }
    var activeChatConvId by remember { mutableStateOf("") }
    var viewingAuthorId by remember { mutableStateOf<String?>(null) }
    var activeSound by remember { mutableStateOf<SoundTrack?>(null) }
    var duetTargetPost by remember { mutableStateOf<Post?>(null) }
    var shareTargetPost by remember { mutableStateOf<Post?>(null) }
    var manageTargetPost by remember { mutableStateOf<Post?>(null) }
    var collectionTargetPostId by remember { mutableStateOf<String?>(null) }
    var activeViewerState by remember { mutableStateOf<Triple<String, List<Post>, Int>?>(null) }
    val inboxPrefsStore = deps.inboxPrefsStore
    val inboxPrefs by inboxPrefsStore.state.collectAsStateWithLifecycle()
    var showInboxSettings by remember { mutableStateOf(false) }
    var chatSearchTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(showAdminPanel) {
        viewModel.setAdminPanelOpen(showAdminPanel)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val openChatWith: (UserProfile) -> Unit = { user ->
        val cid = viewModel.openConversationWith(user.userId)
        activeChatConvId = cid
        activeChatTarget = user
    }

    val openCreateWith: (CreateFormat, SoundTrack) -> Unit = { format, sound ->
        createInitialFormat = format
        createInitialSound = sound
        showCreateStudio = true
    }

    val openOriginalPost: (String) -> Unit = { originalId ->
        val found = uiState.combinedVisiblePosts.firstOrNull { it.id == originalId }
        if (found == null) {
            viewModel.emitToast("Original post is unavailable or private")
        } else if (found.type == PostType.SPARK) {
            viewingAuthorId = null
            showNotifications = false
            showInbox = false
            activeChatTarget = null
            viewModel.closeConversation()
            activeSound = null
            currentTab = VeloTab.SPARKS
            viewModel.openComments(found.id)
        } else {
            viewModel.openComments(found.id)
        }
    }

    val clearOverlays = {
        showSettings = false
        showVerification = false
        showAdminPanel = false
        showNotifications = false
        showInbox = false
        activeChatTarget = null
        viewModel.closeConversation()
        viewingAuthorId = null
        activeSound = null
    }

    val chatRecipient = activeChatTarget
    val currentSound = activeSound
    val currentAuthorId = viewingAuthorId
    val showingChat = chatRecipient != null
    val showingSubScreen = showSettings || showVerification || showAdminPanel || showNotifications || showInbox || showingChat || currentAuthorId != null || currentSound != null
    val destination: VeloDestination = when {
        showAdminPanel -> VeloDestination.AdminPanel
        showVerification -> VeloDestination.Verification
        showSettings -> VeloDestination.Settings
        chatRecipient != null -> VeloDestination.Chat(chatRecipient, activeChatConvId)
        showInbox -> VeloDestination.Inbox
        showNotifications -> VeloDestination.Notifications
        currentSound != null -> VeloDestination.Sound(currentSound)
        currentAuthorId != null -> VeloDestination.Author(currentAuthorId)
        else -> VeloDestination.Tab(currentTab)
    }

    VeloTheme(
        themeMode = uiState.settings.themeMode,
        languageCode = uiState.settings.languageCode
    ) {
    val suspendedProfile = uiState.profile?.takeIf { it.isSuspended && !isAdmin }
    if (suspendedProfile != null) {
        SuspendedAccountScreen(
            profile = suspendedProfile,
            onSubmitAppeal = viewModel::submitSuspensionAppeal,
            onSignOut = {
                viewModel.emitToast("Signing out...")
                signOutFromVelo(CredentialManager.create(context), scope)
            }
        )
        return@VeloTheme
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = if (currentTab == VeloTab.SPARKS && !showingSubScreen) {
                WindowInsets(0, 0, 0, 0)
            } else {
                WindowInsets.safeDrawing
            },
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (isExpanded) 16.dp else 88.dp)
                )
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded && !showingChat) {
                    VeloNavigationRail(
                        currentTab = currentTab,
                        onSelectTab = {
                            clearOverlays()
                            currentTab = it
                        },
                        onCreateClick = {
                            openCreateWith(CreateFormat.SPARK, VeloSoundCatalog.first())
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(
                            top = if (currentTab == VeloTab.SPARKS && !showingSubScreen) 0.dp else innerPadding.calculateTopPadding(),
                            start = innerPadding.calculateLeftPadding(LayoutDirection.Ltr),
                            end = innerPadding.calculateRightPadding(LayoutDirection.Ltr)
                        ),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AnimatedContent(
                        targetState = destination,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "velo_screen_switch"
                    ) { dest ->
                        when (dest) {
                            VeloDestination.Verification -> {
                                VerificationDashboardScreen(
                                    profile = uiState.profile,
                                    appConfig = appConfig,
                                    myRequests = myVerificationRequests,
                                    isBusy = isBusy,
                                    onBack = { showVerification = false },
                                    onSubmitRequest = { plan, txnId, sender, anim, country, proofKey, note, onDone ->
                                        viewModel.submitVerificationRequest(plan, txnId, sender, anim, country, proofKey, note, onDone)
                                    },
                                    onToggleHideAds = viewModel::setMyHideAds,
                                    onSelectMyAnimation = viewModel::setMyNameAnimation,
                                    onSelectMyCountry = viewModel::setMyVerifiedCountry,
                                    onToast = viewModel::emitToast
                                )
                            }
                            VeloDestination.AdminPanel -> {
                                AdminPanelScreen(
                                    isAdmin = isAdmin,
                                    appConfig = appConfig,
                                    allProfiles = allProfilesAdmin,
                                    allPosts = allPostsAdmin,
                                    allVerificationRequests = allVerificationRequestsAdmin,
                                    allAds = allAdsAdmin,
                                    allProblemReports = allProblemReportsAdmin,
                                    allModerationReports = allModerationReportsAdmin,
                                    isBusy = isBusy,
                                    onBack = { showAdminPanel = false },
                                    onApproveRequest = { req, plan, anim, country, note ->
                                        viewModel.approveVerificationRequest(req, plan, anim, country, note)
                                    },
                                    onRejectRequest = { req, note ->
                                        viewModel.rejectVerificationRequest(req, note)
                                    },
                                    onSetUserVerification = { uid, uname, verified, plan, anim, country ->
                                        viewModel.setUserVerificationDirect(uid, uname, verified, plan, anim, country)
                                    },
                                    onSetUserAnimation = viewModel::setUserNameAnimationAdmin,
                                    onSetUserSuspended = { uid, uname, suspended, reason ->
                                        viewModel.setUserSuspended(uid, uname, suspended, reason)
                                    },
                                    onUpsertAd = { id, title, body, type, media, cta, url, dur, active, onDone ->
                                        viewModel.upsertAd(id, title, body, type, media, cta, url, dur, active, onDone)
                                    },
                                    onToggleAdActive = viewModel::toggleAdActive,
                                    onDeleteAd = viewModel::deleteAd,
                                    onUpdateAppConfig = viewModel::updateAppConfig,
                                    onUpdateProblemReportStatus = viewModel::updateProblemReportStatus,
                                    onAdminDeletePost = viewModel::adminDeletePost,
                                    onDeleteModerationReport = viewModel::deleteModerationReport,
                                    onOpenUserProfile = { user ->
                                        showAdminPanel = false
                                        viewingAuthorId = user.userId
                                    },
                                    onOpenPostsViewer = { title, posts, idx ->
                                        activeViewerState = Triple(title, posts, idx)
                                    },
                                    onToast = viewModel::emitToast
                                )
                            }
                            VeloDestination.Settings -> {
                                SettingsScreen(
                                    uiState = uiState,
                                    currentUserId = currentUserId,
                                    onBack = { showSettings = false },
                                    onOpenEditProfile = { showQuickEditProfile = true },
                                    onPrivateAccountChange = viewModel::setPrivateAccount,
                                    onToggleSetting = viewModel::setSettingBoolean,
                                    onWhoCanDmChange = viewModel::setWhoCanDm,
                                    onWhoCanCommentChange = viewModel::setWhoCanComment,
                                    onWhoCanViewStoriesChange = viewModel::setWhoCanViewStories,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onLanguageModeChange = viewModel::setLanguageMode,
                                    onUnblockUser = viewModel::unblockUser,
                                    onToggleRestrict = viewModel::toggleRestrictUser,
                                    onAddMutedWord = viewModel::addMutedWord,
                                    onRemoveMutedWord = viewModel::removeMutedWord,
                                    onSubmitProblem = viewModel::submitProblemReport,
                                    onResetPreferences = viewModel::resetPreferences,
                                    onToast = viewModel::emitToast,
                                    onSignOut = {
                                        viewModel.emitToast("Signing out...")
                                        signOutFromVelo(CredentialManager.create(context), scope)
                                    },
                                    backendConfig = backendConfig,
                                    backendStatus = backendStatus,
                                    isTestingBackend = isTestingBackend,
                                    settingsSyncBanner = settingsSyncBanner,
                                    onSaveBackendConfig = viewModel::saveBackendConfig,
                                    onTestBackendConnection = viewModel::testBackendConnection,
                                    onResetBackendConfig = viewModel::resetBackendConfig,
                                    isAdmin = isAdmin,
                                    onOpenVerification = { showVerification = true },
                                    onOpenAdminPanel = { showAdminPanel = true },
                                    onToggleHideAds = viewModel::setMyHideAds
                                )
                            }
                            VeloDestination.Inbox -> {
                                InboxScreen(
                                    currentUserId = currentUserId,
                                    settings = uiState.settings,
                                    inboxPrefs = inboxPrefs,
                                    conversations = uiState.conversations,
                                    allProfiles = uiState.allProfiles,
                                    followedIds = uiState.followedIds,
                                    blockedIds = uiState.blockedUserIds,
                                    onBack = { showInbox = false },
                                    onOpenChat = { user -> openChatWith(user) },
                                    onOpenInboxSettings = { showInboxSettings = true },
                                    onTogglePinConversation = { cid ->
                                        val wasPinned = cid in inboxPrefs.pinnedConversationIds
                                        inboxPrefsStore.togglePinned(cid)
                                        viewModel.emitToast(if (wasPinned) "Chat unpinned" else "Chat pinned to top")
                                    },
                                    onOpenSettings = {
                                        showInbox = false
                                        showSettings = true
                                    }
                                )
                            }
                            is VeloDestination.Chat -> {
                                ChatScreen(
                                    recipient = dest.recipient,
                                    currentUserId = currentUserId,
                                    conversationId = dest.conversationId,
                                    showActivityStatus = uiState.settings.showActivityStatus,
                                    inboxPrefs = inboxPrefs,
                                    messagesState = activeMessages,
                                    externalSearchTrigger = chatSearchTrigger,
                                    onBack = {
                                        activeChatTarget = null
                                        viewModel.closeConversation()
                                    },
                                    onSendMessage = { text, mediaKey, mediaType ->
                                        viewModel.sendChatMessage(
                                            recipient = dest.recipient,
                                            text = text,
                                            mediaKey = mediaKey,
                                            mediaType = mediaType
                                        )
                                    },
                                    onDeleteMessage = viewModel::deleteChatMessage,
                                    onOpenAuthor = { authorId ->
                                        activeChatTarget = null
                                        viewModel.closeConversation()
                                        showInbox = false
                                        viewingAuthorId = authorId
                                    },
                                    onOpenChatSettings = { showInboxSettings = true },
                                    onToast = viewModel::emitToast
                                )
                            }
                            VeloDestination.Notifications -> {
                                NotificationsScreen(
                                    notifications = uiState.notifications,
                                    followedIds = uiState.followedIds,
                                    onBack = { showNotifications = false },
                                    onMarkAllRead = viewModel::markAllNotificationsRead,
                                    onFollowBack = viewModel::toggleFollowByAuthor,
                                    onOpenAuthor = { authorId ->
                                        showNotifications = false
                                        viewingAuthorId = authorId
                                    },
                                    onOpenPost = { postId ->
                                        showNotifications = false
                                        openOriginalPost(postId)
                                    }
                                )
                            }
                            is VeloDestination.Sound -> {
                                val sound = dest.sound
                                val matchingSparks = remember(uiState.sparksFeed, sound.id) {
                                    uiState.sparksFeed.filter { it.soundId == sound.id }
                                }
                                SoundPageScreen(
                                    sound = sound,
                                    postsUsingSound = matchingSparks,
                                    onBack = { activeSound = null },
                                    onUseSound = { chosen ->
                                        activeSound = null
                                        openCreateWith(CreateFormat.SPARK, chosen)
                                    },
                                    onOpenSpark = {
                                        activeSound = null
                                        currentTab = VeloTab.SPARKS
                                    }
                                )
                            }
                            is VeloDestination.Author -> {
                                ProfileScreen(
                                    uiState = uiState,
                                    currentUserId = currentUserId,
                                    isBusy = isBusy,
                                    viewingUserId = dest.authorId,
                                    onBack = { viewingAuthorId = null },
                                    onOpenSettings = { showSettings = true },
                                    onFollowTarget = viewModel::toggleFollow,
                                    onMessageTarget = { user -> openChatWith(user) },
                                    onBlockTarget = viewModel::blockUser,
                                    onSaveEditProfileFull = viewModel::updateProfileFull,
                                    onComment = { viewModel.openComments(it.id) },
                                    onManagePost = { manageTargetPost = it },
                                    onOpenPostViewer = { title, posts, idx ->
                                        activeViewerState = Triple(title, posts, idx)
                                    },
                                    onOpenCreate = {
                                        openCreateWith(CreateFormat.SPARK, VeloSoundCatalog.first())
                                    }
                                )
                            }
                            is VeloDestination.Tab -> when (dest.tab) {
                                VeloTab.HOME -> {
                                    HomeScreen(
                                        uiState = uiState,
                                        currentUserId = currentUserId,
                                        onLike = viewModel::toggleLike,
                                        onSave = viewModel::toggleSave,
                                        onRepost = viewModel::toggleRepost,
                                        onShare = { shareTargetPost = it },
                                        onManagePost = { manageTargetPost = it },
                                        onComment = { viewModel.openComments(it.id) },
                                        onFollowAuthor = viewModel::toggleFollowByAuthor,
                                        onOpenAuthor = { viewingAuthorId = it },
                                        onOpenOriginalPost = openOriginalPost,
                                        onOpenNotifications = { showNotifications = true },
                                        onOpenInbox = { showInbox = true },
                                        onOpenCreateStory = {
                                            openCreateWith(CreateFormat.STORY, VeloSoundCatalog.first())
                                        },
                                        onOpenStoryGroup = { groupIdx ->
                                            viewingStoryGroupIndex = groupIdx
                                        },
                                        onNavigateExplore = { currentTab = VeloTab.EXPLORE },
                                        onNavigateSparks = { currentTab = VeloTab.SPARKS },
                                        onSeedShowcase = viewModel::seedStarterShowcase,
                                        feedAds = feedAds,
                                        myAdLikes = myAdLikes,
                                        onAdView = viewModel::recordAdView,
                                        onAdClick = viewModel::recordAdClick,
                                        onAdLike = viewModel::toggleAdLike,
                                        onOpenVerification = { showVerification = true },
                                        onOpenPostViewer = { title, posts, idx ->
                                            activeViewerState = Triple(title, posts, idx)
                                        }
                                    )
                                }
                                VeloTab.SPARKS -> {
                                    Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                                        SparksScreen(
                                            uiState = uiState,
                                            currentUserId = currentUserId,
                                            onLike = viewModel::toggleLike,
                                            onSave = viewModel::toggleSave,
                                            onRepost = viewModel::toggleRepost,
                                            onShare = { shareTargetPost = it },
                                            onManagePost = { manageTargetPost = it },
                                            onComment = { viewModel.openComments(it.id) },
                                            onFollowAuthor = viewModel::toggleFollowByAuthor,
                                            onOpenAuthor = { viewingAuthorId = it },
                                            onOpenSound = { activeSound = it },
                                            onOpenOriginalPost = openOriginalPost,
                                            onOpenCreate = {
                                                openCreateWith(CreateFormat.SPARK, VeloSoundCatalog.first())
                                            },
                                            onSeedShowcase = viewModel::seedStarterShowcase,
                                            onPostViewed = viewModel::recordPostView
                                        )
                                    }
                                }
                                VeloTab.EXPLORE -> {
                                    ExploreScreen(
                                        uiState = uiState,
                                        currentUserId = currentUserId,
                                        onFollowUser = viewModel::toggleFollow,
                                        onOpenAuthor = { viewingAuthorId = it },
                                        onOpenSparks = { currentTab = VeloTab.SPARKS },
                                        onOpenSound = { activeSound = it },
                                        onComment = { viewModel.openComments(it.id) },
                                        onLike = viewModel::toggleLike,
                                        onSeedShowcase = viewModel::seedStarterShowcase
                                    )
                                }
                                VeloTab.PROFILE -> {
                                    ProfileScreen(
                                        uiState = uiState,
                                        currentUserId = currentUserId,
                                        isBusy = isBusy,
                                        viewingUserId = null,
                                        onBack = null,
                                        onOpenSettings = { showSettings = true },
                                        onFollowTarget = viewModel::toggleFollow,
                                        onMessageTarget = { user -> openChatWith(user) },
                                        onBlockTarget = viewModel::blockUser,
                                        onSaveEditProfileFull = viewModel::updateProfileFull,
                                        onComment = { viewModel.openComments(it.id) },
                                        onManagePost = { manageTargetPost = it },
                                        onOpenPostViewer = { title, posts, idx ->
                                            activeViewerState = Triple(title, posts, idx)
                                        },
                                        onOpenCreate = {
                                            openCreateWith(CreateFormat.SPARK, VeloSoundCatalog.first())
                                        },
                                        isAdmin = isAdmin,
                                        onOpenVerification = { showVerification = true },
                                        onOpenAdminPanel = { showAdminPanel = true }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!isExpanded && !showingChat && !showCreateStudio && viewingStoryGroupIndex == null && duetTargetPost == null && activeViewerState == null) {
            VeloBottomBar(
                currentTab = currentTab,
                onSelectTab = {
                    clearOverlays()
                    currentTab = it
                },
                onCreateClick = {
                    openCreateWith(CreateFormat.SPARK, VeloSoundCatalog.first())
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        val duetTarget = duetTargetPost
        if (duetTarget != null) {
            DuetStudioScreen(
                originalPost = duetTarget,
                isBusy = isBusy,
                onClose = { duetTargetPost = null },
                onPublishDuet = { caption, mediaKey, layout, filter ->
                    viewModel.publishDuetSpark(
                        original = duetTarget,
                        caption = caption,
                        mediaKey = mediaKey,
                        layout = layout,
                        filter = filter,
                        onPublished = {
                            duetTargetPost = null
                            clearOverlays()
                            currentTab = VeloTab.SPARKS
                        }
                    )
                }
            )
        }

        if (showCreateStudio) {
            CreateStudioScreen(
                hdUploadEnabled = uiState.settings.hdUpload,
                allowSparksRemixGlobal = uiState.settings.allowSparksRemix,
                isBusy = isBusy,
                initialFormat = createInitialFormat,
                initialSound = createInitialSound,
                onClose = { showCreateStudio = false },
                onPublishPost = { type, caption, mediaKey, duration, sound, allowComments, allowDuet, editOptions ->
                    viewModel.createPost(
                        postType = type,
                        caption = caption,
                        mediaKey = mediaKey,
                        durationSec = duration,
                        sound = sound,
                        allowComments = allowComments,
                        allowDuet = allowDuet,
                        editOptions = editOptions
                    ) {
                        showCreateStudio = false
                        clearOverlays()
                        currentTab = if (type == PostType.SPARK) VeloTab.SPARKS else VeloTab.HOME
                    }
                },
                onPublishStory = { mediaKey, mediaType, caption, editOptions ->
                    viewModel.createStory(
                        mediaKey = mediaKey,
                        mediaType = mediaType,
                        caption = caption,
                        editOptions = editOptions
                    ) {
                        showCreateStudio = false
                        clearOverlays()
                        currentTab = VeloTab.HOME
                    }
                }
            )
        }

        val storyGroupIdx = viewingStoryGroupIndex
        if (storyGroupIdx != null) {
            StoryViewerScreen(
                groups = uiState.storyGroups,
                initialGroupIndex = storyGroupIdx,
                currentUserId = currentUserId,
                likedStoryIds = uiState.likedStoryIds,
                onClose = { viewingStoryGroupIndex = null },
                onToggleLike = viewModel::toggleStoryLike,
                onReply = { story, text, onDone ->
                    viewModel.replyToStory(story, text, onDone)
                },
                onDeleteStory = { storyId ->
                    viewModel.deleteStory(storyId)
                },
                onOpenAuthor = { authorId ->
                    viewingStoryGroupIndex = null
                    viewingAuthorId = authorId
                }
            )
        }

        // Full-screen App-Open Ad overlay (shown right on launch with top Skip button)
        if (appOpenAd != null && !showAdminPanel && !showVerification && !showCreateStudio && activeViewerState == null) {
            AppOpenAdOverlay(
                ad = appOpenAd,
                isLiked = myAdLikes.contains(appOpenAd.id),
                onRecordView = viewModel::recordAdView,
                onSkip = viewModel::recordAdSkip,
                onClickCta = viewModel::recordAdClick,
                onToggleLike = viewModel::toggleAdLike,
                onOpenVerification = { showVerification = true },
                onFinish = viewModel::dismissAppOpenAd
            )
        }

        // Full-screen Instagram-style swipeable viewer for Profile & Admin videos/posts
        val viewerState = activeViewerState
        if (viewerState != null) {
            val (viewerTitle, initialPosts, initialIdx) = viewerState
            val livePostMap = remember(uiState.combinedVisiblePosts, allPostsAdmin) {
                buildMap {
                    allPostsAdmin.forEach { put(it.id, it) }
                    uiState.combinedVisiblePosts.forEach { put(it.id, it) }
                }
            }
            val livePosts = remember(initialPosts, livePostMap) {
                initialPosts.map { livePostMap[it.id] ?: it }
            }
            val liveProfilesMap = remember(uiState.profileById, allProfilesAdmin) {
                buildMap {
                    allProfilesAdmin.forEach { put(it.userId, it) }
                    putAll(uiState.profileById)
                }
            }
            ProfilePostViewerScreen(
                posts = livePosts,
                initialIndex = initialIdx,
                profilesById = liveProfilesMap,
                currentUserId = currentUserId,
                followedIds = uiState.followedIds,
                likedPostIds = uiState.likedPostIds,
                savedPostIds = uiState.savedPostIds,
                repostedPostIds = uiState.repostedPostIds,
                titleLabel = viewerTitle,
                onClose = { activeViewerState = null },
                onPostViewed = viewModel::recordPostView,
                onLike = viewModel::toggleLike,
                onComment = { viewModel.openComments(it.id) },
                onRepost = viewModel::toggleRepost,
                onSave = viewModel::toggleSave,
                onShare = { shareTargetPost = it },
                onManagePost = { manageTargetPost = it },
                onFollowAuthor = viewModel::toggleFollowByAuthor,
                onOpenAuthor = { authorId ->
                    activeViewerState = null
                    showAdminPanel = false
                    viewingAuthorId = authorId
                }
            )
        }
    }

    val commentPost = remember(activeCommentPostId, uiState.combinedVisiblePosts, allPostsAdmin) {
        activeCommentPostId?.let { id ->
            uiState.combinedVisiblePosts.firstOrNull { it.id == id }
                ?: allPostsAdmin.firstOrNull { it.id == id }
        }
    }
    if (commentPost != null) {
        VeloCommentsDrawer(
            post = commentPost,
            currentUserId = currentUserId,
            isFollowingAuthor = uiState.followedIds.contains(commentPost.authorId),
            commentsState = activeComments,
            myReactions = uiState.myCommentReactions,
            profilesById = uiState.profileById,
            onDismiss = viewModel::closeComments,
            onAddComment = { text, parentId, replyToUser, stickerTag, onDone ->
                viewModel.addComment(commentPost, text, parentId, replyToUser, stickerTag, onDone)
            },
            onEditComment = { commentId, newText, onDone ->
                viewModel.editComment(commentPost.id, commentId, newText, onDone)
            },
            onPinComment = { commentId, pinned ->
                viewModel.pinComment(commentPost.id, commentId, pinned)
            },
            onDeleteComment = { commentId ->
                viewModel.deleteComment(commentPost, commentId)
            },
            onReact = { comment, reaction ->
                viewModel.toggleCommentReaction(comment, reaction)
            },
            onReport = { commentId, reason ->
                viewModel.reportItem("comment", commentId, reason)
            }
        )
    }

    val sharePost = shareTargetPost
    if (sharePost != null) {
        PostShareSheet(
            post = sharePost,
            isReposted = uiState.repostedPostIds.contains(sharePost.id),
            creators = uiState.allProfiles,
            currentUserId = currentUserId,
            onDismiss = { shareTargetPost = null },
            onCopyLink = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(
                    ClipData.newPlainText("Velo link", "https://velo.app/${sharePost.type.wireValue}/${sharePost.id}")
                )
                viewModel.recordShare(sharePost)
                viewModel.emitToast("Link copied to clipboard")
                shareTargetPost = null
            },
            onSendToDm = { friend ->
                viewModel.sendToDm(friend, sharePost, "Check out this ${sharePost.type.label} on Velo!")
                shareTargetPost = null
            },
            onDownload = {
                viewModel.emitToast("${sharePost.type.label} saved to Velo Downloads")
                shareTargetPost = null
            },
            onRepost = {
                viewModel.toggleRepost(sharePost)
                shareTargetPost = null
            },
            onRepostToStory = {
                viewModel.sharePostToStory(sharePost)
                viewModel.recordShare(sharePost)
                shareTargetPost = null
            },
            onOpenDuet = {
                shareTargetPost = null
                duetTargetPost = sharePost
            },
            onOpenCollections = {
                shareTargetPost = null
                collectionTargetPostId = sharePost.id
            },
            onNotInterested = {
                viewModel.markNotInterested(sharePost.id)
                shareTargetPost = null
            },
            onReport = { reason ->
                viewModel.reportItem("post", sharePost.id, reason)
                shareTargetPost = null
            }
        )
    }

    val managePost = manageTargetPost
    if (managePost != null) {
        PostManageSheet(
            post = managePost,
            onDismiss = { manageTargetPost = null },
            onSaveChanges = { caption, allowComments, hideLikes, pinned, allowDuet ->
                viewModel.updatePostManagement(
                    postId = managePost.id,
                    caption = caption,
                    allowComments = allowComments,
                    hideLikeCount = hideLikes,
                    pinnedOnProfile = pinned,
                    allowDuet = allowDuet
                ) {
                    manageTargetPost = null
                }
            },
            onDelete = {
                viewModel.deletePost(managePost.id)
                manageTargetPost = null
            }
        )
    }

    val collectionPostId = collectionTargetPostId
    if (collectionPostId != null) {
        SaveCollectionsSheet(
            postId = collectionPostId,
            collections = uiState.savedCollections,
            onDismiss = { collectionTargetPostId = null },
            onCreateCollection = { name -> viewModel.createCollection(name, collectionPostId) },
            onToggleInCollection = { col -> viewModel.togglePostInCollection(col, collectionPostId) }
        )
    }

    if (showInboxSettings) {
        InboxSettingsSheet(
            prefs = inboxPrefs,
            settings = uiState.settings,
            blockedCount = uiState.blockedUserIds.size,
            activeConversationId = activeChatTarget?.let { activeChatConvId },
            activeRecipient = activeChatTarget,
            onDismiss = { showInboxSettings = false },
            onUpdatePrefs = { transform -> inboxPrefsStore.update(transform) },
            onResetWallpaper = { inboxPrefsStore.resetWallpaper() },
            onWhoCanDmChange = viewModel::setWhoCanDm,
            onToggleSetting = viewModel::setSettingBoolean,
            onTogglePinConversation = { cid -> inboxPrefsStore.togglePinned(cid) },
            onToggleMuteConversation = { cid -> inboxPrefsStore.toggleMuted(cid) },
            onTriggerInChatSearch = { chatSearchTrigger += 1 },
            onOpenProfile = { authorId ->
                activeChatTarget = null
                viewModel.closeConversation()
                showInbox = false
                viewingAuthorId = authorId
            },
            onBlockUser = { user ->
                viewModel.blockUser(user)
                activeChatTarget = null
                viewModel.closeConversation()
            },
            onReportUser = { user ->
                viewModel.reportItem("user", user.userId, "Reported from Velo Messages chat menu")
            },
            onOpenAppSettings = {
                activeChatTarget = null
                viewModel.closeConversation()
                showInbox = false
                showSettings = true
            },
            onToast = viewModel::emitToast
        )
    }

    val editableProfile = uiState.profile
    if (showQuickEditProfile && editableProfile != null) {
        EditProfileSheet(
            profile = editableProfile,
            isBusy = isBusy,
            onDismiss = { showQuickEditProfile = false },
            onSave = { displayName, username, bio, avatarKey, coverKey, pronouns, category, website, location, dob, gender, yt, ig, tt, x ->
                viewModel.updateProfileFull(
                    displayName = displayName,
                    username = username,
                    bio = bio,
                    avatarKey = avatarKey,
                    coverKey = coverKey,
                    pronouns = pronouns,
                    category = category,
                    website = website,
                    location = location,
                    dateOfBirth = dob,
                    gender = gender,
                    socialYoutube = yt,
                    socialInstagram = ig,
                    socialTiktok = tt,
                    socialX = x,
                    onDone = { showQuickEditProfile = false }
                )
            }
        )
    }
    }
}

@Composable
private fun VeloBottomBar(
    currentTab: VeloTab,
    onSelectTab: (VeloTab) -> Unit,
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, LocalVeloColors.current.glassBorderStrong),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavItem(VeloTab.HOME, currentTab == VeloTab.HOME) { onSelectTab(VeloTab.HOME) }
            BottomNavItem(VeloTab.SPARKS, currentTab == VeloTab.SPARKS) { onSelectTab(VeloTab.SPARKS) }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary, LocalVeloColors.current.cyan)
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = Color.White),
                        onClick = onCreateClick
                    )
                    .testTag("nav_create"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create post", tint = Color.White, modifier = Modifier.size(26.dp))
            }

            BottomNavItem(VeloTab.EXPLORE, currentTab == VeloTab.EXPLORE) { onSelectTab(VeloTab.EXPLORE) }
            BottomNavItem(VeloTab.PROFILE, currentTab == VeloTab.PROFILE) { onSelectTab(VeloTab.PROFILE) }
        }
    }
}

@Composable
private fun BottomNavItem(
    tab: VeloTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .size(width = 62.dp, height = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .testTag(tab.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(23.dp)
        )
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint
        )
    }
}

@Composable
private fun VeloNavigationRail(
    currentTab: VeloTab,
    onSelectTab: (VeloTab) -> Unit,
    onCreateClick: () -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxHeight().border(1.dp, LocalVeloColors.current.glassBorder)
    ) {
        VeloTab.entries.forEach { tab ->
            NavigationRailItem(
                selected = currentTab == tab,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label
                    )
                },
                label = { Text(tab.label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
            if (tab == VeloTab.SPARKS) {
                Box(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onCreateClick)
                        .testTag("rail_create"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Create post", tint = Color.White)
                }
            }
        }
    }
}
