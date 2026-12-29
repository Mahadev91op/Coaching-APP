package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SyncProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.config.WhiteLabelConfig
import com.example.data.Enrollment
import com.example.data.LegalTopic
import com.example.data.OrderRecord
import com.example.data.PaymentConfig
import com.example.data.PendingRazorpayPayment
import com.example.data.ReferralConfig
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StylishHamburgerButton
import com.example.ui.components.WhatsAppBrandIcon
import com.example.ui.components.formatInr
import com.example.ui.components.pressScaleModifier
import com.example.ui.theme.ApexTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Meta Astryx Profile & Account Hub.
 * - Editable student details (Name, Phone, Language, Goal) persisted to Firestore.
 * - Live DB-driven Referral Center (zero hardcoded 50% or promo strings).
 * - Full filterable Payment & Purchase Receipts (All | Batches | Notes) + Detail Sheet + WhatsApp Help.
 * - Pending Razorpay verification recovery banner so no paid order is ever lost.
 */
@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    displayName: String,
    email: String,
    photoUrl: String?,
    profile: UserProfile?,
    selectedGoalLabel: String,
    enrollments: List<Enrollment>,
    orders: List<OrderRecord>,
    referralConfig: ReferralConfig,
    paymentConfig: PaymentConfig,
    pendingPayment: PendingRazorpayPayment?,
    isVerifyingPending: Boolean,
    hasUnreadAnnouncements: Boolean,
    isDarkTheme: Boolean,
    onOpenMenu: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onToggleTheme: () -> Unit,
    onChangeGoal: () -> Unit,
    onUpdateProfile: suspend (name: String, phoneDigits: String, language: String) -> Result<Unit>,
    onEnsureReferralCode: suspend () -> Result<String>,
    onOpenReferral: () -> Unit,
    onRetryPendingPayment: () -> Unit,
    onOpenLegal: (LegalTopic) -> Unit,
    onCopyMessage: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var showEditSheet by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var selectedReceipt by remember { mutableStateOf<OrderRecord?>(null) }
    var receiptFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Batches, 2=Notes

    val resolvedName = (profile?.displayName?.takeIf { it.isNotBlank() } ?: displayName).ifBlank { "Student" }
    val resolvedEmail = profile?.email?.takeIf { it.isNotBlank() } ?: email
    val resolvedPhone = profile?.phoneE164.orEmpty()
    val resolvedLang = profile?.preferredLanguage?.ifBlank { "en" } ?: "en"
    val resolvedGoal = profile?.selectedGoalLabel?.takeIf { it.isNotBlank() } ?: selectedGoalLabel
    val referralCode = profile?.referralCode?.trim()?.uppercase(Locale.US).orEmpty()
    val streakDays = profile?.streakDays ?: 1L

    val activeBatchesCount = remember(enrollments) { enrollments.count { it.itemType != "NOTE" } }
    val ownedNotesCount = remember(enrollments) { enrollments.count { it.itemType == "NOTE" } }
    val totalInvestedInr = remember(orders) {
        orders.filter { it.status == "APPROVED" }.sumOf { it.finalAmountInr }
    }

    val filteredOrders = remember(orders, receiptFilter) {
        val sorted = orders.sortedByDescending { it.createdAt?.seconds ?: 0L }
        when (receiptFilter) {
            1 -> sorted.filter { it.itemType != "NOTE" }
            2 -> sorted.filter { it.itemType == "NOTE" }
            else -> sorted
        }
    }

    fun shareReferralCode(code: String) {
        val shareText = buildString {
            append("Join me on ${WhiteLabelConfig.INSTITUTE_NAME}!")
            if (referralConfig.isEnabled && referralConfig.discountPercent > 0) {
                append(" Use my referral code $code to get ${referralConfig.discountPercent}% off")
                if (referralConfig.maxDiscountInr > 0L) append(" (up to ₹${referralConfig.maxDiscountInr})")
                if (referralConfig.minOrderInr > 0L) append(" on orders ₹${referralConfig.minOrderInr}+")
                append(".")
            } else {
                append(" Use my code: $code.")
            }
            append("\n${WhiteLabelConfig.WEBSITE_URL}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share Referral Code"))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Unified Astryx Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                StylishHamburgerButton(onClick = onOpenMenu)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Profile",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = resolvedGoal.ifBlank { resolvedEmail },
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexTheme.colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onOpenAnnouncements,
                modifier = Modifier.testTag("profile_announcements_button"),
            ) {
                Box {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsNone,
                        contentDescription = "Announcements",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                    if (hasUnreadAnnouncements) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .align(Alignment.TopEnd)
                                .background(ApexTheme.colors.danger, CircleShape),
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = ApexTheme.colors.border)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Zero-mismatch recovery banner if a Razorpay charge awaits verification
            if (pendingPayment != null) {
                item(key = "pending_rzp_recovery", contentType = "alert") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ApexTheme.colors.warningSoft,
                        border = BorderStroke(1.2.dp, ApexTheme.colors.warning.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("pending_payment_recovery_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.SyncProblem, contentDescription = null, tint = ApexTheme.colors.warning)
                                Text(
                                    text = "Payment Verification Pending",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = "We received Razorpay payment ${pendingPayment.razorpayPaymentId} for ${pendingPayment.itemTitle}. Tap below to complete instant unlock.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.slateText,
                            )
                            Button(
                                enabled = !isVerifyingPending,
                                onClick = onRetryPendingPayment,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ApexTheme.colors.warning),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("retry_verify_payment_button"),
                            ) {
                                if (isVerifyingPending) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Verifying...", fontWeight = FontWeight.Bold)
                                } else {
                                    Text("Verify & Unlock Now", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }

            // Student Identity Card
            item(key = "identity_card", contentType = "identity") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (!photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(ApexTheme.colors.primarySoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = resolvedName.firstOrNull()?.uppercase() ?: "S",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = resolvedName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.VerifiedUser,
                                        contentDescription = "Verified Google account",
                                        tint = ApexTheme.colors.success,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = resolvedEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ApexTheme.colors.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { showEditSheet = true }
                                    .testTag("edit_profile_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit Profile",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Edit",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = ApexTheme.colors.border)

                        // Details strip: Phone + Language + Goal shortcut
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IdentityInfoPill(
                                icon = Icons.Outlined.Phone,
                                text = resolvedPhone.ifBlank { "Add phone" },
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showEditSheet = true },
                            )
                            IdentityInfoPill(
                                icon = Icons.Outlined.Language,
                                text = if (resolvedLang == "hi") "हिन्दी" else "English",
                                modifier = Modifier
                                    .clickable { showEditSheet = true },
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, ApexTheme.colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(onClick = onChangeGoal)
                                .testTag("profile_change_goal_row"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.TrackChanges,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = resolvedGoal.ifBlank { "Select Your Exam Goal" },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "Change",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            // 2x2 Study & Investment Metrics
            item(key = "metrics_grid", contentType = "metrics") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ProfileStatCard(
                            icon = Icons.Rounded.LocalFireDepartment,
                            value = "$streakDays Days",
                            label = "Study Streak",
                            accent = ApexTheme.colors.warning,
                            container = ApexTheme.colors.warningSoft,
                            modifier = Modifier.weight(1f),
                        )
                        ProfileStatCard(
                            icon = Icons.Outlined.School,
                            value = "$activeBatchesCount",
                            label = "Active Batches",
                            accent = MaterialTheme.colorScheme.primary,
                            container = ApexTheme.colors.primarySoft,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ProfileStatCard(
                            icon = Icons.Outlined.AutoStories,
                            value = "$ownedNotesCount",
                            label = "Owned Notes",
                            accent = ApexTheme.colors.success,
                            container = ApexTheme.colors.successSoft,
                            modifier = Modifier.weight(1f),
                        )
                        ProfileStatCard(
                            icon = Icons.Rounded.Payments,
                            value = formatInr(totalInvestedInr),
                            label = "Verified Spend",
                            accent = ApexTheme.colors.slateText,
                            container = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Live Database-Driven Referral Center Card
            item(key = "referral_card", contentType = "referral") {
                val badgeBg = if (referralConfig.isEnabled && referralConfig.discountPercent > 0) {
                    ApexTheme.colors.successSoft
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
                val badgeInk = if (referralConfig.isEnabled && referralConfig.discountPercent > 0) {
                    ApexTheme.colors.success
                } else {
                    ApexTheme.colors.mutedText
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier.fillMaxWidth().testTag("profile_referral_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = badgeInk)
                                Text(
                                    text = referralConfig.resolvedHeadline,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    text = if (referralConfig.isEnabled && referralConfig.discountPercent > 0) {
                                        "${referralConfig.discountPercent}% OFF"
                                    } else {
                                        "PAUSED"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = badgeInk,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Text(
                            text = referralConfig.resolvedDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = ApexTheme.colors.slateText,
                        )

                        if (referralConfig.rewardNote.isNotBlank()) {
                            Text(
                                text = referralConfig.rewardNote,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (referralConfig.isEnabled) ApexTheme.colors.successSoft else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (referralConfig.isEnabled) ApexTheme.colors.success.copy(alpha = 0.35f) else ApexTheme.colors.borderStrong,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "YOUR PERSONAL CODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ApexTheme.colors.mutedText,
                                    )
                                    Text(
                                        text = referralCode.ifBlank { "Generating..." },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (referralConfig.isEnabled) ApexTheme.colors.success else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                val code = referralCode.ifBlank { onEnsureReferralCode().getOrNull().orEmpty() }
                                                if (code.isNotBlank()) {
                                                    onEnsureReferralCode()
                                                    clipboard.setText(AnnotatedString(code))
                                                    onCopyMessage("Referral code $code copied!")
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("copy_referral_button"),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy referral code", tint = MaterialTheme.colorScheme.onSurface)
                                    }
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                val code = referralCode.ifBlank { onEnsureReferralCode().getOrNull().orEmpty() }
                                                if (code.isNotBlank()) {
                                                    onEnsureReferralCode()
                                                    shareReferralCode(code)
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("share_referral_button"),
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share referral code", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenReferral,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("how_referral_works_button"),
                        ) {
                            Text("How Referral Discount Works", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Full Payment & Purchase Receipts Section
            item(key = "receipts_header", contentType = "section_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Payment History & Receipts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${orders.size} total",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ApexTheme.colors.mutedText,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All" to 0, "Batches" to 1, "Notes" to 2).forEach { (label, idx) ->
                            val selected = receiptFilter == idx
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.borderStrong,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { receiptFilter = idx }
                                    .testTag("receipt_filter_$idx"),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.background else ApexTheme.colors.slateText,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (filteredOrders.isEmpty()) {
                item(key = "receipts_empty", contentType = "empty") {
                    EmptyStateCard(
                        icon = Icons.Outlined.ReceiptLong,
                        title = "No payment receipts here yet",
                        description = "Every Batch or Note purchase with Razorpay or UPI will save a permanent receipt here.",
                        actionLabel = null,
                        onActionClick = null,
                    )
                }
            } else {
                items(
                    items = filteredOrders,
                    key = { it.id },
                    contentType = { "receipt_card" },
                ) { order ->
                    AnimatedContent(
                        targetState = order,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "receipt_item",
                    ) { rec ->
                        FullReceiptCard(
                            order = rec,
                            onCopyId = { idText ->
                                clipboard.setText(AnnotatedString(idText))
                                onCopyMessage("Copied Payment ID: $idText")
                            },
                            onClick = { selectedReceipt = rec },
                        )
                    }
                }
            }

            // Settings & Legal Group
            item(key = "settings_legal", contentType = "settings") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .clickable(onClick = onToggleTheme)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(12.dp))
                                Text("Dark Theme", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            }
                            Switch(checked = isDarkTheme, onCheckedChange = { onToggleTheme() })
                        }
                        HorizontalDivider(color = ApexTheme.colors.border)
                        ProfileRow(Icons.Outlined.Language, "App Language (${if (resolvedLang == "hi") "हिन्दी" else "English"})") {
                            showEditSheet = true
                        }
                        HorizontalDivider(color = ApexTheme.colors.border)
                        ProfileRow(Icons.Outlined.Policy, "Privacy Policy") { onOpenLegal(LegalTopic.PRIVACY) }
                        HorizontalDivider(color = ApexTheme.colors.border)
                        ProfileRow(Icons.Outlined.Gavel, "Terms & Conditions") { onOpenLegal(LegalTopic.TERMS) }
                        HorizontalDivider(color = ApexTheme.colors.border)
                        ProfileRow(Icons.Outlined.ReceiptLong, "Refund Policy") { onOpenLegal(LegalTopic.REFUND) }
                        HorizontalDivider(color = ApexTheme.colors.border)
                        ProfileRow(Icons.Outlined.Email, "Contact Support") { onOpenLegal(LegalTopic.CONTACT) }
                        HorizontalDivider(color = ApexTheme.colors.border)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = ApexTheme.colors.mutedText, modifier = Modifier.size(20.dp))
                                Text("App Version", style = MaterialTheme.typography.bodyMedium, color = ApexTheme.colors.mutedText)
                            }
                            Text("v1.0 • ${WhiteLabelConfig.SHORT_NAME}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ApexTheme.colors.mutedText)
                        }
                    }
                }
            }

            // Sign Out
            item(key = "sign_out", contentType = "action") {
                OutlinedButton(
                    onClick = { showSignOutDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, ApexTheme.colors.danger.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = ApexTheme.colors.danger)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", color = ApexTheme.colors.danger, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    if (showEditSheet) {
        EditProfileBottomSheet(
            initialName = resolvedName,
            initialPhoneDigits = resolvedPhone.removePrefix("+91").filter { it.isDigit() },
            initialLanguage = resolvedLang,
            onChangeGoal = {
                showEditSheet = false
                onChangeGoal()
            },
            onSave = onUpdateProfile,
            onDismiss = { showEditSheet = false },
        )
    }

    selectedReceipt?.let { receipt ->
        ReceiptDetailBottomSheet(
            order = receipt,
            paymentConfig = paymentConfig,
            onCopyId = { idText ->
                clipboard.setText(AnnotatedString(idText))
                onCopyMessage("Copied: $idText")
            },
            onDismiss = { selectedReceipt = null },
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Sign Out?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Your enrolled batches, purchased notes, and receipts stay safely saved in your Google account.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ApexTheme.colors.danger),
                    modifier = Modifier.testTag("confirm_sign_out_button"),
                ) {
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun IdentityInfoPill(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, ApexTheme.colors.border),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = ApexTheme.colors.mutedText, modifier = Modifier.size(16.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProfileStatCard(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ApexTheme.colors.mutedText,
            )
        }
    }
}

@Composable
private fun FullReceiptCard(
    order: OrderRecord,
    onCopyId: (String) -> Unit,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val (badgeBg, badgeColor, statusLabel, statusIcon) = when (order.status) {
        "APPROVED" -> ReceiptStatusStyle(ApexTheme.colors.successSoft, ApexTheme.colors.success, "Approved", Icons.Rounded.CheckCircle)
        "REJECTED" -> ReceiptStatusStyle(ApexTheme.colors.dangerSoft, ApexTheme.colors.danger, "Rejected", Icons.Rounded.Cancel)
        "PAYMENT_PENDING" -> ReceiptStatusStyle(ApexTheme.colors.primarySoft, MaterialTheme.colorScheme.primary, "Awaiting Payment", Icons.Rounded.HourglassTop)
        else -> ReceiptStatusStyle(ApexTheme.colors.warningSoft, ApexTheme.colors.warning, "Pending Verify", Icons.Rounded.HourglassTop)
    }
    val dateLabel = remember(order.createdAt) {
        val ms = order.createdAt?.toDate()?.time
        if (ms != null) SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(ms))
        else "Recent order"
    }
    val methodLabel = if (order.paymentMethod.equals("RAZORPAY", ignoreCase = true)) "Razorpay" else "UPI Manual"
    val refId = order.razorpayPaymentId?.takeIf { it.isNotBlank() } ?: order.utrNumber

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleModifier(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .testTag("profile_receipt_card_${order.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = if (order.itemType == "NOTE") "NOTE" else "BATCH",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ApexTheme.colors.slateText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = methodLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexTheme.colors.mutedText,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(statusIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(12.dp))
                        Text(statusLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = badgeColor)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = order.itemTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Text(
                    text = formatInr(order.finalAmountInr),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (order.discountInr > 0L || !order.couponCode.isNullOrBlank()) {
                Text(
                    text = buildString {
                        if (order.discountInr > 0L) append("Saved ${formatInr(order.discountInr)}")
                        if (!order.couponCode.isNullOrBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append("Code: ${order.couponCode}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ApexTheme.colors.success,
                )
            }

            HorizontalDivider(color = ApexTheme.colors.border)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexTheme.colors.mutedText,
                )
                if (refId.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onCopyId(refId) },
                    ) {
                        Text(
                            text = if (order.paymentMethod.equals("RAZORPAY", true)) "ID: ${refId.take(14)}" else "UTR: ${refId.take(14)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy payment reference",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

private data class ReceiptStatusStyle(
    val bg: Color,
    val ink: Color,
    val label: String,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileBottomSheet(
    initialName: String,
    initialPhoneDigits: String,
    initialLanguage: String,
    onChangeGoal: () -> Unit,
    onSave: suspend (name: String, phoneDigits: String, language: String) -> Result<Unit>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhoneDigits) }
    var language by remember { mutableStateOf(initialLanguage) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Edit Profile Details",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMsg = null
                },
                label = { Text("Full Name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("edit_name_input"),
            )

            OutlinedTextField(
                value = phone,
                onValueChange = {
                    phone = it.filter { ch -> ch.isDigit() }.take(10)
                    errorMsg = null
                },
                label = { Text("Mobile Number (+91, optional)") },
                placeholder = { Text("10-digit WhatsApp / mobile number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("edit_phone_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Preferred Language",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("en" to "English", "hi" to "हिन्दी").forEach { (code, label) ->
                        val selected = language == code
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else ApexTheme.colors.borderStrong,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { language = code }
                                .testTag("edit_lang_$code"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onChangeGoal,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.TrackChanges, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Change Exam / Class Goal", fontWeight = FontWeight.Bold)
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = ApexTheme.colors.danger,
                )
            }

            Button(
                enabled = !isSaving,
                onClick = {
                    isSaving = true
                    errorMsg = null
                    scope.launch {
                        onSave(name, phone, language)
                            .onSuccess { onDismiss() }
                            .onFailure { err -> errorMsg = err.message ?: "Could not save profile." }
                        isSaving = false
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("save_profile_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (isSaving) "Saving..." else "Save Changes", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReceiptDetailBottomSheet(
    order: OrderRecord,
    paymentConfig: PaymentConfig,
    onCopyId: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateLabel = remember(order.createdAt) {
        val ms = order.createdAt?.toDate()?.time
        if (ms != null) SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(ms))
        else "Recent order"
    }
    val refId = order.razorpayPaymentId?.takeIf { it.isNotBlank() } ?: order.utrNumber

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Payment Receipt", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(order.itemTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            HorizontalDivider(color = ApexTheme.colors.border)
            ReceiptLine("Order Type", if (order.itemType == "NOTE") "Study Notes" else "Batch Course")
            ReceiptLine("Order Status", order.status.replace('_', ' '))
            ReceiptLine("Date & Time", dateLabel)
            ReceiptLine("Payment Method", if (order.paymentMethod.equals("RAZORPAY", true)) "Razorpay Checkout" else "Manual UPI")
            if (order.orderCode.isNotBlank()) ReceiptLine("Order Code", order.orderCode)
            if (refId.isNotBlank()) ReceiptLine("Reference / Payment ID", refId)
            HorizontalDivider(color = ApexTheme.colors.border)
            ReceiptLine("MRP", formatInr(order.mrpInr))
            ReceiptLine("Sale Price", formatInr(order.salePriceInr))
            if (order.discountInr > 0L) {
                ReceiptLine(
                    "Discount${order.couponCode?.let { " ($it)" }.orEmpty()}",
                    "-${formatInr(order.discountInr)}",
                    valueColor = ApexTheme.colors.success,
                )
            }
            ReceiptLine("Total Paid", formatInr(order.finalAmountInr), bold = true)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (refId.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onCopyId(refId) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy ID", fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = {
                        val waDigits = paymentConfig.whatsappNumber.filter { it.isDigit() }
                        val msg = Uri.encode("Hi ${WhiteLabelConfig.INSTITUTE_NAME}, I need help with Order ${order.orderCode.ifBlank { order.id }} (${order.itemTitle}), Ref: $refId.")
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waDigits?text=$msg")))
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ApexTheme.colors.success),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    WhatsAppBrandIcon(modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Support", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ReceiptLine(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ApexTheme.colors.mutedText,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
            color = valueColor,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ProfileRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ApexTheme.colors.mutedText)
    }
}
