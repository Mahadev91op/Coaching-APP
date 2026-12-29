package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.config.WhiteLabelConfig
import com.example.data.AnnouncementItem
import com.example.data.AppTab
import com.example.data.BatchDemoVideo
import com.example.data.BatchItem
import com.example.data.BatchRepository
import com.example.data.BatchSubjectFolder
import com.example.data.CoachingRepository
import com.example.data.CouponItem
import com.example.data.GoalCatalog
import com.example.data.GoalCatalogRepository
import com.example.data.GoalSelectionResult
import com.example.data.GoogleSignInPayload
import com.example.data.LegalTopic
import com.example.data.OnboardingPreferences
import com.example.data.OnboardingSnapshot
import com.example.data.OrderDraft
import com.example.data.PaymentConfig
import com.example.data.PaymentServerStatus
import com.example.data.PendingPaymentStore
import com.example.data.PendingRazorpayPayment
import com.example.data.RazorpayPaymentService
import com.example.data.ReferralConfig
import com.example.data.SeedCatalog
import com.example.data.StandaloneNote
import com.example.data.ThemePreferences
import com.example.data.UiState
import com.example.data.attemptAutoSignIn
import com.example.data.findActivity
import com.example.data.signOutUser
import com.example.data.toOrderDraft
import com.example.ui.components.ApexTopHeader
import com.example.ui.components.DevSamDrawerContent
import com.example.ui.components.SlimBottomNavigationBar
import com.example.ui.screens.AnnouncementsScreen
import com.example.ui.screens.ApplyCouponScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BatchClassroomScreen
import com.example.ui.screens.BatchDetailScreen
import com.example.ui.screens.BatchesFeedScreen
import com.example.ui.screens.CourseDetailSheet
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.DemoVideoPlayerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyClassesScreen
import com.example.ui.screens.NoteReaderScreen
import com.example.ui.screens.NotesStoreScreen
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.screens.OnboardingStep
import com.example.ui.screens.OrderSummaryScreen
import com.example.ui.screens.PaymentSuccessScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.sheets.LegalModalSheet
import com.example.ui.sheets.ReferralSheet
import com.example.ui.sheets.SampleNoteReaderDialog
import com.example.ui.theme.ApexHubTheme
import com.example.ui.theme.ApexTheme
import com.example.ui.viewmodel.AppViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.UUID

