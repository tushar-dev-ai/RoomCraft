package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppPreferences
import com.example.data.CountryLocale
import com.example.data.DraftStore
import com.example.data.RoomCraftRepository
import com.example.data.UnitSystem
import com.example.data.getDeviceDisplayName
import com.example.data.getDeviceSessionId
import com.example.data.getPlatformLabel
import com.example.data.signOutFromRoomCraft
import com.example.reliability.QuotaTracker
import com.example.ui.components.CommandPaletteDialog
import com.example.ui.components.CreateProjectSheet
import com.example.ui.components.OnboardingTourOverlay
import com.example.ui.components.PaletteAction
import com.example.ui.screens.AppOverviewScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IdeasScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SecurityCenterScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.WebPreviewScreen
import com.example.ui.theme.RoomCraftTheme
import com.example.ui.viewmodel.RoomCraftViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    IDEAS("Ideas", Icons.Rounded.AutoAwesomeMosaic, Icons.Outlined.AutoAwesomeMosaic),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person),
}

private enum class ActiveScreen {
    SHELL,
    STUDIO,
    SECURITY,
    WEB_PREVIEW,
    APP_OVERVIEW,
}

private sealed interface DeepLinkTarget {
    data object Home : DeepLinkTarget
    data object Ideas : DeepLinkTarget
    data object Profile : DeepLinkTarget
    data object Security : DeepLinkTarget
    data object WebApp : DeepLinkTarget
    data object Plans : DeepLinkTarget
    data object CreateRoom : DeepLinkTarget
    data object Palette : DeepLinkTarget
    data class OpenStudio(val projectId: String) : DeepLinkTarget
}

private val SAFE_DEEP_LINK_ID = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

private fun parseRoomCraftDeepLink(uri: Uri?): DeepLinkTarget? {
    if (uri == null || !uri.scheme.equals("roomcraft", ignoreCase = true)) return null
    val host = uri.host?.lowercase() ?: return null
    return when (host) {
        "home" -> DeepLinkTarget.Home
        "ideas" -> DeepLinkTarget.Ideas
        "profile" -> DeepLinkTarget.Profile
        "security" -> DeepLinkTarget.Security
        "web" -> DeepLinkTarget.WebApp
        "plans", "overview" -> DeepLinkTarget.Plans
        "create" -> DeepLinkTarget.CreateRoom
        "palette" -> DeepLinkTarget.Palette
        "studio" -> {
            val id = uri.lastPathSegment?.takeIf { SAFE_DEEP_LINK_ID.matches(it) }
            if (id != null) DeepLinkTarget.OpenStudio(id) else DeepLinkTarget.Home
        }
        else -> null
    }
}

