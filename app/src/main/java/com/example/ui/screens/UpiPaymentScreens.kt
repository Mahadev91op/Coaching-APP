package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.InstalledUpiApp
import com.example.data.OrderDraft
import com.example.data.PaymentConfig
import com.example.data.SubmittedOrderReceipt
import com.example.ui.components.buildUpiPaymentUri
import com.example.ui.components.generateQrBitmap
import com.example.ui.theme.ApexTheme
import com.example.ui.theme.UpiAmazonDark
import com.example.ui.theme.UpiBhimOrange
import com.example.ui.theme.UpiCredBlack
import com.example.ui.theme.UpiGPayBlue
import com.example.ui.theme.UpiNaviEmerald
import com.example.ui.theme.UpiPaytmNavy
import com.example.ui.theme.UpiPhonePeColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
private fun upiBrandColor(appId: String): Color = when (appId.lowercase()) {
    "phonepe" -> UpiPhonePeColor
    "gpay" -> UpiGPayBlue
    "paytm" -> UpiPaytmNavy
    "bhim" -> UpiBhimOrange
    "amazon" -> UpiAmazonDark
    "cred" -> UpiCredBlack
    "navi" -> UpiNaviEmerald
    else -> MaterialTheme.colorScheme.primary
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayWithUpiBottomSheet(
    draft: OrderDraft,
    installedApps: List<InstalledUpiApp>,
    onSelectInstalledApp: (InstalledUpiApp) -> Unit,
    onSelectQr: () -> Unit,
    onViewOtherOptions: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val installedOnly = remember(installedApps) { installedApps.filter { it.isInstalled } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pay with UPI",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "₹${draft.finalAmountInr} • Admin verifies UTR before unlock",
                        style = MaterialTheme.typography.bodySmall,
                        color = ApexTheme.colors.mutedText,
                    )
                }
                Surface(
                    color = ApexTheme.colors.successSoft,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "₹0 Fee",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ApexTheme.colors.success,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (installedOnly.isNotEmpty()) {
                Text(
                    text = "Installed UPI Apps",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ApexTheme.colors.slateText,
                )
                installedOnly.forEach { app ->
                    UpiAppRowCard(
                        app = app,
                        onClick = { onSelectInstalledApp(app) },
                    )
                }
            }

            // Dynamic QR Option
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSelectQr)
                    .testTag("upi_sheet_qr_option"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ApexTheme.colors.primarySoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = "Scan UPI QR",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Scan Dynamic UPI QR",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Scan from any phone & enter 12-digit UTR",
                            style = MaterialTheme.typography.bodySmall,
                            color = ApexTheme.colors.mutedText,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            TextButton(
                onClick = onViewOtherOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("upi_sheet_other_options"),
            ) {
                Text(
                    text = "View All UPI Options",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun PaymentMethodsScreen(
    draft: OrderDraft,
    paymentConfig: PaymentConfig,
    installedApps: List<InstalledUpiApp>,
    onBack: () -> Unit,
    onOpenQr: () -> Unit,
    onLaunchInstalledApp: (InstalledUpiApp) -> Unit,
    onOpenTerms: () -> Unit,
) {
    BackHandler(onBack = onBack)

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("payment_methods_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Payment Options",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Pay ₹${draft.finalAmountInr} to ${paymentConfig.merchantName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexTheme.colors.mutedText,
                        )
                    }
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenQr)
                        .testTag("payment_methods_qr_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ApexTheme.colors.primarySoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.QrCode2,
                                contentDescription = "Dynamic QR",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dynamic UPI QR Code",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Recommended • Auto-filled ₹${draft.finalAmountInr} amount",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.success,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Pay via UPI App",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(installedApps, key = { it.id }) { app ->
                UpiAppRowCard(
                    app = app,
                    onClick = { onLaunchInstalledApp(app) },
                )
            }

            item {
                Surface(
                    color = ApexTheme.colors.mint.background.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ApexTheme.colors.success.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = ApexTheme.colors.success,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Manual UTR Verification",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ApexTheme.colors.mint.foreground,
                            )
                            Text(
                                text = "After paying, submit your 12-digit UTR number. Our admin verifies and unlocks your batch/note.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.slateText,
                            )
                        }
                    }
                }
            }

            item {
                TextButton(
                    onClick = onOpenTerms,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("payment_methods_terms"),
                ) {
                    Text(
                        text = "View Payment Terms & Refund Policy",
                        style = MaterialTheme.typography.labelMedium,
                        color = ApexTheme.colors.mutedText,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpiAppRowCard(
    app: InstalledUpiApp,
    onClick: () -> Unit,
) {
    val badgeColor = upiBrandColor(app.id)
    Surface(
        color = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("upi_app_${app.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = app.label.take(2).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (app.isInstalled) "Installed • Tap to pay" else "Opens QR if not installed",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (app.isInstalled) ApexTheme.colors.success else ApexTheme.colors.mutedText,
                )
            }
            Icon(
                imageVector = Icons.Outlined.OpenInNew,
                contentDescription = "Open ${app.label}",
                tint = ApexTheme.colors.mutedText,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun DynamicUpiQrScreen(
    draft: OrderDraft,
    paymentConfig: PaymentConfig,
    onSubmitUtr: suspend (String) -> Result<SubmittedOrderReceipt>,
    onCopyMessage: (String) -> Unit,
    onDoneToClasses: () -> Unit,
    onBack: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var remainingSeconds by remember(paymentConfig.timerSeconds) {
        mutableIntStateOf(paymentConfig.timerSeconds.coerceIn(120, 1800))
    }
    var utrInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var receipt by remember { mutableStateOf<SubmittedOrderReceipt?>(null) }

    val upiUri = remember(paymentConfig.upiId, paymentConfig.merchantName, draft.finalAmountInr, draft.orderCode) {
        buildUpiPaymentUri(
            upiId = paymentConfig.upiId,
            merchantName = paymentConfig.merchantName,
            amountInr = draft.finalAmountInr,
            orderCode = draft.orderCode,
            note = draft.batch.classTag,
        )
    }
    val qrBitmap = remember(upiUri) { generateQrBitmap(upiUri, sizePx = 560) }

    LaunchedEffect(Unit) {
        while (remainingSeconds > 0 && receipt == null) {
            delay(1000L)
            remainingSeconds--
        }
    }

    val timerText = remember(remainingSeconds) {
        val m = remainingSeconds / 60
        val s = remainingSeconds % 60
        "%02d:%02d".format(m, s)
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("dynamic_qr_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = if (receipt != null) "Order Submitted" else "Scan & Pay UPI QR",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                HorizontalDivider(color = ApexTheme.colors.border)
            }
        },
    ) { innerPadding ->
        val doneReceipt = receipt
        if (doneReceipt != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(ApexTheme.colors.amber.background),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Order submitted",
                        tint = ApexTheme.colors.amber.foreground,
                        modifier = Modifier.size(46.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Submitted for Verification",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Your UTR has been saved. Once our admin approves it, your ${if (draft.itemType == "NOTE") "note" else "batch"} unlocks automatically in Classroom.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApexTheme.colors.slateText,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QrDetailRow("Item", doneReceipt.batchTitle)
                        QrDetailRow("Amount", "₹${doneReceipt.finalAmountInr}")
                        QrDetailRow("Order Code", doneReceipt.orderCode)
                        QrDetailRow("UTR Number", doneReceipt.utrNumber)
                        QrDetailRow("Status", "PENDING APPROVAL")
                    }
                }
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onDoneToClasses,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("qr_done_to_classes"),
                ) {
                    Text(
                        text = "View Orders in Classroom",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Pay ₹${draft.finalAmountInr}",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Surface(
                                    color = ApexTheme.colors.amber.background,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AccessTime,
                                            contentDescription = null,
                                            tint = ApexTheme.colors.amber.foreground,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = timerText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ApexTheme.colors.amber.foreground,
                                        )
                                    }
                                }
                            }

                            Text(
                                text = draft.batch.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.slateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Box(
                                modifier = Modifier
                                    .size(220.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (qrBitmap != null) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "Scannable UPI QR Code",
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCode2,
                                        contentDescription = "UPI QR unavailable",
                                        tint = ApexTheme.colors.mutedText,
                                        modifier = Modifier.size(96.dp),
                                    )
                                }
                            }

                            Surface(
                                color = ApexTheme.colors.tint,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ApexTheme.colors.border),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "UPI ID",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ApexTheme.colors.mutedText,
                                        )
                                        Text(
                                            text = paymentConfig.upiId,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(paymentConfig.upiId))
                                            onCopyMessage("UPI ID copied")
                                        },
                                        modifier = Modifier.testTag("qr_copy_upi_id"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Copy UPI ID",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Enter UTR / Reference Number",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "After completing the payment in PhonePe, GPay, Paytm or BHIM, enter the 12-digit UTR number from your receipt.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.mutedText,
                            )
                            OutlinedTextField(
                                value = utrInput,
                                onValueChange = {
                                    utrInput = it.filter { ch -> ch.isLetterOrDigit() }.take(24)
                                    errorMsg = null
                                },
                                singleLine = true,
                                placeholder = { Text("e.g. 432198765432") },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = ApexTheme.colors.borderStrong,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("qr_utr_input"),
                            )
                            errorMsg?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApexTheme.colors.danger,
                                )
                            }
                            Button(
                                onClick = {
                                    val cleanUtr = utrInput.trim().uppercase()
                                    if (cleanUtr.length < 6) {
                                        errorMsg = "Enter a valid UTR / Transaction ID (minimum 6 characters)."
                                        return@Button
                                    }
                                    isSubmitting = true
                                    errorMsg = null
                                    scope.launch {
                                        onSubmitUtr(cleanUtr)
                                            .onSuccess { receipt = it }
                                            .onFailure { err ->
                                                errorMsg = err.message ?: "Could not submit order. Please try again."
                                            }
                                        isSubmitting = false
                                    }
                                },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("qr_submit_utr_button"),
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("SUBMITTING...")
                                } else {
                                    Text(
                                        text = "SUBMIT UTR FOR VERIFICATION",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenTerms,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("qr_terms_button"),
                            ) {
                                Text(
                                    text = "Need Help? Payment Terms",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ApexTheme.colors.slateText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QrDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ApexTheme.colors.mutedText)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
