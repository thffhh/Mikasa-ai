package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.UiState
import com.example.core.configureAppCheck
import com.example.data.ai.MikasaAiEngine
import com.example.ui.components.FloatingCompanionBubble
import com.example.data.repository.WorkspaceRepository
import com.example.data.repository.attemptAutoSignIn
import com.example.data.repository.authStateFlow
import com.example.data.repository.safeAuthOrNull
import com.example.media.MediaPlaybackBus
import com.example.ui.components.ConfirmationActionDialog
import com.example.ui.screens.AdminControlScreen
import com.example.ui.screens.AiCommunicationScreen
import com.example.ui.screens.AppsDiscoveryScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LiveVoiceScreen
import com.example.ui.screens.Media3PlayerScreen
import com.example.ui.screens.MemoriesScreen
import com.example.ui.screens.PhoneAssistantScreen
import com.example.ui.screens.ReminderCenterScreen
import com.example.ui.screens.NotificationIntelligenceScreen
import com.example.ui.screens.PrivacyCenterScreen
import com.example.ui.screens.WakePhraseSettingsScreen
import com.example.ui.screens.MissionPlannerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.ResearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.UniverseHubScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.screens.YouTubeWorkspaceScreen
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.MikasaAITheme
import com.example.ui.theme.MikasaCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.companionAccentColor
import com.example.ui.viewmodel.MikasaViewModel
import com.example.device.WakePhraseService
import com.example.device.MikasaRealtimeNotificationService

private data class TopNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val topNavItems = listOf(
    TopNavItem("home", "Home", Icons.Rounded.Home),
    TopNavItem("chat", "AI Chat", Icons.Rounded.AutoAwesome),
    TopNavItem("apps", "Apps", Icons.Rounded.Apps),
    TopNavItem("workspace", "Workspace", Icons.Rounded.Window),
    TopNavItem("hub", "Universe", Icons.Rounded.Dashboard),
    TopNavItem("connect", "Connect", Icons.Rounded.People)
)

private val secondaryRouteTitles = mapOf(
    "youtube" to "YouTube Workspace",
    "media" to "Media3 Player",
    "voice" to "Live Voice",
    "phone" to "Phone Tools",
    "library" to "Multimodal Library",
    "research" to "AI Research Agent",
    "projects" to "Projects",
    "tasks" to "Tasks",
    "reminders" to "Reminder Center",
    "notifications" to "Notification Intelligence",
    "wake" to "Wake Phrase Settings",
    "privacy" to "Privacy & Permissions",
    "mission" to "Goal-to-Action Mission Planner",
    "memories" to "Personal Memories",
    "settings" to "Settings",
    "profile" to "Profile & Account",
    "admin" to "Admin Control Center",
    "connect" to "AI Connections",
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        setContent {
            MikasaAITheme {
                MikasaRootApp()
            }
        }
    }
}

