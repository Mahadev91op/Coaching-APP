package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.config.AuthConfig
import com.example.config.WhiteLabelConfig
import com.example.data.CountryDirectory
import com.example.data.GoalCardItem
import com.example.data.GoalCatalog
import com.example.data.GoalDrillNode
import com.example.data.GoalSelectionResult
import com.example.data.GoogleSignInPayload
import com.example.data.LegalTopic
import com.example.data.PhoneHintAndTruecaller
import com.example.data.PhoneOtpState
import com.example.data.RealPhoneOtpManager
import com.example.data.findActivity
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.GoalIconBadge
import com.example.ui.components.GoogleGIcon
import com.example.ui.components.HeadingDotsPill
import com.example.ui.components.ScallopBadgeVariant
import com.example.ui.components.ScallopedHeroBadge
import com.example.ui.sheets.CountryPickerSheet
import com.example.ui.sheets.GoalDrillSheet
import com.example.ui.sheets.TruecallerLoginSheet
import com.example.ui.sheets.TruecallerUnavailableSheet
import com.example.ui.theme.ApexTheme
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import java.util.Locale

enum class OnboardingStep {
    LOGIN,
    OTP,
    NAME,
    SELECT_GOAL,
}

private data class DrillFrame(
    val sheetType: String,
    val parentId: String,
    val title: String,
    val parentShortLabel: String,
    val categoryGroup: String,
    val addedLabel: Boolean = false,
)

