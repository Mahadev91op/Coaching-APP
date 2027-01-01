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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.config.WhiteLabelConfig
import com.example.data.AnnouncementItem
import com.example.data.AnnouncementReadPreferences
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
import com.example.data.ClassroomRepository
import com.example.data.GoogleSignInPayload
import com.example.data.LectureNode
import com.example.data.LegalTopic
import com.example.data.LiveSessionNode
import com.example.data.OnboardingPreferences
import com.example.data.OnboardingSnapshot
import com.example.data.OrderDraft
import com.example.data.PaymentConfig
import com.example.data.PaymentServerStatus
import com.example.data.PendingPaymentStore
import com.example.data.PendingRazorpayPayment
import com.example.data.PlaybackResumeStore
import com.example.data.RazorpayPaymentService
import com.example.data.ReferralConfig
import com.example.data.McqQuestion
import com.example.data.Course
import com.example.data.NewChapterAlertItem
import com.example.data.StandaloneNote
import com.example.data.SubjectNode
import com.example.data.TestAttemptRecord
import com.example.data.TestPaper
import com.example.data.TestRepository
import com.example.data.InstalledUpiApp
import com.example.data.ThemePreferences
import com.example.data.UiState
import com.example.data.attemptAutoSignIn
import com.example.data.discoverInstalledUpiApps
import com.example.data.findActivity
import com.example.data.signOutUser
import com.example.data.toOrderDraft
import com.example.ui.components.ApexTopHeader
import com.example.ui.components.BrandedLaunchSplash
import com.example.ui.components.DevSamDrawerContent
import com.example.ui.components.SlimBottomNavigationBar
import com.example.ui.components.buildUpiPaymentUri
import com.example.ui.screens.AnnouncementsScreen
import com.example.ui.screens.ApplyCouponScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BatchClassroomScreen
import com.example.ui.screens.BatchDetailScreen
import com.example.ui.screens.BatchesFeedScreen
import com.example.ui.screens.ClassroomVideoPlayerScreen
import com.example.ui.screens.CourseDetailSheet
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.DemoVideoPlayerScreen
import com.example.ui.screens.DynamicUpiQrScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.McqResultScreen
import com.example.ui.screens.McqTestScreen
import com.example.ui.screens.MyClassesScreen
import com.example.ui.screens.NoteReaderScreen
import com.example.ui.screens.NotesStoreScreen
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.screens.OnboardingStep
import com.example.ui.screens.OrderSummaryScreen
import com.example.ui.screens.PayWithUpiBottomSheet
import com.example.ui.screens.PaymentMethodsScreen
import com.example.ui.screens.PaymentSuccessScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SubjectSyllabusScreen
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
import kotlinx.coroutines.delay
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
        // Razorpay paused temporarily via WhiteLabelConfig.ENABLE_RAZORPAY = false.
        // Uncomment below when re-enabling live Razorpay checkout:
        // if (WhiteLabelConfig.ENABLE_RAZORPAY) Checkout.preload(applicationContext)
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
    var showLaunchSplash by remember { mutableStateOf(true) }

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
        val startMs = System.currentTimeMillis()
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
        val elapsed = System.currentTimeMillis() - startMs
        if (elapsed < 750L) delay(750L - elapsed)
        showLaunchSplash = false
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

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(targetState = showLaunchSplash, label = "launch_splash_crossfade") { showingSplash ->
            if (showingSplash) {
                BrandedLaunchSplash()
            } else {
                val activeUser = currentUser
                when {
                    !onboarding.completed || showGoalPickerOverlay -> {
                        OnboardingFlowScreen(
                            catalog = goalCatalog,
                            initialStep = when {
                                showGoalPickerOverlay -> OnboardingStep.SELECT_GOAL
                                activeUser != null && !onboarding.completed -> OnboardingStep.SELECT_GOAL
                                else -> OnboardingStep.LOGIN
                            },
                            initialName = onboarding.studentName.ifBlank { activeUser?.displayName.orEmpty() },
                            initialPhoneDigits = onboarding.phoneE164.removePrefix("+91").filter { it.isDigit() },
                            initialLanguage = onboarding.preferredLanguage,
                            signedInEmail = activeUser?.email.orEmpty(),
                            authScope = scope,
                            onGoogleAuthSuccess = { payload, phoneDigits, lang ->
                                syncAuthenticatedGoogleUser(payload, phoneDigits, lang)
                            },
                            onOpenLegal = { authLegalTopic = it },
                            onCompleted = { name, phoneE164, lang, goal, notifGranted ->
                                scope.launch {
                                    val signedIn = Firebase.auth.currentUser
                                    val finalName = name.ifBlank {
                                        signedIn?.displayName?.takeIf { it.isNotBlank() }
                                            ?: signedIn?.email?.substringBefore("@").orEmpty()
                                    }
                                    onboardingPrefs.saveProfilePreview(finalName, phoneE164, lang)
                                    onboardingPrefs.saveNotificationConsent(notifGranted)
                                    onboardingPrefs.saveGoalSelection(goal, markCompleted = true)
                                    if (signedIn != null) {
                                        val repo = CoachingRepository(context.applicationContext)
                                        repo.ensureUserProfile(
                                            preferredName = finalName,
                                            preferredEmail = signedIn.email,
                                            preferredPhotoUrl = signedIn.photoUrl?.toString(),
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

                    showAuthPrompt && activeUser == null -> {
                        BackHandler { showAuthPrompt = false }
                        AuthScreen(
                            authScope = scope,
                            onAuthSuccess = { payload ->
                                syncAuthenticatedGoogleUser(payload)
                            },
                            onOpenLegal = { authLegalTopic = it },
                        )
                    }

                    activeUser != null -> {
                        key(activeUser.uid) {
                            val repository = remember(activeUser.uid) { CoachingRepository(context.applicationContext) }
                            val vm: AppViewModel = viewModel(
                                key = activeUser.uid,
                                factory = viewModelFactory {
                                    initializer { AppViewModel(repository) }
                                },
                            )
                            AuthenticatedAppShell(
                                displayName = onboarding.studentName.ifBlank { activeUser.displayName.orEmpty() },
                                email = activeUser.email.orEmpty(),
                                photoUrl = activeUser.photoUrl?.toString(),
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
    val guestCoachingRepo = remember(guestContext) { CoachingRepository(guestContext.applicationContext) }
    var guestBatches by remember { mutableStateOf<List<BatchItem>>(emptyList()) }
    var guestBatchesLoading by remember { mutableStateOf(true) }
    var guestBatchesError by remember { mutableStateOf<String?>(null) }
    var guestRetryTick by remember { mutableIntStateOf(0) }
    var guestCourses by remember { mutableStateOf<List<Course>>(emptyList()) }
    var guestCoursesError by remember { mutableStateOf<String?>(null) }
    var guestNotes by remember { mutableStateOf<List<StandaloneNote>>(emptyList()) }
    var guestNotesLoading by remember { mutableStateOf(true) }
    var guestNotesError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(guestBatchRepo, guestRetryTick) {
        guestBatchesLoading = true
        guestBatchesError = null
        try {
            guestBatches = guestBatchRepo.loadBatches()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            guestBatches = emptyList()
            guestBatchesError = e.message ?: "Could not load live batches from database."
        } finally {
            guestBatchesLoading = false
        }
    }
    LaunchedEffect(guestCoachingRepo, guestRetryTick) {
        guestCoursesError = null
        try {
            guestCoachingRepo.observeCourses().collect { guestCourses = it }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            guestCourses = emptyList()
            guestCoursesError = e.message ?: "Could not load live courses from database."
        }
    }
    LaunchedEffect(guestCoachingRepo, guestRetryTick) {
        guestNotesLoading = true
        guestNotesError = null
        try {
            guestCoachingRepo.observeStandaloneNotes().collect {
                guestNotes = it
                guestNotesLoading = false
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            guestNotes = emptyList()
            guestNotesError = e.message ?: "Could not load live notes from database."
            guestNotesLoading = false
        }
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
                    isBatchesLoading = guestBatchesLoading,
                    batchesError = guestBatchesError,
                    hasUnreadAnnouncements = true,
                    onOpenMenu = { onSignInRequest() },
                    onOpenAnnouncements = { onSignInRequest() },
                    onChangeGoal = onChangeGoal,
                    onExploreBatches = { selectedTab = AppTab.COURSES },
                    onExploreNotes = { selectedTab = AppTab.NOTES },
                    onOpenClasses = { onSignInRequest() },
                    onOpenBatchDetail = { onSignInRequest() },
                    onRetryBatches = { guestRetryTick += 1 },
                    onOpenLegal = onOpenLegal,
                )

                AppTab.COURSES -> CoursesScreen(
                    courses = guestCourses.filter {
                        selectedCategory == "All" || it.category == selectedCategory
                    },
                    selectedCategory = selectedCategory,
                    selectedMedium = "All",
                    searchQuery = "",
                    errorMessage = guestCoursesError,
                    onRetry = { guestRetryTick += 1 },
                    onCategorySelected = { selectedCategory = it },
                    onMediumSelected = {},
                    onSearchChange = {},
                    onCourseClick = { onSignInRequest() },
                )

                AppTab.NOTES -> NotesStoreScreen(
                    allNotes = guestNotes,
                    selectedSubject = "All",
                    selectedMedium = "All",
                    searchQuery = "",
                    bookmarkedIds = emptySet(),
                    ownedNoteIds = emptySet(),
                    isLoading = guestNotesLoading,
                    errorMessage = guestNotesError,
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
                    onRetry = { guestRetryTick += 1 },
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
    data class SubjectSyllabus(val batch: BatchItem, val subject: SubjectNode) : BatchFlowOverlay
    data class ClassroomPlayer(
        val batch: BatchItem,
        val lecture: LectureNode,
        val playlist: List<LectureNode>,
        val returnToSubject: SubjectNode? = null,
    ) : BatchFlowOverlay
    data class DemoVideo(val batch: BatchItem, val video: BatchDemoVideo) : BatchFlowOverlay
    data class NoteReader(val note: StandaloneNote) : BatchFlowOverlay
    data class Announcements(val batchId: String?) : BatchFlowOverlay
    data class McqExam(
        val batch: BatchItem,
        val paper: TestPaper,
        val questions: List<McqQuestion>,
    ) : BatchFlowOverlay
    data class McqResult(
        val batch: BatchItem,
        val paper: TestPaper,
        val questions: List<McqQuestion>,
        val attempt: TestAttemptRecord,
        val isNewBest: Boolean,
        val savedToCloud: Boolean,
    ) : BatchFlowOverlay
    data object OrderSummary : BatchFlowOverlay
    data object ApplyCoupon : BatchFlowOverlay
    data object PaymentMethods : BatchFlowOverlay
    data object DynamicQr : BatchFlowOverlay
    data class PaymentSuccess(
        val itemId: String,
        val itemType: String,
        val itemTitle: String,
        val paymentId: String,
        val amountInr: Long,
        val isDemo: Boolean = false,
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
    val classroomRepo = remember(context) { ClassroomRepository(context.applicationContext) }
    val testRepo = remember(context) { TestRepository(context.applicationContext) }
    val testAttempts by testRepo.observeAttempts().collectAsStateWithLifecycle(initialValue = emptyList())
    val resumeStore = remember(context) { PlaybackResumeStore(context.applicationContext) }
    val resumeEntries by resumeStore.resumeEntries.collectAsStateWithLifecycle(initialValue = emptyMap())
    val downloadedPdfIds by resumeStore.downloadedPdfs.collectAsStateWithLifecycle(initialValue = emptyMap())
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
    val isNotesLoading by viewModel.isNotesLoading.collectAsStateWithLifecycle()
    val notesError by viewModel.notesError.collectAsStateWithLifecycle()
    val filteredNotes by viewModel.filteredNotes.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val enrollmentsState by viewModel.enrollmentsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()

    val activeCourseDetail by viewModel.activeCourseDetail.collectAsStateWithLifecycle()
    val activeSampleNote by viewModel.activeSampleNote.collectAsStateWithLifecycle()
    val activeLegalTopic by viewModel.activeLegalTopic.collectAsStateWithLifecycle()
    val showReferralSheet by viewModel.showReferralSheet.collectAsStateWithLifecycle()

    val announcementReadPrefs = remember(context) { AnnouncementReadPreferences(context.applicationContext) }
    val readAnnouncementIds by announcementReadPrefs.readIds.collectAsStateWithLifecycle(initialValue = emptySet())

    val profile = (userProfileState as? UiState.Success)?.data
    val enrollments = (enrollmentsState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val bookmarkedIds = remember(bookmarks) { bookmarks.map { it.itemId }.toSet() }
    val enrolledBatchIds = remember(enrollments, orders) {
        val fromEnroll = enrollments.filter { it.itemType == "COURSE" }.map { it.itemId }.toSet()
        val fromOrders = orders.filter { it.itemType == "COURSE" && it.status == "APPROVED" }.map { it.itemId }.toSet()
        fromEnroll + fromOrders
    }
    val ownedNoteIds = remember(enrollments, orders) {
        val fromEnroll = enrollments.filter { it.itemType == "NOTE" }.map { it.itemId }.toSet()
        val fromOrders = orders.filter { it.itemType == "NOTE" && it.status == "APPROVED" }.map { it.itemId }.toSet()
        fromEnroll + fromOrders
    }
    val snackbarHostState = remember { SnackbarHostState() }

    // Batch catalog + Checkout flow state (100% Firestore-driven)
    var batches by remember { mutableStateOf<List<BatchItem>>(emptyList()) }
    var isBatchesLoading by remember { mutableStateOf(true) }
    var batchesError by remember { mutableStateOf<String?>(null) }
    var batchesRetryTick by remember { mutableIntStateOf(0) }
    var isAnnouncementsLoading by remember { mutableStateOf(true) }
    var batchSearch by remember { mutableStateOf("") }
    var allAnnouncements by remember { mutableStateOf<List<AnnouncementItem>>(emptyList()) }
    var activeBatchFolders by remember { mutableStateOf<List<BatchSubjectFolder>>(emptyList()) }
    var activeClassroomSubjects by remember { mutableStateOf<List<SubjectNode>>(emptyList()) }
    var activeLiveSessions by remember { mutableStateOf<List<LiveSessionNode>>(emptyList()) }
    var activeTestPapers by remember { mutableStateOf<List<TestPaper>>(emptyList()) }
    var homeLiveSession by remember { mutableStateOf<Pair<BatchItem, LiveSessionNode>?>(null) }
    var newChapterAlerts by remember { mutableStateOf<List<NewChapterAlertItem>>(emptyList()) }
    var isClassroomSubjectsLoading by remember { mutableStateOf(false) }
    var isClassroomLiveLoading by remember { mutableStateOf(false) }
    var isClassroomTestsLoading by remember { mutableStateOf(false) }
    var isSubmittingMcq by remember { mutableStateOf(false) }
    var optimisticCompletedByBatch by remember { mutableStateOf<Map<String, Set<String>>>(emptyMap()) }
    var activeBatchAnnouncements by remember { mutableStateOf<List<AnnouncementItem>>(emptyList()) }
    var coupons by remember { mutableStateOf<List<CouponItem>>(emptyList()) }
    var paymentConfig by remember { mutableStateOf(PaymentConfig()) }
    var referralConfig by remember { mutableStateOf(ReferralConfig()) }
    var overlay by remember { mutableStateOf<BatchFlowOverlay?>(null) }
    var currentDraft by remember { mutableStateOf<OrderDraft?>(null) }
    var showUpiSheet by remember { mutableStateOf(false) }
    var isDemoEnrolling by remember { mutableStateOf(false) }
    var isDemoPaying by remember { mutableStateOf(false) }
    var demoBuyingNoteId by remember { mutableStateOf<String?>(null) }
    var isStartingRazorpay by remember { mutableStateOf(false) }
    var isWakingServer by remember { mutableStateOf(false) }
    var serverStatus by remember { mutableStateOf(PaymentServerStatus.CHECKING) }
    var isVerifyingPending by remember { mutableStateOf(false) }
    var activeRzpFirestoreOrderId by remember { mutableStateOf("") }
    var activeRzpOrderId by remember { mutableStateOf("") }
    var announcementsReturnOverlay by remember { mutableStateOf<BatchFlowOverlay?>(null) }
    var classroomInitialTab by remember { mutableIntStateOf(0) }
    val flowScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val installedUpiApps = remember(context) { discoverInstalledUpiApps(context) }

    val hasUnreadAnnouncements = remember(allAnnouncements, readAnnouncementIds) {
        allAnnouncements.any { it.id !in readAnnouncementIds }
    }

    // Re-check IST streak cleanly whenever app resumes to foreground
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDailyIstStreak()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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

    LaunchedEffect(batchRepo, batchesRetryTick) {
        isBatchesLoading = true
        batchesError = null
        try {
            batches = batchRepo.loadBatches()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            batches = emptyList()
            batchesError = e.message ?: "Could not load live batches from database."
        }
        coupons = batchRepo.loadCoupons()
        paymentConfig = batchRepo.loadPaymentConfig()
        referralConfig = batchRepo.loadReferralConfig()
        isBatchesLoading = false
    }

    LaunchedEffect(batchRepo) {
        isAnnouncementsLoading = true
        batchRepo.observeAnnouncements().collect { liveList ->
            allAnnouncements = liveList
            isAnnouncementsLoading = false
        }
    }

    suspend fun pingPaymentServer() {
        val backendUrl = razorpayService.resolveBackendUrl(paymentConfig)
        if (!backendUrl.startsWith("https://")) {
            serverStatus = PaymentServerStatus.OFFLINE
            return
        }
        serverStatus = PaymentServerStatus.CHECKING
        serverStatus = razorpayService.checkServerHealth(backendUrl)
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
                isClassroomSubjectsLoading = true
                isClassroomLiveLoading = true
                isClassroomTestsLoading = true
                val legacy = batchRepo.loadBatchChapters(ov.batch.id)
                activeBatchFolders = legacy
                activeClassroomSubjects = classroomRepo.loadSubjects(ov.batch.id, legacy)
                isClassroomSubjectsLoading = false
                activeLiveSessions = classroomRepo.loadLiveSessions(ov.batch.id)
                isClassroomLiveLoading = false
                activeTestPapers = testRepo.loadTestPapers(ov.batch)
                isClassroomTestsLoading = false
                activeBatchAnnouncements = batchRepo.loadAnnouncements(ov.batch.id)
            }
            is BatchFlowOverlay.SubjectSyllabus -> {
                if (activeBatchFolders.isEmpty()) {
                    activeBatchFolders = batchRepo.loadBatchChapters(ov.batch.id)
                }
            }
            is BatchFlowOverlay.Announcements -> {
                activeBatchAnnouncements = batchRepo.loadAnnouncements(ov.batchId)
            }
            BatchFlowOverlay.OrderSummary -> {
                // Razorpay health warm-up paused while ENABLE_RAZORPAY = false.
                // Uncomment to re-enable Render warm-up ping:
                // if (WhiteLabelConfig.ENABLE_RAZORPAY) pingPaymentServer()
            }
            else -> Unit
        }
    }

    LaunchedEffect(enrolledBatchIds, batches) {
        val enrolledList = batches.filter { it.id in enrolledBatchIds }
        if (enrolledList.isEmpty()) {
            homeLiveSession = null
            newChapterAlerts = emptyList()
            return@LaunchedEffect
        }
        var found: Pair<BatchItem, LiveSessionNode>? = null
        val discoveredChapters = mutableListOf<NewChapterAlertItem>()
        for (b in enrolledList.take(5)) {
            val sessions = classroomRepo.loadLiveSessions(b.id)
            if (found == null) {
                val live = sessions.firstOrNull { it.isLiveNow }
                if (live != null) {
                    found = b to live
                }
            } else if (!found.second.isLiveNow) {
                val live = sessions.firstOrNull { it.isLiveNow }
                if (live != null) found = b to live
            }
            if (found == null) {
                val upcoming = sessions.firstOrNull { it.isUpcoming }
                if (upcoming != null) found = b to upcoming
            }

            // Collect NEW chapters from LRU-cached syllabus (zero extra Firestore writes, no 24h cap)
            val subjects = classroomRepo.loadSubjects(b.id, emptyList())
            for (sub in subjects.take(8)) {
                val page = classroomRepo.loadChaptersPage(b.id, sub.id)
                page.items.filter { it.isNew }.forEach { ch ->
                    discoveredChapters.add(NewChapterAlertItem(b, sub, ch))
                }
            }
        }
        homeLiveSession = found
        newChapterAlerts = discoveredChapters.sortedByDescending { it.chapter.releasedAtMillis }.take(12)
    }

    LaunchedEffect(launchOnBatchesTab) {
        if (launchOnBatchesTab) {
            viewModel.selectTab(AppTab.COURSES)
            onConsumeBatchesLaunch()
        }
    }

    fun startOrderDraft(batch: BatchItem) {
        if (batch.id in enrolledBatchIds) {
            viewModel.notify("Already enrolled — opening Classroom")
            overlay = BatchFlowOverlay.BatchClassroom(batch)
            return
        }
        val code = "DSA-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}"
        currentDraft = OrderDraft(batch = batch, itemType = "COURSE", orderCode = code)
        overlay = BatchFlowOverlay.OrderSummary
    }

    fun startNoteOrderDraft(note: StandaloneNote) {
        if (note.id in ownedNoteIds || note.isFree) {
            viewModel.notify(if (note.id in ownedNoteIds) "Already owned — opening Note" else "Opening free note")
            overlay = BatchFlowOverlay.NoteReader(note)
            return
        }
        val code = "DSA-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}"
        currentDraft = note.toOrderDraft(code)
        overlay = BatchFlowOverlay.OrderSummary
    }

    fun launchUpiIntent(app: InstalledUpiApp, draft: OrderDraft) {
        val uri = buildUpiPaymentUri(
            upiId = paymentConfig.upiId.ifBlank { WhiteLabelConfig.UPI_ID },
            merchantName = paymentConfig.merchantName.ifBlank { WhiteLabelConfig.UPI_PAYEE_NAME },
            amountInr = draft.finalAmountInr,
            orderCode = draft.orderCode,
            note = draft.batch.classTag,
        )
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
                app.packageName?.let { setPackage(it) }
            }
            context.startActivity(intent)
        }.onFailure {
            viewModel.notify("${app.label} isn't installed — scan Dynamic UPI QR to complete payment")
        }
        overlay = BatchFlowOverlay.DynamicQr
    }

    fun showDemoSuccess(
        itemId: String,
        itemType: String,
        itemTitle: String,
        amountInr: Long,
        refCode: String,
    ) {
        currentDraft = null
        overlay = BatchFlowOverlay.PaymentSuccess(
            itemId = itemId,
            itemType = itemType,
            itemTitle = itemTitle,
            paymentId = "DEMO-$refCode",
            amountInr = amountInr,
            isDemo = true,
        )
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
                            isEnrolled = currentOverlay.batch.id in enrolledBatchIds,
                            isBookmarked = currentOverlay.batch.id in bookmarkedIds,
                            isDemoEnrolling = isDemoEnrolling,
                            onBack = { overlay = null },
                            onOpenAnnouncements = {
                                announcementsReturnOverlay = currentOverlay
                                overlay = BatchFlowOverlay.Announcements(currentOverlay.batch.id)
                            },
                            onToggleBookmark = { viewModel.toggleBatchBookmark(currentOverlay.batch) },
                            onOpenTerms = { viewModel.openLegal(LegalTopic.TERMS) },
                            onOpenDemoVideo = { video ->
                                overlay = BatchFlowOverlay.DemoVideo(currentOverlay.batch, video)
                            },
                            onDemoEnroll = {
                                if (!isDemoEnrolling) {
                                    isDemoEnrolling = true
                                    flowScope.launch {
                                        val ref = UUID.randomUUID().toString().take(6).uppercase(Locale.US)
                                        batchRepo.demoEnrollBatch(currentOverlay.batch)
                                            .onSuccess {
                                                showDemoSuccess(
                                                    itemId = currentOverlay.batch.id,
                                                    itemType = "COURSE",
                                                    itemTitle = currentOverlay.batch.title,
                                                    amountInr = currentOverlay.batch.salePriceInr,
                                                    refCode = ref,
                                                )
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
                                overlay = BatchFlowOverlay.BatchClassroom(currentOverlay.batch)
                            },
                        )

                        is BatchFlowOverlay.BatchClassroom -> {
                            val remoteCompleted = enrollments
                                .firstOrNull { it.itemId == currentOverlay.batch.id }
                                ?.completedLessonIds
                                .orEmpty()
                                .toSet()
                            val mergedCompleted = optimisticCompletedByBatch[currentOverlay.batch.id] ?: remoteCompleted
                            val latestResume = remember(resumeEntries, currentOverlay.batch.id) {
                                resumeEntries.values
                                    .filter { it.batchId == currentOverlay.batch.id && !it.isCompleted && it.positionSeconds >= 5 }
                                    .maxByOrNull { it.updatedAtMillis }
                            }
                            BatchClassroomScreen(
                                batch = currentOverlay.batch,
                                subjects = activeClassroomSubjects,
                                liveSessions = activeLiveSessions,
                                announcements = activeBatchAnnouncements,
                                paymentConfig = paymentConfig,
                                completedLectureIds = mergedCompleted,
                                continueWatchingEntry = latestResume,
                                isLoadingSubjects = isClassroomSubjectsLoading,
                                isLoadingLive = isClassroomLiveLoading,
                                isLoadingTests = isClassroomTestsLoading,
                                testPapers = activeTestPapers,
                                testAttempts = testAttempts.filter { it.batchId == currentOverlay.batch.id },
                                hasUnreadAnnouncements = hasUnreadAnnouncements || newChapterAlerts.any { it.batch.id == currentOverlay.batch.id },
                                onBack = { overlay = null },
                                onOpenAnnouncements = {
                                    announcementsReturnOverlay = currentOverlay
                                    overlay = BatchFlowOverlay.Announcements(currentOverlay.batch.id)
                                },
                                onOpenSubject = { subject ->
                                    overlay = BatchFlowOverlay.SubjectSyllabus(currentOverlay.batch, subject)
                                },
                                onResumeLecture = { entry ->
                                    flowScope.launch {
                                        val resolved = classroomRepo.findLectureByResumeEntry(entry, activeBatchFolders)
                                        if (resolved != null) {
                                            overlay = BatchFlowOverlay.ClassroomPlayer(
                                                batch = currentOverlay.batch,
                                                lecture = resolved.first,
                                                playlist = resolved.second,
                                                returnToSubject = activeClassroomSubjects.firstOrNull { it.id == entry.subjectId },
                                            )
                                        } else {
                                            viewModel.notify("Open the subject folder to start this lecture.")
                                        }
                                    }
                                },
                                onJoinLiveSession = { session ->
                                    val liveLec = session.asLectureNode()
                                    overlay = BatchFlowOverlay.ClassroomPlayer(
                                        batch = currentOverlay.batch,
                                        lecture = liveLec,
                                        playlist = listOf(liveLec),
                                        returnToSubject = null,
                                    )
                                },
                                onStartTestPaper = { paper ->
                                    flowScope.launch {
                                        val qs = testRepo.loadQuestions(currentOverlay.batch.id, paper.id)
                                        if (qs.isEmpty()) {
                                            viewModel.notify("No questions available for this test yet.")
                                        } else {
                                            overlay = BatchFlowOverlay.McqExam(
                                                batch = currentOverlay.batch,
                                                paper = paper.copy(totalQuestions = qs.size),
                                                questions = qs,
                                            )
                                        }
                                    }
                                },
                                onNotify = { msg -> viewModel.notify(msg) },
                            )
                        }

                        is BatchFlowOverlay.SubjectSyllabus -> {
                            val remoteCompleted = enrollments
                                .firstOrNull { it.itemId == currentOverlay.batch.id }
                                ?.completedLessonIds
                                .orEmpty()
                                .toSet()
                            val mergedCompleted = optimisticCompletedByBatch[currentOverlay.batch.id] ?: remoteCompleted
                            val totalBatchLectures = activeClassroomSubjects.sumOf { it.lectureCount }.coerceAtLeast(1)

                            fun updateCompletion(lecture: LectureNode, complete: Boolean) {
                                val nextSet = if (complete) mergedCompleted + lecture.id else mergedCompleted - lecture.id
                                optimisticCompletedByBatch = optimisticCompletedByBatch + (currentOverlay.batch.id to nextSet)
                                flowScope.launch {
                                    resumeStore.saveProgress(
                                        lecture = lecture,
                                        positionSeconds = resumeEntries[lecture.id]?.positionSeconds ?: 0,
                                        durationSeconds = resumeEntries[lecture.id]?.durationSeconds ?: lecture.durationSeconds,
                                        isCompleted = complete,
                                    )
                                    classroomRepo.syncLectureCompletion(
                                        batch = currentOverlay.batch,
                                        lectureId = lecture.id,
                                        completedIds = nextSet,
                                        totalLecturesCount = totalBatchLectures,
                                    )
                                }
                            }

                            SubjectSyllabusScreen(
                                batch = currentOverlay.batch,
                                subject = currentOverlay.subject,
                                legacyFolders = activeBatchFolders,
                                classroomRepo = classroomRepo,
                                completedLectureIds = mergedCompleted,
                                resumeMap = resumeEntries,
                                downloadedPdfIds = downloadedPdfIds,
                                onBack = { overlay = BatchFlowOverlay.BatchClassroom(currentOverlay.batch) },
                                onPlayLecture = { lecture, playlist ->
                                    overlay = BatchFlowOverlay.ClassroomPlayer(
                                        batch = currentOverlay.batch,
                                        lecture = lecture,
                                        playlist = playlist,
                                        returnToSubject = currentOverlay.subject,
                                    )
                                },
                                onToggleComplete = ::updateCompletion,
                                onPdfDownloaded = { url, id ->
                                    flowScope.launch { resumeStore.markDownloadedPdf(url, id) }
                                },
                                onNotify = { msg -> viewModel.notify(msg) },
                            )
                        }

                        is BatchFlowOverlay.ClassroomPlayer -> {
                            val remoteCompleted = enrollments
                                .firstOrNull { it.itemId == currentOverlay.batch.id }
                                ?.completedLessonIds
                                .orEmpty()
                                .toSet()
                            val mergedCompleted = optimisticCompletedByBatch[currentOverlay.batch.id] ?: remoteCompleted
                            val totalBatchLectures = activeClassroomSubjects.sumOf { it.lectureCount }.coerceAtLeast(1)

                            ClassroomVideoPlayerScreen(
                                batch = currentOverlay.batch,
                                initialLecture = currentOverlay.lecture,
                                playlist = currentOverlay.playlist,
                                completedLectureIds = mergedCompleted,
                                resumeMap = resumeEntries,
                                downloadedPdfIds = downloadedPdfIds,
                                onBack = {
                                    val sub = currentOverlay.returnToSubject
                                    overlay = if (sub != null) {
                                        BatchFlowOverlay.SubjectSyllabus(currentOverlay.batch, sub)
                                    } else {
                                        BatchFlowOverlay.BatchClassroom(currentOverlay.batch)
                                    }
                                },
                                onSaveResume = { lec, pos, dur, forceComplete ->
                                    flowScope.launch {
                                        resumeStore.saveProgress(lec, pos, dur, forceComplete)
                                    }
                                },
                                onToggleComplete = { lec, complete ->
                                    val nextSet = if (complete) mergedCompleted + lec.id else mergedCompleted - lec.id
                                    optimisticCompletedByBatch = optimisticCompletedByBatch + (currentOverlay.batch.id to nextSet)
                                    flowScope.launch {
                                        classroomRepo.syncLectureCompletion(
                                            batch = currentOverlay.batch,
                                            lectureId = lec.id,
                                            completedIds = nextSet,
                                            totalLecturesCount = totalBatchLectures,
                                        )
                                    }
                                },
                                onPdfDownloaded = { url, id ->
                                    flowScope.launch { resumeStore.markDownloadedPdf(url, id) }
                                },
                                onNotify = { msg -> viewModel.notify(msg) },
                            )
                        }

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
                            readIds = readAnnouncementIds,
                            isLoading = isAnnouncementsLoading && allAnnouncements.isEmpty(),
                            newChapterAlerts = if (currentOverlay.batchId != null) {
                                newChapterAlerts.filter { it.batch.id == currentOverlay.batchId }
                            } else newChapterAlerts,
                            onOpenNewChapter = { alert ->
                                announcementsReturnOverlay = null
                                flowScope.launch {
                                    val legacy = batchRepo.loadBatchChapters(alert.batch.id)
                                    activeBatchFolders = legacy
                                    activeClassroomSubjects = classroomRepo.loadSubjects(alert.batch.id, legacy)
                                    overlay = BatchFlowOverlay.SubjectSyllabus(alert.batch, alert.subject)
                                }
                            },
                            onMarkRead = { id ->
                                flowScope.launch { announcementReadPrefs.markRead(id) }
                            },
                            onMarkAllRead = { ids ->
                                flowScope.launch {
                                    announcementReadPrefs.markAllRead(ids)
                                    viewModel.notify("All announcements marked as read")
                                }
                            },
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

                        is BatchFlowOverlay.McqExam -> McqTestScreen(
                            batch = currentOverlay.batch,
                            paper = currentOverlay.paper,
                            questions = currentOverlay.questions,
                            isSubmitting = isSubmittingMcq,
                            onSubmit = { selectedAnswers, timeUsedSeconds ->
                                if (isSubmittingMcq) return@McqTestScreen
                                isSubmittingMcq = true
                                val prevBest = testAttempts
                                    .filter { it.testId == currentOverlay.paper.id }
                                    .maxOfOrNull { it.percentScore } ?: -1L
                                flowScope.launch {
                                    val result = testRepo.submitAttempt(
                                        paper = currentOverlay.paper,
                                        questions = currentOverlay.questions,
                                        selectedAnswers = selectedAnswers,
                                        timeTakenSeconds = timeUsedSeconds,
                                        currentBestPercent = prevBest.coerceAtLeast(0L),
                                        batchTitle = currentOverlay.batch.title,
                                    )
                                    isSubmittingMcq = false
                                    result.onSuccess { record ->
                                        overlay = BatchFlowOverlay.McqResult(
                                            batch = currentOverlay.batch,
                                            paper = currentOverlay.paper,
                                            questions = currentOverlay.questions,
                                            attempt = record,
                                            isNewBest = record.percentScore > prevBest,
                                            savedToCloud = true,
                                        )
                                    }.onFailure { err ->
                                        // Fallback local result so students never lose their exam feedback
                                        var correct = 0
                                        var wrong = 0
                                        var skipped = 0
                                        currentOverlay.questions.forEachIndexed { idx, q ->
                                            val picked = selectedAnswers.getOrNull(idx) ?: -1
                                            when {
                                                picked < 0 -> skipped++
                                                picked == q.correctIndex -> correct++
                                                else -> wrong++
                                            }
                                        }
                                        val score = (correct * currentOverlay.paper.marksPerQuestion) - (wrong * currentOverlay.paper.negativeMarks)
                                        val maxMarks = (currentOverlay.questions.size * currentOverlay.paper.marksPerQuestion).coerceAtLeast(1.0)
                                        val pct = ((score.coerceAtLeast(0.0) / maxMarks) * 100.0).toLong().coerceIn(0L, 100L)
                                        val localAttempt = TestAttemptRecord(
                                            id = "local_${System.currentTimeMillis()}",
                                            testId = currentOverlay.paper.id,
                                            batchId = currentOverlay.batch.id,
                                            testTitle = currentOverlay.paper.title,
                                            totalQuestions = currentOverlay.questions.size,
                                            answeredCount = correct + wrong,
                                            correctCount = correct,
                                            wrongCount = wrong,
                                            skippedCount = skipped,
                                            scoreMarks = score,
                                            maxMarks = maxMarks,
                                            percentScore = pct,
                                            timeTakenSeconds = timeUsedSeconds,
                                            selectedAnswers = selectedAnswers,
                                        )
                                        viewModel.notify(err.message ?: "Saved locally (offline).")
                                        overlay = BatchFlowOverlay.McqResult(
                                            batch = currentOverlay.batch,
                                            paper = currentOverlay.paper,
                                            questions = currentOverlay.questions,
                                            attempt = localAttempt,
                                            isNewBest = pct > prevBest,
                                            savedToCloud = false,
                                        )
                                    }
                                }
                            },
                            onBack = { overlay = BatchFlowOverlay.BatchClassroom(currentOverlay.batch) },
                        )

                        is BatchFlowOverlay.McqResult -> McqResultScreen(
                            paper = currentOverlay.paper,
                            questions = currentOverlay.questions,
                            attempt = currentOverlay.attempt,
                            isNewBest = currentOverlay.isNewBest,
                            savedToCloud = currentOverlay.savedToCloud,
                            onReattempt = {
                                overlay = BatchFlowOverlay.McqExam(
                                    batch = currentOverlay.batch,
                                    paper = currentOverlay.paper,
                                    questions = currentOverlay.questions,
                                )
                            },
                            onBackToClassroom = {
                                overlay = BatchFlowOverlay.BatchClassroom(currentOverlay.batch)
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
                                isRazorpayEnabled = WhiteLabelConfig.ENABLE_RAZORPAY,
                                isRazorpayReady = razorpayService.isConfigured(paymentConfig),
                                hasKeyId = razorpayService.resolveKeyId(paymentConfig).startsWith("rzp_"),
                                resolvedBackendHost = resolvedBackendHost,
                                isStartingRazorpay = isStartingRazorpay,
                                isWakingServer = isWakingServer,
                                serverStatus = serverStatus,
                                isDemoEnabled = WhiteLabelConfig.ENABLE_DEMO_ENROLL,
                                isDemoPaying = isDemoPaying,
                                onDemoPay = {
                                    if (!isDemoPaying) {
                                        isDemoPaying = true
                                        flowScope.launch {
                                            val result = if (activeDraft.itemType == "NOTE") {
                                                val note = standaloneNotes.firstOrNull { it.id == activeDraft.batch.id }
                                                    ?: StandaloneNote(
                                                        id = activeDraft.batch.id,
                                                        title = activeDraft.batch.title,
                                                        mrpInr = activeDraft.batch.mrpInr,
                                                        priceInr = activeDraft.batch.salePriceInr,
                                                    )
                                                batchRepo.demoEnrollNote(note)
                                            } else {
                                                batchRepo.demoEnrollBatch(activeDraft.batch)
                                            }
                                            result
                                                .onSuccess {
                                                    showDemoSuccess(
                                                        itemId = activeDraft.batch.id,
                                                        itemType = activeDraft.itemType,
                                                        itemTitle = activeDraft.batch.title,
                                                        amountInr = activeDraft.finalAmountInr,
                                                        refCode = activeDraft.orderCode,
                                                    )
                                                }
                                                .onFailure { err ->
                                                    viewModel.notify(err.message ?: "Could not complete demo unlock.")
                                                }
                                            isDemoPaying = false
                                        }
                                    }
                                },
                                onRetryServerCheck = {
                                    if (WhiteLabelConfig.ENABLE_RAZORPAY) {
                                        flowScope.launch { pingPaymentServer() }
                                    }
                                },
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
                                onProceedToBuy = {
                                    // Razorpay is temporarily paused — re-enable by setting WhiteLabelConfig.ENABLE_RAZORPAY = true
                                    // and uncommenting startRazorpayCheckout(activeDraft) below:
                                    if (WhiteLabelConfig.ENABLE_RAZORPAY) {
                                        // startRazorpayCheckout(activeDraft)
                                        startRazorpayCheckout(activeDraft)
                                    } else {
                                        showUpiSheet = true
                                    }
                                },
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

                        BatchFlowOverlay.PaymentMethods -> if (activeDraft != null) {
                            PaymentMethodsScreen(
                                draft = activeDraft,
                                paymentConfig = paymentConfig,
                                installedApps = installedUpiApps,
                                onBack = { overlay = BatchFlowOverlay.OrderSummary },
                                onOpenQr = { overlay = BatchFlowOverlay.DynamicQr },
                                onLaunchInstalledApp = { app -> launchUpiIntent(app, activeDraft) },
                                onOpenTerms = { viewModel.openLegal(LegalTopic.TERMS) },
                            )
                        } else {
                            overlay = null
                        }

                        BatchFlowOverlay.DynamicQr -> if (activeDraft != null) {
                            DynamicUpiQrScreen(
                                draft = activeDraft,
                                paymentConfig = paymentConfig,
                                onSubmitUtr = { utr ->
                                    batchRepo.submitUpiOrder(
                                        draft = activeDraft,
                                        userProfile = profile,
                                        upiIdUsed = paymentConfig.upiId.ifBlank { WhiteLabelConfig.UPI_ID },
                                        utrNumber = utr,
                                    )
                                },
                                onCopyMessage = viewModel::notify,
                                onDoneToClasses = {
                                    overlay = null
                                    currentDraft = null
                                    viewModel.selectTab(AppTab.CLASSES)
                                },
                                onBack = { overlay = BatchFlowOverlay.OrderSummary },
                                onOpenTerms = { viewModel.openLegal(LegalTopic.TERMS) },
                            )
                        } else {
                            overlay = null
                        }

                        is BatchFlowOverlay.PaymentSuccess -> PaymentSuccessScreen(
                            itemType = currentOverlay.itemType,
                            itemTitle = currentOverlay.itemTitle,
                            paymentId = currentOverlay.paymentId,
                            amountInr = currentOverlay.amountInr,
                            isDemo = currentOverlay.isDemo,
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
                                viewModel.notify(
                                    if (currentOverlay.isDemo) "Demo Reference ID copied"
                                    else "Razorpay Payment ID copied"
                                )
                            },
                        )
                    }
                }
            }
        }

        if (showUpiSheet && activeDraft != null) {
            PayWithUpiBottomSheet(
                draft = activeDraft,
                installedApps = installedUpiApps,
                onSelectInstalledApp = { app ->
                    showUpiSheet = false
                    launchUpiIntent(app, activeDraft)
                },
                onSelectQr = {
                    showUpiSheet = false
                    overlay = BatchFlowOverlay.DynamicQr
                },
                onViewOtherOptions = {
                    showUpiSheet = false
                    overlay = BatchFlowOverlay.PaymentMethods
                },
                onDismiss = { showUpiSheet = false },
            )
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
                        AppTab.HOME -> {
                            val homeContinueEntry = remember(resumeEntries, enrolledBatchIds) {
                                resumeEntries.values
                                    .filter { it.batchId in enrolledBatchIds && !it.isCompleted && it.positionSeconds >= 5 }
                                    .maxByOrNull { it.updatedAtMillis }
                            }
                            HomeScreen(
                                displayName = profile?.displayName?.ifBlank { displayName } ?: displayName,
                                streakDays = profile?.streakDays ?: 1L,
                                lastActiveDateIst = profile?.lastActiveDateIst,
                                selectedGoalLabel = profile?.selectedGoalLabel?.takeIf { it.isNotBlank() } ?: selectedGoalLabel,
                                batches = batches,
                                enrollments = enrollments,
                                savedCount = bookmarks.size,
                                enrolledBatchIds = enrolledBatchIds,
                                bookmarkedIds = bookmarkedIds,
                                isBatchesLoading = isBatchesLoading,
                                batchesError = batchesError,
                                onRetryBatches = { batchesRetryTick += 1 },
                                hasUnreadAnnouncements = hasUnreadAnnouncements ||
                                    (homeLiveSession?.second?.isLiveNow == true) ||
                                    newChapterAlerts.isNotEmpty(),
                                featuredLiveSession = homeLiveSession,
                                continueWatchingEntry = homeContinueEntry,
                                newChapterAlert = newChapterAlerts.firstOrNull(),
                                onOpenMenu = { flowScope.launch { drawerState.open() } },
                                onOpenAnnouncements = { overlay = BatchFlowOverlay.Announcements(null) },
                                onChangeGoal = onChangeGoal,
                                onExploreBatches = { viewModel.selectTab(AppTab.COURSES) },
                                onExploreNotes = { viewModel.selectTab(AppTab.NOTES) },
                                onOpenClasses = {
                                    classroomInitialTab = 0
                                    viewModel.selectTab(AppTab.CLASSES)
                                },
                                onOpenSaved = {
                                    classroomInitialTab = 3
                                    viewModel.selectTab(AppTab.CLASSES)
                                },
                                onOpenBatchDetail = { batch -> overlay = BatchFlowOverlay.BatchDetail(batch) },
                                onEnterClassroom = { batch -> overlay = BatchFlowOverlay.BatchClassroom(batch) },
                                onJoinLiveSession = { batch, session ->
                                    val liveLec = session.asLectureNode()
                                    overlay = BatchFlowOverlay.ClassroomPlayer(
                                        batch = batch,
                                        lecture = liveLec,
                                        playlist = listOf(liveLec),
                                        returnToSubject = null,
                                    )
                                },
                                onResumeLecture = { entry ->
                                    val batch = batches.firstOrNull { it.id == entry.batchId }
                                    if (batch != null) {
                                        flowScope.launch {
                                            val legacy = batchRepo.loadBatchChapters(batch.id)
                                            activeBatchFolders = legacy
                                            activeClassroomSubjects = classroomRepo.loadSubjects(batch.id, legacy)
                                            val resolved = classroomRepo.findLectureByResumeEntry(entry, legacy)
                                            if (resolved != null) {
                                                overlay = BatchFlowOverlay.ClassroomPlayer(
                                                    batch = batch,
                                                    lecture = resolved.first,
                                                    playlist = resolved.second,
                                                    returnToSubject = activeClassroomSubjects.firstOrNull { it.id == entry.subjectId },
                                                )
                                            } else {
                                                overlay = BatchFlowOverlay.BatchClassroom(batch)
                                            }
                                        }
                                    }
                                },
                                onOpenNewChapter = { alert ->
                                    flowScope.launch {
                                        val legacy = batchRepo.loadBatchChapters(alert.batch.id)
                                        activeBatchFolders = legacy
                                        activeClassroomSubjects = classroomRepo.loadSubjects(alert.batch.id, legacy)
                                        overlay = BatchFlowOverlay.SubjectSyllabus(alert.batch, alert.subject)
                                    }
                                },
                                onToggleBatchBookmark = viewModel::toggleBatchBookmark,
                                onOpenLegal = viewModel::openLegal,
                            )
                        }

                        AppTab.COURSES -> BatchesFeedScreen(
                            batches = batches,
                            isLoading = isBatchesLoading,
                            errorMessage = batchesError,
                            onRetry = { batchesRetryTick += 1 },
                            selectedGoalLabel = profile?.selectedGoalLabel?.takeIf { it.isNotBlank() } ?: selectedGoalLabel,
                            searchQuery = batchSearch,
                            enrolledBatchIds = enrolledBatchIds,
                            bookmarkedIds = bookmarkedIds,
                            hasUnreadAnnouncements = hasUnreadAnnouncements,
                            onSearchChange = { batchSearch = it },
                            onChangeGoal = onChangeGoal,
                            onOpenAnnouncements = { overlay = BatchFlowOverlay.Announcements(null) },
                            onOpenNotesTab = { viewModel.selectTab(AppTab.NOTES) },
                            onOpenClassesTab = {
                                classroomInitialTab = 0
                                viewModel.selectTab(AppTab.CLASSES)
                            },
                            onOpenMenu = { flowScope.launch { drawerState.open() } },
                            onBatchClick = { batch -> overlay = BatchFlowOverlay.BatchDetail(batch) },
                            onBuyNowClick = { batch -> startOrderDraft(batch) },
                            onEnterClassroom = { batch -> overlay = BatchFlowOverlay.BatchClassroom(batch) },
                            onToggleBookmark = viewModel::toggleBatchBookmark,
                        )

                        AppTab.NOTES -> {
                            NotesStoreScreen(
                                allNotes = standaloneNotes,
                                selectedSubject = selectedNoteSubject,
                                selectedMedium = selectedMedium,
                                searchQuery = noteSearch,
                                bookmarkedIds = bookmarkedIds,
                                ownedNoteIds = ownedNoteIds,
                                isLoading = isNotesLoading,
                                errorMessage = notesError,
                                onRetry = { viewModel.retryCatalog() },
                                demoBuyingNoteId = demoBuyingNoteId,
                                hasUnreadAnnouncements = hasUnreadAnnouncements,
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
                                            val ref = UUID.randomUUID().toString().take(6).uppercase(Locale.US)
                                            batchRepo.demoEnrollNote(note)
                                                .onSuccess {
                                                    showDemoSuccess(
                                                        itemId = note.id,
                                                        itemType = "NOTE",
                                                        itemTitle = note.title,
                                                        amountInr = note.priceInr,
                                                        refCode = ref,
                                                    )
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
                            bookmarks = bookmarks,
                            isLoading = isBatchesLoading || enrollmentsState is UiState.Loading,
                            initialTabIndex = classroomInitialTab,
                            hasUnreadAnnouncements = hasUnreadAnnouncements,
                            onOpenMenu = { flowScope.launch { drawerState.open() } },
                            onOpenAnnouncements = {
                                announcementsReturnOverlay = null
                                overlay = BatchFlowOverlay.Announcements(null)
                            },
                            onBrowseBatches = { viewModel.selectTab(AppTab.COURSES) },
                            onBrowseNotes = { viewModel.selectTab(AppTab.NOTES) },
                            onEnterBatchClassroom = { batch -> overlay = BatchFlowOverlay.BatchClassroom(batch) },
                            onOpenOwnedNote = { note -> overlay = BatchFlowOverlay.NoteReader(note) },
                            onOpenBatchDetail = { batch -> overlay = BatchFlowOverlay.BatchDetail(batch) },
                            onOpenNoteBuy = { note -> startNoteOrderDraft(note) },
                            onRemoveBookmark = viewModel::removeBookmarkById,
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
                            hasUnreadAnnouncements = hasUnreadAnnouncements,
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
                        if (tab == AppTab.CLASSES && selectedTab != AppTab.CLASSES) {
                            classroomInitialTab = 0
                        }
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
