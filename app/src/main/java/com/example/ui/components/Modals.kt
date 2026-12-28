package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CatalogItem
import com.example.data.InvoiceRecord
import com.example.data.PaymentMethod
import com.example.data.PaymentSplit
import com.example.data.PrinterConfig
import com.example.data.PrinterConnectionType
import com.example.data.StoreProfile
import com.example.domain.BillingCalculator
import com.example.ui.theme.Emerald
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ReceiptInk
import com.example.ui.theme.ReceiptPaper
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModifierPickerDialog(
    item: CatalogItem,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val selected = remember(item.id) { mutableStateListOf<String>() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VegIndicator(item.isVeg)
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                        }
                        Text(
                            text = "${BillingCalculator.formatInr(item.price)} · Optional kitchen notes",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate500
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close modifiers")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item.modifiers.forEach { mod ->
                        val isSelected = selected.contains(mod)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) selected.remove(mod) else selected.add(mod)
                            },
                            label = {
                                Text(
                                    text = mod,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("modifier_chip_$mod")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onConfirm(emptyList()) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Standard")
                    }
                    Button(
                        onClick = { onConfirm(selected.toList()) },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("add_with_modifiers_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (selected.isEmpty()) "Add Item" else "Add (${selected.size})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentModal(
    grandTotal: Double,
    upiId: String,
    isOnline: Boolean,
    allowSplitPayment: Boolean = true,
    onDismiss: () -> Unit,
    onConfirmPayment: (PaymentMethod, List<PaymentSplit>) -> Unit
) {
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var splitCashInput by remember(grandTotal) {
        mutableStateOf((grandTotal / 2.0).toInt().toString())
    }
    var splitSecondMethod by remember { mutableStateOf(PaymentMethod.UPI) }

    val splitCash = splitCashInput.toDoubleOrNull()?.coerceIn(0.0, grandTotal) ?: 0.0
    val splitSecondAmount = (grandTotal - splitCash).coerceAtLeast(0.0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(20.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Complete Payment",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Text(
                            text = if (isOnline) "Online — will sync immediately" else "Offline — will queue locally",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate500
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close payment")
                    }
                }

                // Payable banner
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Amount Payable",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = BillingCalculator.formatInr(grandTotal, showDecimals = false),
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Payment Method Selection
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentOptionTile(
                        label = "Cash",
                        icon = Icons.Rounded.Payments,
                        selected = selectedMethod == PaymentMethod.CASH,
                        onClick = { selectedMethod = PaymentMethod.CASH }
                    )
                    PaymentOptionTile(
                        label = "Card",
                        icon = Icons.Rounded.CreditCard,
                        selected = selectedMethod == PaymentMethod.CARD,
                        onClick = { selectedMethod = PaymentMethod.CARD }
                    )
                    PaymentOptionTile(
                        label = "UPI",
                        icon = Icons.Rounded.QrCode2,
                        selected = selectedMethod == PaymentMethod.UPI,
                        onClick = { selectedMethod = PaymentMethod.UPI }
                    )
                    PaymentOptionTile(
                        label = "Khata",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        selected = selectedMethod == PaymentMethod.CREDIT,
                        onClick = { selectedMethod = PaymentMethod.CREDIT }
                    )
                    if (allowSplitPayment) {
                        PaymentOptionTile(
                            label = "Split",
                            icon = Icons.AutoMirrored.Rounded.CallSplit,
                            selected = selectedMethod == PaymentMethod.SPLIT,
                            onClick = { selectedMethod = PaymentMethod.SPLIT }
                        )
                    }
                }

                // Method-specific panel
                when (selectedMethod) {
                    PaymentMethod.UPI -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Slate50,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlaceholderQrBox(modifier = Modifier.size(136.dp))
                                Text(
                                    text = "Scan & Pay via any UPI App",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Slate900
                                )
                                Text(
                                    text = upiId,
                                    fontFamily = JetBrainsMono,
                                    fontSize = 12.sp,
                                    color = Slate500
                                )
                            }
                        }
                    }

                    PaymentMethod.SPLIT -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Slate50,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Split Tender",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Slate900
                                )
                                OutlinedTextField(
                                    value = splitCashInput,
                                    onValueChange = { raw ->
                                        splitCashInput = raw.filter { it.isDigit() || it == '.' }.take(8)
                                    },
                                    label = { Text("Cash Amount (₹)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(PaymentMethod.UPI, PaymentMethod.CARD, PaymentMethod.CREDIT).forEach { m ->
                                        FilterChip(
                                            selected = splitSecondMethod == m,
                                            onClick = { splitSecondMethod = m },
                                            label = { Text(m.label) }
                                        )
                                    }
                                }
                                KeyValueRow(
                                    label = "Balance via ${splitSecondMethod.label}",
                                    value = BillingCalculator.formatInr(splitSecondAmount),
                                    valueColor = MaterialTheme.colorScheme.primary,
                                    bold = true
                                )
                            }
                        }
                    }

                    PaymentMethod.CREDIT -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Slate50,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Text(
                                text = "Bill will be logged under Customer Credit / Khata ledger for later settlement.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate700,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    else -> Unit
                }

                Button(
                    onClick = {
                        val splits = if (selectedMethod == PaymentMethod.SPLIT) {
                            listOfNotNull(
                                if (splitCash > 0.0) PaymentSplit(PaymentMethod.CASH, splitCash) else null,
                                if (splitSecondAmount > 0.0) PaymentSplit(splitSecondMethod, splitSecondAmount) else null
                            )
                        } else {
                            listOf(PaymentSplit(selectedMethod, grandTotal))
                        }
                        onConfirmPayment(selectedMethod, splits)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_payment_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = PureWhite)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Confirm & Print Receipt",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentOptionTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag("pay_option_$label"),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Slate50,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else Slate200
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else Slate700,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else Slate900,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun PlaceholderQrBox(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = PureWhite,
        border = BorderStroke(1.5.dp, Slate300)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            val grid = 11
            val cellW = size.width / grid
            val cellH = size.height / grid
            val pattern = listOf(
                "11111011111",
                "10001010001",
                "10101010101",
                "10001010001",
                "11111011111",
                "00000000000",
                "11011010110",
                "01101001011",
                "11111011001",
                "10001001101",
                "11111010111"
            )
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    if (pattern[r][c] == '1') {
                        drawRect(
                            color = Slate900,
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW * 0.92f, cellH * 0.92f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ThermalReceiptDialog(
    invoice: InvoiceRecord,
    profile: StoreProfile,
    fssaiNumber: String = "",
    allowWhatsappShare: Boolean = true,
    activeBillPrinter: PrinterConfig? = null,
    onDirectPrint: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onMarkPrinted: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val receiptText = remember(invoice, profile, fssaiNumber) {
        BillingCalculator.buildThermalReceiptText(invoice, profile, fssaiNumber)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(20.dp),
            color = Slate100,
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Thermal Receipt (${profile.thermalWidthMm}mm)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = invoice.invoiceNumber,
                                fontFamily = JetBrainsMono,
                                fontSize = 11.sp,
                                color = Slate500
                            )
                            SyncStatusBadge(invoice.syncStatus)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close receipt preview")
                    }
                }

                // Monospace thermal paper card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 410.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = ReceiptPaper,
                    border = BorderStroke(1.dp, Slate300),
                    shadowElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 16.dp)
                    ) {
                        Text(
                            text = receiptText,
                            fontFamily = JetBrainsMono,
                            fontSize = if (profile.thermalWidthMm <= 58) 11.sp else 11.5.sp,
                            lineHeight = 16.sp,
                            color = ReceiptInk
                        )
                    }
                }

                HorizontalDivider(color = Slate200)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (allowWhatsappShare) {
                        OutlinedButton(
                            onClick = {
                                shareReceiptViaIntent(context, invoice, receiptText)
                                onToast("Opening WhatsApp / Share sheet for ${invoice.invoiceNumber}")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_whatsapp_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, Emerald),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Emerald,
                                containerColor = PureWhite
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "WhatsApp",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = {
                            printReceiptHtml(context, invoice.invoiceNumber, receiptText, profile.thermalWidthMm)
                            onMarkPrinted(invoice.invoiceNumber)
                            onToast("Sent ${invoice.invoiceNumber} to Print / PDF preview")
                        },
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("print_pdf_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = PureWhite
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Print,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Print / PDF",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                if (activeBillPrinter != null &&
                    activeBillPrinter.connectionType != PrinterConnectionType.SYSTEM_PRINT &&
                    onDirectPrint != null
                ) {
                    OutlinedButton(
                        onClick = onDirectPrint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("direct_print_bill_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary,
                            containerColor = PureWhite
                        )
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Direct Print (${activeBillPrinter.name})", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun shareReceiptViaIntent(context: Context, invoice: InvoiceRecord, receiptText: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Invoice ${invoice.invoiceNumber}")
        putExtra(Intent.EXTRA_TEXT, receiptText)
    }
    try {
        context.startActivity(Intent.createChooser(shareIntent, "Share Receipt via WhatsApp"))
    } catch (_: Exception) {
        // Fallback handled silently with toast in caller
    }
}

private fun printReceiptHtml(
    context: Context,
    jobName: String,
    receiptText: String,
    thermalWidthMm: Int
) {
    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String?) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            val adapter = view.createPrintDocumentAdapter("Receipt_$jobName")
            val attrs = PrintAttributes.Builder()
                .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
                .build()
            printManager?.print("LedgerPOS_$jobName", adapter, attrs)
        }
    }
    val escaped = receiptText
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
    val fontSizePx = if (thermalWidthMm <= 58) 12 else 13
    val html = """
        <html>
          <body style="font-family: monospace; font-size: ${fontSizePx}px; white-space: pre; padding: 12px; color: #111;">
$escaped
          </body>
        </html>
    """.trimIndent()
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}