@Composable
fun OnboardingFlowScreen(
    catalog: GoalCatalog?,
    initialStep: OnboardingStep = OnboardingStep.LOGIN,
    initialName: String = "",
    initialPhoneDigits: String = "",
    initialLanguage: String = "en",
    signedInEmail: String = "",
    authScope: CoroutineScope? = null,
    onGoogleAuthSuccess: (payload: GoogleSignInPayload, phoneDigits: String, language: String) -> Unit = { _, _, _ -> },
    onOpenLegal: (LegalTopic) -> Unit,
    onCompleted: (
        studentName: String,
        phoneE164: String,
        language: String,
        goal: GoalSelectionResult,
        notificationGranted: Boolean,
    ) -> Unit,
) {
    val context = LocalContext.current
    val localScope = rememberCoroutineScope()
    val effectiveAuthScope = authScope ?: localScope
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val otpManager = remember { RealPhoneOtpManager() }

    var step by remember(initialStep) { mutableStateOf(initialStep) }
    var selectedCountry by remember { mutableStateOf(CountryDirectory.default()) }
    var phoneDigits by remember { mutableStateOf(initialPhoneDigits) }
    var language by remember { mutableStateOf(initialLanguage) }
    var otpValue by remember { mutableStateOf("") }
    var otpState by remember { mutableStateOf<PhoneOtpState>(PhoneOtpState.Idle) }
    var resendCounter by remember { mutableIntStateOf(0) }
    var studentName by remember(initialName) { mutableStateOf(initialName) }

    var showCountrySheet by remember { mutableStateOf(false) }
    var showTruecallerSheet by remember { mutableStateOf(false) }
    var showTruecallerUnavailableSheet by remember { mutableStateOf(false) }
    var truecallerStatusMsg by remember { mutableStateOf<String?>(null) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var pendingGoalResult by remember { mutableStateOf<GoalSelectionResult?>(null) }
    var hintRequestedOnce by remember { mutableStateOf(false) }

    fun evaluateTruecallerAvailability() {
        val installed = PhoneHintAndTruecaller.isTruecallerInstalled(context)
        if (installed) {
            showTruecallerUnavailableSheet = false
            showTruecallerSheet = true
        } else if (AuthConfig.ALLOW_TRUECALLER_FALLBACK_TO_GMAIL) {
            showTruecallerSheet = false
            showTruecallerUnavailableSheet = true
        }
    }

    val phoneHintLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val activity = context.findActivity() ?: return@rememberLauncherForActivityResult
        try {
            val rawNumber = Identity.getSignInClient(activity)
                .getPhoneNumberFromIntent(result.data)
            val normalized = PhoneHintAndTruecaller.normalizeIndianTenDigits(rawNumber)
            if (!normalized.isNullOrBlank()) {
                phoneDigits = normalized
                authError = null
                evaluateTruecallerAvailability()
            }
        } catch (e: Exception) {
            // Silent ignore when user cancels the SIM hint sheet or device has no SIM
            Log.d("PhoneHint", "Phone number hint dismissed or unavailable: ${e.message}")
        }
    }

    // Automatically trigger Android Identity Phone Number Hint once on Login mount (zero dangerous permissions)
    LaunchedEffect(step) {
        if (step == OnboardingStep.LOGIN && !hintRequestedOnce && phoneDigits.isBlank()) {
            hintRequestedOnce = true
            val activity = context.findActivity() ?: return@LaunchedEffect
            val request = GetPhoneNumberHintIntentRequest.builder().build()
            Identity.getSignInClient(activity)
                .getPhoneNumberHintIntent(request)
                .addOnSuccessListener { pendingIntent ->
                    runCatching {
                        phoneHintLauncher.launch(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        )
                    }
                }
                .addOnFailureListener { e ->
                    Log.d("PhoneHint", "Phone hint unavailable on this device: ${e.message}")
                }
        }
    }

    fun startGoogleSignIn() {
        authError = null
        isGoogleLoading = true
        showTruecallerSheet = false
        showTruecallerUnavailableSheet = false
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { payload ->
                isGoogleLoading = false
                studentName = payload.displayName
                onGoogleAuthSuccess(payload, phoneDigits, language)
            },
            onAuthError = { msg ->
                isGoogleLoading = false
                authError = msg
            },
            scope = effectiveAuthScope,
            onAuthCancelled = {
                isGoogleLoading = false
            },
        )
    }

    fun triggerRealSmsOtp(isResend: Boolean = false) {
        val cleanDigits = phoneDigits.filter { it.isDigit() }
        if (cleanDigits.length != selectedCountry.digitLength) {
            authError = "Please enter a valid ${selectedCountry.digitLength}-digit mobile number."
            return
        }
        val fullPhone = "${selectedCountry.dialCode}$cleanDigits"
        authError = null
        otpValue = ""
        otpManager.sendOtp(context, fullPhone, isResend = isResend) { next ->
            otpState = next
            when (next) {
                is PhoneOtpState.CodeSent -> {
                    resendCounter += 1
                    step = OnboardingStep.OTP
                }
                is PhoneOtpState.Verified -> {
                    step = if (studentName.isNotBlank()) OnboardingStep.SELECT_GOAL else OnboardingStep.NAME
                }
                is PhoneOtpState.Error -> {
                    if (step == OnboardingStep.LOGIN) {
                        authError = next.message
                    }
                }
                else -> Unit
            }
        }
    }

    val features = catalog?.featuresConfig

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val goal = pendingGoalResult ?: return@rememberLauncherForActivityResult
        pendingGoalResult = null
        onCompleted(
            studentName.trim(),
            if (phoneDigits.isNotBlank()) "${selectedCountry.dialCode}$phoneDigits" else "",
            language,
            goal,
            granted,
        )
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        val goal = pendingGoalResult ?: return@rememberLauncherForActivityResult
        val needNotif = (features?.enableNotificationPrompt ?: true) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        if (needNotif) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            pendingGoalResult = null
            onCompleted(
                studentName.trim(),
                if (phoneDigits.isNotBlank()) "${selectedCountry.dialCode}$phoneDigits" else "",
                language,
                goal,
                true,
            )
        }
    }

    fun finishWithGoal(result: GoalSelectionResult) {
        val askLoc = features?.enableLocationPrompt ?: true
        val askNotif = (features?.enableNotificationPrompt ?: true) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        pendingGoalResult = result
        when {
            askLoc -> locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            askNotif -> notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else -> {
                pendingGoalResult = null
                onCompleted(
                    studentName.trim(),
                    if (phoneDigits.isNotBlank()) "${selectedCountry.dialCode}$phoneDigits" else "",
                    language,
                    result,
                    false,
                )
            }
        }
    }

    BackHandler(enabled = step != OnboardingStep.LOGIN) {
        step = when (step) {
            OnboardingStep.OTP -> {
                otpState = PhoneOtpState.Idle
                OnboardingStep.LOGIN
            }
            OnboardingStep.NAME -> OnboardingStep.LOGIN
            OnboardingStep.SELECT_GOAL -> if (signedInEmail.isNotBlank()) OnboardingStep.SELECT_GOAL else OnboardingStep.NAME
            OnboardingStep.LOGIN -> OnboardingStep.LOGIN
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        when (step) {
            OnboardingStep.LOGIN -> MobileLoginStep(
                countryCode = "${selectedCountry.iso} ${selectedCountry.dialCode}",
                expectedDigits = selectedCountry.digitLength,
                phoneDigits = phoneDigits,
                isSendingOtp = otpState is PhoneOtpState.Sending,
                isGoogleLoading = isGoogleLoading,
                errorMessage = authError,
                enableGoogleAuth = AuthConfig.ENABLE_GOOGLE_GMAIL_AUTH,
                onPhoneChange = { raw ->
                    phoneDigits = raw.filter { it.isDigit() }.take(selectedCountry.digitLength)
                    authError = null
                },
                onSubmitOtp = { triggerRealSmsOtp(isResend = false) },
                onGoogleSignIn = ::startGoogleSignIn,
                onOpenCountryPicker = { showCountrySheet = true },
                onOpenLegal = onOpenLegal,
            )

            OnboardingStep.OTP -> OtpVerificationStep(
                fullPhoneDisplay = "${selectedCountry.dialCode} $phoneDigits",
                otpValue = otpValue,
                otpState = otpState,
                resendResetKey = resendCounter,
                isGoogleLoading = isGoogleLoading,
                onOtpChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(6)
                    otpValue = digits
                    if (digits.length == 6 && otpState is PhoneOtpState.CodeSent) {
                        otpManager.verifyCode(digits) { next ->
                            otpState = next
                            if (next is PhoneOtpState.Verified) {
                                step = if (studentName.isNotBlank()) OnboardingStep.SELECT_GOAL else OnboardingStep.NAME
                            }
                        }
                    }
                },
                onVerifyClick = {
                    otpManager.verifyCode(otpValue) { next ->
                        otpState = next
                        if (next is PhoneOtpState.Verified) {
                            step = if (studentName.isNotBlank()) OnboardingStep.SELECT_GOAL else OnboardingStep.NAME
                        }
                    }
                },
                onEditPhone = {
                    otpState = PhoneOtpState.Idle
                    otpManager.clearSession()
                    step = OnboardingStep.LOGIN
                },
                onResend = { triggerRealSmsOtp(isResend = true) },
                onContinueWithGoogle = ::startGoogleSignIn,
            )

            OnboardingStep.NAME -> EnterNameStep(
                name = studentName,
                onNameChange = { studentName = it },
                onContinue = {
                    if (studentName.trim().length >= 2) {
                        step = OnboardingStep.SELECT_GOAL
                    }
                },
            )

            OnboardingStep.SELECT_GOAL -> Column(modifier = Modifier.fillMaxSize()) {
                if (signedInEmail.isNotBlank() || studentName.isNotBlank()) {
                    Surface(
                        color = ApexTheme.colors.successSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = "Welcome, ${studentName.ifBlank { signedInEmail.substringBefore("@") }}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ApexTheme.colors.success,
                            )
                            if (signedInEmail.isNotBlank()) {
                                Text(
                                    text = "Signed in with $signedInEmail",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                                )
                            }
                        }
                    }
                }
                SelectGoalStep(
                    catalog = catalog,
                    onGoalSelected = ::finishWithGoal,
                )
            }
        }
    }

    if (showCountrySheet) {
        CountryPickerSheet(
            countries = CountryDirectory.items,
            selectedCountry = selectedCountry,
            onSelect = {
                selectedCountry = it
                phoneDigits = phoneDigits.take(it.digitLength)
            },
            onDismiss = { showCountrySheet = false },
        )
    }

    if (showTruecallerSheet) {
        TruecallerLoginSheet(
            detectedPhone = if (phoneDigits.isNotBlank()) "${selectedCountry.dialCode} $phoneDigits" else "Truecaller Account",
            detectedName = studentName.takeIf { it.isNotBlank() },
            language = language,
            statusMessage = truecallerStatusMsg,
            showGmailFallback = AuthConfig.ALLOW_TRUECALLER_FALLBACK_TO_GMAIL,
            onToggleLanguage = { language = it },
            onContinue = {
                if (AuthConfig.isTruecallerBackendConfigured) {
                    // Generate real RFC 7636 PKCE pair before handing off to Truecaller SDK Activity result
                    val pkce = PhoneHintAndTruecaller.generatePkcePair()
                    truecallerStatusMsg =
                        "Truecaller PKCE ready (challenge length ${pkce.codeChallenge.length}). Link the Truecaller Android SDK v3 Activity callback with your registered client ID to finalize token exchange."
                } else {
                    truecallerStatusMsg =
                        "Truecaller Client ID / backend URL isn't configured yet. Continue with Google / Gmail or SMS OTP."
                }
            },
            onUseAnotherNumber = {
                truecallerStatusMsg = null
                showTruecallerSheet = false
            },
            onContinueWithGmail = ::startGoogleSignIn,
            onDismiss = {
                truecallerStatusMsg = null
                showTruecallerSheet = false
            },
        )
    }

    if (showTruecallerUnavailableSheet) {
        TruecallerUnavailableSheet(
            detectedPhone = phoneDigits.takeIf { it.isNotBlank() }?.let { "${selectedCountry.dialCode} $it" },
            isGoogleLoading = isGoogleLoading,
            onContinueWithGoogle = ::startGoogleSignIn,
            onInstallTruecaller = {
                PhoneHintAndTruecaller.openTruecallerInPlayStore(context)
            },
            onRefreshStatus = {
                evaluateTruecallerAvailability()
            },
            onDismiss = { showTruecallerUnavailableSheet = false },
        )
    }
}

