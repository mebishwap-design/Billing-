package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CashEntryType
import com.example.data.IndustryMode
import com.example.data.InvoiceRecord
import com.example.data.KotLogRecord
import com.example.data.KotStatus
import com.example.domain.BillingCalculator
import com.example.domain.DateRangePreset
import com.example.domain.ItemSalesStat
import com.example.domain.PaymentFilter
import com.example.domain.ReportExporter
import com.example.domain.ReportSectionTab
import com.example.domain.ReportsAnalyticsEngine
import com.example.ui.PosUiState
import com.example.ui.components.AuditLossPreventionTab
import com.example.ui.components.BusinessSpecificTab
import com.example.ui.components.ItemAndCategoryTab
import com.example.ui.components.SalesReportTab
import com.example.ui.components.TaxAndSettlementTab
import com.example.ui.theme.Amber
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.BlueInfo
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.PharmIndigo
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    state: PosUiState,
    onOpenInvoice: (InvoiceRecord) -> Unit,
    onAddCashEntry: (CashEntryType, Double, String) -> Unit,
    onAddSupplierDue: (String, String, Double, Double, String, String) -> Unit,
    onRecordSupplierPayment: (String, Double) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var datePreset by remember { mutableStateOf(DateRangePreset.THIS_MONTH) }
    var customStartMs by remember { mutableStateOf<Long?>(null) }
    var customEndMs by remember { mutableStateOf<Long?>(null) }
    var showDateRangeDialog by remember { mutableStateOf(false) }

    var paymentFilter by remember { mutableStateOf(PaymentFilter.ALL) }
    var activeReportTab by remember { mutableStateOf(ReportSectionTab.SALES) }

    // Drill-down modal states
    var bucketModalData by remember { mutableStateOf<Pair<String, List<InvoiceRecord>>?>(null) }
    var selectedKotLog by remember { mutableStateOf<KotLogRecord?>(null) }
    var selectedDetailDialog by remember { mutableStateOf<Triple<String, String, InvoiceRecord?>?>(null) }

    val snapshot = remember(
        state.tenantType,
        state.visibleInvoices,
        state.activeCatalog,
        state.tenantStaff,
        state.activeTables,
        state.visibleKotLogs,
        state.visibleCashDrawerEntries,
        state.visibleSupplierDues,
        datePreset,
        customStartMs,
        customEndMs,
        paymentFilter
    ) {
        ReportsAnalyticsEngine.compute(
            mode = state.tenantType,
            invoices = state.visibleInvoices,
            catalog = state.activeCatalog,
            staffMembers = state.tenantStaff,
            tables = state.activeTables,
            kotLogs = state.visibleKotLogs,
            cashEntries = state.visibleCashDrawerEntries,
            supplierDues = state.visibleSupplierDues,
            preset = datePreset,
            customStartMs = customStartMs,
            customEndMs = customEndMs,
            paymentFilter = paymentFilter
        )
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csv = ReportExporter.buildCsvContent(state.tenantBusinessName, snapshot)
            ReportExporter.writeBytesToUri(context, uri, csv.toByteArray(Charsets.UTF_8))
                .onSuccess { onNotify("CSV report exported successfully") }
                .onFailure { err -> onNotify("CSV export failed: ${err.message}") }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val pdfBytes = ReportExporter.buildPdfBytes(state.tenantBusinessName, snapshot)
            ReportExporter.writeBytesToUri(context, uri, pdfBytes)
                .onSuccess { onNotify("PDF report exported successfully") }
                .onFailure { err -> onNotify("PDF export failed: ${err.message}") }
        }
    }

    val fileDateTag = remember { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate100),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header + Export Actions
        item {
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Slate200)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Analytics,
                                    contentDescription = "Reports and Analytics",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column {
                                Text(
                                    text = "Reports & Analytics",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate900
                                )
                                Text(
                                    text = "${state.tenantBusinessName} · ${snapshot.rangeLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate500,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    csvLauncher.launch("LedgerPOS_Report_$fileDateTag.csv")
                                },
                                modifier = Modifier.testTag("export_csv_button"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = "Export CSV", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("CSV", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    pdfLauncher.launch("LedgerPOS_Report_$fileDateTag.pdf")
                                },
                                modifier = Modifier.testTag("export_pdf_button"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export PDF", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // Date Presets
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DateRangePreset.entries) { preset ->
                            val selected = datePreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (preset == DateRangePreset.CUSTOM) {
                                        showDateRangeDialog = true
                                    } else {
                                        datePreset = preset
                                    }
                                },
                                modifier = Modifier.testTag("date_preset_${preset.name.lowercase()}"),
                                leadingIcon = if (preset == DateRangePreset.CUSTOM) {
                                    {
                                        Icon(
                                            Icons.Rounded.DateRange,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                label = { Text(preset.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    // Payment Mode Filter
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PaymentFilter.entries) { filter ->
                            val selected = paymentFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { paymentFilter = filter },
                                modifier = Modifier.testTag("payment_filter_${filter.name.lowercase()}"),
                                label = { Text(filter.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldSoft,
                                    selectedLabelColor = Emerald
                                )
                            )
                        }
                    }
                }
            }
        }

        // 2. Summary KPI Cards (Responsive 2-col on mobile, 3-col on tablet)
        item {
            KpiSummaryGrid(
                snapshot = snapshot,
                onOpenAllBills = { bucketModalData = "Active Bills (${snapshot.activeInvoices.size})" to snapshot.activeInvoices },
                onOpenVoidedBills = {
                    activeReportTab = ReportSectionTab.AUDIT
                }
            )
        }

        // 3. Report Category Tab Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ReportSectionTab.entries) { tab ->
                    val selected = activeReportTab == tab
                    val label = if (tab == ReportSectionTab.BUSINESS) {
                        if (state.tenantType == IndustryMode.RESTAURANT) "Restaurant" else "Pharmacy"
                    } else {
                        tab.label
                    }
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primary else PureWhite,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else Slate200),
                        modifier = Modifier
                            .testTag("report_tab_${tab.name.lowercase()}")
                            .clickable { activeReportTab = tab }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) PureWhite else Slate700,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }

        // 4. Active Report Tab Body
        item {
            when (activeReportTab) {
                ReportSectionTab.SALES -> SalesReportTab(
                    snapshot = snapshot,
                    onOpenBucketInvoices = { title, list ->
                        bucketModalData = title to list
                    }
                )
                ReportSectionTab.AUDIT -> AuditLossPreventionTab(
                    snapshot = snapshot,
                    onOpenInvoice = onOpenInvoice,
                    onOpenKot = { kot -> selectedKotLog = kot }
                )
                ReportSectionTab.ITEMS -> ItemAndCategoryTab(
                    snapshot = snapshot,
                    onOpenInvoice = onOpenInvoice,
                    onOpenItemDetail = { item: ItemSalesStat ->
                        selectedDetailDialog = Triple(
                            item.name,
                            "Category: ${item.category} | SKU: ${item.sku.ifBlank { "—" }}\nQty Sold: ${item.qtySold}\nRevenue: ${BillingCalculator.formatInr(item.revenue)}\nCurrent Stock: ${item.currentStock.toInt()} units",
                            item.latestInvoice
                        )
                    }
                )
                ReportSectionTab.TAX_Z -> TaxAndSettlementTab(
                    snapshot = snapshot,
                    onAddCashEntry = onAddCashEntry,
                    onOpenInvoice = onOpenInvoice
                )
                ReportSectionTab.BUSINESS -> BusinessSpecificTab(
                    snapshot = snapshot,
                    onOpenInvoice = onOpenInvoice,
                    onOpenBucketInvoices = { title, list -> bucketModalData = title to list },
                    onOpenBatchOrExpiryDetail = { title, body, inv ->
                        selectedDetailDialog = Triple(title, body, inv)
                    },
                    onAddSupplierDue = onAddSupplierDue,
                    onRecordSupplierPayment = onRecordSupplierPayment
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    // Custom Date Range Picker Modal
    if (showDateRangeDialog) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStartMs ?: snapshot.startMs,
            initialSelectedEndDateMillis = customEndMs ?: snapshot.endMs
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangeDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = pickerState.selectedStartDateMillis
                        val e = pickerState.selectedEndDateMillis ?: s
                        if (s != null && e != null) {
                            customStartMs = s
                            customEndMs = e
                            datePreset = DateRangePreset.CUSTOM
                        }
                        showDateRangeDialog = false
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangeDialog = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(
                state = pickerState,
                title = { Text("Select Date Range", modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Bold) },
                modifier = Modifier.heightIn(max = 460.dp)
            )
        }
    }

    // Bucket Invoices Drill-Down Modal
    bucketModalData?.let { (title, list) ->
        AlertDialog(
            onDismissRequest = { bucketModalData = null },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = {
                if (list.isEmpty()) {
                    Text("No bills in this group.", color = Slate500)
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(list, key = { it.invoiceNumber }) { inv ->
                            Surface(
                                color = Slate50,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Slate200),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        bucketModalData = null
                                        onOpenInvoice(inv)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${inv.invoiceNumber} · ${inv.orderMeta}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Slate900
                                        )
                                        Text(
                                            text = "${BillingCalculator.formatTimestamp(inv.timestampMs)} · ${inv.paymentMethod.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate500
                                        )
                                    }
                                    Text(
                                        text = BillingCalculator.formatInr(inv.grandTotal, false),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Emerald
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Open bill ${inv.invoiceNumber}",
                                        tint = Slate400
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { bucketModalData = null }) { Text("Close") }
            }
        )
    }

    // KOT Detail Drill-Down Modal
    selectedKotLog?.let { kot ->
        AlertDialog(
            onDismissRequest = { selectedKotLog = null },
            title = {
                Text(
                    text = "KOT #${kot.kotNumber} · ${kot.orderLabel}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (kot.status == KotStatus.VOIDED) RedSoft else EmeraldSoft,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (kot.status == KotStatus.VOIDED) {
                                "VOIDED · Reason: ${kot.voidReason.ifBlank { "Cancelled" }} (by ${kot.voidedBy.ifBlank { kot.staffName }})"
                            } else {
                                "SENT TO KITCHEN · Staff: ${kot.staffName}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (kot.status == KotStatus.VOIDED) RedDanger else Emerald,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Text(
                        text = BillingCalculator.formatTimestamp(if (kot.voidedAtMs > 0L) kot.voidedAtMs else kot.timestampMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate500
                    )
                    HorizontalDivider(color = Slate200)
                    kot.items.forEach { line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${line.qty}x ${line.name}", fontWeight = FontWeight.SemiBold, color = Slate900, style = MaterialTheme.typography.bodySmall)
                                if (line.modifiers.isNotEmpty()) {
                                    Text("+ ${line.modifiers.joinToString(", ")}", fontSize = 11.sp, color = Slate500)
                                }
                            }
                            Text(BillingCalculator.formatInr(line.lineTotal), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    HorizontalDivider(color = Slate200)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("KOT Value", fontWeight = FontWeight.Bold, color = Slate900)
                        Text(BillingCalculator.formatInr(kot.totalValue), fontWeight = FontWeight.Bold, color = RedDanger)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedKotLog = null }) { Text("Close") }
            }
        )
    }

    // Item / Batch / Expiry Detail Drill-Down Modal
    selectedDetailDialog?.let { (title, body, linkedInvoice) ->
        AlertDialog(
            onDismissRequest = { selectedDetailDialog = null },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium, color = Slate700) },
            confirmButton = {
                if (linkedInvoice != null) {
                    Button(
                        onClick = {
                            selectedDetailDialog = null
                            onOpenInvoice(linkedInvoice)
                        }
                    ) {
                        Text("View Latest Bill (${linkedInvoice.invoiceNumber})")
                    }
                } else {
                    TextButton(onClick = { selectedDetailDialog = null }) { Text("OK") }
                }
            },
            dismissButton = {
                if (linkedInvoice != null) {
                    TextButton(onClick = { selectedDetailDialog = null }) { Text("Close") }
                }
            }
        )
    }
}

