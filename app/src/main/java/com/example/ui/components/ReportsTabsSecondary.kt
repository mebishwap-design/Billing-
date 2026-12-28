package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CashEntryType
import com.example.data.IndustryMode
import com.example.data.InvoiceRecord
import com.example.data.SupplierDueRecord
import com.example.domain.BatchValuationRow
import com.example.domain.BillingCalculator
import com.example.domain.ExpiryAlertBucket
import com.example.domain.ExpiryAlertRow
import com.example.domain.ReportAnalyticsSnapshot
import com.example.ui.theme.Amber
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.BlueInfo
import com.example.ui.theme.BlueSoft
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.PharmIndigo
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedBorder
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.ScheduleHRose
import com.example.ui.theme.ScheduleHSoft
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900

@Composable
fun TaxAndSettlementTab(
    snapshot: ReportAnalyticsSnapshot,
    onAddCashEntry: (CashEntryType, Double, String) -> Unit,
    onOpenInvoice: (InvoiceRecord) -> Unit
) {
    var activeCashDialogType by remember { mutableStateOf<CashEntryType?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. GST Tax Slab Summary
        ReportSectionHeader(
            icon = Icons.Rounded.Receipt,
            title = "GST Tax Slab Summary",
            subtitle = "CGST + SGST split across active invoices",
            accent = MaterialTheme.colorScheme.primary
        )
        Surface(
            color = PureWhite,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Slate200)
        ) {
            if (snapshot.gstSlabs.isEmpty()) {
                Box(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "No GST slabs recorded in the selected range.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate500
                    )
                }
            } else {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Slab", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate500, modifier = Modifier.weight(0.8f))
                        Text("Taxable", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate500, modifier = Modifier.weight(1.1f))
                        Text("CGST", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate500, modifier = Modifier.weight(1f))
                        Text("SGST", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate500, modifier = Modifier.weight(1f))
                        Text("Tax", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate500, modifier = Modifier.weight(1f))
                    }
                    HorizontalDivider(color = Slate200)
                    snapshot.gstSlabs.forEach { slab ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("${slab.gstRatePercent.toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate900, modifier = Modifier.weight(0.8f))
                            Text(BillingCalculator.formatInr(slab.taxableAmount, false), fontSize = 12.sp, color = Slate700, modifier = Modifier.weight(1.1f))
                            Text(BillingCalculator.formatInr(slab.cgstAmount, false), fontSize = 12.sp, color = Slate700, modifier = Modifier.weight(1f))
                            Text(BillingCalculator.formatInr(slab.sgstAmount, false), fontSize = 12.sp, color = Slate700, modifier = Modifier.weight(1f))
                            Text(BillingCalculator.formatInr(slab.totalTax, false), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Emerald, modifier = Modifier.weight(1f))
                        }
                    }
                    HorizontalDivider(color = Slate200)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total GST Collected", fontWeight = FontWeight.Bold, color = Slate900, style = MaterialTheme.typography.bodyMedium)
                        Text(BillingCalculator.formatInr(snapshot.kpi.totalGst), fontWeight = FontWeight.Bold, color = Emerald, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

        // 2. Day-End Z-Report & Cash Drawer Reconciliation
        ReportSectionHeader(
            icon = Icons.Rounded.AccountBalanceWallet,
            title = "Day-End Z-Report & Cash Settlement",
            subtitle = "Cash drawer balance + digital payment breakdown",
            accent = Emerald
        )
        val z = snapshot.zReport
        Surface(
            color = PureWhite,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ZReportLine("Opening Cash Float", BillingCalculator.formatInr(z.openingCash), Slate700)
                ZReportLine("Cash Sales (+)", BillingCalculator.formatInr(z.cashSales), Emerald)
                ZReportLine("Petty Cash In (+)", BillingCalculator.formatInr(z.cashIn), BlueInfo)
                ZReportLine("Cash Out / Payouts (-)", "-${BillingCalculator.formatInr(z.cashOut)}", RedDanger)
                HorizontalDivider(color = Slate200)
                Surface(color = EmeraldSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Expected Closing Cash",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Text(
                            text = BillingCalculator.formatInr(z.expectedClosingCash),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Emerald
                        )
                    }
                }
                HorizontalDivider(color = Slate100)
                ZReportLine("UPI Collections", BillingCalculator.formatInr(z.upiTotal), BlueInfo)
                ZReportLine("Card Collections", BillingCalculator.formatInr(z.cardTotal), Slate900)
                ZReportLine("Credit / Khata Pending", BillingCalculator.formatInr(z.creditTotal), AmberDark)

                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedButton(
                            onClick = { activeCashDialogType = CashEntryType.OPENING_FLOAT },
                            modifier = Modifier.testTag("z_report_opening_float")
                        ) {
                            Text("Set Float")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = { activeCashDialogType = CashEntryType.CASH_IN },
                            modifier = Modifier.testTag("z_report_cash_in")
                        ) {
                            Text("+ Cash In")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = { activeCashDialogType = CashEntryType.CASH_OUT },
                            modifier = Modifier.testTag("z_report_cash_out"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RedDanger)
                        ) {
                            Text("- Cash Out")
                        }
                    }
                }

                if (z.entries.isNotEmpty()) {
                    HorizontalDivider(color = Slate100)
                    Text(
                        text = "Recent Cash Drawer Entries",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Slate700
                    )
                    z.entries.take(5).forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.type.label} · ${entry.note}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${entry.staffName} · ${BillingCalculator.formatShortTime(entry.timestampMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate500
                                )
                            }
                            Text(
                                text = (if (entry.type == CashEntryType.CASH_OUT) "-" else "+") +
                                    BillingCalculator.formatInr(entry.amount, false),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (entry.type == CashEntryType.CASH_OUT) RedDanger else Emerald
                            )
                        }
                    }
                }
            }
        }

        // 3. Staff / Cashier Performance
        ReportSectionHeader(
            icon = Icons.Rounded.Badge,
            title = "Staff & Cashier Performance (${snapshot.staffPerformance.size})",
            subtitle = "Bills closed, average check, discounts & voids · Tap to inspect latest bill",
            accent = PharmIndigo
        )
        if (snapshot.staffPerformance.isEmpty()) {
            EmptyReportBanner("No staff transactions found in selected period.")
        } else {
            snapshot.staffPerformance.forEach { staff ->
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = staff.latestInvoice != null) {
                            staff.latestInvoice?.let(onOpenInvoice)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${staff.staffName} (${staff.roleLabel})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                            Text(
                                text = "${staff.billCount} bills · Avg ${BillingCalculator.formatInr(staff.avgBill, false)} · Disc ${BillingCalculator.formatInr(staff.discountGiven, false)} · Voids: ${staff.voidCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate500
                            )
                        }
                        Text(
                            text = BillingCalculator.formatInr(staff.netSales, false),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Emerald
                        )
                        if (staff.latestInvoice != null) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "View latest bill by ${staff.staffName}",
                                tint = Slate400
                            )
                        }
                    }
                }
            }
        }
    }

    activeCashDialogType?.let { entryType ->
        CashEntryDialog(
            entryType = entryType,
            onDismiss = { activeCashDialogType = null },
            onSave = { amount, note ->
                onAddCashEntry(entryType, amount, note)
                activeCashDialogType = null
            }
        )
    }
}