@Composable
private fun MikasaRootApp() {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val firebaseAuth = remember(context) { safeAuthOrNull(context) }
    if (firebaseAuth == null) {
        AuthScreen(
            firebaseConfigured = false,
            onAuthSuccess = {}
        )
        return
    }

    val currentUser by firebaseAuth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = firebaseAuth.currentUser)

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = this
        )
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            firebaseConfigured = true,
            onAuthSuccess = {}
        )
    } else {
        key(user.uid) {
            val viewModel: MikasaViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                            ?: error("Application key missing from CreationExtras")
                        MikasaViewModel(
                            repository = WorkspaceRepository(app),
                            aiEngine = MikasaAiEngine(app.applicationContext),
                            appContext = app.applicationContext,
                            currentUserId = user.uid,
                            userEmail = user.email.orEmpty(),
                            userDisplayName = user.displayName ?: "Explorer",
                            userPhotoUrl = user.photoUrl?.toString()
                        )
                    }
                }
            )
            AuthenticatedMikasaShell(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedMikasaShell(viewModel: MikasaViewModel) {
    val context = LocalContext.current
    val launchActivity = context as? MainActivity
    val wakeCompanionId = launchActivity?.intent?.getStringExtra(WakePhraseService.EXTRA_WAKE_COMPANION)
    val notificationRoute = launchActivity?.intent?.getStringExtra(MikasaRealtimeNotificationService.EXTRA_OPEN_ROUTE)
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeCompanionId = (profileState as? UiState.Success)?.data?.activeCompanionId ?: "mikasa"
    val activeNavAccent by animateColorAsState(
        targetValue = companionAccentColor(activeCompanionId),
        animationSpec = tween(400),
        label = "activeNavAccent"
    )
    val pendingAction by viewModel.pendingAction.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val requestedRoute by viewModel.requestedRoute.collectAsStateWithLifecycle()
    val bgMediaStatus by MediaPlaybackBus.status.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    fun navigateToRoute(route: String) {
        val isTopLevel = topNavItems.any { it.route == route }
        navController.navigate(route) {
            if (isTopLevel) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                restoreState = true
            }
            launchSingleTop = true
        }
    }

    LaunchedEffect(requestedRoute) {
        val target = requestedRoute
        if (!target.isNullOrBlank()) {
            navigateToRoute(target)
            viewModel.consumeRequestedRoute()
        }
    }

    LaunchedEffect(wakeCompanionId) {
        if (wakeCompanionId == "mikasa" || wakeCompanionId == "eren") {
            viewModel.switchCompanion(wakeCompanionId)
            navigateToRoute("voice")
            launchActivity?.intent?.removeExtra(WakePhraseService.EXTRA_WAKE_COMPANION)
        }
    }

    LaunchedEffect(notificationRoute) {
        if (notificationRoute == "connect") {
            navigateToRoute("connect")
            launchActivity?.intent?.removeExtra(MikasaMessagingService.EXTRA_OPEN_ROUTE)
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    pendingAction?.let { action ->
        ConfirmationActionDialog(
            action = action,
            onConfirm = { viewModel.confirmPendingAction(context) },
            onDismiss = { viewModel.dismissPendingAction() }
        )
    }

    val secondaryTitle = secondaryRouteTitles[currentRoute]

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (secondaryTitle != null) {
                    TopAppBar(
                        title = {
                            Text(
                                text = secondaryTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("secondary_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Navigate back",
                                    tint = activeNavAccent
                                )
                            }
                        },
                        actions = {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ObsidianDeep,
                                border = BorderStroke(1.dp, activeNavAccent.copy(alpha = 0.6f)),
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    com.example.ui.components.EnergyCircle(
                                        companionId = activeCompanionId,
                                        emotion = com.example.data.model.CompanionEmotion.NEUTRAL,
                                        isSpeaking = false,
                                        isListening = false,
                                        size = 20.dp,
                                        animate = false
                                    )
                                    Text(
                                        text = if (activeCompanionId == "eren") "Eren" else "Mikasa",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = activeNavAccent
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = CharcoalElevated,
                            titleContentColor = TextPrimary
                        )
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = CharcoalElevated,
                        contentColor = TextPrimary
                    ) {
                        topNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToRoute(item.route) },
                                icon = {
                                    Icon(item.icon, contentDescription = item.label)
                                },
                                label = {
                                    Text(item.label, maxLines = 1)
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianVoid,
                                    selectedTextColor = activeNavAccent,
                                    indicatorColor = activeNavAccent,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("bottom_nav_${item.route}")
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = CharcoalElevated,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.size(8.dp))
                        topNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToRoute(item.route) },
                                icon = {
                                    Icon(item.icon, contentDescription = item.label)
                                },
                                label = {
                                    Text(item.label, maxLines = 1)
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianVoid,
                                    selectedTextColor = activeNavAccent,
                                    indicatorColor = activeNavAccent,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("rail_nav_${item.route}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        NavHost(
                            navController = navController,
                            startDestination = "home"
                        ) {
                            composable("home") {
                                HomeScreen(
                                    viewModel = viewModel,
                                    onNavigate = { navigateToRoute(it) }
                                )
                            }
                            composable("chat") {
                                ChatScreen(viewModel = viewModel)
                            }
                            composable("apps") {
                                AppsDiscoveryScreen(
                                    viewModel = viewModel,
                                    onOpenWorkspace = { navigateToRoute("workspace") },
                                    onOpenYouTube = { navigateToRoute("youtube") }
                                )
                            }
                            composable("workspace") {
                                WorkspaceScreen(viewModel = viewModel)
                            }
                            composable("hub") {
                                UniverseHubScreen(
                                    isAdmin = isAdmin,
                                    onNavigate = { navigateToRoute(it) }
                                )
                            }
                            composable("youtube") {
                                YouTubeWorkspaceScreen(viewModel = viewModel)
                            }
                            composable("media") {
                                Media3PlayerScreen(viewModel = viewModel)
                            }
                            composable("voice") {
                                LiveVoiceScreen(viewModel = viewModel)
                            }
                            composable("connect") {
                                AiCommunicationScreen()
                            }
                            composable("phone") {
                                PhoneAssistantScreen(viewModel = viewModel)
                            }
                            composable("library") {
                                LibraryScreen(viewModel = viewModel)
                            }
                            composable("research") {
                                ResearchScreen(viewModel = viewModel)
                            }
                            composable("projects") {
                                ProjectsScreen(viewModel = viewModel)
                            }
                            composable("tasks") {
                                TasksScreen(viewModel = viewModel)
                            }
                            composable("reminders") {
                                ReminderCenterScreen()
                            }
                            composable("notifications") {
                                NotificationIntelligenceScreen(viewModel = viewModel)
                            }
                            composable("wake") {
                                WakePhraseSettingsScreen()
                            }
                            composable("privacy") {
                                PrivacyCenterScreen(viewModel = viewModel)
                            }
                            composable("mission") {
                                MissionPlannerScreen(viewModel = viewModel)
                            }
                            composable("memories") {
                                MemoriesScreen(viewModel = viewModel)
                            }
                            composable("settings") {
                                SettingsScreen(viewModel = viewModel)
                            }
                            composable("profile") {
                                ProfileScreen(
                                    viewModel = viewModel,
                                    onOpenAdmin = { navigateToRoute("admin") }
                                )
                            }
                            composable("admin") {
                                AdminControlScreen(viewModel = viewModel)
                            }
                        }
                    }

                    if (bgMediaStatus.active && currentRoute != "media") {
                        Surface(
                            color = CharcoalElevated,
                            border = BorderStroke(1.dp, (if (bgMediaStatus.isPlaying) NeonEmerald else AmberSignal).copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("background_media_mini_bar")
                                .clickable { navigateToRoute("media") }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SurroundSound,
                                    contentDescription = null,
                                    tint = if (bgMediaStatus.isPlaying) NeonEmerald else AmberSignal,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bgMediaStatus.title.ifBlank { "Background Media3" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (bgMediaStatus.isPlaying) "Playing in background · Tap to open" else "Paused in background",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = { MediaPlaybackBus.togglePlayPause() },
                                    modifier = Modifier.testTag("mini_bar_play_pause")
                                ) {
                                    Icon(
                                        imageVector = if (bgMediaStatus.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (bgMediaStatus.isPlaying) "Pause" else "Play",
                                        tint = NeonEmerald
                                    )
                                }
                                IconButton(
                                    onClick = { MediaPlaybackBus.stopPlayback() },
                                    modifier = Modifier.testTag("mini_bar_stop")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Stop background media",
                                        tint = MikasaCrimson
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingCompanionBubble(
            viewModel = viewModel,
            onOpenChat = { navigateToRoute("chat") }
        )
    }
}