@Composable
private fun KpiSummaryGrid(
    snapshot: com.example.domain.ReportAnalyticsSnapshot,
    onOpenAllBills: () -> Unit,
    onOpenVoidedBills: () -> Unit
) {
    val kpi = snapshot.kpi
    val cards = listOf(
        Triple("Gross Sales", BillingCalculator.formatInr(kpi.grossSales, false), Slate900),
        Triple("Net Sales", BillingCalculator.formatInr(kpi.netSales, false), Emerald),
        Triple("Total Bills", "${kpi.totalBills}", PharmIndigo),
        Triple("APC / Avg Bill", BillingCalculator.formatInr(kpi.averageBillValue, false), BlueInfo),
        Triple("Total Discounts", BillingCalculator.formatInr(kpi.totalDiscounts, false), AmberDark),
        Triple("Void / Cancelled", "${BillingCalculator.formatInr(kpi.totalVoidAmount, false)} (${kpi.voidBillCount})", RedDanger)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cols = if (maxWidth >= 680.dp) 3 else 2
        val rows = cards.chunked(cols)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { (label, value, accent) ->
                        val isClickableBill = label == "Total Bills" || label == "Net Sales"
                        val isClickableVoid = label == "Void / Cancelled"
                        KpiTile(
                            label = label,
                            value = value,
                            accent = accent,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = isClickableBill || isClickableVoid) {
                                    if (isClickableVoid) onOpenVoidedBills() else onOpenAllBills()
                                }
                        )
                    }
                    repeat(cols - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = PureWhite,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Slate200),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Slate500,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
