package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AuthMode
import com.example.data.MainTab
import com.example.ui.AmirCloudUiState
import com.example.ui.AmirCloudViewModel
import com.example.ui.TechTokUiState
import com.example.ui.TechTokViewModel
import com.example.ui.components.AmirLogoMark
import com.example.ui.screens.CloudPhoneScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.TechTokScreen
import com.example.ui.theme.AmirCloudPhoneTheme

const val APP_SHARE_LINK = "https://ais-pre-4nm5jejrsqhcnyqcimrj4n-1013593744149.europe-west2.run.app"
const val APP_DEEP_LINK = "amircloudphone://open?tab=phone"

class MainActivity : ComponentActivity() {
    private var pendingDeepLink by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLink = intent?.data
        setContent {
            AmirCloudPhoneTheme {
                AmirCloudPhoneApp(
                    incomingDeepLink = pendingDeepLink,
                    onDeepLinkConsumed = { pendingDeepLink = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLink = intent.data
    }
}

private data class NavDestination(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val destinations = listOf(
    NavDestination(
        tab = MainTab.DASHBOARD,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard",
    ),
    NavDestination(
        tab = MainTab.PHONE,
        labelRes = R.string.nav_phone,
        selectedIcon = Icons.Filled.PhoneAndroid,
        unselectedIcon = Icons.Outlined.PhoneAndroid,
        testTag = "nav_phone",
    ),
    NavDestination(
        tab = MainTab.TECHTOK,
        labelRes = R.string.nav_techtok,
        selectedIcon = Icons.Filled.SmartDisplay,
        unselectedIcon = Icons.Outlined.SmartDisplay,
        testTag = "nav_techtok",
    ),
    NavDestination(
        tab = MainTab.SETUP,
        labelRes = R.string.nav_setup,
        selectedIcon = Icons.Filled.SettingsEthernet,
        unselectedIcon = Icons.Outlined.SettingsEthernet,
        testTag = "nav_setup",
    ),
)

@Composable
fun AmirCloudPhoneApp(
    incomingDeepLink: Uri? = null,
    onDeepLinkConsumed: () -> Unit = {},
    viewModel: AmirCloudViewModel = viewModel(),
    techTokViewModel: TechTokViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val techTokState by techTokViewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel, techTokViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.persistAllState()
                techTokViewModel.persistNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(incomingDeepLink) {
        val uri = incomingDeepLink ?: return@LaunchedEffect
        val isHttpsLink = uri.scheme == "https" &&
            uri.host == "ais-pre-4nm5jejrsqhcnyqcimrj4n-1013593744149.europe-west2.run.app"
        val isCustomLink = uri.scheme == "amircloudphone" && uri.host == "open"
        if (isHttpsLink || isCustomLink) {
            viewModel.handleDeepLink(
                tabParam = uri.getQueryParameter("tab"),
                apiParam = uri.getQueryParameter("api"),
                streamParam = uri.getQueryParameter("stream"),
            )
        }
        onDeepLinkConsumed()
    }

    Crossfade(
        targetState = state.authMode != AuthMode.UNAUTHENTICATED,
        label = "authTransition",
    ) { isAuthenticated ->
        if (!isAuthenticated) {
            LoginScreen(
                state = state,
                onPasswordChange = viewModel::onPasswordChange,
                onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
                onRegeneratePasscode = viewModel::regenerateLocalPreviewPasscode,
                onLoginClick = viewModel::login,
            )
        } else {
            AuthenticatedWorkspace(
                state = state,
                techTokState = techTokState,
                viewModel = viewModel,
                techTokViewModel = techTokViewModel,
                onSelectTab = viewModel::selectTab,
                onLogout = viewModel::logout,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedWorkspace(
    state: AmirCloudUiState,
    techTokState: TechTokUiState,
    viewModel: AmirCloudViewModel,
    techTokViewModel: TechTokViewModel,
    onSelectTab: (MainTab) -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current

    // Handle system Back on secondary tabs to return to Dashboard
    BackHandler(enabled = state.activeTab != MainTab.DASHBOARD && !state.isPhoneFullscreen) {
        onSelectTab(MainTab.DASHBOARD)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (!state.isPhoneFullscreen && state.activeTab != MainTab.TECHTOK) {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AmirLogoMark(size = 34.dp)
                                    Column {
                                        Text(
                                            text = stringResource(R.string.app_name),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = if (state.authMode == AuthMode.BACKEND_VERIFIED) {
                                                "HTTPS Session Active"
                                            } else {
                                                "iDroid Console • Free Mode"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Amir Cloud Phone")
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Open Amir Cloud Phone in Chrome:\n$APP_SHARE_LINK",
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Chrome Link"))
                                    },
                                    modifier = Modifier.testTag("share_app_link_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Share Chrome link",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = onLogout,
                                    modifier = Modifier.testTag("logout_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = stringResource(R.string.logout_button),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    }
                }
            },
            bottomBar = {
                if (!useRail && !state.isPhoneFullscreen) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            destinations.forEach { dest ->
                                val selected = state.activeTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectTab(dest.tab) },
                                    modifier = Modifier.testTag(dest.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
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
                if (useRail && !state.isPhoneFullscreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        Spacer(Modifier.height(12.dp))
                        destinations.forEach { dest ->
                            val selected = state.activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(dest.tab) },
                                modifier = Modifier.testTag("${dest.testTag}_rail"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                        }
                    }
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight())
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tabTransition",
                    ) { tab ->
                        when (tab) {
                            MainTab.DASHBOARD -> DashboardScreen(
                                state = state,
                                onStartCloudPhoneClick = viewModel::onStartFreeCloudPhoneClick,
                                onLaunchInstance = viewModel::launchInstance,
                                onCreateInstanceClick = { viewModel.setCreateInstanceDialogVisible(true) },
                                onCreateInstanceConfirm = viewModel::createInstance,
                                onDismissCreateDialog = { viewModel.setCreateInstanceDialogVisible(false) },
                                onDeleteInstance = viewModel::deleteInstance,
                                onOpenSetupClick = { onSelectTab(MainTab.SETUP) },
                                onRefreshStatusClick = viewModel::refreshDeviceStatus,
                            )
                            MainTab.PHONE -> CloudPhoneScreen(
                                state = state,
                                onSelectInstance = viewModel::selectInstance,
                                onStartDevice = viewModel::startCloudDevice,
                                onStopDevice = viewModel::stopCloudDevice,
                                onRestartDevice = viewModel::restartCloudDevice,
                                onLaunchApp = viewModel::launchRemoteApp,
                                onSendKeyEvent = viewModel::sendRemoteKeyEvent,
                                onToggleOrientation = viewModel::toggleOrientation,
                                onTogglePreviewMode = viewModel::setPreviewShellEnabled,
                                onSelectPreviewApp = viewModel::selectPreviewApp,
                                onRunTerminalCommand = viewModel::runPreviewTerminalCommand,
                                onNavigateBrowser = viewModel::navigatePreviewBrowser,
                                onChangeDisplayPreset = viewModel::updateActiveDisplayPreset,
                                onShowDisplayPresetDialog = viewModel::setDisplayPresetDialogVisible,
                                onShowClipboardDialog = viewModel::setClipboardDialogVisible,
                                onSendClipboardText = viewModel::sendClipboardText,
                                onScreenshotClick = viewModel::triggerScreenshotFeedback,
                                onApkPicked = viewModel::queueApkFile,
                                onOpenSetupClick = { onSelectTab(MainTab.SETUP) },
                                onToggleFullscreen = viewModel::togglePhoneFullscreen,
                                onReloadStream = viewModel::triggerStreamReload,
                                onDismissBanner = viewModel::dismissBanner,
                                onInstallFromPlayStore = viewModel::openPlayStoreOnCloudDevice,
                                onBrowserUrlObserved = viewModel::onBrowserUrlObserved,
                                onCalculatorChanged = viewModel::updateCalculatorState,
                                onStopwatchChanged = viewModel::updateStopwatchState,
                                techTokContent = { onBack ->
                                    TechTokScreen(
                                        state = techTokState,
                                        onSelectFilter = techTokViewModel::selectFilter,
                                        onToggleCategory = techTokViewModel::toggleCategory,
                                        onResetFilters = techTokViewModel::resetFilters,
                                        onTogglePlayPause = techTokViewModel::togglePlayPause,
                                        onToggleLike = techTokViewModel::toggleLike,
                                        onToggleBookmark = techTokViewModel::toggleBookmark,
                                        onToggleFollow = techTokViewModel::toggleFollow,
                                        onOpenComments = techTokViewModel::openComments,
                                        onCloseComments = techTokViewModel::closeComments,
                                        onAddComment = techTokViewModel::addComment,
                                        onShareClip = techTokViewModel::incrementShare,
                                        onShowCreateSheet = techTokViewModel::setCreateSheetVisible,
                                        onPublishClip = techTokViewModel::publishSimulatedClip,
                                        onConsumeToast = techTokViewModel::consumeToast,
                                        isCompactMode = true,
                                        onBackClick = onBack,
                                    )
                                },
                            )
                            MainTab.TECHTOK -> TechTokScreen(
                                state = techTokState,
                                onSelectFilter = techTokViewModel::selectFilter,
                                onToggleCategory = techTokViewModel::toggleCategory,
                                onResetFilters = techTokViewModel::resetFilters,
                                onTogglePlayPause = techTokViewModel::togglePlayPause,
                                onToggleLike = techTokViewModel::toggleLike,
                                onToggleBookmark = techTokViewModel::toggleBookmark,
                                onToggleFollow = techTokViewModel::toggleFollow,
                                onOpenComments = techTokViewModel::openComments,
                                onCloseComments = techTokViewModel::closeComments,
                                onAddComment = techTokViewModel::addComment,
                                onShareClip = techTokViewModel::incrementShare,
                                onShowCreateSheet = techTokViewModel::setCreateSheetVisible,
                                onPublishClip = techTokViewModel::publishSimulatedClip,
                                onConsumeToast = techTokViewModel::consumeToast,
                            )
                            MainTab.SETUP -> SetupScreen(
                                state = state,
                                onApiUrlChange = viewModel::onApiUrlDraftChange,
                                onStreamUrlChange = viewModel::onStreamUrlDraftChange,
                                onSaveAndTest = viewModel::saveAndTestBackendConfig,
                                onClearConfig = viewModel::clearBackendConfig,
                            )
                        }
                    }
                }
            }
        }
    }
}
