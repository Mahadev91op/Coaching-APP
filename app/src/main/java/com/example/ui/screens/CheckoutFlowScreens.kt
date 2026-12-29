package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CouponItem
import com.example.data.OrderDraft
import com.example.data.PaymentServerStatus
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.batchBannerDrawable
import com.example.ui.theme.ApexTheme
import kotlinx.coroutines.launch

@Composable
fun OrderSummaryScreen(
    draft: OrderDraft,
    isRazorpayEnabled: Boolean = false,
    isRazorpayReady: Boolean = false,
    hasKeyId: Boolean = false,
    resolvedBackendHost: String = "",
    isStartingRazorpay: Boolean = false,
    isWakingServer: Boolean = false,
    serverStatus: PaymentServerStatus = PaymentServerStatus.CHECKING,
    isDemoEnabled: Boolean = false,
    isDemoPaying: Boolean = false,
    onDemoPay: () -> Unit = {},
    onRetryServerCheck: () -> Unit = {},
    onBack: () -> Unit,
    onOpenCoupons: () -> Unit,
    onRemoveCoupon: () -> Unit,
    onOpenTerms: () -> Unit = {},
    onProceedToBuy: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var summaryExpanded by remember { mutableStateOf(true) }
    var acceptedTerms by remember { mutableStateOf(true) }
    val bannerRes = remember(draft.batch.bannerKey, draft.batch.board, draft.batch.classTag) {
        batchBannerDrawable(draft.batch.bannerKey, draft.batch.board, draft.batch.classTag)
    }

    Scaffold(
        containerColor = ApexTheme.colors.tint,
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("order_summary_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = "Order Summary",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                HorizontalDivider(color = ApexTheme.colors.border)
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, ApexTheme.colors.border),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "₹${draft.finalAmountInr}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val totalSavings = draft.itemDiscountInr + draft.couponDiscountInr
                        if (totalSavings > 0L) {
                            Text(
                                text = "You save ₹$totalSavings",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexTheme.colors.success,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    val canPay = if (isRazorpayEnabled) {
                        acceptedTerms && !isStartingRazorpay && !isDemoPaying && isRazorpayReady
                    } else {
                        acceptedTerms && !isDemoPaying
                    }
                    Button(
                        onClick = onProceedToBuy,
                        enabled = canPay,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("order_summary_proceed_button"),
                    ) {
                        if (isRazorpayEnabled && (isStartingRazorpay || isWakingServer)) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isWakingServer) "WAKING SERVER..." else "OPENING...",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        } else {
                            Text(
                                text = when {
                                    !isRazorpayEnabled -> "PAY WITH UPI"
                                    isRazorpayReady -> "PAY WITH RAZORPAY"
                                    else -> "SETUP REQUIRED"
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Selected Batch Card with Bundled Banner
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncDrawableImage(
                            drawableRes = bannerRes,
                            contentDescription = draft.batch.title,
                            modifier = Modifier
                                .size(width = 96.dp, height = 64.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = ApexTheme.colors.primarySoft,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = "${draft.batch.classTag} • ${draft.batch.medium}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = draft.batch.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "₹${draft.batch.salePriceInr}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (draft.batch.mrpInr > draft.batch.salePriceInr) {
                                    Text(
                                        text = "₹${draft.batch.mrpInr}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ApexTheme.colors.mutedText,
                                        textDecoration = TextDecoration.LineThrough,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Apply Code / Coupon Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                    border = BorderStroke(
                        1.dp,
                        if (draft.appliedCouponCode != null) ApexTheme.colors.success
                        else ApexTheme.colors.borderStrong,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenCoupons)
                        .testTag("order_summary_coupon_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (draft.appliedCouponCode != null) ApexTheme.colors.successSoft
                                    else ApexTheme.colors.amber.background,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (draft.appliedCouponCode != null) Icons.Outlined.CheckCircle else Icons.Rounded.LocalOffer,
                                contentDescription = null,
                                tint = if (draft.appliedCouponCode != null) ApexTheme.colors.success else ApexTheme.colors.amber.foreground,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = draft.appliedCouponCode?.let { "$it applied!" } ?: "Apply Code / Coupon",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (draft.appliedCouponCode != null) ApexTheme.colors.success else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (draft.couponDiscountInr > 0L) "You saved ₹${draft.couponDiscountInr} extra"
                                else "Try DEVSAM50, BOARD10 or a friend's referral",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.mutedText,
                            )
                        }
                        if (draft.appliedCouponCode != null) {
                            IconButton(
                                onClick = onRemoveCoupon,
                                modifier = Modifier.testTag("remove_coupon_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remove coupon",
                                    tint = ApexTheme.colors.mutedText,
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "View coupons",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            // Expandable Payment Summary
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { summaryExpanded = !summaryExpanded },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Payment Summary",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(
                                imageVector = if (summaryExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = "Toggle payment summary",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        AnimatedVisibility(visible = summaryExpanded) {
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                SummaryPriceRow("Price (1 item)", "₹${draft.batch.mrpInr}", false)
                                SummaryPriceRow("Item Discount", "-₹${draft.itemDiscountInr}", true)
                                SummaryPriceRow("Platform / Delivery Fee", "₹0", true)
                                if (draft.couponDiscountInr > 0L) {
                                    SummaryPriceRow(
                                        "Coupon (${draft.appliedCouponCode})",
                                        "-₹${draft.couponDiscountInr}",
                                        true,
                                    )
                                }
                                HorizontalDivider(
                                    color = ApexTheme.colors.border,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Total Payable",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "₹${draft.finalAmountInr}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Terms & Conditions Acceptance Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (acceptedTerms) ApexTheme.colors.borderStrong else ApexTheme.colors.danger,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = acceptedTerms,
                            onCheckedChange = { acceptedTerms = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("order_summary_terms_checkbox"),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "I agree to the",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApexTheme.colors.slateText,
                                )
                                Text(
                                    text = "Terms & Conditions",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = TextDecoration.Underline,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clickable(onClick = onOpenTerms)
                                        .testTag("order_summary_terms_link"),
                                )
                            }
                            Text(
                                text = draft.batch.termsSummary.ifBlank {
                                    if (isRazorpayEnabled) {
                                        "Razorpay payments are server-verified and unlock instantly for your Google account."
                                    } else {
                                        "UPI orders are verified by our admin and unlocked for your Google account."
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexTheme.colors.mutedText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Accepted Methods Card (Manual UPI active; Razorpay kept ready behind flag)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isRazorpayEnabled) "Pay Securely via Razorpay" else "Pay via UPI (Admin Verified)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Surface(
                                color = if (isRazorpayEnabled) ApexTheme.colors.primarySoft else ApexTheme.colors.successSoft,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = if (isRazorpayEnabled) "INSTANT UNLOCK" else "₹0 FEE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isRazorpayEnabled) MaterialTheme.colorScheme.primary else ApexTheme.colors.success,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            if (isRazorpayEnabled) {
                                PaymentMethodChip(Icons.Outlined.QrCode2, "UPI")
                                PaymentMethodChip(Icons.Outlined.CreditCard, "Cards")
                                PaymentMethodChip(Icons.Outlined.AccountBalance, "NetBank")
                                PaymentMethodChip(Icons.Outlined.AccountBalanceWallet, "Wallets")
                            } else {
                                PaymentMethodChip(Icons.Outlined.QrCode2, "UPI QR")
                                PaymentMethodChip(Icons.Outlined.AccountBalanceWallet, "PhonePe")
                                PaymentMethodChip(Icons.Outlined.AccountBalance, "GPay")
                                PaymentMethodChip(Icons.Outlined.CreditCard, "Paytm")
                            }
                        }
                        if (isRazorpayEnabled && isRazorpayReady && serverStatus == PaymentServerStatus.CHECKING) {
                            Text(
                                text = "Connecting to payment server...",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexTheme.colors.mutedText,
                            )
                        }
                    }
                }
            }

            // Temporary Demo Pay Button for Instant Testing
            if (isDemoEnabled) {
                item {
                    Surface(
                        color = ApexTheme.colors.amber.background,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.amber.foreground.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Temporary Demo Test Mode",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ApexTheme.colors.amber.foreground,
                            )
                            Text(
                                text = "Tap below to accept payment immediately and test this ${if (draft.itemType == "NOTE") "note" else "batch"} inside Classroom.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.slateText,
                            )
                            Button(
                                onClick = onDemoPay,
                                enabled = !isDemoPaying,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ApexTheme.colors.success,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("order_summary_demo_pay_button"),
                            ) {
                                if (isDemoPaying) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("ACCEPTING DEMO...")
                                } else {
                                    Text(
                                        text = "DEMO PAY (INSTANT UNLOCK)",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isRazorpayEnabled && isRazorpayReady && (
                    serverStatus == PaymentServerStatus.OFFLINE ||
                    serverStatus == PaymentServerStatus.OUTDATED_SERVER ||
                    serverStatus == PaymentServerStatus.KEYS_MISSING
                )
            ) {
                val (statusTitle, statusDesc) = when (serverStatus) {
                    PaymentServerStatus.OUTDATED_SERVER -> "Backend Redeploy Required" to
                        "Render is live but missing /health. Push updated razorpay-backend-example and redeploy."
                    PaymentServerStatus.KEYS_MISSING -> "Server Razorpay Keys Missing" to
                        "Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in Render Environment Variables."
                    else -> "Payment Server Waking Up" to
                        "Server did not respond yet. Retry before paying."
                }
                item {
                    Surface(
                        color = ApexTheme.colors.amber.background,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.amber.foreground.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("razorpay_server_offline_notice"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = ApexTheme.colors.amber.foreground,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = statusTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ApexTheme.colors.amber.foreground,
                                )
                                Text(
                                    text = statusDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApexTheme.colors.slateText,
                                )
                            }
                            TextButton(
                                onClick = onRetryServerCheck,
                                modifier = Modifier.testTag("razorpay_retry_server_button"),
                            ) {
                                Text(
                                    text = "Retry",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            if (isRazorpayEnabled && !isRazorpayReady) {
                item {
                    Surface(
                        color = ApexTheme.colors.amber.background,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.amber.foreground.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("razorpay_setup_notice"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = ApexTheme.colors.amber.foreground,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Razorpay Key ID Required",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ApexTheme.colors.amber.foreground,
                                )
                                Text(
                                    text = if (!hasKeyId && resolvedBackendHost.isNotBlank()) {
                                        "Backend connected to $resolvedBackendHost. Add your public RAZORPAY_KEY_ID in AI Studio Secrets (or payment_config/main) to enable live checkout. Secret key stays strictly on the server."
                                    } else {
                                        "Add RAZORPAY_KEY_ID and PAYMENT_BACKEND_URL in AI Studio Secrets to enable live checkout. Secret key stays strictly on the server."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApexTheme.colors.slateText,
                                )
                            }
                        }
                    }
                }
            }

            // Trust Strip
            item {
                Surface(
                    color = ApexTheme.colors.mint.background.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ApexTheme.colors.success.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        if (isRazorpayEnabled) {
                            TrustItem(Icons.Outlined.Lock, "256-bit Secured")
                            TrustItem(Icons.Outlined.VerifiedUser, "Razorpay Verified")
                            TrustItem(Icons.Outlined.School, "Instant Unlock")
                        } else {
                            TrustItem(Icons.Outlined.Lock, "Zero-Fee UPI")
                            TrustItem(Icons.Outlined.VerifiedUser, "Admin Verified")
                            TrustItem(Icons.Outlined.School, "Order Tracking")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryPriceRow(label: String, value: String, isGreen: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = ApexTheme.colors.slateText,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = if (isGreen) ApexTheme.colors.success else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun TrustItem(icon: ImageVector, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = ApexTheme.colors.success, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = ApexTheme.colors.mint.foreground, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PaymentMethodChip(icon: ImageVector, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ApexTheme.colors.tint)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = ApexTheme.colors.slateText,
        )
    }
}

@Composable
fun ApplyCouponScreen(
    salePriceInr: Long,
    coupons: List<CouponItem>,
    onValidateCode: suspend (String) -> Result<Pair<String, Long>>,
    onApplyResult: (String, Long) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var codeInput by remember { mutableStateOf("") }
    var isValidating by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun tryApply(code: String) {
        if (code.isBlank()) {
            errorMsg = "Please enter a coupon or referral code."
            return
        }
        errorMsg = null
        isValidating = true
        scope.launch {
            onValidateCode(code)
                .onSuccess { (appliedCode, discount) ->
                    isValidating = false
                    onApplyResult(appliedCode, discount)
                }
                .onFailure { err ->
                    isValidating = false
                    errorMsg = err.message ?: "Coupon could not be applied."
                }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("apply_coupon_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text("Apply Coupon", style = MaterialTheme.typography.titleLarge)
                }
                HorizontalDivider(color = ApexTheme.colors.border)
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(
                    color = ApexTheme.colors.primarySoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Your cart total", style = MaterialTheme.typography.bodyMedium, color = ApexTheme.colors.slateText)
                        Text("₹$salePriceInr", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = {
                                codeInput = it.uppercase()
                                errorMsg = null
                            },
                            singleLine = true,
                            placeholder = { Text("Enter Coupon Code") },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = ApexTheme.colors.borderStrong,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("coupon_code_input"),
                        )
                        Button(
                            onClick = { tryApply(codeInput) },
                            enabled = !isValidating,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("coupon_apply_button"),
                        ) {
                            if (isValidating) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("Apply", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    errorMsg?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = ApexTheme.colors.danger,
                        )
                    }
                }
            }

            if (coupons.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SearchOff,
                            contentDescription = null,
                            tint = ApexTheme.colors.mutedText,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("No Coupons Available", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Enter a friend's referral code above for an instant discount.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ApexTheme.colors.mutedText,
                        )
                    }
                }
            } else {
                item {
                    Text(
                        text = "Available Offers",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                items(coupons, key = { it.code }) { coupon ->
                    val savings = coupon.discountFor(salePriceInr)
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ApexTheme.colors.successSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = ApexTheme.colors.success)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(coupon.code, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(coupon.description, style = MaterialTheme.typography.bodySmall, color = ApexTheme.colors.slateText)
                                if (savings > 0L) {
                                    Text(
                                        "Save ₹$savings on this batch",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ApexTheme.colors.success,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            TextButton(
                                onClick = { tryApply(coupon.code) },
                                enabled = savings > 0L && !isValidating,
                                modifier = Modifier.testTag("coupon_tap_${coupon.code}"),
                            ) {
                                Text(
                                    text = "APPLY",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (savings > 0L) MaterialTheme.colorScheme.primary else ApexTheme.colors.mutedText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
