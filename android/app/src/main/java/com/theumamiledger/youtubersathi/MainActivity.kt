package com.theumamiledger.youtubersathi

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.theumamiledger.youtubersathi.core.config.AppConfig
import com.theumamiledger.youtubersathi.core.config.UserPreferences
import com.theumamiledger.youtubersathi.core.data.PresenceManager
import com.theumamiledger.youtubersathi.core.messaging.YouTuberSathiMessagingService
import com.theumamiledger.youtubersathi.core.model.AuthUiState
import com.theumamiledger.youtubersathi.core.model.TeamMember
import com.theumamiledger.youtubersathi.core.model.UserRole
import com.theumamiledger.youtubersathi.core.network.AuthApiClient
import com.theumamiledger.youtubersathi.core.network.AuthResolveResult
import com.theumamiledger.youtubersathi.core.ui.theme.ThemeMode
import com.theumamiledger.youtubersathi.core.ui.theme.UmamiGlassBackground
import com.theumamiledger.youtubersathi.core.ui.theme.UmamiLedgerTheme
import com.theumamiledger.youtubersathi.ui.components.HonestEmptyStateCard
import com.theumamiledger.youtubersathi.ui.navigation.AppDestination
import com.theumamiledger.youtubersathi.ui.navigation.DiscoverTab
import com.theumamiledger.youtubersathi.ui.navigation.TeamTab
import com.theumamiledger.youtubersathi.ui.screens.AnalyticsScreen
import com.theumamiledger.youtubersathi.ui.screens.DiscoverScreen
import com.theumamiledger.youtubersathi.ui.screens.HomeDashboardScreen
import com.theumamiledger.youtubersathi.ui.screens.OwnerAdminScreen
import com.theumamiledger.youtubersathi.ui.screens.SettingsScreen
import com.theumamiledger.youtubersathi.ui.screens.SignInScreen
import com.theumamiledger.youtubersathi.ui.screens.TeamScreen
import com.theumamiledger.youtubersathi.ui.screens.WelcomeSetupScreen
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
    private val presenceManager = PresenceManager()
    private var incomingDeepLinkAlertId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        YouTuberSathiMessagingService.ensureChannel(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(presenceManager)
        incomingDeepLinkAlertId = extractAlertId(intent)

        val prefs = UserPreferences(this)
        setContent {
            var themeMode by remember { mutableStateOf(prefs.getThemeMode()) }
            val darkActive = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            UmamiLedgerTheme(themeMode = themeMode) {
                UmamiGlassBackground(darkTheme = darkActive) {
                    YouTuberSathiAppShell(
                        prefs = prefs,
                        presenceManager = presenceManager,
                        themeMode = themeMode,
                        onThemeModeChange = { next ->
                            themeMode = next
                            prefs.setThemeMode(next)
                        },
                        deepLinkedAlertId = incomingDeepLinkAlertId,
                        onClearDeepLink = { incomingDeepLinkAlertId = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        incomingDeepLinkAlertId = extractAlertId(intent)
    }

    private fun extractAlertId(intent: Intent?): String? {
        val data: Uri = intent?.data ?: return null
        if (data.scheme == "youtubersathi" && data.host == "team") {
            val segs = data.pathSegments
            if (segs.size >= 2 && segs[0] == "activation") {
                return segs[1]
            }
        }
        return null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YouTuberSathiAppShell(
    prefs: UserPreferences,
    presenceManager: PresenceManager,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    deepLinkedAlertId: String?,
    onClearDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val firebaseConfigured = remember {
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
    }
    val webClientId = remember {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId != 0) context.getString(resId) else ""
    }

    var showOnboarding by rememberSaveable { mutableStateOf(!prefs.isOnboardingComplete()) }
    var showOwnerAdmin by rememberSaveable { mutableStateOf(false) }
    var authState by remember { mutableStateOf<AuthUiState>(AuthUiState.SignedOut) }
    var authInfoMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showResendVerification by rememberSaveable { mutableStateOf(false) }

    suspend fun loadVerifiedMemberProfile(uid: String, email: String, name: String): TeamMember? {
        return runCatching {
            val db = FirebaseFirestore.getInstance(
                FirebaseApp.getInstance(),
                AppConfig.firestoreDatabaseId
            )
            val snap = db.collection("users").document(uid).get().await()
            if (!snap.exists()) return@runCatching null
            val role = UserRole.fromKey(snap.getString("role")) ?: return@runCatching null
            val active = snap.getBoolean("active") ?: false
            if (!active) return@runCatching null
            TeamMember(
                uid = uid,
                email = snap.getString("email") ?: email,
                displayName = snap.getString("displayName") ?: name,
                photoUrl = snap.getString("photoUrl") ?: "",
                role = role,
                active = true
            )
        }.getOrNull()
    }

    suspend fun resolveAndAuthorizeUser(user: FirebaseUser): Result<TeamMember> {
        runCatching { user.reload().await() }
        if (!user.isEmailVerified) {
            showResendVerification = true
            return Result.failure(
                IllegalStateException("ইমেইল ভেরিফাই করা নেই। আপনার ইনবক্সের ভেরিফিকেশন লিঙ্কে ক্লিক করে আবার Sign In করুন।")
            )
        }
        showResendVerification = false

        val idToken = runCatching { user.getIdToken(false).await()?.token }.getOrNull()
        if (AppConfig.isBackendConfigured && !idToken.isNullOrBlank()) {
            when (val res = AuthApiClient.resolveMe(idToken)) {
                is AuthResolveResult.Authorized -> return Result.success(res.member)
                is AuthResolveResult.Denied -> {
                    runCatching { FirebaseAuth.getInstance().signOut() }
                    return Result.failure(IllegalStateException(res.message))
                }
                is AuthResolveResult.Unreachable -> {
                    // Fallback to direct Firestore /users/{uid} lookup when backend is unreachable
                }
            }
        }

        val member = loadVerifiedMemberProfile(
            user.uid,
            user.email ?: "",
            user.displayName ?: "Member"
        )
        if (member != null) {
            return Result.success(member)
        }

        runCatching { FirebaseAuth.getInstance().signOut() }
        val msg = if (AppConfig.isBackendConfigured) {
            "Access denied: this email has not been invited by the Main Admin."
        } else {
            "Access denied: your /users profile was not found in Firestore. Ask the Main Admin to add/invite your email or configure API_BASE_URL."
        }
        return Result.failure(IllegalStateException(msg))
    }

    fun onMemberAuthorized(member: TeamMember) {
        authInfoMessage = null
        showResendVerification = false
        authState = AuthUiState.Authenticated(member)
        presenceManager.heartbeat()
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                YouTuberSathiMessagingService.persistTokenIfSignedIn(context, token)
            }
        }
    }

    // Resume existing Firebase session securely on app launch
    LaunchedEffect(firebaseConfigured) {
        if (!firebaseConfigured) return@LaunchedEffect
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return@LaunchedEffect
        authState = AuthUiState.Loading
        resolveAndAuthorizeUser(user)
            .onSuccess { onMemberAuthorized(it) }
            .onFailure { err ->
                authState = AuthUiState.Error(err.message ?: "Authentication failed.")
            }
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            authState = AuthUiState.Error("Google sign-in was cancelled.")
            return@rememberLauncherForActivityResult
        }
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account.idToken
            if (idToken.isNullOrBlank()) {
                authState = AuthUiState.Error("No Google ID token returned. Verify Firebase SHA-1 setup.")
                return@rememberLauncherForActivityResult
            }
            scope.launch {
                authState = AuthUiState.Loading
                authInfoMessage = null
                runCatching {
                    val cred = GoogleAuthProvider.getCredential(idToken, null)
                    val res = FirebaseAuth.getInstance().signInWithCredential(cred).await()
                    val user = res.user ?: error("Authentication failed.")
                    resolveAndAuthorizeUser(user).getOrThrow()
                }.onSuccess { member ->
                    onMemberAuthorized(member)
                }.onFailure { err ->
                    authState = AuthUiState.Error(err.message ?: "Sign-in failed.")
                }
            }
        } catch (e: ApiException) {
            authState = AuthUiState.Error("Google Sign-In failed (code ${e.statusCode}). Try Email & Password login above.")
        }
    }

    // 1. First-time Welcome & Progressive Optional Permissions Setup
    if (showOnboarding) {
        WelcomeSetupScreen(
            onFinishSetup = {
                prefs.setOnboardingComplete(true)
                showOnboarding = false
            }
        )
        return
    }

    // 2. MANDATORY Sign-in Wall — nobody can enter the workspace without login!
    val currentMember = (authState as? AuthUiState.Authenticated)?.member
    if (currentMember == null) {
        SignInScreen(
            firebaseConfigured = firebaseConfigured,
            googleOAuthClientPresent = webClientId.isNotBlank(),
            isLoading = authState is AuthUiState.Loading,
            errorMessage = (authState as? AuthUiState.Error)?.message,
            infoMessage = authInfoMessage,
            showResendVerification = showResendVerification,
            onEmailSignInClick = { email, password ->
                scope.launch {
                    authState = AuthUiState.Loading
                    authInfoMessage = null
                    runCatching {
                        val res = FirebaseAuth.getInstance()
                            .signInWithEmailAndPassword(email, password)
                            .await()
                        val user = res.user ?: error("Authentication failed.")
                        resolveAndAuthorizeUser(user).getOrThrow()
                    }.onSuccess { member ->
                        onMemberAuthorized(member)
                    }.onFailure { err ->
                        authState = AuthUiState.Error(err.message ?: "Email sign-in failed.")
                    }
                }
            },
            onEmailSignUpClick = { email, password, displayName ->
                scope.launch {
                    authState = AuthUiState.Loading
                    authInfoMessage = null
                    runCatching {
                        val res = FirebaseAuth.getInstance()
                            .createUserWithEmailAndPassword(email, password)
                            .await()
                        val user = res.user ?: error("Account creation failed.")
                        if (displayName.isNotBlank()) {
                            val profileUpdate = UserProfileChangeRequest.Builder()
                                .setDisplayName(displayName)
                                .build()
                            runCatching { user.updateProfile(profileUpdate).await() }
                        }
                        user.sendEmailVerification().await()
                        showResendVerification = true
                    }.onSuccess {
                        authState = AuthUiState.SignedOut
                        authInfoMessage = "Verification email sent to $email. Please verify your email and then tap Sign In."
                    }.onFailure { err ->
                        authState = AuthUiState.Error(err.message ?: "Could not create account.")
                    }
                }
            },
            onPasswordResetClick = { email ->
                scope.launch {
                    authState = AuthUiState.Loading
                    authInfoMessage = null
                    runCatching {
                        FirebaseAuth.getInstance().sendPasswordResetEmail(email).await()
                    }.onSuccess {
                        authState = AuthUiState.SignedOut
                        authInfoMessage = "Password reset link sent to $email."
                    }.onFailure { err ->
                        authState = AuthUiState.Error(err.message ?: "Could not send password reset email.")
                    }
                }
            },
            onResendVerificationClick = {
                scope.launch {
                    val user = FirebaseAuth.getInstance().currentUser
                    if (user == null) {
                        authState = AuthUiState.Error("Please enter your email & password and tap Sign In first.")
                        return@launch
                    }
                    runCatching {
                        user.sendEmailVerification().await()
                    }.onSuccess {
                        authState = AuthUiState.SignedOut
                        authInfoMessage = "Verification email re-sent to ${user.email}."
                    }.onFailure { err ->
                        authState = AuthUiState.Error(err.message ?: "Could not send verification email.")
                    }
                }
            },
            onGoogleSignInClick = {
                authInfoMessage = null
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(webClientId)
                    .requestEmail()
                    .build()
                val client = GoogleSignIn.getClient(context, gso)
                googleSignInLauncher.launch(client.signInIntent)
            },
            onOpenPermissionsSetup = { showOnboarding = true }
        )
        return
    }

    // 3. Strictly Owner-only Admin Panel
    if (showOwnerAdmin && currentMember.role.isSuperAdmin) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Owner Control") },
                    navigationIcon = {
                        IconButton(onClick = { showOwnerAdmin = false }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { innerPadding ->
            OwnerAdminScreen(
                currentMember = currentMember,
                backendConfigured = AppConfig.isBackendConfigured,
                onInviteSubmit = { _, _ -> },
                onTransferOwnershipRequest = { _, _ -> },
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    // 4. Authenticated Main 5-Tab Premium Glassmorphism Workspace
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var discoverTab by rememberSaveable { mutableStateOf(DiscoverTab.TRENDS) }
    var teamTab by rememberSaveable { mutableStateOf(TeamTab.LIVE) }
    var showNotificationsSheet by rememberSaveable { mutableStateOf(false) }

    fun navigateTo(destination: AppDestination) {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Auto-route straight to Team Activation when tapped from FCM push notification
    LaunchedEffect(deepLinkedAlertId) {
        if (!deepLinkedAlertId.isNullOrBlank()) {
            teamTab = TeamTab.LIVE
            navigateTo(AppDestination.TEAM)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "YouTuber Sathi",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${currentMember.displayName} · ${currentMember.role.displayLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showNotificationsSheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = "Open notifications"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)) {
                AppDestination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateTo(destination) },
                        icon = {
                            Icon(
                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                contentDescription = destination.label
                            )
                        },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.HOME.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppDestination.HOME.route) {
                HomeDashboardScreen(
                    onOpenDiscover = { tab ->
                        discoverTab = tab
                        navigateTo(AppDestination.DISCOVER)
                    },
                    onOpenAnalytics = { navigateTo(AppDestination.ANALYTICS) },
                    onOpenTeam = { tab ->
                        teamTab = tab
                        navigateTo(AppDestination.TEAM)
                    },
                    onOpenNotifications = { showNotificationsSheet = true }
                )
            }
            composable(AppDestination.DISCOVER.route) {
                DiscoverScreen(
                    selectedTab = discoverTab,
                    onTabSelected = { discoverTab = it }
                )
            }
            composable(AppDestination.ANALYTICS.route) {
                AnalyticsScreen()
            }
            composable(AppDestination.TEAM.route) {
                TeamScreen(
                    currentMember = currentMember,
                    presenceManager = presenceManager,
                    selectedTab = teamTab,
                    onTabSelected = { teamTab = it },
                    deepLinkedAlertId = deepLinkedAlertId,
                    onClearDeepLink = onClearDeepLink
                )
            }
            composable(AppDestination.SETTINGS.route) {
                SettingsScreen(
                    currentMember = currentMember,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    onOpenPermissionsSetup = { showOnboarding = true },
                    onOpenOwnerAdmin = { showOwnerAdmin = true },
                    onLogoutClick = {
                        presenceManager.markOfflineForLogout()
                        runCatching { FirebaseAuth.getInstance().signOut() }
                        authState = AuthUiState.SignedOut
                    }
                )
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Notifications",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                HonestEmptyStateCard(
                    icon = Icons.Rounded.Notifications,
                    title = "Team Alerts & Inbox",
                    message = "Urgent Team Activation Alerts sent via FCM also appear inside Team → Live where you can respond Active Now, On the Way, or Unavailable."
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