sealed interface RazorpayCallbackEvent {
    data class Success(val paymentId: String, val orderId: String, val signature: String) : RazorpayCallbackEvent
    data class Failure(val code: Int, val message: String) : RazorpayCallbackEvent
}

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {

    companion object {
        private val _razorpayEvents = MutableSharedFlow<RazorpayCallbackEvent>(extraBufferCapacity = 4)
        val razorpayEvents = _razorpayEvents.asSharedFlow()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Checkout.preload(applicationContext)
        setContent {
            val context = LocalContext.current
            val themePrefs = remember(context) { ThemePreferences(context.applicationContext) }
            val isDarkTheme by themePrefs.isDarkTheme.collectAsState(initial = false)
            val scope = rememberCoroutineScope()

            ApexHubTheme(darkTheme = isDarkTheme) {
                ApexHubRoot(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = {
                        scope.launch { themePrefs.setDarkTheme(!isDarkTheme) }
                    },
                )
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        _razorpayEvents.tryEmit(
            RazorpayCallbackEvent.Success(
                paymentId = razorpayPaymentId.orEmpty(),
                orderId = paymentData?.orderId.orEmpty(),
                signature = paymentData?.signature.orEmpty(),
            )
        )
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        val cleanMsg = response?.takeIf { it.isNotBlank() }?.take(140) ?: "Payment cancelled or failed."
        _razorpayEvents.tryEmit(RazorpayCallbackEvent.Failure(code, cleanMsg))
    }
}

@Composable
private fun ApexHubRoot(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val onboardingPrefs = remember(context) { OnboardingPreferences(context.applicationContext) }
    val onboarding by onboardingPrefs.snapshot.collectAsState(initial = OnboardingSnapshot())
    val catalogRepo = remember(context) { GoalCatalogRepository(context.applicationContext) }

    var goalCatalog by remember { mutableStateOf<GoalCatalog?>(null) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var authLegalTopic by remember { mutableStateOf<LegalTopic?>(null) }
    var showGoalPickerOverlay by remember { mutableStateOf(false) }
    var showAuthPrompt by remember { mutableStateOf(false) }
    var isSigningOut by remember { mutableStateOf(false) }
    var launchOnBatchesTab by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            if (!isSigningOut) {
                currentUser = auth.currentUser
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        goalCatalog = catalogRepo.fetchGoalCatalog()
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    fun syncAuthenticatedGoogleUser(
        payload: GoogleSignInPayload?,
        phoneDigits: String = "",
        lang: String = onboarding.preferredLanguage,
    ) {
        scope.launch {
            val signedInUser = Firebase.auth.currentUser ?: return@launch
            currentUser = signedInUser
            val repo = CoachingRepository(context.applicationContext)
            val phoneE164 = if (phoneDigits.length == 10) "+91$phoneDigits" else ""
            val resolvedName = payload?.displayName?.takeIf { it.isNotBlank() }
                ?: signedInUser.displayName?.takeIf { it.isNotBlank() }
                ?: signedInUser.email?.substringBefore("@").orEmpty()
            val resolvedEmail = payload?.email?.takeIf { it.isNotBlank() }
                ?: signedInUser.email.orEmpty()

            val profile = repo.ensureUserProfile(
                preferredName = resolvedName,
                preferredEmail = resolvedEmail,
                preferredPhotoUrl = payload?.photoUrl ?: signedInUser.photoUrl?.toString(),
                phoneE164 = phoneE164,
                preferredLanguage = lang,
            ).getOrNull()

            val finalName = profile?.displayName?.takeIf { it.isNotBlank() } ?: resolvedName
            onboardingPrefs.saveProfilePreview(finalName, phoneE164.ifBlank { profile?.phoneE164.orEmpty() }, lang)

            val savedGoalLabel = profile?.selectedGoalLabel.orEmpty()
            if (savedGoalLabel.isNotBlank()) {
                onboardingPrefs.saveGoalSelection(
                    GoalSelectionResult(
                        pathIds = profile?.selectedGoalPath.orEmpty(),
                        formattedLabel = savedGoalLabel,
                        categoryGroup = profile?.selectedCategory?.ifBlank { "All" } ?: "All",
                    ),
                    markCompleted = true,
                )
                showGoalPickerOverlay = false
                showAuthPrompt = false
            } else {
                // Brand new Gmail user: auto-signed-up with real name, go straight to Select Goal (skip Name screen!)
                showGoalPickerOverlay = !onboarding.completed
                showAuthPrompt = false
            }
        }
    }

    LaunchedEffect(currentUser?.uid) {
        val activeUser = currentUser ?: return@LaunchedEffect
        val repo = CoachingRepository(context.applicationContext)
        val profile = repo.ensureUserProfile(
            preferredName = activeUser.displayName,
            preferredEmail = activeUser.email,
            preferredPhotoUrl = activeUser.photoUrl?.toString(),
        ).getOrNull()
        val savedGoalLabel = profile?.selectedGoalLabel.orEmpty()
        if (savedGoalLabel.isNotBlank() && !onboarding.completed) {
            onboardingPrefs.saveProfilePreview(
                profile?.displayName?.ifBlank { activeUser.displayName.orEmpty() }.orEmpty(),
                profile?.phoneE164.orEmpty(),
                profile?.preferredLanguage?.ifBlank { "en" } ?: "en",
            )
            onboardingPrefs.saveGoalSelection(
                GoalSelectionResult(
                    pathIds = profile?.selectedGoalPath.orEmpty(),
                    formattedLabel = savedGoalLabel,
                    categoryGroup = profile?.selectedCategory?.ifBlank { "All" } ?: "All",
                ),
                markCompleted = true,
            )
            showGoalPickerOverlay = false
        }
    }

    val user = currentUser
    when {
        !onboarding.completed || showGoalPickerOverlay -> {
            OnboardingFlowScreen(
                catalog = goalCatalog,
                initialStep = when {
                    showGoalPickerOverlay -> OnboardingStep.SELECT_GOAL
                    user != null && !onboarding.completed -> OnboardingStep.SELECT_GOAL
                    else -> OnboardingStep.LOGIN
                },
                initialName = onboarding.studentName.ifBlank { user?.displayName.orEmpty() },
                initialPhoneDigits = onboarding.phoneE164.removePrefix("+91").filter { it.isDigit() },
                initialLanguage = onboarding.preferredLanguage,
                signedInEmail = user?.email.orEmpty(),
                authScope = scope,
                onGoogleAuthSuccess = { payload, phoneDigits, lang ->
                    syncAuthenticatedGoogleUser(payload, phoneDigits, lang)
                },
                onOpenLegal = { authLegalTopic = it },
                onCompleted = { name, phoneE164, lang, goal, notifGranted ->
                    scope.launch {
                        val activeUser = Firebase.auth.currentUser
                        val finalName = name.ifBlank {
                            activeUser?.displayName?.takeIf { it.isNotBlank() }
                                ?: activeUser?.email?.substringBefore("@").orEmpty()
                        }
                        onboardingPrefs.saveProfilePreview(finalName, phoneE164, lang)
                        onboardingPrefs.saveNotificationConsent(notifGranted)
                        onboardingPrefs.saveGoalSelection(goal, markCompleted = true)
                        if (activeUser != null) {
                            val repo = CoachingRepository(context.applicationContext)
                            repo.ensureUserProfile(
                                preferredName = finalName,
                                preferredEmail = activeUser.email,
                                preferredPhotoUrl = activeUser.photoUrl?.toString(),
                                phoneE164 = phoneE164,
                                preferredLanguage = lang,
                            )
                            repo.updateOnboardingGoal(
                                studentName = finalName,
                                phoneE164 = phoneE164,
                                preferredLanguage = lang,
                                goal = goal,
                                notificationConsent = notifGranted,
                            )
                        }
                        showGoalPickerOverlay = false
                        launchOnBatchesTab = true
                    }
                },
            )
        }

        showAuthPrompt && user == null -> {
            BackHandler { showAuthPrompt = false }
            AuthScreen(
                authScope = scope,
                onAuthSuccess = { payload ->
                    syncAuthenticatedGoogleUser(payload)
                },
                onOpenLegal = { authLegalTopic = it },
            )
        }

        user != null -> {
            key(user.uid) {
                val repository = remember(user.uid) { CoachingRepository(context.applicationContext) }
                val vm: AppViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer { AppViewModel(repository) }
                    },
                )
                AuthenticatedAppShell(
                    displayName = onboarding.studentName.ifBlank { user.displayName.orEmpty() },
                    email = user.email.orEmpty(),
                    photoUrl = user.photoUrl?.toString(),
                    selectedGoalLabel = onboarding.selectedGoalLabel,
                    onChangeGoal = { showGoalPickerOverlay = true },
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    coachingRepo = repository,
                    viewModel = vm,
                    launchOnBatchesTab = launchOnBatchesTab,
                    onConsumeBatchesLaunch = { launchOnBatchesTab = false },
                    onSignOut = {
                        isSigningOut = true
                        showGoalPickerOverlay = false
                        showAuthPrompt = false
                        launchOnBatchesTab = false
                        scope.launch {
                            onboardingPrefs.clearSession()
                            currentUser = null
                            signOutUser(credentialManager, scope) {
                                isSigningOut = false
                            }
                        }
                    },
                )
            }
        }

        else -> {
            PreviewHomeShell(
                onboarding = onboarding,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onChangeGoal = { showGoalPickerOverlay = true },
                onSignInRequest = { showAuthPrompt = true },
                authScope = scope,
                onAuthSuccess = { payload ->
                    syncAuthenticatedGoogleUser(payload)
                },
                onOpenLegal = { authLegalTopic = it },
            )
        }
    }

    authLegalTopic?.let { topic ->
        LegalModalSheet(
            topic = topic,
            onCopyMessage = {},
            onDismiss = { authLegalTopic = null },
        )
    }
}

@Composable
private fun PreviewHomeShell(
    onboarding: OnboardingSnapshot,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onChangeGoal: () -> Unit,
    onSignInRequest: () -> Unit,
    authScope: kotlinx.coroutines.CoroutineScope,
    onAuthSuccess: (GoogleSignInPayload?) -> Unit,
    onOpenLegal: (LegalTopic) -> Unit,
) {
    var selectedCategory by remember(onboarding.selectedCategory) {
        mutableStateOf(onboarding.selectedCategory.ifBlank { "All" })
    }
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val guestContext = LocalContext.current
    val guestBatchRepo = remember(guestContext) { BatchRepository(guestContext.applicationContext) }
    var guestBatches by remember { mutableStateOf<List<BatchItem>>(emptyList()) }
    LaunchedEffect(guestBatchRepo) {
        guestBatches = guestBatchRepo.loadBatches()
    }

    BackHandler(enabled = selectedTab != AppTab.HOME) { selectedTab = AppTab.HOME }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (selectedTab != AppTab.HOME && selectedTab != AppTab.NOTES) {
                ApexTopHeader(
                    selectedCategory = selectedCategory,
                    onCategorySelected = { selectedCategory = it },
                    onReferClick = {
                        scope.launch { snackbarHostState.showSnackbar("Sign in to unlock your referral code") }
                    },
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                )
            }
        },
        bottomBar = {
            SlimBottomNavigationBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (selectedTab) {
                AppTab.HOME -> HomeScreen(
                    displayName = onboarding.studentName.ifBlank { "Student" },
                    streakDays = 1L,
                    selectedGoalLabel = onboarding.selectedGoalLabel,
                    batches = guestBatches,
                    enrollments = emptyList(),
                    hasUnreadAnnouncements = true,
                    onOpenMenu = { onSignInRequest() },
                    onOpenAnnouncements = { onSignInRequest() },
                    onChangeGoal = onChangeGoal,
                    onExploreBatches = { selectedTab = AppTab.COURSES },
                    onExploreNotes = { selectedTab = AppTab.NOTES },
                    onOpenClasses = { onSignInRequest() },
                    onOpenBatchDetail = { onSignInRequest() },
                    onOpenLegal = onOpenLegal,
                )

                AppTab.COURSES -> CoursesScreen(
                    courses = SeedCatalog.courses.filter {
                        selectedCategory == "All" || it.category == selectedCategory
                    },
                    selectedCategory = selectedCategory,
                    selectedMedium = "All",
                    searchQuery = "",
                    onCategorySelected = { selectedCategory = it },
                    onMediumSelected = {},
                    onSearchChange = {},
                    onCourseClick = { onSignInRequest() },
                )

                AppTab.NOTES -> NotesStoreScreen(
                    allNotes = SeedCatalog.standaloneNotes,
                    selectedSubject = "All",
                    selectedMedium = "All",
                    searchQuery = "",
                    bookmarkedIds = emptySet(),
                    ownedNoteIds = emptySet(),
                    hasUnreadAnnouncements = true,
                    onOpenMenu = { onSignInRequest() },
                    onOpenAnnouncements = { onSignInRequest() },
                    onSubjectSelected = {},
                    onMediumSelected = {},
                    onSearchChange = {},
                    onBookmarkToggle = { onSignInRequest() },
                    onOpenNote = { onSignInRequest() },
                    onBuyClick = { onSignInRequest() },
                    onResetFilters = { selectedCategory = "All" },
                )

                AppTab.CLASSES, AppTab.PROFILE -> AuthScreen(
                    authScope = authScope,
                    onAuthSuccess = onAuthSuccess,
                    onOpenLegal = onOpenLegal,
                )
            }
        }
    }
}