@Composable
private fun MobileLoginStep(
    countryCode: String,
    expectedDigits: Int,
    phoneDigits: String,
    isSendingOtp: Boolean,
    isGoogleLoading: Boolean,
    errorMessage: String?,
    enableGoogleAuth: Boolean,
    onPhoneChange: (String) -> Unit,
    onSubmitOtp: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onOpenCountryPicker: () -> Unit,
    onOpenLegal: (LegalTopic) -> Unit,
) {
    val colors = ApexTheme.colors
    Column(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                ScallopedHeroBadge(variant = ScallopBadgeVariant.LOGIN, size = 152.dp)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Please Enter Your",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Mobile Number",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    HeadingDotsPill(
                        label = "•••",
                        backgroundColor = colors.amber.background,
                        borderColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = MaterialTheme.colorScheme.background,
                    )
                }
            }

            // Indigo-Violet outlined phone input with searchable IN +91 prefix
            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenCountryPicker)
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                            .testTag("country_code_selector"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = countryCode,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.mutedText,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = "Choose country code",
                            tint = colors.mutedText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(colors.border)
                    )
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = phoneDigits,
                        onValueChange = onPhoneChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { onSubmitOtp() }),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                            ) {
                                if (phoneDigits.isEmpty()) {
                                    Text(
                                        text = "Enter $expectedDigits-digit number",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.mutedText.copy(alpha = 0.65f),
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mobile_number_input"),
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    color = colors.dangerSoft,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.danger,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = onSubmitOtp,
                enabled = phoneDigits.length == expectedDigits && !isSendingOtp && !isGoogleLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("send_otp_button"),
            ) {
                if (isSendingOtp) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Sending SMS OTP...", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                } else {
                    Text("Get OTP", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }

            if (enableGoogleAuth) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), thickness = 1.dp, color = colors.border)
                    Text(
                        text = "OR",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText,
                        fontWeight = FontWeight.Bold,
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), thickness = 1.dp, color = colors.border)
                }

                OutlinedButton(
                    onClick = onGoogleSignIn,
                    enabled = !isGoogleLoading && !isSendingOtp,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("login_google_gmail_button"),
                ) {
                    if (isGoogleLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Connecting Google...", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    } else {
                        GoogleGIcon(size = 20.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Continue with Google / Gmail",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
        }

        // Security warning strip + Terms & Privacy
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = colors.securitySkySoft,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = "Security notice",
                        tint = colors.securitySky,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Never share your login details with unauthorized apps or websites.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "By continuing you agree to our ",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedText,
                )
                Text(
                    text = "Terms of Use & Privacy Policy",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.securitySky,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onOpenLegal(LegalTopic.PRIVACY) }
                        .padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun OtpVerificationStep(
    fullPhoneDisplay: String,
    otpValue: String,
    otpState: PhoneOtpState,
    resendResetKey: Int,
    isGoogleLoading: Boolean,
    onOtpChange: (String) -> Unit,
    onVerifyClick: () -> Unit,
    onEditPhone: () -> Unit,
    onResend: () -> Unit,
    onContinueWithGoogle: () -> Unit,
) {
    val colors = ApexTheme.colors
    var secondsLeft by remember(resendResetKey) { mutableIntStateOf(35) }
    val isBusy = otpState is PhoneOtpState.Sending || otpState is PhoneOtpState.Verifying
    val isCodeSent = otpState is PhoneOtpState.CodeSent
    val errorState = otpState as? PhoneOtpState.Error

    LaunchedEffect(resendResetKey, secondsLeft) {
        if (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            ScallopedHeroBadge(variant = ScallopBadgeVariant.OTP, size = 152.dp)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Enter OTP",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            HeadingDotsPill(
                label = "∗∗∗",
                backgroundColor = colors.pillEmerald,
                borderColor = MaterialTheme.colorScheme.onBackground,
                contentColor = MaterialTheme.colorScheme.background,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "6 digit SMS code for ",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedText,
            )
            Text(
                text = fullPhoneDisplay,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onEditPhone)
                    .padding(4.dp)
                    .testTag("otp_edit_phone_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit phone number",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Live status indicator
        when (otpState) {
            is PhoneOtpState.Sending -> Surface(
                color = colors.primarySoft,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Sending real-time SMS OTP via Firebase...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            is PhoneOtpState.CodeSent -> Surface(
                color = colors.successSoft,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Real SMS OTP sent! Enter the 6-digit code from your messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.success,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(12.dp),
                )
            }

            is PhoneOtpState.Verifying -> Surface(
                color = colors.primarySoft,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Verifying OTP with Firebase Auth...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            else -> Unit
        }

        // Hidden-backing 6-box real Firebase OTP input with Soft Indigo-Violet focus border
        BasicTextField(
            value = otpValue,
            onValueChange = onOtpChange,
            singleLine = true,
            enabled = !isBusy,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { if (otpValue.length == 6) onVerifyClick() }),
            decorationBox = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(6) { idx ->
                        val char = otpValue.getOrNull(idx)?.toString().orEmpty()
                        val isActive = idx == otpValue.length.coerceAtMost(5)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(
                                    width = if (isActive) 2.dp else 1.dp,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else colors.border,
                                    shape = RoundedCornerShape(12.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = char.ifEmpty { if (isActive) "|" else "" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("otp_input_field"),
        )

        if (errorState != null) {
            Surface(
                color = colors.dangerSoft,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = errorState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.danger,
                    )
                    if (errorState.requiresConsoleSetup) {
                        OutlinedButton(
                            onClick = onContinueWithGoogle,
                            enabled = !isGoogleLoading,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("otp_google_fallback_button"),
                        ) {
                            GoogleGIcon(size = 18.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isGoogleLoading) "Connecting Google..." else "Continue with Google / Gmail",
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onVerifyClick,
            enabled = otpValue.length == 6 && isCodeSent && !isBusy,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("otp_verify_button"),
        ) {
            Text(
                text = if (otpState is PhoneOtpState.Verifying) "Verifying..." else "Verify OTP",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (secondsLeft > 0) {
                Text(
                    text = String.format(Locale.US, "Resend in 0:%02d", secondsLeft),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            } else {
                TextButton(
                    onClick = {
                        secondsLeft = 35
                        onResend()
                    },
                    modifier = Modifier.testTag("otp_resend_button"),
                ) {
                    Text("Resend SMS OTP", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
            Text(
                text = "Firebase Phone Auth",
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedText,
            )
        }
    }
}

@Composable
private fun EnterNameStep(
    name: String,
    onNameChange: (String) -> Unit,
    onContinue: () -> Unit,
) {
    val colors = ApexTheme.colors
    Column(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = "What should we call you?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "This personalizes your ${WhiteLabelConfig.INSTITUTE_NAME} study desk and certificates.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedText,
            )
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                placeholder = { Text("Enter your full name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onContinue() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = colors.border,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_name_input"),
            )
        }

        Button(
            onClick = onContinue,
            enabled = name.trim().length >= 2,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("name_continue_button"),
        ) {
            Text("Continue", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SelectGoalStep(
    catalog: GoalCatalog?,
    onGoalSelected: (GoalSelectionResult) -> Unit,
) {
    val colors = ApexTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var infoDialogText by remember { mutableStateOf<Pair<String, String>?>(null) }
    val drillStack = remember { mutableStateListOf<DrillFrame>() }
    val pickedPathIds = remember { mutableStateListOf<String>() }
    val pickedLabels = remember { mutableStateListOf<String>() }

    if (catalog == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Text("Loading exam catalog...", style = MaterialTheme.typography.bodyMedium, color = colors.mutedText)
            }
        }
        return
    }

    val q = searchQuery.trim().lowercase()
    val popular = remember(catalog, q) {
        catalog.visiblePopularExams().filter {
            q.isEmpty() || it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }
    }
    val allExams = remember(catalog, q) {
        catalog.visibleAllExams().filter {
            q.isEmpty() || it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }
    }
    val offerings = remember(catalog, q) {
        catalog.visibleOtherOfferings().filter {
            q.isEmpty() || it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }
    }

    val matchingSubExams = remember(catalog, q) {
        if (q.length < 2) emptyList()
        else catalog.drillNodes.filter {
            it.isEnabled &&
                it.isLeaf &&
                (it.title.lowercase().contains(q) || it.shortLabel.lowercase().contains(q))
        }.take(8)
    }

    fun handleTopItemClick(item: GoalCardItem) {
        val nextType = item.childSheetType
        val childNodes = nextType?.let { catalog.drillChildrenFor(item.id, it) }.orEmpty()
        if (nextType != null && childNodes.isNotEmpty()) {
            pickedPathIds.clear()
            pickedLabels.clear()
            drillStack.clear()
            pickedPathIds.add(item.id)
            // Keep Schools & Boards labels clean ("12th - Arts - Bihar Board"), while keeping
            // competitive prefixes like "IIT-JEE" or "NEET" ("IIT-JEE - 12th - 2027").
            val includeTopPrefix = item.id == "iit_jee" || item.id == "neet"
            if (includeTopPrefix) {
                pickedLabels.add(item.shortLabel.ifBlank { item.title })
            }
            drillStack.add(
                DrillFrame(
                    sheetType = nextType,
                    parentId = item.id,
                    title = sheetTitleFor(nextType, item.shortLabel.ifBlank { item.title }),
                    parentShortLabel = item.title,
                    categoryGroup = item.categoryGroup,
                    addedLabel = includeTopPrefix,
                )
            )
        } else {
            onGoalSelected(
                GoalSelectionResult(
                    pathIds = listOf(item.id),
                    formattedLabel = item.shortLabel.ifBlank { item.title },
                    categoryGroup = item.categoryGroup,
                )
            )
        }
    }

    fun handleDrillNodeClick(frame: DrillFrame, node: GoalDrillNode) {
        pickedPathIds.add(node.id)
        val nextType = node.nextSheetType
        val nextChildren = if (!node.isLeaf && nextType != null) {
            catalog.drillChildrenFor(node.id, nextType)
        } else {
            emptyList()
        }
        // Omit intermediate container names like "Class 9th to 12" or "State Boards"
        // so final labels stay crisp ("12th - Arts - Bihar Board", "IIT-JEE - 12th - 2027").
        val isGroupingNode = !node.isLeaf && (nextType == "class" || nextType == "state_board")
        val shouldAddLabel = !isGroupingNode
        if (shouldAddLabel) {
            pickedLabels.add(node.shortLabel.ifBlank { node.title })
        }
        val cat = node.categoryGroup ?: frame.categoryGroup
        if (!node.isLeaf && nextType != null && nextChildren.isNotEmpty()) {
            val trail = pickedLabels.ifEmpty { listOf(node.title) }.joinToString(" › ")
            drillStack.add(
                DrillFrame(
                    sheetType = nextType,
                    parentId = node.id,
                    title = sheetTitleFor(nextType, node.shortLabel.ifBlank { node.title }),
                    parentShortLabel = trail,
                    categoryGroup = cat,
                    addedLabel = shouldAddLabel,
                )
            )
        } else {
            val formatted = pickedLabels.ifEmpty { listOf(node.shortLabel.ifBlank { node.title }) }
                .distinct()
                .joinToString(" - ")
            val path = pickedPathIds.toList()
            drillStack.clear()
            onGoalSelected(
                GoalSelectionResult(
                    pathIds = path,
                    formattedLabel = formatted,
                    categoryGroup = cat,
                )
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Select Your Goal",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search For Exams") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = colors.border,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_search_input"),
                )
            }
        }

        if (popular.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Popular Exams",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    popular.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { exam ->
                                val pastel = colors.pastelFor(exam.badgeToken)
                                Surface(
                                    color = pastel.background,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 66.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { handleTopItemClick(exam) }
                                        .testTag("popular_goal_${exam.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        GoalIconBadge(
                                            iconKey = exam.iconKey,
                                            badgeToken = exam.badgeToken,
                                            size = 38.dp,
                                        )
                                        Text(
                                            text = exam.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        if (allExams.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "All Exams",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(allExams, key = { it.id }) { exam ->
                GoalListRowCard(
                    item = exam,
                    onClick = { handleTopItemClick(exam) },
                    onInfoClick = exam.infoText?.let { info ->
                        { infoDialogText = exam.title to info }
                    },
                )
            }
        }

        if (offerings.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Other Offerings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(offerings, key = { it.id }) { offering ->
                GoalListRowCard(
                    item = offering,
                    onClick = { handleTopItemClick(offering) },
                    onInfoClick = null,
                )
            }
        }

        if (matchingSubExams.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Matching Sub-Exams",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(matchingSubExams, key = { "sub_${it.id}" }) { node ->
                GoalListRowCard(
                    item = GoalCardItem(
                        id = node.id,
                        title = node.title,
                        subtitle = if (node.sheetType == "state_board") "State Board" else "Tap to select",
                        shortLabel = node.shortLabel,
                        categoryGroup = node.categoryGroup ?: "All",
                        badgeToken = node.badgeToken,
                        iconKey = node.iconKey,
                        childSheetType = null,
                    ),
                    onClick = {
                        onGoalSelected(
                            GoalSelectionResult(
                                pathIds = listOf(node.parentId, node.id),
                                formattedLabel = node.shortLabel.ifBlank { node.title },
                                categoryGroup = node.categoryGroup ?: "All",
                            )
                        )
                    },
                    onInfoClick = null,
                )
            }
        }

        if (popular.isEmpty() && allExams.isEmpty() && offerings.isEmpty() && matchingSubExams.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "No matching exams found",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        TextButton(onClick = { searchQuery = "" }) {
                            Text("Clear search", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    val activeFrame = drillStack.lastOrNull()
    if (activeFrame != null) {
        val nodes = remember(catalog, activeFrame) {
            catalog.drillChildrenFor(activeFrame.parentId, activeFrame.sheetType)
        }
        GoalDrillSheet(
            sheetTitle = activeFrame.title,
            breadcrumbSubtitle = activeFrame.parentShortLabel,
            nodes = nodes,
            onBack = {
                val popped = drillStack.removeAt(drillStack.lastIndex)
                if (pickedPathIds.isNotEmpty()) pickedPathIds.removeAt(pickedPathIds.lastIndex)
                if (popped.addedLabel && pickedLabels.isNotEmpty()) {
                    pickedLabels.removeAt(pickedLabels.lastIndex)
                }
            },
            onSelectNode = { node -> handleDrillNodeClick(activeFrame, node) },
            onDismiss = {
                drillStack.clear()
                pickedPathIds.clear()
                pickedLabels.clear()
            },
        )
    }

    infoDialogText?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { infoDialogText = null },
            title = { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { infoDialogText = null }) {
                    Text("Got it", color = MaterialTheme.colorScheme.primary)
                }
            },
        )
    }
}

@Composable
private fun GoalListRowCard(
    item: GoalCardItem,
    onClick: () -> Unit,
    onInfoClick: (() -> Unit)?,
) {
    val colors = ApexTheme.colors
    Surface(
        color = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("goal_item_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GoalIconBadge(
                iconKey = item.iconKey,
                badgeToken = item.badgeToken,
                size = 44.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.subtitle.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (onInfoClick != null) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onInfoClick),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "More info about ${item.title}",
                                    tint = colors.mutedText,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (item.childSheetType != null) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open sub-options",
                    tint = colors.mutedText,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun sheetTitleFor(sheetType: String, contextLabel: String = ""): String = when (sheetType) {
    "exam" -> if (contextLabel.isNotBlank()) "Select $contextLabel Option" else "Select your Exam"
    "class" -> "Select your Class"
    "stream" -> "Select your Stream"
    "board" -> "Select your Board"
    "state_board" -> "State Boards"
    "target_year" -> "Select Target Year"
    else -> "Select Option"
}
