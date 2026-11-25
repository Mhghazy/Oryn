package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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
import com.example.data.authStateFlow
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.SignUpDraft
import com.example.domain.model.UiState
import com.example.domain.model.UserAccount
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LikesScreen
import com.example.ui.screens.MatchesAndChatScreen
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SignUpScreen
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
    const val LIKES = "likes"
    const val MATCHES = "matches"
    const val PROFILE = "profile"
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
        super.onCreate(savedInstanceState)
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
    var showSignUpPage by remember { mutableStateOf(false) }
    var pendingSignUpDraft by remember { mutableStateOf<SignUpDraft?>(null) }
    var activeEmailSessionDraft by remember { mutableStateOf<SignUpDraft?>(null) }

    LaunchedEffect(user?.uid) {
        if (user != null) {
            showSignUpPage = false
            activeEmailSessionDraft = null
        } else {
            pendingSignUpDraft = null
        }
    }

    if (user == null && activeEmailSessionDraft == null) {
        if (showSignUpPage) {
            SignUpScreen(
                onNavigateBackToSignIn = { showSignUpPage = false },
                onPrepareSignUpDraft = { draft -> pendingSignUpDraft = draft },
                onEmailSignUpSuccess = { draft ->
                    activeEmailSessionDraft = draft
                    showSignUpPage = false
                },
                onAuthSuccess = { showSignUpPage = false }
            )
        } else {
            AuthScreen(
                onAuthSuccess = {},
                onNavigateToSignUp = { showSignUpPage = true },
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
                    showSignUpPage = false
                },
                onPhoneContinue = { verifiedPhone ->
                    activeEmailSessionDraft = SignUpDraft(
                        displayName = "Oryn Member",
                        phoneNumber = verifiedPhone,
                        acceptedPledge = true
                    )
                    showSignUpPage = false
                }
            )
        }
    } else {
        val isLocalEmailSession = user == null
        val resolvedUid = user?.uid ?: run {
            val keySeed = activeEmailSessionDraft?.email?.takeIf { it.isNotBlank() }
                ?: activeEmailSessionDraft?.phoneNumber?.takeIf { it.isNotBlank() }
                ?: "member"
            "local_session_${keySeed.lowercase().hashCode().toUInt()}"
        }
        val resolvedEmail = user?.email.orEmpty().ifBlank { activeEmailSessionDraft?.email.orEmpty() }
        val resolvedName = user?.displayName.orEmpty().ifBlank { activeEmailSessionDraft?.displayName.orEmpty() }
        val resolvedPhone = user?.phoneNumber.orEmpty().ifBlank { activeEmailSessionDraft?.phoneNumber.orEmpty() }
        val resolvedDraft = if (isLocalEmailSession) activeEmailSessionDraft else pendingSignUpDraft

        key(resolvedUid, isLocalEmailSession) {
            AuthenticatedOrynShell(
                currentUserId = resolvedUid,
                userEmail = resolvedEmail,
                initialDisplayName = resolvedName,
                userPhone = resolvedPhone,
                signUpDraft = resolvedDraft,
                isLocalSession = isLocalEmailSession,
                onSignOutLocal = {
                    activeEmailSessionDraft = null
                    showSignUpPage = false
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedOrynShell(
    currentUserId: String,
    userEmail: String,
    initialDisplayName: String,
    userPhone: String,
    signUpDraft: SignUpDraft?,
    isLocalSession: Boolean = false,
    onSignOutLocal: () -> Unit = {}
) {
    val viewModel: OrynViewModel = viewModel(
        key = "${currentUserId}_$isLocalSession",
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
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    initialDisplayName = initialDisplayName,
                    userPhone = userPhone,
                    signUpDraft = signUpDraft,
                    isLocalSession = isLocalSession
                )
            }
        }
    )

    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val activeMatchId by viewModel.activeMatchId.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    when {
        accountState is UiState.Loading || myProfileState is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OrynCream),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = OrynEspresso)
            }
        }

        else -> {
            val account = (accountState as? UiState.Success)?.data
                ?: UserAccount(userId = currentUserId, email = userEmail)
            val profile = (myProfileState as? UiState.Success)?.data
                ?: DiscoveryProfile(userId = currentUserId, displayName = initialDisplayName)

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

                val tabs = listOf(
                    OrynNavTab(
                        OrynRoutes.DISCOVER,
                        "Discover",
                        Icons.Filled.Explore,
                        Icons.Outlined.Explore,
                        "tab_discover"
                    ),
                    OrynNavTab(
                        OrynRoutes.LIKES,
                        "Likes",
                        Icons.Filled.Favorite,
                        Icons.Outlined.FavoriteBorder,
                        "tab_likes"
                    ),
                    OrynNavTab(
                        OrynRoutes.MATCHES,
                        "Matches",
                        Icons.Filled.ChatBubble,
                        Icons.Outlined.ChatBubbleOutline,
                        "tab_matches"
                    ),
                    OrynNavTab(
                        OrynRoutes.PROFILE,
                        "Profile",
                        Icons.Filled.Person,
                        Icons.Outlined.Person,
                        "tab_profile"
                    )
                )

                val showBottomBar = !(currentRoute == OrynRoutes.MATCHES && activeMatchId != null)

                Scaffold(
                    containerColor = OrynCream,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar(
                                containerColor = OrynAlabaster,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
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
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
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
                                        onOpenPreferences = {
                                            navController.navigate(OrynRoutes.PROFILE) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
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
                                        onSignOutLocal = onSignOutLocal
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
