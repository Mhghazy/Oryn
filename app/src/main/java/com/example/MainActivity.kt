package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Person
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
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.MapboxLocationRepository
import com.example.data.OrynRepository
import com.example.data.PhoneVerificationHelper
import com.example.data.ai.AiMemoryRepository
import com.example.data.ai.configureAppCheck
import com.example.data.authStateFlow
import com.example.data.signOutFromOryn
import com.example.domain.model.DemoPersona
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.SignUpDraft
import com.example.domain.model.UiState
import com.example.domain.model.UserAccount
import com.example.ui.screens.AccountRecoveryScreen
import com.example.ui.screens.AiMatchmakerScreen
import com.example.ui.screens.AppSettingsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LikesScreen
import com.example.ui.screens.MatchesAndChatScreen
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SignUpScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.OrynAlabaster
import com.example.ui.theme.OrynCream
import com.example.ui.theme.OrynEspresso
import com.example.ui.theme.OrynLinen
import com.example.ui.theme.OrynTerracotta
import com.example.ui.theme.OrynTheme
import com.example.ui.theme.OrynUmber
import com.example.ui.viewmodel.OrynViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object OrynRoutes {
    const val DISCOVER = "discover"
    const val AI_MATCHMAKER = "ai_matchmaker"
    const val LIKES = "likes"
    const val MATCHES = "matches"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
}

private enum class UnauthenticatedPage {
    WELCOME,
    SIGN_IN,
    SIGN_UP
}

private data class OrynNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            OrynTheme {
                OrynAppRoot()
            }
        }
    }
}