@Composable
fun BusinessSpecificTab(
    snapshot: ReportAnalyticsSnapshot,
    onOpenInvoice: (InvoiceRecord) -> Unit,
    onOpenBucketInvoices: (String, List<InvoiceRecord>) -> Unit,
    onOpenBatchOrExpiryDetail: (String, String, InvoiceRecord?) -> Unit,
    onAddSupplierDue: (String, String, Double, Double, String, String) -> Unit,
    onRecordSupplierPayment: (String, Double) -> Unit
) {
    if (snapshot.mode == IndustryMode.RESTAURANT) {
        RestaurantInsightsContent(
            snapshot = snapshot,
            onOpenInvoice = onOpenInvoice,
            onOpenBucketInvoices = onOpenBucketInvoices
        )
    } else {
        PharmacyInsightsContent(
            snapshot = snapshot,
            onOpenInvoice = onOpenInvoice,
            onOpenBatchOrExpiryDetail = onOpenBatchOrExpiryDetail,
            onAddSupplierDue = onAddSupplierDue,
            onRecordSupplierPayment = onRecordSupplierPayment
        )
    }
}

@Composable
private fun RestaurantInsightsContent(
    snapshot: ReportAnalyticsSnapshot,
    onOpenInvoice: (InvoiceRecord) -> Unit,
    onOpenBucketInvoices: (String, List<InvoiceRecord>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Dine-in vs Takeaway vs Delivery Split
        ReportSectionHeader(
            icon = Icons.Rounded.Restaurant,
            title = "Order Channel Split",
            subtitle = "Dine-In vs Takeaway vs Delivery · Tap channel to view bills",
            accent = MaterialTheme.colorScheme.primary
        )
        Surface(
            color = PureWhite,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                snapshot.channelSplits.forEach { ch ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = ch.invoices.isNotEmpty()) {
                                onOpenBucketInvoices("${ch.channelLabel} Bills", ch.invoices)
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${ch.channelLabel} (${ch.billCount} orders)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate900
                            )
                            Text(
                                text = "${BillingCalculator.formatInr(ch.netSales, false)} · ${ch.sharePercent.toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .background(Slate100, RoundedCornerShape(4.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((ch.sharePercent / 100.0).toFloat().coerceIn(0.02f, 1f))
                                    .height(8.dp)
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        // 2. Table Turnover
        ReportSectionHeader(
            icon = Icons.Rounded.TableRestaurant,
            title = "Table Turnover & Utilization",
            subtitle = "Revenue and covers per dining table · Tap to view latest bill",
            accent = Emerald
        )
        if (snapshot.tableTurnovers.isEmpty()) {
            EmptyReportBanner("No dining tables configured.")
        } else {
            snapshot.tableTurnovers.forEach { tbl ->
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = tbl.latestInvoice != null) {
                            tbl.latestInvoice?.let(onOpenInvoice)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${tbl.tableLabel} (${tbl.seats} Seats) · ${tbl.currentStatus}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                            Text(
                                text = "${tbl.ordersCount} orders · Avg Check ${BillingCalculator.formatInr(tbl.avgCheck, false)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate500
                            )
                        }
                        Text(
                            text = BillingCalculator.formatInr(tbl.totalRevenue, false),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Emerald
                        )
                        if (tbl.latestInvoice != null) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open latest bill for ${tbl.tableLabel}",
                                tint = Slate400
                            )
                        }
                    }
                }
            }
        }

        // 3. Peak Hours
        ReportSectionHeader(
            icon = Icons.Rounded.Schedule,
            title = "Peak Service Hours",
            subtitle = "Hourly order density · Tap any hour to inspect orders",
            accent = Amber
        )
        if (snapshot.peakHours.isEmpty()) {
            EmptyReportBanner("No hourly order data in selected range.")
        } else {
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Slate200)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val maxHourSales = remember(snapshot.peakHours) {
                        (snapshot.peakHours.maxOfOrNull { it.netSales } ?: 1.0).coerceAtLeast(1.0)
                    }
                    val barAccent = Amber
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .background(Slate50, RoundedCornerShape(10.dp))
                    ) {
                        val list = snapshot.peakHours
                        val gap = 8.dp.toPx()
                        val w = ((size.width - gap * (list.size + 1)) / list.size.coerceAtLeast(1)).coerceAtLeast(10f)
                        val maxH = (size.height - 12.dp.toPx()).coerceAtLeast(10f)
                        list.forEachIndexed { idx, bucket ->
                            val bh = (maxH * (bucket.netSales / maxHourSales).toFloat()).coerceAtLeast(6f)
                            val x = gap + idx * (w + gap)
                            drawRoundRect(
                                color = barAccent,
                                topLeft = Offset(x, size.height - 4f - bh),
                                size = Size(w, bh),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                    snapshot.peakHours.sortedByDescending { it.netSales }.forEach { hr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenBucketInvoices("Orders at ${hr.label}", hr.invoices) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${hr.label} (${hr.billCount} bills)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate900
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = BillingCalculator.formatInr(hr.netSales, false),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberDark
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Inspect orders at ${hr.label}",
                                    tint = Slate400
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
private fun PharmacyInsightsContent(
    snapshot: ReportAnalyticsSnapshot,
    onOpenInvoice: (InvoiceRecord) -> Unit,
    onOpenBatchOrExpiryDetail: (String, String, InvoiceRecord?) -> Unit,
    onAddSupplierDue: (String, String, Double, Double, String, String) -> Unit,
    onRecordSupplierPayment: (String, Double) -> Unit
) {
    var expiryBucketFilter by remember { mutableStateOf<ExpiryAlertBucket?>(null) }
    var showAddSupplierDialog by remember { mutableStateOf(false) }
    var payingDueTarget by remember { mutableStateOf<SupplierDueRecord?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Expiry Alert Report (30/60/90 days)
        ReportSectionHeader(
            icon = Icons.Rounded.EventBusy,
            title = "Expiry Alert Report (30 / 60 / 90 Days)",
            subtitle = "Near-expiry stock risk across batches",
            accent = RedDanger
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = expiryBucketFilter == null,
                    onClick = { expiryBucketFilter = null },
                    label = { Text("All (${snapshot.expiryAlerts.size})") }
                )
            }
            items(ExpiryAlertBucket.entries) { bucket ->
                val count = snapshot.expiryAlerts.count { it.bucket == bucket }
                FilterChip(
                    selected = expiryBucketFilter == bucket,
                    onClick = { expiryBucketFilter = bucket },
                    label = { Text("${bucket.label} ($count)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (bucket == ExpiryAlertBucket.EXPIRED || bucket == ExpiryAlertBucket.DAYS_30) RedSoft else AmberSoft
                    )
                )
            }
        }

        val filteredExpiry = snapshot.expiryAlerts.filter {
            expiryBucketFilter == null || it.bucket == expiryBucketFilter
        }
        if (filteredExpiry.isEmpty()) {
            EmptyReportBanner("No medicines in this expiry window.")
        } else {
            filteredExpiry.forEach { row ->
                ExpiryRowCard(
                    row = row,
                    onClick = {
                        val linked = snapshot.activeInvoices.firstOrNull { inv ->
                            inv.items.any { it.sku == row.item.sku || it.name.equals(row.item.name, true) }
                        }
                        onOpenBatchOrExpiryDetail(
                            row.item.name,
                            "Batch: ${row.item.batchNumber.ifBlank { "—" }} | Expiry: ${BillingCalculator.formatExpiryDisplay(row.item.expiryDate)} (${row.bucket.label})\nStock: ${row.stockStrips} strips | Cost Value: ${BillingCalculator.formatInr(row.stockValueCost)} | MRP Value: ${BillingCalculator.formatInr(row.stockValueMrp)}",
                            linked
                        )
                    }
                )
            }
        }

        // 2. Batch-Wise Stock Valuation
        val totalCostVal = snapshot.batchValuations.sumOf { it.purchaseValue }
        val totalMrpVal = snapshot.batchValuations.sumOf { it.mrpValue }
        ReportSectionHeader(
            icon = Icons.Rounded.Inventory,
            title = "Batch-Wise Stock Valuation",
            subtitle = "Cost ${BillingCalculator.formatInr(totalCostVal, false)} · MRP ${BillingCalculator.formatInr(totalMrpVal, false)}",
            accent = PharmIndigo
        )
        snapshot.batchValuations.take(10).forEach { batch ->
            BatchValuationCard(
                batch = batch,
                onClick = {
                    val linked = snapshot.activeInvoices.firstOrNull { inv ->
                        inv.items.any { it.sku == batch.item.sku }
                    }
                    onOpenBatchOrExpiryDetail(
                        "${batch.item.name} · Batch ${batch.batchNumber}",
                        "Expiry: ${batch.expiryDate}\nQty: ${batch.strips} strips + ${batch.looseTabs} loose tabs\nPurchase Value: ${BillingCalculator.formatInr(batch.purchaseValue)}\nMRP Value: ${BillingCalculator.formatInr(batch.mrpValue)}\nEst. Margin: ${batch.marginPercent}%",
                        linked
                    )
                }
            )
        }

        // 3. Schedule H / H1 Register
        ReportSectionHeader(
            icon = Icons.Rounded.Medication,
            title = "Schedule H / H1 Register (${snapshot.scheduleHRegister.size})",
            subtitle = "Controlled Rx dispensing log · Tap row to open invoice",
            accent = ScheduleHRose
        )
        if (snapshot.scheduleHRegister.isEmpty()) {
            EmptyReportBanner("No Schedule H / H1 medicines dispensed in selected range.")
        } else {
            snapshot.scheduleHRegister.forEach { reg ->
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RedBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sch_h_${reg.invoice.invoiceNumber}_${reg.medicineName}")
                        .clickable { onOpenInvoice(reg.invoice) }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${reg.medicineName} (${reg.qtyLabel})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Slate900,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(color = ScheduleHSoft, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "Sch H",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ScheduleHRose,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Bill: ${reg.invoice.invoiceNumber} · Batch: ${reg.batchNumber} · Exp: ${reg.expiryDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate600
                        )
                        Text(
                            text = "Rx Ref: ${reg.doctorPatientRef} · By: ${reg.dispensedBy}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate500
                        )
                    }
                }
            }
        }

        // 4. Purchase / Supplier Dues
        val pendingDuesTotal = snapshot.supplierDues.sumOf { it.balanceDue }
        ReportSectionHeader(
            icon = Icons.Rounded.LocalShipping,
            title = "Purchase & Supplier Dues (${BillingCalculator.formatInr(pendingDuesTotal, false)} due)",
            subtitle = "Distributor payables & credit settlement",
            accent = Amber
        )
        Button(
            onClick = { showAddSupplierDialog = true },
            modifier = Modifier.testTag("add_supplier_due_button"),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Purchase Bill")
        }
        if (snapshot.supplierDues.isEmpty()) {
            EmptyReportBanner("No supplier purchase bills recorded.")
        } else {
            snapshot.supplierDues.forEach { due ->
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (due.isSettled) Slate200 else AmberBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${due.supplierName} · ${due.invoiceRef}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                            Text(
                                text = "Total: ${BillingCalculator.formatInr(due.totalAmount, false)} · Paid: ${BillingCalculator.formatInr(due.paidAmount, false)} · Due: ${due.dueDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate500
                            )
                            if (due.notes.isNotBlank()) {
                                Text(due.notes, style = MaterialTheme.typography.labelSmall, color = Slate600)
                            }
                        }
                        if (due.isSettled) {
                            Surface(color = EmeraldSoft, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    text = "Paid",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Emerald,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { payingDueTarget = due },
                                modifier = Modifier.testTag("pay_supplier_${due.id}")
                            ) {
                                Text("Pay ${BillingCalculator.formatInr(due.balanceDue, false)}")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSupplierDialog) {
        AddSupplierDueDialog(
            onDismiss = { showAddSupplierDialog = false },
            onSave = { name, ref, total, paid, date, notes ->
                onAddSupplierDue(name, ref, total, paid, date, notes)
                showAddSupplierDialog = false
            }
        )
    }

    payingDueTarget?.let { target ->
        RecordSupplierPaymentDialog(
            due = target,
            onDismiss = { payingDueTarget = null },
            onPay = { amt ->
                onRecordSupplierPayment(target.id, amt)
                payingDueTarget = null
            }
        )
    }
}

@Composable
private fun ExpiryRowCard(row: ExpiryAlertRow, onClick: () -> Unit) {
    val badgeBg = when (row.bucket) {
        ExpiryAlertBucket.EXPIRED, ExpiryAlertBucket.DAYS_30 -> RedSoft
        ExpiryAlertBucket.DAYS_60, ExpiryAlertBucket.DAYS_90 -> AmberSoft
        ExpiryAlertBucket.SAFE -> EmeraldSoft
    }
    val badgeFg = when (row.bucket) {
        ExpiryAlertBucket.EXPIRED, ExpiryAlertBucket.DAYS_30 -> RedDanger
        ExpiryAlertBucket.DAYS_60, ExpiryAlertBucket.DAYS_90 -> AmberDark
        ExpiryAlertBucket.SAFE -> Emerald
    }
    Surface(
        color = PureWhite,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
                Text(
                    text = "Batch ${row.item.batchNumber.ifBlank { "—" }} · Exp ${BillingCalculator.formatExpiryDisplay(row.item.expiryDate)} · ${row.stockStrips} strips",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = if (row.daysRemaining < 0) "Expired" else "${row.daysRemaining}d left",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = BillingCalculator.formatInr(row.stockValueMrp, false),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate700
                )
            }
        }
    }
}

@Composable
private fun BatchValuationCard(batch: BatchValuationRow, onClick: () -> Unit) {
    Surface(
        color = PureWhite,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${batch.item.name} · B:${batch.batchNumber}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate900
                )
                Text(
                    text = "${batch.strips} strips + ${batch.looseTabs} tabs · Exp ${batch.expiryDate} · Margin ${batch.marginPercent.toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "MRP ${BillingCalculator.formatInr(batch.mrpValue, false)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = PharmIndigo
                )
                Text(
                    text = "Cost ${BillingCalculator.formatInr(batch.purchaseValue, false)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500
                )
            }
        }
    }
}

@Composable
private fun ZReportLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Slate600)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}

