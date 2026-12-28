package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.InvoiceRecord
import com.example.data.SyncStatus
import com.example.domain.BillingCalculator
import com.example.ui.PosUiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PosSurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.components.SyncStatusBadge
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.BlueInfo
import com.example.ui.theme.BlueSoft
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate900

private enum class InvoiceFilter(val label: String) {
    ALL("All"),
    PENDING("Pending Sync"),
    SYNCED("Synced"),
    VOIDED("Voided")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicesScreen(
    state: PosUiState,
    onSyncNow: () -> Unit,
    onOpenReceipt: (InvoiceRecord) -> Unit,
    onVoidInvoice: (String, String) -> Unit,
    onDeleteInvoice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(InvoiceFilter.ALL) }
    var voidTargetInvoice by remember { mutableStateOf<InvoiceRecord?>(null) }
    var voidReasonInput by remember { mutableStateOf("Customer cancelled") }
    val sourceInvoices = state.visibleInvoices

    val filtered by remember(sourceInvoices, activeFilter) {
        derivedStateOf {
            when (activeFilter) {
                InvoiceFilter.ALL -> sourceInvoices
                InvoiceFilter.PENDING -> sourceInvoices.filter { it.syncStatus == SyncStatus.PENDING && !it.isVoided }
                InvoiceFilter.SYNCED -> sourceInvoices.filter { it.syncStatus == SyncStatus.SYNCED && !it.isVoided }
                InvoiceFilter.VOIDED -> sourceInvoices.filter { it.isVoided }
            }
        }
    }

    val totalRevenue = remember(sourceInvoices) {
        sourceInvoices.filterNot { it.isVoided }.sumOf { it.grandTotal }
    }
    val totalGst = remember(sourceInvoices) {
        sourceInvoices.filterNot { it.isVoided }.sumOf { it.cgstAmount + it.sgstAmount }
    }
    val pendingCount = state.pendingSyncCount

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // KPI Summary Strip (Sales/GST totals guarded by view_reports permission)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiTile(
                    label = "Bills",
                    value = sourceInvoices.size.toString(),
                    accentColor = Slate900,
                    bgColor = PureWhite,
                    modifier = Modifier.weight(0.9f)
                )
                if (state.canViewReports) {
                    KpiTile(
                        label = "Sales",
                        value = BillingCalculator.formatInr(totalRevenue, showDecimals = false),
                        accentColor = EmeraldDark,
                        bgColor = EmeraldSoft,
                        modifier = Modifier.weight(1.3f)
                    )
                    KpiTile(
                        label = "GST",
                        value = BillingCalculator.formatInr(totalGst, showDecimals = false),
                        accentColor = BlueInfo,
                        bgColor = BlueSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
                KpiTile(
                    label = "Sync Queue",
                    value = pendingCount.toString(),
                    accentColor = if (pendingCount > 0) AmberDark else EmeraldDark,
                    bgColor = if (pendingCount > 0) AmberSoft else EmeraldSoft,
                    modifier = Modifier.weight(1f)
                )
            }

            // Filter Chips + Sync Now button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InvoiceFilter.entries.forEach { filter ->
                        val selected = activeFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = PureWhite,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Slate200,
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
                if (pendingCount > 0) {
                    Button(
                        onClick = onSyncNow,
                        enabled = !state.isSyncing,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("sync_now_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "Sync pending bills",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Sync", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            if (filtered.isEmpty()) {
                PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    EmptyStateView(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = "No invoices found",
                        subtitle = "Complete a bill in POS or switch your filter above"
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.invoiceNumber }) { invoice ->
                        InvoiceCard(
                            invoice = invoice,
                            canVoid = state.canVoidBill,
                            onClick = { onOpenReceipt(invoice) },
                            onVoid = {
                                voidReasonInput = "Customer cancelled"
                                voidTargetInvoice = invoice
                            },
                            onDelete = { onDeleteInvoice(invoice.invoiceNumber) }
                        )
                    }
                }
            }
        }
    }

    voidTargetInvoice?.let { target ->
        AlertDialog(
            onDismissRequest = { voidTargetInvoice = null },
            containerColor = PureWhite,
            title = { Text("Void Bill ${target.invoiceNumber}?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Amount ${BillingCalculator.formatInr(target.grandTotal, false)} will be logged under Void/Cancelled Bills in Reports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Customer cancelled", "Wrong item billed", "Duplicate bill").forEach { preset ->
                            FilterChip(
                                selected = voidReasonInput == preset,
                                onClick = { voidReasonInput = preset },
                                label = { Text(preset, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = voidReasonInput,
                        onValueChange = { voidReasonInput = it },
                        label = { Text("Void Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onVoidInvoice(target.invoiceNumber, voidReasonInput)
                        voidTargetInvoice = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger)
                ) {
                    Text("Confirm Void", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { voidTargetInvoice = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    bgColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, Slate200)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Slate600,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InvoiceCard(
    invoice: InvoiceRecord,
    canVoid: Boolean,
    onClick: () -> Unit,
    onVoid: () -> Unit,
    onDelete: () -> Unit
) {
    PosSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (invoice.isVoided) 0.72f else 1f)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("invoice_card_${invoice.invoiceNumber}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = invoice.invoiceNumber,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Slate900,
                            textDecoration = if (invoice.isVoided) TextDecoration.LineThrough else null
                        )
                        if (invoice.isVoided) {
                            StatusPill(
                                text = "VOID",
                                containerColor = RedSoft,
                                contentColor = RedDanger
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${invoice.orderMeta} · ${BillingCalculator.formatTimestamp(invoice.timestampMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = BillingCalculator.formatInr(invoice.grandTotal, showDecimals = false),
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = if (invoice.isVoided) Slate500 else Slate900,
                    textDecoration = if (invoice.isVoided) TextDecoration.LineThrough else null
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!invoice.isVoided) {
                        SyncStatusBadge(invoice.syncStatus)
                    }
                    StatusPill(
                        text = invoice.paymentMethod.label,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = Slate600,
                        borderColor = Slate200
                    )
                    if (invoice.isPrinted) {
                        StatusPill(
                            text = "Printed",
                            containerColor = BlueSoft,
                            contentColor = BlueInfo,
                            icon = Icons.Rounded.Print
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canVoid) {
                        if (!invoice.isVoided) {
                            IconButton(
                                onClick = onVoid,
                                modifier = Modifier.testTag("void_invoice_${invoice.invoiceNumber}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = "Void invoice",
                                    tint = AmberDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_invoice_${invoice.invoiceNumber}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete invoice",
                                tint = RedDanger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "Receipt →",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