class MainActivity : ComponentActivity() {
    private val pendingDeepLink = MutableStateFlow<DeepLinkTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingDeepLink.value = parseRoomCraftDeepLink(intent?.data)
        enableEdgeToEdge()
        setContent {
            RoomCraftTheme {
                val target by pendingDeepLink.collectAsStateWithLifecycle()
                RoomCraftRoot(
                    pendingDeepLink = target,
                    onConsumeDeepLink = { pendingDeepLink.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLink.value = parseRoomCraftDeepLink(intent.data)
    }
}

@Composable
private fun RoomCraftRoot(
    pendingDeepLink: DeepLinkTarget?,
    onConsumeDeepLink: () -> Unit,
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    AnimatedContent(
        targetState = currentUser,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "authGate",
    ) { user ->
        if (user == null) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            )
        } else {
            val uid = user.uid
            key(uid) {
                RoomCraftMainContent(
                    currentUserId = uid,
                    userDisplayName = user.displayName ?: "Designer",
                    userEmail = user.email ?: "",
                    pendingDeepLink = pendingDeepLink,
                    onConsumeDeepLink = onConsumeDeepLink,
                    onSignedOut = { currentUser = null },
                )
            }
        }
    }
}

@Composable
private fun RoomCraftMainContent(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    pendingDeepLink: DeepLinkTarget?,
    onConsumeDeepLink: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val sessionId = remember(context) { getDeviceSessionId(context) }
    val deviceName = remember { getDeviceDisplayName() }
    val platformLabel = remember { getPlatformLabel() }

    val viewModel: RoomCraftViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                RoomCraftViewModel(
                    repository = RoomCraftRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName,
                    currentSessionId = sessionId,
                    deviceName = deviceName,
                    platformLabel = platformLabel,
                    appPreferences = AppPreferences(app),
                    draftStore = DraftStore(app),
                    quotaTracker = QuotaTracker(app),
                )
            }
        },
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val savedIdeasState by viewModel.savedIdeasState.collectAsStateWithLifecycle()
    val summaryState by viewModel.workspaceSummaryState.collectAsStateWithLifecycle()
    val quotaStatus by viewModel.quotaStatus.collectAsStateWithLifecycle()
    val poolMetrics by viewModel.poolMetrics.collectAsStateWithLifecycle()
    val recentEvents by viewModel.recentEvents.collectAsStateWithLifecycle()
    val countryLocale by viewModel.countryLocale.collectAsStateWithLifecycle()
    val showOnboarding by viewModel.showOnboarding.collectAsStateWithLifecycle()
    val recoverableDraft by viewModel.recoverableStudioDraft.collectAsStateWithLifecycle()
    val createDraft by viewModel.createDraft.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val auditChainValid by viewModel.auditChainValid.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val adminCheckDone by viewModel.adminCheckDone.collectAsStateWithLifecycle()
    val draft by viewModel.studioDraft.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.displayName ?: userDisplayName
    val unitSystem = profile?.units ?: UnitSystem.METRIC
    val projects = (projectsState as? UiState.Success)?.data ?: emptyList()
    val savedIdeas = (savedIdeasState as? UiState.Success)?.data ?: emptyList()
    val summary = (summaryState as? UiState.Success)?.data

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var activeScreen by remember { mutableStateOf(ActiveScreen.SHELL) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    var sawActiveCurrentSession by remember { mutableStateOf(false) }
    var autoSigningOut by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    LaunchedEffect(sessionsState, sessionId) {
        val sessions = (sessionsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val currentSession = sessions.firstOrNull { it.id == sessionId } ?: return@LaunchedEffect
        if (currentSession.active) {
            sawActiveCurrentSession = true
        } else if (sawActiveCurrentSession && !autoSigningOut) {
            autoSigningOut = true
            signOutFromRoomCraft(credentialManager, scope, onSignedOut)
        }
    }

    // Handle validated roomcraft:// deep links across all screens
    LaunchedEffect(pendingDeepLink, projectsState) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        when (link) {
            DeepLinkTarget.Home -> {
                activeScreen = ActiveScreen.SHELL
                currentTab = AppTab.HOME
                onConsumeDeepLink()
            }
            DeepLinkTarget.Ideas -> {
                activeScreen = ActiveScreen.SHELL
                currentTab = AppTab.IDEAS
                onConsumeDeepLink()
            }
            DeepLinkTarget.Profile -> {
                activeScreen = ActiveScreen.SHELL
                currentTab = AppTab.PROFILE
                onConsumeDeepLink()
            }
            DeepLinkTarget.Security -> {
                activeScreen = ActiveScreen.SECURITY
                onConsumeDeepLink()
            }
            DeepLinkTarget.WebApp -> {
                activeScreen = ActiveScreen.WEB_PREVIEW
                onConsumeDeepLink()
            }
            DeepLinkTarget.Plans -> {
                activeScreen = ActiveScreen.APP_OVERVIEW
                onConsumeDeepLink()
            }
            DeepLinkTarget.CreateRoom -> {
                activeScreen = ActiveScreen.SHELL
                showCreateSheet = true
                onConsumeDeepLink()
            }
            DeepLinkTarget.Palette -> {
                showCommandPalette = true
                onConsumeDeepLink()
            }
            is DeepLinkTarget.OpenStudio -> {
                if (projectsState is UiState.Success) {
                    val match = projects.firstOrNull { it.id == link.projectId }
                    if (match != null) {
                        viewModel.openProjectInStudio(match)
                        activeScreen = ActiveScreen.STUDIO
                    }
                    onConsumeDeepLink()
                }
            }
        }
    }

    val paletteActions = remember(projects, unitSystem, countryLocale, displayName) {
        buildList {
            add(
                PaletteAction(
                    id = "new_room",
                    title = "Create New Room",
                    subtitle = "Launch the 3-step room layout wizard",
                    category = "Create",
                    icon = Icons.Rounded.Add,
                    onSelect = {
                        activeScreen = ActiveScreen.SHELL
                        showCreateSheet = true
                    },
                )
            )
            add(
                PaletteAction(
                    id = "go_home",
                    title = "Go to Home",
                    subtitle = "Search, filter, and manage layouts",
                    category = "Navigate",
                    icon = Icons.Rounded.Home,
                    onSelect = {
                        activeScreen = ActiveScreen.SHELL
                        currentTab = AppTab.HOME
                    },
                )
            )
            add(
                PaletteAction(
                    id = "go_ideas",
                    title = "Go to Ideas Archive",
                    subtitle = "Browse curated interior palettes",
                    category = "Navigate",
                    icon = Icons.Rounded.AutoAwesomeMosaic,
                    onSelect = {
                        activeScreen = ActiveScreen.SHELL
                        currentTab = AppTab.IDEAS
                    },
                )
            )
            add(
                PaletteAction(
                    id = "go_profile",
                    title = "Go to Profile & Limits",
                    subtitle = "Country, currency, units & quotas",
                    category = "Navigate",
                    icon = Icons.Rounded.Person,
                    onSelect = {
                        activeScreen = ActiveScreen.SHELL
                        currentTab = AppTab.PROFILE
                    },
                )
            )
            add(
                PaletteAction(
                    id = "open_plans_guide",
                    title = "Open Plans & App Guide",
                    subtitle = "Live 3-view preview, pricing, stories & FAQ",
                    category = "Explore",
                    icon = Icons.Rounded.WorkspacePremium,
                    onSelect = { activeScreen = ActiveScreen.APP_OVERVIEW },
                )
            )
            add(
                PaletteAction(
                    id = "open_web_app",
                    title = "Open Website & Web App",
                    subtitle = "Preview the RoomCraft site and browser studio",
                    category = "Web",
                    icon = Icons.Rounded.Language,
                    onSelect = { activeScreen = ActiveScreen.WEB_PREVIEW },
                )
            )
            add(
                PaletteAction(
                    id = "go_security",
                    title = "Open Security & Reliability Center",
                    subtitle = "Devices, pools, live events & audit log",
                    category = "Security",
                    icon = Icons.Rounded.Shield,
                    onSelect = { activeScreen = ActiveScreen.SECURITY },
                )
            )
            add(
                PaletteAction(
                    id = "toggle_units",
                    title = "Switch Units (${if (unitSystem == UnitSystem.METRIC) "to ft²" else "to m²"})",
                    subtitle = "Toggle metric and imperial measurements",
                    category = "Action",
                    icon = Icons.Rounded.Straighten,
                    onSelect = {
                        val next = if (unitSystem == UnitSystem.METRIC) UnitSystem.IMPERIAL else UnitSystem.METRIC
                        viewModel.updateProfile(displayName, next)
                    },
                )
            )
            add(
                PaletteAction(
                    id = "cycle_country",
                    title = "Cycle Country & Currency",
                    subtitle = "Current: ${countryLocale.countryLabel} (${countryLocale.currencyCode})",
                    category = "Locale",
                    icon = Icons.Rounded.Public,
                    onSelect = {
                        val all = CountryLocale.entries
                        val next = all[(all.indexOf(countryLocale) + 1) % all.size]
                        viewModel.setCountryLocale(next)
                    },
                )
            )
            add(
                PaletteAction(
                    id = "archive_stale",
                    title = "Archive Inactive Rooms (>90d)",
                    subtitle = "Move untouched rooms to Archived",
                    category = "Action",
                    icon = Icons.Rounded.Archive,
                    onSelect = { viewModel.archiveStaleProjects() },
                )
            )
            add(
                PaletteAction(
                    id = "replay_tour",
                    title = "Replay Onboarding Tour",
                    subtitle = "Show the quick feature walkthrough",
                    category = "Help",
                    icon = Icons.Rounded.Explore,
                    onSelect = { viewModel.restartOnboarding() },
                )
            )
            projects.take(12).forEach { project ->
                add(
                    PaletteAction(
                        id = "room_${project.id}",
                        title = project.name,
                        subtitle = "${project.roomTypeEnum.label} • ${countryLocale.formatMoneyUsd(project.budgetEstimateUsd)}",
                        category = if (project.archived) "Archived" else "Room",
                        icon = Icons.Rounded.Architecture,
                        onSelect = {
                            viewModel.openProjectInStudio(project)
                            activeScreen = ActiveScreen.STUDIO
                        },
                    )
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.isCtrlPressed || event.isMetaPressed) &&
                    event.key == Key.K
                ) {
                    showCommandPalette = !showCommandPalette
                    true
                } else {
                    false
                }
            },
    ) {
        AnimatedContent(
            targetState = activeScreen,
            transitionSpec = {
                if (targetState != ActiveScreen.SHELL) {
                    (slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) { it / 2 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 4 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 2 } + fadeOut())
                }
            },
            label = "screenTransition",
        ) { screen ->
            when (screen) {
                ActiveScreen.STUDIO -> {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            StudioScreen(
                                draft = draft,
                                unitSystem = unitSystem,
                                countryLocale = countryLocale,
                                canUndo = canUndo,
                                canRedo = canRedo,
                                onBack = { activeScreen = ActiveScreen.SHELL },
                                onSelectFurniture = viewModel::selectFurniture,
                                onDragStart = viewModel::beginDragGesture,
                                onMoveFurniture = viewModel::moveFurniture,
                                onAddFurniture = viewModel::addFurniture,
                                onRotateSelected = viewModel::rotateSelected,
                                onScaleSelected = viewModel::scaleSelected,
                                onRecolorSelected = viewModel::recolorSelected,
                                onDuplicateSelected = viewModel::duplicateSelected,
                                onDeleteSelected = viewModel::deleteSelected,
                                onUndo = viewModel::undo,
                                onRedo = viewModel::redo,
                                onUpdateRoomStyle = viewModel::updateRoomStyle,
                                onBuildShareSummary = { viewModel.buildSignedShareSummary(draft, unitSystem) },
                                onSave = viewModel::saveStudioDraft,
                            )
                        }
                    }
                }
                ActiveScreen.SECURITY -> {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            SecurityCenterScreen(
                                currentSessionId = sessionId,
                                countryLocale = countryLocale,
                                poolMetrics = poolMetrics,
                                recentEvents = recentEvents,
                                sessionsState = sessionsState,
                                auditLogsState = auditLogsState,
                                auditChainValid = auditChainValid,
                                isAdmin = isAdmin,
                                adminCheckDone = adminCheckDone,
                                projectsCount = projects.size,
                                onBack = { activeScreen = ActiveScreen.SHELL },
                                onArchiveStale = { viewModel.archiveStaleProjects() },
                                onRevokeSession = viewModel::revokeSession,
                                onRefreshAdmin = viewModel::refreshAdminStatus,
                                onCheckUrl = viewModel::validateExternalLink,
                                onVerifySignedUrl = viewModel::verifySignedLink,
                            )
                        }
                    }
                }
                ActiveScreen.APP_OVERVIEW -> {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            AppOverviewScreen(
                                unitSystem = unitSystem,
                                countryLocale = countryLocale,
                                onSelectCountry = viewModel::setCountryLocale,
                                onTryInspiration = { insp ->
                                    viewModel.createProjectFromInspiration(insp) {
                                        activeScreen = ActiveScreen.STUDIO
                                    }
                                },
                                onOpenWebApp = { activeScreen = ActiveScreen.WEB_PREVIEW },
                                onBack = { activeScreen = ActiveScreen.SHELL },
                            )
                        }
                    }
                }
                ActiveScreen.WEB_PREVIEW -> {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            WebPreviewScreen(
                                onBack = { activeScreen = ActiveScreen.SHELL },
                            )
                        }
                    }
                }
                ActiveScreen.SHELL -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp

                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.statusBars,
                            floatingActionButton = {
                                if (currentTab == AppTab.HOME) {
                                    FloatingActionButton(
                                        onClick = { showCreateSheet = true },
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.testTag("fab_new_room"),
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Create new room")
                                    }
                                }
                            },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        tonalElevation = 4.dp,
                                        windowInsets = WindowInsets.navigationBars,
                                    ) {
                                        AppTab.entries.forEach { tab ->
                                            val selected = tab == currentTab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }
                            },
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            ) {
                                if (useRail) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                                    ) {
                                        AppTab.entries.forEach { tab ->
                                            val selected = tab == currentTab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                            )
                                        }
                                    }
                                }

                                AnimatedContent(
                                    targetState = currentTab,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "tabSwitch",
                                    modifier = Modifier.weight(1f),
                                ) { tab ->
                                    when (tab) {
                                        AppTab.HOME -> HomeScreen(
                                            displayName = displayName,
                                            unitSystem = unitSystem,
                                            countryLocale = countryLocale,
                                            projectsState = projectsState,
                                            summary = summary,
                                            recoverableDraft = recoverableDraft,
                                            onRestoreDraft = {
                                                viewModel.restoreStudioDraft {
                                                    activeScreen = ActiveScreen.STUDIO
                                                }
                                            },
                                            onDismissDraft = viewModel::dismissStudioDraft,
                                            onOpenCommandPalette = { showCommandPalette = true },
                                            onCreateRoomClick = { showCreateSheet = true },
                                            onOpenProject = { project ->
                                                viewModel.openProjectInStudio(project)
                                                activeScreen = ActiveScreen.STUDIO
                                            },
                                            onTryInspiration = { insp ->
                                                viewModel.createProjectFromInspiration(insp) {
                                                    activeScreen = ActiveScreen.STUDIO
                                                }
                                            },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onToggleArchive = viewModel::toggleArchive,
                                            onDeleteProject = { project ->
                                                viewModel.deleteProject(project.id)
                                            },
                                            onBulkFavorite = viewModel::bulkSetFavorite,
                                            onBulkArchive = viewModel::bulkSetArchived,
                                            onBulkDelete = viewModel::bulkDeleteProjects,
                                            onToggleUnits = {
                                                val next = if (unitSystem == UnitSystem.METRIC) UnitSystem.IMPERIAL else UnitSystem.METRIC
                                                viewModel.updateProfile(displayName, next)
                                            },
                                        )
                                        AppTab.IDEAS -> IdeasScreen(
                                            unitSystem = unitSystem,
                                            savedIdeasState = savedIdeasState,
                                            onToggleBookmark = viewModel::toggleBookmark,
                                            onRemoveSavedIdea = viewModel::removeSavedIdea,
                                            onTryInspiration = { insp ->
                                                viewModel.createProjectFromInspiration(insp) {
                                                    activeScreen = ActiveScreen.STUDIO
                                                }
                                            },
                                        )
                                        AppTab.PROFILE -> ProfileScreen(
                                            displayName = displayName,
                                            email = userEmail,
                                            unitSystem = unitSystem,
                                            countryLocale = countryLocale,
                                            quotaStatus = quotaStatus,
                                            projectsCount = projects.size,
                                            savedIdeasCount = savedIdeas.size,
                                            onSaveProfile = viewModel::updateProfile,
                                            onSelectCountry = viewModel::setCountryLocale,
                                            onReplayTour = viewModel::restartOnboarding,
                                            onOpenAppGuide = { activeScreen = ActiveScreen.APP_OVERVIEW },
                                            onOpenWebApp = { activeScreen = ActiveScreen.WEB_PREVIEW },
                                            onOpenSecurityCenter = { activeScreen = ActiveScreen.SECURITY },
                                            onSignOut = {
                                                viewModel.recordSignOutEvent {
                                                    signOutFromRoomCraft(credentialManager, scope, onSignedOut)
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showCreateSheet) {
            CreateProjectSheet(
                unitSystem = unitSystem,
                draft = createDraft,
                onDraftChange = viewModel::updateCreateDraft,
                onResetDraft = viewModel::clearCreateDraft,
                onCreate = { name, roomType, stylePreset, widthM, lengthM, floorFinish, wallHex, notes ->
                    showCreateSheet = false
                    viewModel.createCustomProject(
                        name = name,
                        roomType = roomType,
                        stylePreset = stylePreset,
                        widthMeters = widthM,
                        lengthMeters = lengthM,
                        floorFinish = floorFinish,
                        wallHex = wallHex,
                        notes = notes,
                        onCreated = { activeScreen = ActiveScreen.STUDIO },
                    )
                },
                onDismiss = { showCreateSheet = false },
            )
        }

        if (showCommandPalette) {
            CommandPaletteDialog(
                actions = paletteActions,
                onDismiss = { showCommandPalette = false },
            )
        }

        if (showOnboarding) {
            OnboardingTourOverlay(onFinish = viewModel::completeOnboarding)
        }
    }
}