@Composable
private fun CashEntryDialog(
    entryType: CashEntryType,
    onDismiss: () -> Unit,
    onSave: (Double, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    val amount = amountText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entryType.label, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note / Reason") },
                    placeholder = { Text("e.g. Morning float / Milk & ice payout") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (amount > 0.0) onSave(amount, noteText) },
                enabled = amount > 0.0
            ) {
                Text("Record")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddSupplierDueDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Double, String, String) -> Unit
) {
    var supplierName by remember { mutableStateOf("") }
    var invoiceRef by remember { mutableStateOf("") }
    var totalStr by remember { mutableStateOf("") }
    var paidStr by remember { mutableStateOf("0") }
    var dueDate by remember { mutableStateOf("2027-01-15") }
    var notes by remember { mutableStateOf("") }

    val total = totalStr.toDoubleOrNull() ?: 0.0
    val paid = paidStr.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Purchase / Supplier Bill", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = supplierName, onValueChange = { supplierName = it }, label = { Text("Distributor / Supplier Name") }, singleLine = true)
                OutlinedTextField(value = invoiceRef, onValueChange = { invoiceRef = it }, label = { Text("Purchase Invoice #") }, singleLine = true)
                OutlinedTextField(value = totalStr, onValueChange = { totalStr = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Total Bill Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = paidStr, onValueChange = { paidStr = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Advance / Paid (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(supplierName, invoiceRef, total, paid, dueDate, notes) },
                enabled = supplierName.isNotBlank() && total > 0.0
            ) {
                Text("Save Bill")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RecordSupplierPaymentDialog(
    due: SupplierDueRecord,
    onDismiss: () -> Unit,
    onPay: (Double) -> Unit
) {
    var payText by remember { mutableStateOf(due.balanceDue.toInt().toString()) }
    val amt = payText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pay ${due.supplierName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Bill ${due.invoiceRef} · Remaining Due: ${BillingCalculator.formatInr(due.balanceDue)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
                OutlinedTextField(
                    value = payText,
                    onValueChange = { payText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Payment Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (amt > 0.0) onPay(amt) },
                enabled = amt > 0.0
            ) {
                Text("Confirm Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
