package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Discount
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IndustryMode
import com.example.data.InvoiceRecord
import com.example.data.KotLogRecord
import com.example.domain.BillingCalculator
import com.example.domain.ItemSalesStat
import com.example.domain.ReportAnalyticsSnapshot
import com.example.domain.SalesBucketRow
import com.example.domain.SalesGranularity
import com.example.ui.theme.Amber
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.BlueInfo
import com.example.ui.theme.BlueSoft
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedBorder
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

@Composable
fun SalesReportTab(
    snapshot: ReportAnalyticsSnapshot,
    onOpenBucketInvoices: (String, List<InvoiceRecord>) -> Unit
) {
    var granularity by remember { mutableStateOf(SalesGranularity.DAILY) }
    val buckets = when (granularity) {
        SalesGranularity.DAILY -> snapshot.dailyBuckets
        SalesGranularity.WEEKLY -> snapshot.weeklyBuckets
        SalesGranularity.MONTHLY -> snapshot.monthlyBuckets
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Granularity Toggle
        Surface(
            color = PureWhite,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sales Trend & Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    Text(
                        text = "${buckets.size} ${granularity.label.lowercase()} bucket${if (buckets.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Slate500
                    )
                }

                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SalesGranularity.entries) { option ->
                        val selected = granularity == option
                        FilterChip(
                            selected = selected,
                            onClick = { granularity = option },
                            modifier = Modifier.testTag("sales_granularity_${option.name.lowercase()}"),
                            label = { Text(option.label, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                if (buckets.isEmpty()) {
                    EmptyReportBanner("No active sales in the selected period & payment filter.")
                } else {
                    val primaryBarColor = MaterialTheme.colorScheme.primary
                    SalesBucketBarChart(
                        buckets = buckets.takeLast(10),
                        barColor = primaryBarColor
                    )
                }
            }
        }

        // Breakdown Table / Cards
        if (buckets.isNotEmpty()) {
            ReportSectionHeader(
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                title = "${granularity.label} Sales Ledger",
                subtitle = "Tap any row to inspect underlying bills",
                accent = MaterialTheme.colorScheme.primary
            )
            buckets.reversed().forEach { row ->
                SalesBucketCard(
                    row = row,
                    onClick = { onOpenBucketInvoices(row.label, row.invoices) }
                )
            }
        }
    }
}

@Composable
private fun SalesBucketBarChart(
    buckets: List<SalesBucketRow>,
    barColor: Color
) {
    val maxVal = remember(buckets) { (buckets.maxOfOrNull { it.netSales } ?: 1.0).coerceAtLeast(1.0) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Slate50, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
        ) {
            val count = buckets.size.coerceAtLeast(1)
            val gap = 10.dp.toPx()
            val totalGaps = gap * (count + 1)
            val barW = ((size.width - totalGaps) / count).coerceAtLeast(10f)
            val topPad = 10.dp.toPx()
            val usableH = (size.height - topPad - 4.dp.toPx()).coerceAtLeast(20f)

            // Subtle baseline & mid gridlines
            drawLine(
                color = Slate200,
                start = Offset(0f, size.height - 2f),
                end = Offset(size.width, size.height - 2f),
                strokeWidth = 1.5f
            )
            drawLine(
                color = Slate200.copy(alpha = 0.6f),
                start = Offset(0f, topPad + usableH / 2f),
                end = Offset(size.width, topPad + usableH / 2f),
                strokeWidth = 1f
            )

            buckets.forEachIndexed { idx, bucket ->
                val ratio = (bucket.netSales / maxVal).toFloat().coerceIn(0f, 1f)
                val barH = (usableH * ratio).coerceAtLeast(if (bucket.netSales > 0) 6f else 2f)
                val x = gap + idx * (barW + gap)
                val y = size.height - 2f - barH
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            buckets.forEach { b ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = BillingCalculator.formatInr(b.netSales, showDecimals = false),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate700,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = b.shortLabel,
                        fontSize = 10.sp,
                        color = Slate500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SalesBucketCard(
    row: SalesBucketRow,
    onClick: () -> Unit
) {
    Surface(
        color = PureWhite,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sales_bucket_${row.bucketKey}")
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    Text(
                        text = "${row.billCount} bill${if (row.billCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate500
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = BillingCalculator.formatInr(row.netSales),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Emerald
                        )
                        Text(
                            text = "Net Sales",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate500
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Inspect bills for ${row.label}",
                        tint = Slate400
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Slate100)
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricMiniLabel("Gross", BillingCalculator.formatInr(row.grossSales, false))
                MetricMiniLabel("GST", BillingCalculator.formatInr(row.gstAmount, false))
                MetricMiniLabel("Disc", "-${BillingCalculator.formatInr(row.discountAmount, false)}")
            }

            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (row.cashAmount > 0.0) {
                    item { PaymentSplitPill("Cash ${BillingCalculator.formatInr(row.cashAmount, false)}", EmeraldSoft, Emerald) }
                }
                if (row.upiAmount > 0.0) {
                    item { PaymentSplitPill("UPI ${BillingCalculator.formatInr(row.upiAmount, false)}", BlueSoft, BlueInfo) }
                }
                if (row.cardAmount > 0.0) {
                    item { PaymentSplitPill("Card ${BillingCalculator.formatInr(row.cardAmount, false)}", Slate100, Slate700) }
                }
                if (row.creditAmount > 0.0) {
                    item { PaymentSplitPill("Due ${BillingCalculator.formatInr(row.creditAmount, false)}", AmberSoft, AmberDark) }
                }
            }
        }
    }
}

@Composable
fun AuditLossPreventionTab(
    snapshot: ReportAnalyticsSnapshot,
    onOpenInvoice: (InvoiceRecord) -> Unit,
    onOpenKot: (KotLogRecord) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Void KOT Report (critical for Restaurants, also shown if any KOT voids exist)
        if (snapshot.mode == IndustryMode.RESTAURANT || snapshot.voidedKots.isNotEmpty()) {
            ReportSectionHeader(
                icon = Icons.Rounded.RestaurantMenu,
                title = "Void KOT Report (${snapshot.voidedKots.size})",
                subtitle = "Cancelled kitchen tickets · Tap row for item details",
                accent = RedDanger
            )
            if (snapshot.voidedKots.isEmpty()) {
                EmptyReportBanner("No voided KOTs recorded in this period.")
            } else {
                snapshot.voidedKots.forEach { kot ->
                    Surface(
                        color = PureWhite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RedBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audit_void_kot_${kot.id}")
                            .clickable { onOpenKot(kot) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "KOT #${kot.kotNumber} · ${kot.orderLabel}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate900
                                )
                                Text(
                                    text = BillingCalculator.formatInr(kot.totalValue),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = RedDanger
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            val itemsSummary = kot.items.joinToString(", ") { "${it.name} x${it.qty}" }
                            Text(
                                text = itemsSummary.ifBlank { "No items captured" },
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate700,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Cancelled by: ${kot.voidedBy.ifBlank { kot.staffName }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate600
                                )
                                Text(
                                    text = BillingCalculator.formatTimestamp(if (kot.voidedAtMs > 0L) kot.voidedAtMs else kot.timestampMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate500
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Surface(color = RedSoft, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "Reason: ${kot.voidReason.ifBlank { "Cancelled at POS" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RedDanger,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Void / Cancelled Bill Report
        ReportSectionHeader(
            icon = Icons.Rounded.Block,
            title = "Void / Cancelled Bill Report (${snapshot.voidedInvoices.size})",
            subtitle = "Total voided: ${BillingCalculator.formatInr(snapshot.kpi.totalVoidAmount)} · Tap to open receipt",
            accent = RedDanger
        )
        if (snapshot.voidedInvoices.isEmpty()) {
            EmptyReportBanner("No voided bills in this period.")
        } else {
            snapshot.voidedInvoices.forEach { inv ->
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RedBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audit_void_bill_${inv.invoiceNumber}")
                        .clickable { onOpenInvoice(inv) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${inv.invoiceNumber} · ${inv.orderMeta}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate900
                                )
                                Text(
                                    text = BillingCalculator.formatTimestamp(if (inv.voidedAtMs > 0L) inv.voidedAtMs else inv.timestampMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate500
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = BillingCalculator.formatInr(inv.grandTotal),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = RedDanger
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open voided bill ${inv.invoiceNumber}",
                                    tint = Slate400
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Cashier: ${inv.cashierName.ifBlank { "Counter" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate600
                            )
                            if (inv.voidedBy.isNotBlank()) {
                                Text(
                                    text = "Voided by: ${inv.voidedBy}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate600
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Surface(color = RedSoft, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "Reason: ${inv.voidReason.ifBlank { "Voided at counter" }}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = RedDanger,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Discount Audit Report
        ReportSectionHeader(
            icon = Icons.Rounded.Discount,
            title = "Discount Audit Report (${snapshot.discountRows.size})",
            subtitle = "Total granted: ${BillingCalculator.formatInr(snapshot.kpi.totalDiscounts)} · Tap row to open bill",
            accent = Amber
        )
        if (snapshot.discountRows.isEmpty()) {
            EmptyReportBanner("No discounted bills in this period.")
        } else {
            snapshot.discountRows.forEach { d ->
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AmberBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audit_discount_${d.invoice.invoiceNumber}")
                        .clickable { onOpenInvoice(d.invoice) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${d.invoice.invoiceNumber} (${d.discountLabel})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate900
                                )
                                Text(
                                    text = "${d.invoice.orderMeta} · ${BillingCalculator.formatTimestamp(d.invoice.timestampMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate500
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "-${BillingCalculator.formatInr(d.discountAmount)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberDark
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open discounted bill ${d.invoice.invoiceNumber}",
                                    tint = Slate400
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Reason: ${d.reason}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate700
                            )
                            Text(
                                text = "Approved: ${d.approvedBy}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate600
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ItemAndCategoryTab(
    snapshot: ReportAnalyticsSnapshot,
    onOpenInvoice: (InvoiceRecord) -> Unit,
    onOpenItemDetail: (ItemSalesStat) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Category-wise Revenue
        ReportSectionHeader(
            icon = Icons.Rounded.Category,
            title = "Category-Wise Revenue (${snapshot.categoryRevenues.size})",
            subtitle = "Revenue share across menu or medicine groups",
            accent = MaterialTheme.colorScheme.primary
        )
        if (snapshot.categoryRevenues.isEmpty()) {
            EmptyReportBanner("No category sales in selected period.")
        } else {
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Slate200)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    snapshot.categoryRevenues.forEach { cat ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = cat.latestInvoice != null) {
                                    cat.latestInvoice?.let(onOpenInvoice)
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${cat.category} (${cat.qtySold} sold)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Slate900
                                )
                                Text(
                                    text = "${BillingCalculator.formatInr(cat.revenue, false)} (${cat.sharePercent.toInt()}%)",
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
                                val frac = (cat.sharePercent / 100.0).toFloat().coerceIn(0.03f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .height(8.dp)
                                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Top Selling Items
        ReportSectionHeader(
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            title = "Top-Selling Items (${snapshot.topItems.size})",
            subtitle = "Ranked by revenue · Tap item to view details / bill",
            accent = Emerald
        )
        if (snapshot.topItems.isEmpty()) {
            EmptyReportBanner("No item sales recorded in selected period.")
        } else {
            snapshot.topItems.take(12).forEachIndexed { idx, item ->
                ItemStatRowCard(
                    rankLabel = "#${idx + 1}",
                    stat = item,
                    accentColor = Emerald,
                    onClick = { onOpenItemDetail(item) }
                )
            }
        }

        // 3. Slow-Moving / Dead Stock
        ReportSectionHeader(
            icon = Icons.Rounded.Inventory2,
            title = "Slow-Moving & Dead Stock",
            subtitle = "Lowest velocity catalog items with remaining inventory",
            accent = Amber
        )
        if (snapshot.slowMovingItems.isEmpty()) {
            EmptyReportBanner("No catalog items found.")
        } else {
            snapshot.slowMovingItems.take(12).forEach { item ->
                ItemStatRowCard(
                    rankLabel = if (item.qtySold == 0) "DEAD" else "SLOW",
                    stat = item,
                    accentColor = if (item.qtySold == 0) RedDanger else Amber,
                    onClick = { onOpenItemDetail(item) }
                )
            }
        }
    }
}

@Composable
private fun ItemStatRowCard(
    rankLabel: String,
    stat: ItemSalesStat,
    accentColor: Color,
    onClick: () -> Unit
) {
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = accentColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = rankLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stat.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${stat.category} · Sold: ${stat.qtySold} · Stock: ${stat.currentStock.toInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500
                )
            }
            Text(
                text = BillingCalculator.formatInr(stat.revenue, false),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Slate900
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Inspect ${stat.name}",
                tint = Slate400
            )
        }
    }
}

@Composable
fun ReportSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(accent.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Slate900
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Slate500
            )
        }
    }
}

@Composable
fun EmptyReportBanner(message: String) {
    Surface(
        color = PureWhite,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = Slate400,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = Slate500
            )
        }
    }
}

@Composable
private fun MetricMiniLabel(label: String, value: String) {
    Column {
        Text(label, fontSize = 10.sp, color = Slate500)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
    }
}

@Composable
private fun PaymentSplitPill(text: String, bg: Color, fg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
