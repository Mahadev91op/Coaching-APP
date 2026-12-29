package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.config.WhiteLabelConfig
import com.example.data.LegalTopic
import com.example.data.ReferralConfig
import com.example.ui.theme.ApexTheme

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferralSheet(
    referralCode: String,
    referralConfig: ReferralConfig = ReferralConfig(),
    onCopyMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CardGiftcard, null, tint = ApexTheme.colors.success)
                Spacer(Modifier.width(8.dp))
                Text(referralConfig.resolvedHeadline, style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                text = referralConfig.resolvedDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = ApexTheme.colors.mutedText,
            )
            if (referralConfig.rewardNote.isNotBlank()) {
                Text(
                    text = referralConfig.rewardNote,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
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
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Your Code", style = MaterialTheme.typography.labelSmall, color = ApexTheme.colors.mutedText)
                        Text(
                            text = referralCode.ifBlank { "Generating..." },
                            style = MaterialTheme.typography.titleLarge,
                            color = if (referralConfig.isEnabled) ApexTheme.colors.success else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Button(
                        enabled = referralCode.isNotBlank(),
                        onClick = {
                            clipboard.setText(AnnotatedString(referralCode))
                            onCopyMessage("Copied code: $referralCode")
                        },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                }
            }
            Text(
                text = buildString {
                    append("Discounts and limits are controlled live by the academy admin.")
                    if (referralConfig.promoCode.isNotBlank() && referralConfig.isEnabled) {
                        append(" Active promo code: ${referralConfig.promoCode}.")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = ApexTheme.colors.mutedText,
            )
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Done")
            }
        }
    }
}

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalModalSheet(
    topic: LegalTopic,
    onCopyMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val paragraphs = when (topic) {
        LegalTopic.PRIVACY -> listOf(
            "We collect only your Google Sign-In display name, email address, optional phone number, and study progress so your enrolled batches, purchased notes, and receipts sync securely across devices.",
            "Payments are processed exclusively via Razorpay's encrypted gateway. We never store your card details, CVV, or banking passwords on our servers.",
            "You may request deletion of your student account and order records anytime by emailing ${WhiteLabelConfig.SUPPORT_EMAIL}.",
        )
        LegalTopic.TERMS -> listOf(
            "All course videos, Daily Practice Problems (DPPs), tests, and standalone PDF/image notes are licensed strictly for individual student study.",
            "Redistributing paid notes or sharing paid batch account access publicly may result in immediate account suspension.",
            "All paid orders are verified securely through Razorpay before unlocking classroom access automatically.",
        )
        LegalTopic.REFUND -> listOf(
            "Because batches include free demo lectures, digital purchases are generally non-refundable once unlocked.",
            "If money is debited via Razorpay and a batch or note does not unlock immediately, our verification webhook auto-unlocks it or you can share your Razorpay Payment ID with support for a full refund within 5–7 working days.",
            "Referral discounts cannot be combined with other promotional coupons on the same order.",
        )
        LegalTopic.CONTACT -> listOf(
            "Email: ${WhiteLabelConfig.SUPPORT_EMAIL}",
            "WhatsApp Support: ${WhiteLabelConfig.SUPPORT_WHATSAPP}",
            "Support Hours: ${WhiteLabelConfig.SUPPORT_HOURS}",
            "Website: ${WhiteLabelConfig.WEBSITE_URL}",
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = topic.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            paragraphs.forEach { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (topic == LegalTopic.CONTACT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(WhiteLabelConfig.SUPPORT_EMAIL))
                            onCopyMessage("Support email copied")
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text("Copy Email")
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(WhiteLabelConfig.SUPPORT_WHATSAPP))
                            onCopyMessage("WhatsApp number copied")
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text("Copy WhatsApp")
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Close")
            }
        }
    }
}
