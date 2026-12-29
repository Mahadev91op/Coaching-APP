package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ApexTheme

@Composable
fun PaymentSuccessScreen(
    itemType: String,
    itemTitle: String,
    paymentId: String,
    amountInr: Long,
    isDemo: Boolean = false,
    onOpenContent: () -> Unit,
    onViewReceipts: () -> Unit,
    onCopiedPaymentId: () -> Unit = {},
) {
    BackHandler(onBack = onOpenContent)

    val isNote = itemType.equals("NOTE", ignoreCase = true)
    val clipboard = LocalClipboardManager.current
    var revealBadge by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        revealBadge = true
    }

    val badgeScale by animateFloatAsState(
        targetValue = if (revealBadge) 1f else 0.65f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "payment_success_badge_scale",
    )

    Scaffold(
        containerColor = ApexTheme.colors.tint,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .scale(badgeScale)
                        .clip(CircleShape)
                        .background(ApexTheme.colors.successSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(ApexTheme.colors.success.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Payment successful",
                            tint = ApexTheme.colors.success,
                            modifier = Modifier.size(48.dp),
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Surface(
                    color = if (isDemo) ApexTheme.colors.amber.background else ApexTheme.colors.successSoft,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isDemo) ApexTheme.colors.amber.foreground.copy(alpha = 0.25f)
                        else ApexTheme.colors.success.copy(alpha = 0.25f),
                    ),
                ) {
                    Text(
                        text = when {
                            isDemo && isNote -> "DEMO NOTE UNLOCKED"
                            isDemo -> "DEMO BATCH UNLOCKED"
                            isNote -> "NOTE UNLOCKED"
                            else -> "BATCH UNLOCKED"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDemo) ApexTheme.colors.amber.foreground else ApexTheme.colors.success,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = if (isDemo) "Demo Payment Accepted!" else "Payment Successful!",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = when {
                        isDemo && isNote -> "Test unlock complete — your note is ready to read right now."
                        isDemo -> "Test unlock complete — your batch is unlocked inside My Classroom."
                        isNote -> "Your PDF note is verified and ready to read right now."
                        else -> "Your batch is verified and unlocked inside My Classroom."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApexTheme.colors.slateText,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(24.dp))

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isNote) "Purchased Note" else "Enrolled Batch",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexTheme.colors.mutedText,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = itemTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Amount Paid",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexTheme.colors.mutedText,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "₹$amountInr",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ApexTheme.colors.success,
                                )
                            }
                        }

                        HorizontalDivider(color = ApexTheme.colors.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isDemo) "Demo Reference ID" else "Razorpay Payment ID",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexTheme.colors.mutedText,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = paymentId.ifBlank { if (isDemo) "DEMO-UNLOCK" else "Verified via Razorpay" },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (paymentId.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(paymentId))
                                        onCopiedPaymentId()
                                    },
                                    modifier = Modifier.testTag("payment_success_copy_id"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = if (isDemo) "Copy Demo Reference ID" else "Copy Razorpay Payment ID",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        Surface(
                            color = ApexTheme.colors.mint.background.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ApexTheme.colors.success.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VerifiedUser,
                                    contentDescription = null,
                                    tint = ApexTheme.colors.success,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (isDemo) {
                                        "Demo mode enrollment saved to your account for testing"
                                    } else {
                                        "Server-verified & saved permanently to your account"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ApexTheme.colors.mint.foreground,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = onOpenContent,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("payment_success_open_content"),
                ) {
                    Text(
                        text = if (isNote) "Open Note Now" else "Enter Classroom",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onViewReceipts,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("payment_success_view_receipt"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "View Receipt in Profile",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