private sealed interface BatchFlowOverlay {
    data class BatchDetail(val batch: BatchItem) : BatchFlowOverlay
    data class BatchClassroom(val batch: BatchItem) : BatchFlowOverlay
    data class DemoVideo(val batch: BatchItem, val video: BatchDemoVideo) : BatchFlowOverlay
    data class NoteReader(val note: StandaloneNote) : BatchFlowOverlay
    data class Announcements(val batchId: String?) : BatchFlowOverlay
    data object OrderSummary : BatchFlowOverlay
    data object ApplyCoupon : BatchFlowOverlay
    data class PaymentSuccess(
        val itemId: String,
        val itemType: String,
        val itemTitle: String,
        val paymentId: String,
        val amountInr: Long,
    ) : BatchFlowOverlay
}

@Composable
private fun AuthenticatedAppShell(
    displayName: String,
    email: String,
    photoUrl: String?,
    selectedGoalLabel: String,
    onChangeGoal: () -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    coachingRepo: CoachingRepository,
    viewModel: AppViewModel,
    launchOnBatchesTab: Boolean,
    onConsumeBatchesLaunch: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val batchRepo = remember(context) { BatchRepository(context.applicationContext) }
    val razorpayService = remember { RazorpayPaymentService() }
    val pendingStore = remember(context) { PendingPaymentStore(context.applicationContext) }
    val pendingPayment by pendingStore.pendingPayment.collectAsStateWithLifecycle(initialValue = null)

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedMedium by viewModel.selectedMedium.collectAsStateWithLifecycle()
    val selectedNoteSubject by viewModel.selectedNoteSubject.collectAsStateWithLifecycle()
    val noteSearch by viewModel.noteSearch.collectAsStateWithLifecycle()

    val courses by viewModel.courses.collectAsStateWithLifecycle()
    val standaloneNotes by viewModel.standaloneNotes.collectAsStateWithLifecycle()
    val filteredNotes by viewModel.filteredNotes.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val enrollmentsState by viewModel.enrollmentsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()

    val activeCourseDetail by viewModel.activeCourseDetail.collectAsStateWithLifecycle()
    val activeSampleNote by viewModel.activeSampleNote.collectAsStateWithLifecycle()
    val activeLegalTopic by viewModel.activeLegalTopic.collectAsStateWithLifecycle()
    val showReferralSheet by viewModel.showReferralSheet.collectAsStateWithLifecycle()

    val profile = (userProfileState as? UiState.Success)?.data
    val enrollments = (enrollmentsState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val bookmarkedIds = remember(bookmarks) { bookmarks.map { it.noteId }.toSet() }
    val snackbarHostState = remember { SnackbarHostState() }

    // Batch catalog + Checkout flow state (100% Firestore-driven with seed fallback)
    var batches by remember { mutableStateOf<List<BatchItem>>(emptyList()) }
    var isBatchesLoading by remember { mutableStateOf(true) }
    var batchSearch by remember { mutableStateOf("") }
    var allAnnouncements by remember { mutableStateOf<List<AnnouncementItem>>(emptyList()) }
    var activeBatchFolders by remember { mutableStateOf<List<BatchSubjectFolder>>(emptyList()) }
    var activeBatchAnnouncements by remember { mutableStateOf<List<AnnouncementItem>>(emptyList()) }
    var coupons by remember { mutableStateOf<List<CouponItem>>(emptyList()) }
    var paymentConfig by remember { mutableStateOf(PaymentConfig()) }
    var referralConfig by remember { mutableStateOf(ReferralConfig()) }
    var overlay by remember { mutableStateOf<BatchFlowOverlay?>(null) }
    var currentDraft by remember { mutableStateOf<OrderDraft?>(null) }
    var isDemoEnrolling by remember { mutableStateOf(false) }
    var demoBuyingNoteId by remember { mutableStateOf<String?>(null) }
    var isStartingRazorpay by remember { mutableStateOf(false) }
    var isWakingServer by remember { mutableStateOf(false) }
    var serverStatus by remember { mutableStateOf(PaymentServerStatus.CHECKING) }
    var isVerifyingPending by remember { mutableStateOf(false) }
    var activeRzpFirestoreOrderId by remember { mutableStateOf("") }
    var activeRzpOrderId by remember { mutableStateOf("") }
    var announcementsReturnOverlay by remember { mutableStateOf<BatchFlowOverlay?>(null) }
    val flowScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    // GPU-only auto-hide bottom bar offset (zero LazyColumn jitter)
    val density = LocalDensity.current
    val navInsetPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val bottomBarHeightPx = remember(density, navInsetPx) {
        with(density) { 64.dp.toPx() } + navInsetPx
    }
    var bottomBarOffsetPx by remember { mutableFloatStateOf(0f) }
    val bottomBarScrollConnection = remember(bottomBarHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta != 0f) {
                    val next = (bottomBarOffsetPx - delta).coerceIn(0f, bottomBarHeightPx)
                    bottomBarOffsetPx = next
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(selectedTab) {
        bottomBarOffsetPx = 0f
    }

    LaunchedEffect(batchRepo) {
        isBatchesLoading = true
        batches = batchRepo.loadBatches()
        coupons = batchRepo.loadCoupons()
        allAnnouncements = batchRepo.loadAnnouncements(null)
        paymentConfig = batchRepo.loadPaymentConfig()
        referralConfig = batchRepo.loadReferralConfig()
        isBatchesLoading = false
    }

    suspend fun pingPaymentServer() {
        val backendUrl = razorpayService.resolveBackendUrl(paymentConfig)
        if (!backendUrl.startsWith("https://")) {
            serverStatus = PaymentServerStatus.OFFLINE
            return
        }
        serverStatus = PaymentServerStatus.CHECKING
        val ok = razorpayService.checkServerHealth(backendUrl).getOrDefault(false)
        serverStatus = if (ok) PaymentServerStatus.READY else PaymentServerStatus.OFFLINE
    }

    suspend fun runVerifyAndUnlock(pending: PendingRazorpayPayment) {
        val backendUrl = razorpayService.resolveBackendUrl(paymentConfig)
        if (!backendUrl.startsWith("https://")) {
            viewModel.notify("Backend verification URL not configured yet.")
            return
        }
        val token = runCatching { Firebase.auth.currentUser?.getIdToken(false)?.await()?.token }
            .getOrNull()
        if (token.isNullOrBlank()) {
            viewModel.notify("Please sign in again to verify your payment.")
            return
        }
        isVerifyingPending = true
        isWakingServer = false
        razorpayService.verifyAndUnlock(
            backendBaseUrl = backendUrl,
            firebaseIdToken = token,
            pending = pending,
            onWakingServer = { isWakingServer = true },
        )
            .onSuccess {
                pendingStore.clear()
                currentDraft = null
                serverStatus = PaymentServerStatus.READY
                overlay = BatchFlowOverlay.PaymentSuccess(
                    itemId = pending.itemId,
                    itemType = pending.itemType,
                    itemTitle = pending.itemTitle,
                    paymentId = pending.razorpayPaymentId,
                    amountInr = pending.finalAmountInr,
                )
            }
            .onFailure { err ->
                viewModel.notify(err.message ?: "Verification pending — tap Retry in Profile.")
            }
        isWakingServer = false
        isVerifyingPending = false
    }

    LaunchedEffect(Unit) {
        MainActivity.razorpayEvents.collect { event ->
            when (event) {
                is RazorpayCallbackEvent.Success -> {
                    val draft = currentDraft
                    if (draft != null) {
                        val pending = PendingRazorpayPayment(
                            orderCode = draft.orderCode,
                            firestoreOrderId = activeRzpFirestoreOrderId,
                            razorpayOrderId = event.orderId.ifBlank { activeRzpOrderId },
                            razorpayPaymentId = event.paymentId,
                            razorpaySignature = event.signature,
                            itemId = draft.batch.id,
                            itemType = draft.itemType,
                            itemTitle = draft.batch.title,
                            mrpInr = draft.batch.mrpInr,
                            salePriceInr = draft.batch.salePriceInr,
                            discountInr = draft.couponDiscountInr,
                            finalAmountInr = draft.finalAmountInr,
                            couponCode = draft.appliedCouponCode,
                        )
                        pendingStore.save(pending)
                        runVerifyAndUnlock(pending)
                    }
                }
                is RazorpayCallbackEvent.Failure -> {
                    viewModel.notify(event.message)
                }
            }
        }
    }

    fun startRazorpayCheckout(draft: OrderDraft) {
        val activity = context.findActivity()
        if (activity == null) {
            viewModel.notify("Unable to open Razorpay Checkout on this screen.")
            return
        }
        if (!razorpayService.isConfigured(paymentConfig)) {
            viewModel.notify("Add RAZORPAY_KEY_ID in Secrets to enable live Razorpay payments.")
            return
        }
        if (isStartingRazorpay) return
        isStartingRazorpay = true
        isWakingServer = false
        flowScope.launch {
            val token = runCatching { Firebase.auth.currentUser?.getIdToken(false)?.await()?.token }.getOrNull()
            val backendUrl = razorpayService.resolveBackendUrl(paymentConfig)
            if (token.isNullOrBlank()) {
                viewModel.notify("Please sign in again before paying.")
                isStartingRazorpay = false
                return@launch
            }
            razorpayService.createServerOrder(
                backendBaseUrl = backendUrl,
                firebaseIdToken = token,
                itemId = draft.batch.id,
                itemType = draft.itemType,
                couponCode = draft.appliedCouponCode,
                orderCode = draft.orderCode,
                onWakingServer = { isWakingServer = true },
            ).onSuccess { order ->
                serverStatus = PaymentServerStatus.READY
                activeRzpFirestoreOrderId = order.firestoreOrderId
                activeRzpOrderId = order.razorpayOrderId
                runCatching {
                    razorpayService.openStandardCheckout(
                        activity = activity,
                        keyId = order.keyId.ifBlank { razorpayService.resolveKeyId(paymentConfig) },
                        razorpayOrderId = order.razorpayOrderId,
                        amountPaise = order.amountPaise,
                        currency = order.currency,
                        merchantName = paymentConfig.merchantName,
                        title = draft.batch.title,
                        description = "${if (draft.itemType == "NOTE") "Notes" else "Batch"} • ${draft.batch.title}",
                        studentName = profile?.displayName?.ifBlank { displayName } ?: displayName,
                        studentEmail = profile?.email?.ifBlank { email } ?: email,
                        studentPhone = profile?.phoneE164.orEmpty(),
                    )
                }.onFailure { err ->
                    viewModel.notify(err.message ?: "Could not open Razorpay Checkout.")
                }
            }.onFailure { err ->
                serverStatus = PaymentServerStatus.OFFLINE
                viewModel.notify(err.message ?: "Unable to reach payment server. Please retry.")
            }
            isWakingServer = false
            isStartingRazorpay = false
        }
    }

    LaunchedEffect(overlay) {
        when (val ov = overlay) {
            is BatchFlowOverlay.BatchDetail -> {
                activeBatchFolders = batchRepo.loadBatchChapters(ov.batch.id)
                activeBatchAnnouncements = batchRepo.loadAnnouncements(ov.batch.id)
            }
            is BatchFlowOverlay.BatchClassroom -> {
                activeBatchFolders = batchRepo.loadBatchChapters(ov.batch.id)
                activeBatchAnnouncements = batchRepo.loadAnnouncements(ov.batch.id)
            }
            is BatchFlowOverlay.Announcements -> {
                activeBatchAnnouncements = batchRepo.loadAnnouncements(ov.batchId)
            }
            BatchFlowOverlay.OrderSummary -> {
                pingPaymentServer()
            }
            else -> Unit
        }
    }

    LaunchedEffect(launchOnBatchesTab) {
        if (launchOnBatchesTab) {
            viewModel.selectTab(AppTab.COURSES)
            onConsumeBatchesLaunch()
        }
    }

    fun startOrderDraft(batch: BatchItem) {
        val code = "DSA-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}"
        currentDraft = OrderDraft(batch = batch, itemType = "COURSE", orderCode = code)
        overlay = BatchFlowOverlay.OrderSummary
    }

    fun startNoteOrderDraft(note: StandaloneNote) {
        val code = "DSA-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}"
        currentDraft = note.toOrderDraft(code)
        overlay = BatchFlowOverlay.OrderSummary
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Secondary tabs return cleanly to Home on system back when no overlay is open
    BackHandler(enabled = overlay == null && selectedTab != AppTab.HOME) {
        viewModel.selectTab(AppTab.HOME)
    }

    val activeOverlay = overlay
    val activeDraft = currentDraft
    if (activeOverlay != null) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                AnimatedContent(
                    targetState = activeOverlay,
                    transitionSpec = {
                        (slideInHorizontally { width -> width / 5 } + fadeIn())
                            .togetherWith(slideOutHorizontally { width -> -width / 6 } + fadeOut())
                    },
                    label = "batch_flow_overlay",
                ) { currentOverlay ->
                    when (currentOverlay) {
                        is BatchFlowOverlay.BatchDetail -> BatchDetailScreen(
                            batch = currentOverlay.batch,
                            subjectFolders = activeBatchFolders,
                            announcements = activeBatchAnnouncements,
                            paymentConfig = paymentConfig,
                            isEnrolled = enrollments.any { it.itemId == currentOverlay.batch.id },
                            isDemoEnrolling = isDemoEnrolling,
                            onBack = { overlay = null },
                            onOpenAnnouncements = {
                                announcementsReturnOverlay = currentOverlay
                                overlay = BatchFlowOverlay.Announcements(currentOverlay.batch.id)
                            },
                            onOpenTerms = { viewModel.openLegal(LegalTopic.TERMS) },
                            onOpenDemoVideo = { video ->
                                overlay = BatchFlowOverlay.DemoVideo(currentOverlay.batch, video)
                            },
                            onDemoEnroll = {
                                if (!isDemoEnrolling) {
                                    isDemoEnrolling = true
                                    flowScope.launch {
                                        batchRepo.demoEnrollBatch(currentOverlay.batch)
                                            .onSuccess {
                                                viewModel.notify("Demo enrolled! Open Classes to explore lessons.")
                                            }
                                            .onFailure { err ->
                                                viewModel.notify(err.message ?: "Could not demo enroll.")
                                            }
                                        isDemoEnrolling = false
                                    }
                                }
                            },
                            onBuyNow = { startOrderDraft(currentOverlay.batch) },
                            onOpenClasses = {
                                overlay = null
                                viewModel.selectTab(AppTab.CLASSES)
                            },
                        )

                        is BatchFlowOverlay.BatchClassroom -> BatchClassroomScreen(
                            batch = currentOverlay.batch,
                            subjectFolders = activeBatchFolders,
                            announcements = activeBatchAnnouncements,
                            paymentConfig = paymentConfig,
                            onBack = { overlay = null },
                            onOpenAnnouncements = {
                                announcementsReturnOverlay = currentOverlay
                                overlay = BatchFlowOverlay.Announcements(currentOverlay.batch.id)
                            },
                        )

                        is BatchFlowOverlay.DemoVideo -> DemoVideoPlayerScreen(
                            batch = currentOverlay.batch,
                            initialVideo = currentOverlay.video,
                            allVideos = currentOverlay.batch.demoVideos,
                            onBack = { overlay = BatchFlowOverlay.BatchDetail(currentOverlay.batch) },
                        )

                        is BatchFlowOverlay.NoteReader -> NoteReaderScreen(
                            note = currentOverlay.note,
                            onBack = { overlay = null },
                        )

                        is BatchFlowOverlay.Announcements -> AnnouncementsScreen(
                            announcements = if (currentOverlay.batchId != null) activeBatchAnnouncements else allAnnouncements,
                            onBack = {
                                val returnTarget = announcementsReturnOverlay
                                announcementsReturnOverlay = null
                                if (returnTarget != null) {
                                    overlay = returnTarget
                                } else {
                                    val bId = currentOverlay.batchId
                                    val b = batches.firstOrNull { it.id == bId }
                                    overlay = if (b != null) BatchFlowOverlay.BatchDetail(b) else null
                                }
                            },
                        )

                        BatchFlowOverlay.OrderSummary -> if (activeDraft != null) {
                            val resolvedBackendHost = remember(paymentConfig) {
                                razorpayService.resolveBackendUrl(paymentConfig)
                                    .removePrefix("https://")
                                    .substringBefore("/")
                            }
                            OrderSummaryScreen(
                                draft = activeDraft,
                                isRazorpayReady = razorpayService.isConfigured(paymentConfig),
                                hasKeyId = razorpayService.resolveKeyId(paymentConfig).startsWith("rzp_"),
                                resolvedBackendHost = resolvedBackendHost,
                                isStartingRazorpay = isStartingRazorpay,
                                isWakingServer = isWakingServer,
                                serverStatus = serverStatus,
                                onRetryServerCheck = { flowScope.launch { pingPaymentServer() } },
                                onBack = {
                                    overlay = if (activeDraft.itemType == "NOTE") {
                                        null
                                    } else {
                                        BatchFlowOverlay.BatchDetail(activeDraft.batch)
                                    }
                                },
                                onOpenCoupons = { overlay = BatchFlowOverlay.ApplyCoupon },
                                onRemoveCoupon = {
                                    currentDraft = activeDraft.copy(
                                        appliedCouponCode = null,
                                        couponLabel = null,
                                        couponDiscountInr = 0L,
                                    )
                                    viewModel.notify("Coupon removed")
                                },
                                onOpenTerms = { viewModel.openLegal(LegalTopic.TERMS) },
                                onProceedToBuy = { startRazorpayCheckout(activeDraft) },
                            )
                        } else {
                            overlay = null
                        }

                        BatchFlowOverlay.ApplyCoupon -> if (activeDraft != null) {
                            ApplyCouponScreen(
                                salePriceInr = activeDraft.batch.salePriceInr,
                                coupons = coupons,
                                onValidateCode = { code ->
                                    batchRepo.validateCouponOrReferral(
                                        rawCode = code,
                                        orderAmountInr = activeDraft.batch.salePriceInr,
                                        availableCoupons = coupons,
                                        referralConfig = referralConfig,
                                    )
                                },
                                onApplyResult = { code, discount ->
                                    currentDraft = activeDraft.copy(
                                        appliedCouponCode = code,
                                        couponDiscountInr = discount,
                                    )
                                    overlay = BatchFlowOverlay.OrderSummary
                                    viewModel.notify("Applied $code — saved ₹$discount!")
                                },
                                onBack = { overlay = BatchFlowOverlay.OrderSummary },
                            )
                        } else {
                            overlay = null
                        }

                        is BatchFlowOverlay.PaymentSuccess -> PaymentSuccessScreen(
                            itemType = currentOverlay.itemType,
                            itemTitle = currentOverlay.itemTitle,
                            paymentId = currentOverlay.paymentId,
                            amountInr = currentOverlay.amountInr,
                            onOpenContent = {
                                if (currentOverlay.itemType.equals("NOTE", ignoreCase = true)) {
                                    val note = standaloneNotes.firstOrNull { it.id == currentOverlay.itemId }
                                    if (note != null) {
                                        overlay = BatchFlowOverlay.NoteReader(note)
                                    } else {
                                        overlay = null
                                        viewModel.selectTab(AppTab.CLASSES)
                                    }
                                } else {
                                    val batch = batches.firstOrNull { it.id == currentOverlay.itemId }
                                    if (batch != null) {
                                        overlay = BatchFlowOverlay.BatchClassroom(batch)
                                    } else {
                                        overlay = null
                                        viewModel.selectTab(AppTab.CLASSES)
                                    }
                                }
                            },
                            onViewReceipts = {
                                overlay = null
                                viewModel.selectTab(AppTab.PROFILE)
                            },
                            onCopiedPaymentId = {
                                viewModel.notify("Razorpay Payment ID copied")
                            },
                        )
                    }
                }
            }
        }

        activeLegalTopic?.let { topic ->
            LegalModalSheet(
                topic = topic,
                onCopyMessage = viewModel::notify,
                onDismiss = viewModel::closeLegal,
            )
        }
        return
    }

    // Close drawer before exiting tab/app on back press
    BackHandler(enabled = drawerState.isOpen) {
        flowScope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = selectedTab == AppTab.HOME ||
            selectedTab == AppTab.COURSES ||
            selectedTab == AppTab.NOTES ||
            selectedTab == AppTab.CLASSES ||
            selectedTab == AppTab.PROFILE ||
            drawerState.isOpen,
        drawerContent = {
            DevSamDrawerContent(
                displayName = profile?.displayName?.ifBlank { displayName } ?: displayName,
                email = profile?.email?.ifBlank { email } ?: email,
                selectedGoalLabel = profile?.selectedGoalLabel?.takeIf { it.isNotBlank() } ?: selectedGoalLabel,
                isDarkTheme = isDarkTheme,
                onClose = { flowScope.launch { drawerState.close() } },
                onChangeGoal = {
                    flowScope.launch { drawerState.close() }
                    onChangeGoal()
                },
                onSelectTab = { tab ->
                    flowScope.launch { drawerState.close() }
                    viewModel.selectTab(tab)
                },
                onToggleTheme = onToggleTheme,
                onOpenLegal = { topic ->
                    flowScope.launch { drawerState.close() }
                    viewModel.openLegal(topic)
                },
                onSignOut = {
                    flowScope.launch { drawerState.close() }
                    onSignOut()
                },
            )
        },
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            ),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 72.dp),
                )
            },
            topBar = {
                if (selectedTab != AppTab.HOME &&
                    selectedTab != AppTab.COURSES &&
                    selectedTab != AppTab.NOTES &&
                    selectedTab != AppTab.CLASSES &&
                    selectedTab != AppTab.PROFILE
                ) {
                    ApexTopHeader(
                        selectedCategory = selectedCategory,
                        onCategorySelected = viewModel::selectCategory,
                        onReferClick = { viewModel.setReferralSheetVisible(true) },
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .nestedScroll(bottomBarScrollConnection),
            ) {
                Crossfade(targetState = selectedTab, label = "tab_crossfade") { tab ->
                    when (tab) {
                        AppTab.HOME -> HomeScreen(
                            displayName = profile?.displayName?.ifBlank { displayName } ?: displayName,
                            streakDays = profile?.streakDays ?: 1L,
                            selectedGoalLabel = profile?.selectedGoalLabel?.takeIf { it.isNotBlank() } ?: selectedGoalLabel,
                            batches = batches,
                            enrollments = enrollments,
                            hasUnreadAnnouncements = allAnnouncements.isNotEmpty(),
                            onOpenMenu = { flowScope.launch { drawerState.open() } },
                            onOpenAnnouncements = { overlay = BatchFlowOverlay.Announcements(null) },
                            onChangeGoal = onChangeGoal,
                            onExploreBatches = { viewModel.selectTab(AppTab.COURSES) },
                            onExploreNotes = { viewModel.selectTab(AppTab.NOTES) },
                            onOpenClasses = { viewModel.selectTab(AppTab.CLASSES) },
                            onOpenBatchDetail = { batch -> overlay = BatchFlowOverlay.BatchDetail(batch) },
                            onOpenLegal = viewModel::openLegal,
                        )

                        AppTab.COURSES -> BatchesFeedScreen(
                            batches = batches,
                            isLoading = isBatchesLoading,
                            selectedGoalLabel = profile?.selectedGoalLabel?.takeIf { it.isNotBlank() } ?: selectedGoalLabel,
                            searchQuery = batchSearch,
                            onSearchChange = { batchSearch = it },
                            onChangeGoal = onChangeGoal,
                            onOpenAnnouncements = { overlay = BatchFlowOverlay.Announcements(null) },
                            onOpenNotesTab = { viewModel.selectTab(AppTab.NOTES) },
                            onOpenClassesTab = { viewModel.selectTab(AppTab.CLASSES) },
                            onOpenMenu = { flowScope.launch { drawerState.open() } },
                            onBatchClick = { batch -> overlay = BatchFlowOverlay.BatchDetail(batch) },
                            onBuyNowClick = { batch -> startOrderDraft(batch) },
                        )

                        AppTab.NOTES -> {
                            val ownedNoteIds = remember(enrollments) {
                                enrollments.filter { it.itemType == "NOTE" }.map { it.itemId }.toSet()
                            }
                            NotesStoreScreen(
                                allNotes = standaloneNotes,
                                selectedSubject = selectedNoteSubject,
                                selectedMedium = selectedMedium,
                                searchQuery = noteSearch,
                                bookmarkedIds = bookmarkedIds,
                                ownedNoteIds = ownedNoteIds,
                                demoBuyingNoteId = demoBuyingNoteId,
                                hasUnreadAnnouncements = allAnnouncements.isNotEmpty(),
                                onOpenMenu = { flowScope.launch { drawerState.open() } },
                                onOpenAnnouncements = {
                                    announcementsReturnOverlay = null
                                    overlay = BatchFlowOverlay.Announcements(null)
                                },
                                onSubjectSelected = viewModel::selectNoteSubject,
                                onMediumSelected = viewModel::selectMedium,
                                onSearchChange = viewModel::updateNoteSearch,
                                onBookmarkToggle = viewModel::toggleBookmark,
                                onOpenNote = { note -> overlay = BatchFlowOverlay.NoteReader(note) },
                                onBuyClick = { note -> startNoteOrderDraft(note) },
                                onDemoBuyClick = { note ->
                                    if (demoBuyingNoteId == null) {
                                        demoBuyingNoteId = note.id
                                        flowScope.launch {
                                            batchRepo.demoEnrollNote(note)
                                                .onSuccess {
                                                    viewModel.notify("Demo purchased! Open Classroom → Notes to read anytime.")
                                                }
                                                .onFailure { err ->
                                                    viewModel.notify(err.message ?: "Could not demo purchase note.")
                                                }
                                            demoBuyingNoteId = null
                                        }
                                    }
                                },
                                onResetFilters = {
                                    viewModel.selectCategory("All")
                                    viewModel.selectNoteSubject("All")
                                    viewModel.selectMedium("All")
                                    viewModel.updateNoteSearch("")
                                },
                            )
                        }

                        AppTab.CLASSES -> MyClassesScreen(
                            batches = batches,
                            notes = standaloneNotes,
                            enrollments = enrollments,
                            orders = orders,
                            hasUnreadAnnouncements = allAnnouncements.isNotEmpty(),
                            onOpenMenu = { flowScope.launch { drawerState.open() } },
                            onOpenAnnouncements = {
                                announcementsReturnOverlay = null
                                overlay = BatchFlowOverlay.Announcements(null)
                            },
                            onBrowseBatches = { viewModel.selectTab(AppTab.COURSES) },
                            onBrowseNotes = { viewModel.selectTab(AppTab.NOTES) },
                            onEnterBatchClassroom = { batch -> overlay = BatchFlowOverlay.BatchClassroom(batch) },
                            onOpenOwnedNote = { note -> overlay = BatchFlowOverlay.NoteReader(note) },
                        )

                        AppTab.PROFILE -> ProfileScreen(
                            displayName = profile?.displayName?.ifBlank { displayName } ?: displayName,
                            email = profile?.email?.ifBlank { email } ?: email,
                            photoUrl = profile?.photoUrl ?: photoUrl,
                            profile = profile,
                            selectedGoalLabel = profile?.selectedGoalLabel?.takeIf { it.isNotBlank() } ?: selectedGoalLabel,
                            enrollments = enrollments,
                            orders = orders,
                            referralConfig = referralConfig,
                            paymentConfig = paymentConfig,
                            pendingPayment = pendingPayment,
                            isVerifyingPending = isVerifyingPending,
                            hasUnreadAnnouncements = allAnnouncements.isNotEmpty(),
                            isDarkTheme = isDarkTheme,
                            onOpenMenu = { flowScope.launch { drawerState.open() } },
                            onOpenAnnouncements = {
                                announcementsReturnOverlay = null
                                overlay = BatchFlowOverlay.Announcements(null)
                            },
                            onToggleTheme = onToggleTheme,
                            onChangeGoal = onChangeGoal,
                            onUpdateProfile = { newName, newPhone, newLang ->
                                coachingRepo.updateUserProfile(newName, newPhone, newLang).onSuccess {
                                    viewModel.notify("Profile updated!")
                                }
                            },
                            onEnsureReferralCode = { coachingRepo.ensureOwnReferralCode(profile) },
                            onOpenReferral = { viewModel.setReferralSheetVisible(true) },
                            onRetryPendingPayment = {
                                pendingPayment?.let { p -> flowScope.launch { runVerifyAndUnlock(p) } }
                            },
                            onOpenLegal = viewModel::openLegal,
                            onCopyMessage = viewModel::notify,
                            onSignOut = onSignOut,
                        )
                    }
                }

                // Sleek 58.dp Bottom Navigation Bar with GPU auto-hide on scroll down
                SlimBottomNavigationBar(
                    selectedTab = selectedTab,
                    onSelectTab = { tab ->
                        bottomBarOffsetPx = 0f
                        viewModel.selectTab(tab)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer {
                            translationY = bottomBarOffsetPx
                        },
                )
            }
        }
    }

    // Sheets & Dialogs
    activeCourseDetail?.let { course ->
        CourseDetailSheet(
            course = course,
            onDismiss = viewModel::closeCourseDetail,
            onStartPreview = { viewModel.startFreePreviewLesson(course) },
            onEnrollClick = {
                viewModel.closeCourseDetail()
                val matchingBatch = batches.firstOrNull { it.id == course.id }
                    ?: BatchItem(
                        id = course.id,
                        title = course.title,
                        subtitle = course.subtitle,
                        classTag = course.category,
                        medium = course.medium,
                        board = course.category,
                        mrpInr = course.mrpInr,
                        salePriceInr = course.priceInr,
                    )
                startOrderDraft(matchingBatch)
            },
        )
    }

    activeSampleNote?.let { note ->
        SampleNoteReaderDialog(
            note = note,
            isBookmarked = note.id in bookmarkedIds,
            onBookmarkToggle = { viewModel.toggleBookmark(note) },
            onUnlockClick = {
                viewModel.closeSampleNote()
                startNoteOrderDraft(note)
            },
            onDismiss = viewModel::closeSampleNote,
        )
    }

    if (showReferralSheet) {
        ReferralSheet(
            referralCode = profile?.referralCode.orEmpty(),
            referralConfig = referralConfig,
            onCopyMessage = viewModel::notify,
            onDismiss = { viewModel.setReferralSheetVisible(false) },
        )
    }

    activeLegalTopic?.let { topic ->
        LegalModalSheet(
            topic = topic,
            onCopyMessage = viewModel::notify,
            onDismiss = viewModel::closeLegal,
        )
    }
}