@Composable
fun OrynAppRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    var unauthPage by remember { mutableStateOf(UnauthenticatedPage.WELCOME) }
    var showRecoveryScreen by remember { mutableStateOf(false) }
    var pendingSignUpDraft by remember { mutableStateOf<SignUpDraft?>(null) }
    var activeEmailSessionDraft by remember { mutableStateOf<SignUpDraft?>(null) }
    var selectedDemoPersona by remember { mutableStateOf<DemoPersona?>(null) }

    LaunchedEffect(user?.uid) {
        if (user != null) {
            unauthPage = UnauthenticatedPage.WELCOME
            showRecoveryScreen = false
            activeEmailSessionDraft = null
            selectedDemoPersona = null
        } else {
            pendingSignUpDraft = null
        }
    }

    if (showRecoveryScreen) {
        BackHandler { showRecoveryScreen = false }
        AccountRecoveryScreen(
            onBackToSignIn = { showRecoveryScreen = false },
            onRecoveredComplete = { showRecoveryScreen = false }
        )
        return
    }

    if (user == null && activeEmailSessionDraft == null && selectedDemoPersona == null) {
        when (unauthPage) {
            UnauthenticatedPage.WELCOME -> {
                WelcomeScreen(
                    onCreateAccount = { unauthPage = UnauthenticatedPage.SIGN_UP },
                    onSignIn = { unauthPage = UnauthenticatedPage.SIGN_IN },
                    onEnterInteractiveDemo = { persona -> selectedDemoPersona = persona }
                )
            }

            UnauthenticatedPage.SIGN_UP -> {
                SignUpScreen(
                    onNavigateBackToSignIn = { unauthPage = UnauthenticatedPage.WELCOME },
                    onPrepareSignUpDraft = { draft -> pendingSignUpDraft = draft },
                    onEmailSignUpSuccess = { draft ->
                        activeEmailSessionDraft = draft
                        unauthPage = UnauthenticatedPage.WELCOME
                    },
                    onAuthSuccess = { unauthPage = UnauthenticatedPage.WELCOME }
                )
            }

            UnauthenticatedPage.SIGN_IN -> {
                AuthScreen(
                    onBackToWelcome = { unauthPage = UnauthenticatedPage.WELCOME },
                    onAuthSuccess = {},
                    onEnterInteractiveDemo = { persona -> selectedDemoPersona = persona },
                    onNavigateToSignUp = { unauthPage = UnauthenticatedPage.SIGN_UP },
                    onNavigateToRecovery = { showRecoveryScreen = true },
                    onEmailContinue = { email ->
                        val nameFromEmail = email.substringBefore("@")
                            .replace(Regex("[^A-Za-z ]"), " ")
                            .trim()
                            .split(" ")
                            .firstOrNull()
                            ?.replaceFirstChar(Char::uppercase)
                            ?.ifBlank { "Oryn Member" }
                            ?: "Oryn Member"
                        activeEmailSessionDraft = SignUpDraft(
                            displayName = nameFromEmail,
                            email = email,
                            isVirtualEmailAlias = true,
                            acceptedPledge = true
                        )
                    },
                    onPhoneContinue = { verifiedPhone ->
                        activeEmailSessionDraft = SignUpDraft(
                            displayName = "Oryn Member",
                            phoneNumber = verifiedPhone,
                            acceptedPledge = true
                        )
                    }
                )
            }
        }
    } else {
        val isLocalSession = user == null
        val resolvedPersona = selectedDemoPersona
        val resolvedUid = user?.uid ?: resolvedPersona?.userId ?: run {
            val keySeed = activeEmailSessionDraft?.email?.takeIf { it.isNotBlank() }
                ?: activeEmailSessionDraft?.phoneNumber?.takeIf { it.isNotBlank() }
                ?: "member"
            "local_session_${keySeed.lowercase().hashCode().toUInt()}"
        }
        val resolvedEmail = user?.email.orEmpty()
            .ifBlank { activeEmailSessionDraft?.email.orEmpty() }
            .ifBlank { pendingSignUpDraft?.email.orEmpty() }
        val resolvedName = user?.displayName.orEmpty()
            .ifBlank { activeEmailSessionDraft?.displayName.orEmpty() }
            .ifBlank { pendingSignUpDraft?.displayName.orEmpty() }
        val resolvedPhone = user?.phoneNumber.orEmpty()
            .ifBlank { activeEmailSessionDraft?.phoneNumber.orEmpty() }
            .ifBlank { pendingSignUpDraft?.phoneNumber.orEmpty() }
        val resolvedDraft = if (isLocalSession) activeEmailSessionDraft else pendingSignUpDraft

        key(resolvedUid, isLocalSession, resolvedPersona) {
            AuthenticatedOrynShell(
                initialUserId = resolvedUid,
                userEmail = resolvedEmail,
                initialDisplayName = resolvedName,
                userPhone = resolvedPhone,
                signUpDraft = resolvedDraft,
                isLocalSession = isLocalSession,
                initialDemoPersona = resolvedPersona,
                onOpenAccountRecovery = { showRecoveryScreen = true },
                onSignOutLocal = {
                    activeEmailSessionDraft = null
                    selectedDemoPersona = null
                    unauthPage = UnauthenticatedPage.WELCOME
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedOrynShell(
    initialUserId: String,
    userEmail: String,
    initialDisplayName: String,
    userPhone: String,
    signUpDraft: SignUpDraft?,
    isLocalSession: Boolean = false,
    initialDemoPersona: DemoPersona? = null,
    onOpenAccountRecovery: () -> Unit = {},
    onSignOutLocal: () -> Unit = {}
) {
    val viewModel: OrynViewModel = viewModel(
        key = "${initialUserId}_${isLocalSession}_${initialDemoPersona?.name}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                OrynViewModel(
                    repository = OrynRepository(db),
                    mapboxRepository = MapboxLocationRepository(),
                    phoneHelper = PhoneVerificationHelper(),
                    initialUserId = initialUserId,
                    userEmail = userEmail,
                    initialDisplayName = initialDisplayName,
                    userPhone = userPhone,
                    signUpDraft = signUpDraft,
                    isLocalSession = isLocalSession,
                    initialDemoPersona = initialDemoPersona,
                    aiMemoryRepository = if (isLocalSession) null else AiMemoryRepository(db)
                )
            }
        }
    )

    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val isInitializingAccount by viewModel.isInitializingAccount.collectAsStateWithLifecycle()
    val accountInitError by viewModel.accountInitError.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val bannerActionMatchId by viewModel.bannerActionMatchId.collectAsStateWithLifecycle()
    val activeMatchId by viewModel.activeMatchId.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val loadedAccount = (accountState as? UiState.Success)?.data
    val loadedProfile = (myProfileState as? UiState.Success)?.data
    val syncError = (accountState as? UiState.Error)?.message
        ?: (myProfileState as? UiState.Error)?.message
        ?: accountInitError?.takeIf { loadedAccount == null || loadedProfile == null }

    when {
        accountState is UiState.Loading ||
            myProfileState is UiState.Loading ||
            (isInitializingAccount && (loadedAccount == null || loadedProfile == null)) -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OrynCream),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = OrynEspresso)
                    Text(
                        text = if (isLocalSession) "Preparing sanctuary..." else "Syncing with Cloud Firestore...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrynUmber
                    )
                }
            }
        }

        syncError != null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OrynCream)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 420.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Cloud Sync Interrupted",
                        style = MaterialTheme.typography.headlineSmall,
                        color = OrynEspresso
                    )
                    Text(
                        text = syncError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrynUmber,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { viewModel.retrySync() },
                        colors = ButtonDefaults.buttonColors(containerColor = OrynEspresso, contentColor = OrynCream),
                        modifier = Modifier.fillMaxWidth().testTag("retry_cloud_sync_button")
                    ) {
                        Text("Retry Cloud Sync")
                    }
                    OutlinedButton(
                        onClick = {
                            if (isLocalSession) onSignOutLocal()
                            else signOutFromOryn(credentialManager, scope)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("error_sign_out_button")
                    ) {
                        Text("Sign Out", color = OrynEspresso)
                    }
                }
            }
        }

        else -> {
            val account = loadedAccount
                ?: UserAccount(userId = viewModel.currentUserId, email = userEmail)
            val profile = loadedProfile
                ?: DiscoveryProfile(userId = viewModel.currentUserId, displayName = initialDisplayName)

            if (!account.onboardingComplete) {
                OnboardingFlowScreen(
                    viewModel = viewModel,
                    existingAccount = account,
                    existingProfile = profile
                )
            } else {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route

                val tabs = remember {
                    listOf(
                        OrynNavTab(OrynRoutes.DISCOVER, "Discover", Icons.Filled.Explore, Icons.Outlined.Explore, "tab_discover"),
                        OrynNavTab(OrynRoutes.LIKES, "Likes", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "tab_likes"),
                        OrynNavTab(OrynRoutes.MATCHES, "Matches", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "tab_matches"),
                        OrynNavTab(OrynRoutes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "tab_profile")
                    )
                }

                val showNavChrome = !(currentRoute == OrynRoutes.MATCHES && activeMatchId != null) &&
                    currentRoute != OrynRoutes.SETTINGS &&
                    currentRoute != OrynRoutes.AI_MATCHMAKER

                val showFloatingAiButton = showNavChrome && (
                    currentRoute == null ||
                        currentRoute == OrynRoutes.DISCOVER ||
                        currentRoute == OrynRoutes.LIKES ||
                        currentRoute == OrynRoutes.MATCHES ||
                        currentRoute == OrynRoutes.PROFILE
                    )

                fun navigateTab(route: String) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                LaunchedEffect(bannerMessage, bannerActionMatchId) {
                    val msg = bannerMessage
                    if (!msg.isNullOrBlank()) {
                        val actionMatchId = bannerActionMatchId
                        val result = snackbarHostState.showSnackbar(
                            message = msg,
                            actionLabel = if (!actionMatchId.isNullOrBlank()) "Open Chat" else null,
                            withDismissAction = true
                        )
                        viewModel.clearBanner()
                        if (result == SnackbarResult.ActionPerformed && !actionMatchId.isNullOrBlank()) {
                            viewModel.openMatchChat(actionMatchId)
                            navigateTab(OrynRoutes.MATCHES)
                        }
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 700.dp

                    Scaffold(
                        containerColor = OrynCream,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (showNavChrome && !useRail) {
                                NavigationBar(
                                    containerColor = OrynAlabaster,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = OrynEspresso,
                                                selectedTextColor = OrynEspresso,
                                                indicatorColor = OrynLinen,
                                                unselectedIconColor = OrynUmber,
                                                unselectedTextColor = OrynUmber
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
                                .consumeWindowInsets(innerPadding)
                        ) {
                            if (showNavChrome && useRail) {
                                NavigationRail(
                                    containerColor = OrynAlabaster,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = OrynEspresso,
                                                selectedTextColor = OrynEspresso,
                                                indicatorColor = OrynLinen,
                                                unselectedIconColor = OrynUmber,
                                                unselectedTextColor = OrynUmber
                                            ),
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 620.dp)
                                        .fillMaxSize()
                                ) {
                                    NavHost(
                                        navController = navController,
                                        startDestination = OrynRoutes.DISCOVER,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        composable(OrynRoutes.DISCOVER) {
                                            DiscoverScreen(
                                                viewModel = viewModel,
                                                onOpenPreferences = { navigateTab(OrynRoutes.PROFILE) },
                                                onOpenMatchChat = { matchId ->
                                                    viewModel.openMatchChat(matchId)
                                                    navigateTab(OrynRoutes.MATCHES)
                                                }
                                            )
                                        }
                                        composable(OrynRoutes.AI_MATCHMAKER) {
                                            AiMatchmakerScreen(
                                                viewModel = viewModel,
                                                account = account,
                                                myProfile = profile,
                                                onOpenMatchChat = { matchId ->
                                                    viewModel.openMatchChat(matchId)
                                                    navigateTab(OrynRoutes.MATCHES)
                                                },
                                                onClose = { navController.popBackStack() }
                                            )
                                        }
                                        composable(OrynRoutes.LIKES) {
                                            LikesScreen(viewModel = viewModel)
                                        }
                                        composable(OrynRoutes.MATCHES) {
                                            MatchesAndChatScreen(viewModel = viewModel)
                                        }
                                        composable(OrynRoutes.PROFILE) {
                                            ProfileSettingsScreen(
                                                viewModel = viewModel,
                                                account = account,
                                                profile = profile,
                                                isLocalSession = isLocalSession,
                                                onOpenAppSettings = { navController.navigate(OrynRoutes.SETTINGS) },
                                                onOpenAccountRecovery = onOpenAccountRecovery,
                                                onSignOutLocal = onSignOutLocal,
                                                onOpenMatchChat = { matchId ->
                                                    viewModel.openMatchChat(matchId)
                                                    navigateTab(OrynRoutes.MATCHES)
                                                }
                                            )
                                        }
                                        composable(OrynRoutes.SETTINGS) {
                                            AppSettingsScreen(
                                                viewModel = viewModel,
                                                account = account,
                                                profile = profile,
                                                isLocalSession = isLocalSession,
                                                onBack = { navController.popBackStack() },
                                                onOpenAccountRecovery = onOpenAccountRecovery,
                                                onSignOutLocal = onSignOutLocal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showFloatingAiButton) {
                        MovableFloatingAiSideButton(
                            onClick = {
                                navController.navigate(OrynRoutes.AI_MATCHMAKER) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MovableFloatingAiSideButton(
    onClick: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val scope = rememberCoroutineScope()
        val buttonWidthDp = 64.dp
        val buttonHeightDp = 52.dp
        val edgeMarginPx = with(density) { 10.dp.toPx() }
        val buttonWidthPx = with(density) { buttonWidthDp.toPx() }
        val buttonHeightPx = with(density) { buttonHeightDp.toPx() }
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val minY = with(density) { 80.dp.toPx() }
        val maxY = (containerHeightPx - buttonHeightPx - with(density) { 96.dp.toPx() })
            .coerceAtLeast(minY)
        val rightSnapX = (containerWidthPx - buttonWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)

        val offsetX = remember { Animatable(rightSnapX) }
        val offsetY = remember { Animatable((containerHeightPx * 0.45f).coerceIn(minY, maxY)) }
        var pinnedRight by remember { mutableStateOf(true) }

        LaunchedEffect(containerWidthPx, containerHeightPx) {
            val targetX = if (pinnedRight) rightSnapX else edgeMarginPx
            offsetX.snapTo(targetX)
            offsetY.snapTo(offsetY.value.coerceIn(minY, maxY))
        }

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = OrynEspresso,
            contentColor = OrynCream,
            shadowElevation = 8.dp,
            border = BorderStroke(1.5.dp, OrynTerracotta.copy(alpha = 0.75f)),
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                .size(width = buttonWidthDp, height = buttonHeightDp)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(26.dp))
                .semantics { contentDescription = "Open ORYN AI Matchmaker" }
                .pointerInput(rightSnapX, edgeMarginPx, minY, maxY) {
                    detectDragGestures(
                        onDragEnd = {
                            val midX = (edgeMarginPx + rightSnapX) / 2f
                            pinnedRight = offsetX.value >= midX
                            val snapTargetX = if (pinnedRight) rightSnapX else edgeMarginPx
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = snapTargetX,
                                    animationSpec = spring(
                                        dampingRatio = 0.72f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                offsetX.snapTo((offsetX.value + dragAmount.x).coerceIn(edgeMarginPx, rightSnapX))
                                offsetY.snapTo((offsetY.value + dragAmount.y).coerceIn(minY, maxY))
                            }
                        }
                    )
                }
                .clickable(onClick = onClick)
                .testTag("floating_ai_matchmaker_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = OrynCream,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = "AI",
                    style = MaterialTheme.typography.labelMedium,
                    color = OrynCream
                )
            }
        }
    }
}
