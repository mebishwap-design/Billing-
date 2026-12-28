package com.example.domain

import com.example.data.CashDrawerEntry
import com.example.data.CashEntryType
import com.example.data.CatalogItem
import com.example.data.DiningTable
import com.example.data.IndustryMode
import com.example.data.InvoiceRecord
import com.example.data.KotLogRecord
import com.example.data.KotStatus
import com.example.data.PaymentMethod
import com.example.data.StaffMember
import com.example.data.SupplierDueRecord
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.round

enum class DateRangePreset(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    CUSTOM("Custom Range")
}

enum class PaymentFilter(val label: String) {
    ALL("All"),
    CASH("Cash"),
    UPI("UPI"),
    CARD("Card"),
    CREDIT("Credit/Due")
}

enum class SalesGranularity(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

enum class ReportSectionTab(val label: String) {
    SALES("Sales"),
    AUDIT("Audit"),
    ITEMS("Items"),
    TAX_Z("Tax & Z"),
    BUSINESS("Insights")
}

data class ReportKpiSummary(
    val grossSales: Double,
    val netSales: Double,
    val totalBills: Int,
    val averageBillValue: Double,
    val totalDiscounts: Double,
    val totalVoidAmount: Double,
    val voidBillCount: Int,
    val totalGst: Double
)

data class SalesBucketRow(
    val bucketKey: String,
    val label: String,
    val shortLabel: String,
    val billCount: Int,
    val grossSales: Double,
    val gstAmount: Double,
    val discountAmount: Double,
    val netSales: Double,
    val cashAmount: Double,
    val upiAmount: Double,
    val cardAmount: Double,
    val creditAmount: Double,
    val invoices: List<InvoiceRecord>
)

data class DiscountAuditRow(
    val invoice: InvoiceRecord,
    val discountLabel: String,
    val discountAmount: Double,
    val reason: String,
    val approvedBy: String
)

data class ItemSalesStat(
    val name: String,
    val sku: String,
    val category: String,
    val qtySold: Int,
    val revenue: Double,
    val currentStock: Double,
    val latestInvoice: InvoiceRecord?
)

data class CategoryRevenueRow(
    val category: String,
    val itemCount: Int,
    val qtySold: Int,
    val revenue: Double,
    val sharePercent: Double,
    val latestInvoice: InvoiceRecord?
)

data class GstSlabSummaryRow(
    val gstRatePercent: Double,
    val taxableAmount: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val totalTax: Double
)

data class ZReportSummary(
    val openingCash: Double,
    val cashSales: Double,
    val cashIn: Double,
    val cashOut: Double,
    val expectedClosingCash: Double,
    val upiTotal: Double,
    val cardTotal: Double,
    val creditTotal: Double,
    val totalCollected: Double,
    val entries: List<CashDrawerEntry>
)

data class StaffPerformanceRow(
    val staffName: String,
    val roleLabel: String,
    val billCount: Int,
    val netSales: Double,
    val avgBill: Double,
    val discountGiven: Double,
    val voidCount: Int,
    val latestInvoice: InvoiceRecord?
)

data class OrderChannelSplitRow(
    val channelLabel: String,
    val billCount: Int,
    val netSales: Double,
    val sharePercent: Double,
    val invoices: List<InvoiceRecord>
)

data class TableTurnoverRow(
    val tableLabel: String,
    val seats: Int,
    val ordersCount: Int,
    val totalRevenue: Double,
    val avgCheck: Double,
    val currentStatus: String,
    val latestInvoice: InvoiceRecord?
)

data class PeakHourBucket(
    val hour24: Int,
    val label: String,
    val billCount: Int,
    val netSales: Double,
    val invoices: List<InvoiceRecord>
)

enum class ExpiryAlertBucket(val label: String) {
    EXPIRED("Expired"),
    DAYS_30("≤ 30 Days"),
    DAYS_60("31–60 Days"),
    DAYS_90("61–90 Days"),
    SAFE("> 90 Days")
}

data class ExpiryAlertRow(
    val item: CatalogItem,
    val bucket: ExpiryAlertBucket,
    val daysRemaining: Long,
    val stockStrips: Int,
    val stockValueMrp: Double,
    val stockValueCost: Double
)

data class BatchValuationRow(
    val item: CatalogItem,
    val batchNumber: String,
    val expiryDate: String,
    val strips: Int,
    val looseTabs: Int,
    val purchaseValue: Double,
    val mrpValue: Double,
    val marginPercent: Double
)

data class ScheduleHRegisterRow(
    val invoice: InvoiceRecord,
    val medicineName: String,
    val batchNumber: String,
    val expiryDate: String,
    val qtyLabel: String,
    val doctorPatientRef: String,
    val dispensedBy: String
)

data class ReportAnalyticsSnapshot(
    val mode: IndustryMode,
    val rangeLabel: String,
    val startMs: Long,
    val endMs: Long,
    val matchingInvoices: List<InvoiceRecord>,
    val activeInvoices: List<InvoiceRecord>,
    val voidedInvoices: List<InvoiceRecord>,
    val voidedKots: List<KotLogRecord>,
    val allKotsInRange: List<KotLogRecord>,
    val discountRows: List<DiscountAuditRow>,
    val kpi: ReportKpiSummary,
    val dailyBuckets: List<SalesBucketRow>,
    val weeklyBuckets: List<SalesBucketRow>,
    val monthlyBuckets: List<SalesBucketRow>,
    val topItems: List<ItemSalesStat>,
    val slowMovingItems: List<ItemSalesStat>,
    val categoryRevenues: List<CategoryRevenueRow>,
    val gstSlabs: List<GstSlabSummaryRow>,
    val zReport: ZReportSummary,
    val staffPerformance: List<StaffPerformanceRow>,
    // Restaurant-specific
    val channelSplits: List<OrderChannelSplitRow>,
    val tableTurnovers: List<TableTurnoverRow>,
    val peakHours: List<PeakHourBucket>,
    // Pharmacy-specific
    val expiryAlerts: List<ExpiryAlertRow>,
    val batchValuations: List<BatchValuationRow>,
    val scheduleHRegister: List<ScheduleHRegisterRow>,
    val supplierDues: List<SupplierDueRecord>
)

object ReportsAnalyticsEngine {

    fun resolveDateRange(
        preset: DateRangePreset,
        customStartMs: Long?,
        customEndMs: Long?,
        nowMs: Long = System.currentTimeMillis()
    ): Triple<Long, Long, String> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        fun startOfDay(c: Calendar): Long {
            c.set(Calendar.HOUR_OF_DAY, 0)
            c.set(Calendar.MINUTE, 0)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            return c.timeInMillis
        }
        fun endOfDay(c: Calendar): Long {
            c.set(Calendar.HOUR_OF_DAY, 23)
            c.set(Calendar.MINUTE, 59)
            c.set(Calendar.SECOND, 59)
            c.set(Calendar.MILLISECOND, 999)
            return c.timeInMillis
        }

        val fmt = SimpleDateFormat("dd MMM", Locale.US)
        return when (preset) {
            DateRangePreset.TODAY -> {
                val s = startOfDay(cal.clone() as Calendar)
                val e = endOfDay(cal.clone() as Calendar)
                Triple(s, e, "Today (${fmt.format(Date(s))})")
            }
            DateRangePreset.YESTERDAY -> {
                val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
                val s = startOfDay(c.clone() as Calendar)
                val e = endOfDay(c.clone() as Calendar)
                Triple(s, e, "Yesterday (${fmt.format(Date(s))})")
            }
            DateRangePreset.THIS_WEEK -> {
                val end = endOfDay(cal.clone() as Calendar)
                val startCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -6) }
                val s = startOfDay(startCal)
                Triple(s, end, "Last 7 Days (${fmt.format(Date(s))} – ${fmt.format(Date(end))})")
            }
            DateRangePreset.THIS_MONTH -> {
                val end = endOfDay(cal.clone() as Calendar)
                val startCal = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
                val s = startOfDay(startCal)
                val monthName = SimpleDateFormat("MMM yyyy", Locale.US).format(Date(s))
                Triple(s, end, "This Month ($monthName)")
            }
            DateRangePreset.CUSTOM -> {
                val rawS = customStartMs ?: startOfDay((cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -6) })
                val rawE = customEndMs ?: endOfDay(cal.clone() as Calendar)
                val s = minOf(rawS, rawE)
                val eCal = Calendar.getInstance().apply { timeInMillis = maxOf(rawS, rawE) }
                val e = endOfDay(eCal)
                Triple(s, e, "${fmt.format(Date(s))} – ${fmt.format(Date(e))}")
            }
        }
    }

    fun compute(
        mode: IndustryMode,
        invoices: List<InvoiceRecord>,
        catalog: List<CatalogItem>,
        staffMembers: List<StaffMember>,
        tables: List<DiningTable>,
        kotLogs: List<KotLogRecord>,
        cashEntries: List<CashDrawerEntry>,
        supplierDues: List<SupplierDueRecord>,
        preset: DateRangePreset,
        customStartMs: Long?,
        customEndMs: Long?,
        paymentFilter: PaymentFilter
    ): ReportAnalyticsSnapshot {
        val (startMs, endMs, rangeLabel) = resolveDateRange(preset, customStartMs, customEndMs)
        val inDateRange = invoices.filter { it.timestampMs in startMs..endMs }

        val matching = inDateRange.filter { inv -> matchesPaymentFilter(inv, paymentFilter) }
        val activeInvoices = matching.filterNot { it.isVoided }
        val voidedInvoices = matching.filter { it.isVoided }

        val allKotsInRange = kotLogs.filter { it.timestampMs in startMs..endMs }
        val voidedKots = allKotsInRange.filter { it.status == KotStatus.VOIDED }

        val grossSales = round2(activeInvoices.sumOf { it.subtotal })
        val netSales = round2(activeInvoices.sumOf { effectiveAmountForFilter(it, paymentFilter) })
        val totalBills = activeInvoices.size
        val avgBill = if (totalBills > 0) round2(netSales / totalBills) else 0.0
        val totalDiscounts = round2(activeInvoices.sumOf { it.totalDiscount })
        val totalVoidAmount = round2(voidedInvoices.sumOf { it.grandTotal })
        val totalGst = round2(activeInvoices.sumOf { it.cgstAmount + it.sgstAmount })

        val kpi = ReportKpiSummary(
            grossSales = grossSales,
            netSales = netSales,
            totalBills = totalBills,
            averageBillValue = avgBill,
            totalDiscounts = totalDiscounts,
            totalVoidAmount = totalVoidAmount,
            voidBillCount = voidedInvoices.size,
            totalGst = totalGst
        )

        val discountRows = activeInvoices
            .filter { it.totalDiscount > 0.0 }
            .map { inv ->
                DiscountAuditRow(
                    invoice = inv,
                    discountLabel = inv.discountLabel.ifBlank { formatInrShort(inv.totalDiscount) },
                    discountAmount = round2(inv.totalDiscount),
                    reason = inv.discountReason.ifBlank { "Counter discount" },
                    approvedBy = inv.discountApprovedBy.ifBlank { inv.cashierName.ifBlank { "Owner" } }
                )
            }

        val dailyBuckets = buildBuckets(activeInvoices, SalesGranularity.DAILY, paymentFilter)
        val weeklyBuckets = buildBuckets(activeInvoices, SalesGranularity.WEEKLY, paymentFilter)
        val monthlyBuckets = buildBuckets(activeInvoices, SalesGranularity.MONTHLY, paymentFilter)

        val (topItems, slowMovingItems, categoryRevenues) = buildItemAndCategoryStats(
            activeInvoices = activeInvoices,
            catalog = catalog
        )

        val gstSlabs = buildGstSlabs(activeInvoices)

        val cashInRange = cashEntries.filter { it.timestampMs in startMs..endMs }
        val zReport = buildZReport(activeInvoices, cashInRange)

        val staffPerformance = buildStaffPerformance(matching, staffMembers)

        val channelSplits = buildChannelSplits(activeInvoices)
        val tableTurnovers = buildTableTurnovers(activeInvoices, tables)
        val peakHours = buildPeakHours(activeInvoices)

        val (expiryAlerts, batchValuations) = buildPharmacyStockReports(catalog)
        val scheduleHRegister = buildScheduleHRegister(activeInvoices)

        return ReportAnalyticsSnapshot(
            mode = mode,
            rangeLabel = rangeLabel,
            startMs = startMs,
            endMs = endMs,
            matchingInvoices = matching,
            activeInvoices = activeInvoices,
            voidedInvoices = voidedInvoices,
            voidedKots = voidedKots,
            allKotsInRange = allKotsInRange,
            discountRows = discountRows,
            kpi = kpi,
            dailyBuckets = dailyBuckets,
            weeklyBuckets = weeklyBuckets,
            monthlyBuckets = monthlyBuckets,
            topItems = topItems,
            slowMovingItems = slowMovingItems,
            categoryRevenues = categoryRevenues,
            gstSlabs = gstSlabs,
            zReport = zReport,
            staffPerformance = staffPerformance,
            channelSplits = channelSplits,
            tableTurnovers = tableTurnovers,
            peakHours = peakHours,
            expiryAlerts = expiryAlerts,
            batchValuations = batchValuations,
            scheduleHRegister = scheduleHRegister,
            supplierDues = supplierDues
        )
    }

    private fun matchesPaymentFilter(inv: InvoiceRecord, filter: PaymentFilter): Boolean {
        val target = when (filter) {
            PaymentFilter.ALL -> return true
            PaymentFilter.CASH -> PaymentMethod.CASH
            PaymentFilter.UPI -> PaymentMethod.UPI
            PaymentFilter.CARD -> PaymentMethod.CARD
            PaymentFilter.CREDIT -> PaymentMethod.CREDIT
        }
        return inv.paymentMethod == target || inv.paymentSplits.any { it.method == target }
    }

    private fun effectiveAmountForFilter(inv: InvoiceRecord, filter: PaymentFilter): Double {
        if (filter == PaymentFilter.ALL) return inv.grandTotal
        val target = when (filter) {
            PaymentFilter.CASH -> PaymentMethod.CASH
            PaymentFilter.UPI -> PaymentMethod.UPI
            PaymentFilter.CARD -> PaymentMethod.CARD
            PaymentFilter.CREDIT -> PaymentMethod.CREDIT
            PaymentFilter.ALL -> return inv.grandTotal
        }
        val splitSum = inv.paymentSplits.filter { it.method == target }.sumOf { it.amount }
        return if (splitSum > 0.0) splitSum else if (inv.paymentMethod == target) inv.grandTotal else 0.0
    }

    private fun splitTotals(inv: InvoiceRecord): QuadDouble {
        var cash = 0.0
        var upi = 0.0
        var card = 0.0
        var credit = 0.0
        val splits = inv.paymentSplits.ifEmpty { listOf(com.example.data.PaymentSplit(inv.paymentMethod, inv.grandTotal)) }
        splits.forEach { sp ->
            when (sp.method) {
                PaymentMethod.CASH -> cash += sp.amount
                PaymentMethod.UPI -> upi += sp.amount
                PaymentMethod.CARD -> card += sp.amount
                PaymentMethod.CREDIT -> credit += sp.amount
                PaymentMethod.SPLIT -> Unit
            }
        }
        return QuadDouble(cash, upi, card, credit)
    }

    private fun buildBuckets(
        invoices: List<InvoiceRecord>,
        granularity: SalesGranularity,
        paymentFilter: PaymentFilter
    ): List<SalesBucketRow> {
        val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayLblFmt = SimpleDateFormat("dd MMM", Locale.US)
        val monthKeyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val monthLblFmt = SimpleDateFormat("MMM yyyy", Locale.US)

        data class KeyedInv(val key: String, val label: String, val shortLabel: String, val sortKey: Long, val inv: InvoiceRecord)

        val keyed = invoices.map { inv ->
            val cal = Calendar.getInstance().apply { timeInMillis = inv.timestampMs }
            when (granularity) {
                SalesGranularity.DAILY -> {
                    val key = dayKeyFmt.format(Date(inv.timestampMs))
                    val lbl = dayLblFmt.format(Date(inv.timestampMs))
                    cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
                    KeyedInv(key, lbl, lbl, cal.timeInMillis, inv)
                }
                SalesGranularity.WEEKLY -> {
                    val weekCal = (cal.clone() as Calendar).apply {
                        firstDayOfWeek = Calendar.MONDAY
                        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                    }
                    val endWeekCal = (weekCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
                    val key = "W_${dayKeyFmt.format(weekCal.time)}"
                    val lbl = "${dayLblFmt.format(weekCal.time)} – ${dayLblFmt.format(endWeekCal.time)}"
                    val shortLbl = "Wk ${dayLblFmt.format(weekCal.time)}"
                    KeyedInv(key, lbl, shortLbl, weekCal.timeInMillis, inv)
                }
                SalesGranularity.MONTHLY -> {
                    val key = monthKeyFmt.format(Date(inv.timestampMs))
                    val lbl = monthLblFmt.format(Date(inv.timestampMs))
                    cal.set(Calendar.DAY_OF_MONTH, 1); cal.set(Calendar.HOUR_OF_DAY, 0)
                    KeyedInv(key, lbl, lbl.take(3), cal.timeInMillis, inv)
                }
            }
        }

        return keyed.groupBy { it.key }
            .values
            .sortedBy { it.first().sortKey }
            .map { group ->
                val list = group.map { it.inv }
                var cash = 0.0; var upi = 0.0; var card = 0.0; var credit = 0.0
                list.forEach { inv ->
                    val q = splitTotals(inv)
                    cash += q.a; upi += q.b; card += q.c; credit += q.d
                }
                SalesBucketRow(
                    bucketKey = group.first().key,
                    label = group.first().label,
                    shortLabel = group.first().shortLabel,
                    billCount = list.size,
                    grossSales = round2(list.sumOf { it.subtotal }),
                    gstAmount = round2(list.sumOf { it.cgstAmount + it.sgstAmount }),
                    discountAmount = round2(list.sumOf { it.totalDiscount }),
                    netSales = round2(list.sumOf { effectiveAmountForFilter(it, paymentFilter) }),
                    cashAmount = round2(cash),
                    upiAmount = round2(upi),
                    cardAmount = round2(card),
                    creditAmount = round2(credit),
                    invoices = list.sortedByDescending { it.timestampMs }
                )
            }
    }

    private fun buildItemAndCategoryStats(
        activeInvoices: List<InvoiceRecord>,
        catalog: List<CatalogItem>
    ): Triple<List<ItemSalesStat>, List<ItemSalesStat>, List<CategoryRevenueRow>> {
        val catBySku = catalog.associateBy { it.sku }
        val catByName = catalog.associateBy { it.name.lowercase() }

        data class Accum(
            val name: String,
            val sku: String,
            val category: String,
            var qty: Int = 0,
            var rev: Double = 0.0,
            var latestInv: InvoiceRecord? = null
        )

        val itemMap = linkedMapOf<String, Accum>()
        activeInvoices.sortedByDescending { it.timestampMs }.forEach { inv ->
            inv.items.forEach { line ->
                val matchedCat = catBySku[line.sku] ?: catByName[line.name.lowercase()]
                val resolvedCategory = line.category.ifBlank { matchedCat?.category ?: "General" }
                val key = line.name.lowercase()
                val acc = itemMap.getOrPut(key) {
                    Accum(
                        name = line.name,
                        sku = line.sku.ifBlank { matchedCat?.sku ?: "" },
                        category = resolvedCategory
                    )
                }
                acc.qty += line.qty
                acc.rev += line.lineTotal
                if (acc.latestInv == null) acc.latestInv = inv
            }
        }

        val topItems = itemMap.values
            .map { acc ->
                val catItem = catBySku[acc.sku] ?: catByName[acc.name.lowercase()]
                ItemSalesStat(
                    name = acc.name,
                    sku = acc.sku,
                    category = acc.category,
                    qtySold = acc.qty,
                    revenue = round2(acc.rev),
                    currentStock = catItem?.stockUnits ?: 0.0,
                    latestInvoice = acc.latestInv
                )
            }
            .sortedByDescending { it.revenue }

        val slowMoving = catalog.map { catItem ->
            val soldAcc = itemMap[catItem.name.lowercase()]
            ItemSalesStat(
                name = catItem.name,
                sku = catItem.sku,
                category = catItem.category,
                qtySold = soldAcc?.qty ?: 0,
                revenue = round2(soldAcc?.rev ?: 0.0),
                currentStock = catItem.stockUnits,
                latestInvoice = soldAcc?.latestInv
            )
        }.sortedWith(compareBy<ItemSalesStat> { it.qtySold }.thenByDescending { it.currentStock })

        val totalItemRev = topItems.sumOf { it.revenue }.coerceAtLeast(1.0)
        val catRows = topItems.groupBy { it.category }.map { (category, items) ->
            val rev = round2(items.sumOf { it.revenue })
            CategoryRevenueRow(
                category = category,
                itemCount = items.size,
                qtySold = items.sumOf { it.qtySold },
                revenue = rev,
                sharePercent = round2((rev / totalItemRev) * 100.0),
                latestInvoice = items.firstOrNull { it.latestInvoice != null }?.latestInvoice
            )
        }.sortedByDescending { it.revenue }

        return Triple(topItems, slowMoving, catRows)
    }

    private fun buildGstSlabs(activeInvoices: List<InvoiceRecord>): List<GstSlabSummaryRow> {
        data class SlabAcc(var taxable: Double = 0.0, var tax: Double = 0.0)
        val slabs = linkedMapOf<Double, SlabAcc>()

        activeInvoices.forEach { inv ->
            val lineTotalSum = inv.items.sumOf { it.lineTotal }.coerceAtLeast(0.01)
            val totalInvTax = inv.cgstAmount + inv.sgstAmount
            val invTaxable = (inv.grandTotal - totalInvTax - inv.roundOff).coerceAtLeast(0.0)
            inv.items.forEach { line ->
                val ratio = (line.lineTotal / lineTotalSum).coerceIn(0.0, 1.0)
                val acc = slabs.getOrPut(line.gstPercent) { SlabAcc() }
                acc.taxable += invTaxable * ratio
                acc.tax += totalInvTax * ratio
            }
        }

        return slabs.entries
            .sortedBy { it.key }
            .map { (rate, acc) ->
                val halfTax = round2(acc.tax / 2.0)
                GstSlabSummaryRow(
                    gstRatePercent = rate,
                    taxableAmount = round2(acc.taxable),
                    cgstAmount = halfTax,
                    sgstAmount = halfTax,
                    totalTax = round2(halfTax * 2.0)
                )
            }
    }

    private fun buildZReport(
        activeInvoices: List<InvoiceRecord>,
        cashEntries: List<CashDrawerEntry>
    ): ZReportSummary {
        var cashSales = 0.0
        var upiTotal = 0.0
        var cardTotal = 0.0
        var creditTotal = 0.0
        activeInvoices.forEach { inv ->
            val q = splitTotals(inv)
            cashSales += q.a
            upiTotal += q.b
            cardTotal += q.c
            creditTotal += q.d
        }
        val openingCash = round2(cashEntries.filter { it.type == CashEntryType.OPENING_FLOAT }.sumOf { it.amount })
        val cashIn = round2(cashEntries.filter { it.type == CashEntryType.CASH_IN }.sumOf { it.amount })
        val cashOut = round2(cashEntries.filter { it.type == CashEntryType.CASH_OUT }.sumOf { it.amount })
        val expectedClosing = round2(openingCash + cashSales + cashIn - cashOut)

        return ZReportSummary(
            openingCash = openingCash,
            cashSales = round2(cashSales),
            cashIn = cashIn,
            cashOut = cashOut,
            expectedClosingCash = expectedClosing,
            upiTotal = round2(upiTotal),
            cardTotal = round2(cardTotal),
            creditTotal = round2(creditTotal),
            totalCollected = round2(cashSales + upiTotal + cardTotal + creditTotal),
            entries = cashEntries.sortedByDescending { it.timestampMs }
        )
    }

    private fun buildStaffPerformance(
        allMatchingInvoices: List<InvoiceRecord>,
        staffMembers: List<StaffMember>
    ): List<StaffPerformanceRow> {
        val roleByName = staffMembers.associate { it.name.lowercase() to it.displayRole }
        val grouped = allMatchingInvoices.groupBy { it.cashierName.ifBlank { "Counter Staff" } }
        return grouped.map { (name, list) ->
            val active = list.filterNot { it.isVoided }
            val net = round2(active.sumOf { it.grandTotal })
            StaffPerformanceRow(
                staffName = name,
                roleLabel = roleByName[name.lowercase()] ?: "Staff",
                billCount = active.size,
                netSales = net,
                avgBill = if (active.isNotEmpty()) round2(net / active.size) else 0.0,
                discountGiven = round2(active.sumOf { it.totalDiscount }),
                voidCount = list.count { it.isVoided },
                latestInvoice = active.maxByOrNull { it.timestampMs } ?: list.maxByOrNull { it.timestampMs }
            )
        }.sortedByDescending { it.netSales }
    }

    private fun buildChannelSplits(activeInvoices: List<InvoiceRecord>): List<OrderChannelSplitRow> {
        val total = activeInvoices.sumOf { it.grandTotal }.coerceAtLeast(1.0)
        val channels = listOf("Dine-In", "Takeaway", "Delivery")
        return channels.map { channel ->
            val list = activeInvoices.filter {
                when (channel) {
                    "Dine-In" -> it.orderMeta.startsWith("Dine-In", ignoreCase = true)
                    "Takeaway" -> it.orderMeta.contains("Takeaway", ignoreCase = true)
                    else -> it.orderMeta.contains("Delivery", ignoreCase = true)
                }
            }
            val rev = round2(list.sumOf { it.grandTotal })
            OrderChannelSplitRow(
                channelLabel = channel,
                billCount = list.size,
                netSales = rev,
                sharePercent = round2((rev / total) * 100.0),
                invoices = list.sortedByDescending { it.timestampMs }
            )
        }
    }

    private fun buildTableTurnovers(
        activeInvoices: List<InvoiceRecord>,
        tables: List<DiningTable>
    ): List<TableTurnoverRow> {
        return tables.map { tbl ->
            val matching = activeInvoices.filter {
                it.orderMeta.contains("Dine-In", ignoreCase = true) &&
                    Regex("\\b${Regex.escape(tbl.label)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(it.orderMeta)
            }
            val rev = round2(matching.sumOf { it.grandTotal })
            TableTurnoverRow(
                tableLabel = tbl.label,
                seats = tbl.seats,
                ordersCount = matching.size,
                totalRevenue = rev,
                avgCheck = if (matching.isNotEmpty()) round2(rev / matching.size) else 0.0,
                currentStatus = tbl.status.label,
                latestInvoice = matching.maxByOrNull { it.timestampMs }
            )
        }.sortedWith(compareByDescending<TableTurnoverRow> { it.totalRevenue }.thenBy { it.tableLabel })
    }

    private fun buildPeakHours(activeInvoices: List<InvoiceRecord>): List<PeakHourBucket> {
        val byHour = activeInvoices.groupBy { inv ->
            Calendar.getInstance().apply { timeInMillis = inv.timestampMs }.get(Calendar.HOUR_OF_DAY)
        }
        return byHour.entries
            .sortedBy { it.key }
            .map { (hour, list) ->
                val amPm = if (hour < 12) "AM" else "PM"
                val hr12 = when {
                    hour == 0 -> 12
                    hour > 12 -> hour - 12
                    else -> hour
                }
                PeakHourBucket(
                    hour24 = hour,
                    label = "$hr12 $amPm",
                    billCount = list.size,
                    netSales = round2(list.sumOf { it.grandTotal }),
                    invoices = list.sortedByDescending { it.timestampMs }
                )
            }
    }

    private fun buildPharmacyStockReports(
        catalog: List<CatalogItem>
    ): Pair<List<ExpiryAlertRow>, List<BatchValuationRow>> {
        val nowMs = System.currentTimeMillis()
        val alerts = mutableListOf<ExpiryAlertRow>()
        val batches = mutableListOf<BatchValuationRow>()

        catalog.forEach { item ->
            val strips = item.fullStripsInStock
            val totalMrpVal = round2((item.stockUnits / item.tabletsPerStrip.coerceAtLeast(1)) * item.price)
            val costUnit = if (item.purchasePrice > 0.0) item.purchasePrice else item.price * 0.72
            val totalCostVal = round2((item.stockUnits / item.tabletsPerStrip.coerceAtLeast(1)) * costUnit)
            val marginPct = if (item.price > 0.0) round2(((item.price - costUnit) / item.price) * 100.0) else 0.0

            batches += BatchValuationRow(
                item = item,
                batchNumber = item.batchNumber.ifBlank { "—" },
                expiryDate = BillingCalculator.formatExpiryDisplay(item.expiryDate),
                strips = strips,
                looseTabs = (item.stockUnits % item.tabletsPerStrip.coerceAtLeast(1)).toInt(),
                purchaseValue = totalCostVal,
                mrpValue = totalMrpVal,
                marginPercent = marginPct
            )

            val daysRemaining = computeDaysUntilExpiry(item.expiryDate, nowMs)
            val bucket = when {
                daysRemaining == null -> ExpiryAlertBucket.SAFE
                daysRemaining < 0 -> ExpiryAlertBucket.EXPIRED
                daysRemaining <= 30 -> ExpiryAlertBucket.DAYS_30
                daysRemaining <= 60 -> ExpiryAlertBucket.DAYS_60
                daysRemaining <= 90 -> ExpiryAlertBucket.DAYS_90
                else -> ExpiryAlertBucket.SAFE
            }
            alerts += ExpiryAlertRow(
                item = item,
                bucket = bucket,
                daysRemaining = daysRemaining ?: 365L,
                stockStrips = strips,
                stockValueMrp = totalMrpVal,
                stockValueCost = totalCostVal
            )
        }

        val sortedAlerts = alerts.sortedWith(
            compareBy<ExpiryAlertRow> { it.bucket.ordinal }.thenBy { it.daysRemaining }
        )
        val sortedBatches = batches.sortedByDescending { it.mrpValue }
        return sortedAlerts to sortedBatches
    }

    private fun buildScheduleHRegister(activeInvoices: List<InvoiceRecord>): List<ScheduleHRegisterRow> {
        return activeInvoices
            .sortedByDescending { it.timestampMs }
            .flatMap { inv ->
                inv.items.filter { it.isScheduleH }.map { line ->
                    ScheduleHRegisterRow(
                        invoice = inv,
                        medicineName = line.name,
                        batchNumber = line.batchNumber.ifBlank { "—" },
                        expiryDate = BillingCalculator.formatExpiryDisplay(line.expiryDate),
                        qtyLabel = "${line.qty} ${line.unitLabel}",
                        doctorPatientRef = inv.customerOrRef.ifBlank { inv.orderMeta },
                        dispensedBy = inv.cashierName.ifBlank { "Pharmacist" }
                    )
                }
            }
    }

    private fun computeDaysUntilExpiry(expiryStr: String, nowMs: Long): Long? {
        if (expiryStr.isBlank()) return null
        return runCatching {
            val cal = Calendar.getInstance()
            val parts = expiryStr.trim().split("-")
            if (parts.size >= 3) {
                cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt(), 23, 59, 59)
            } else if (parts.size == 2) {
                cal.set(parts[0].toInt(), parts[1].toInt() - 1, 1, 23, 59, 59)
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
            } else {
                return null
            }
            (cal.timeInMillis - nowMs) / 86_400_000L
        }.getOrNull()
    }

    private fun formatInrShort(amount: Double): String = BillingCalculator.formatInr(amount, showDecimals = false)

    private fun round2(v: Double): Double = round(v * 100.0) / 100.0

    private data class QuadDouble(val a: Double, val b: Double, val c: Double, val d: Double)
}
