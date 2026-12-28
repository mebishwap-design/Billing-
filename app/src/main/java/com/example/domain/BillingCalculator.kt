package com.example.domain

import com.example.data.BillingSummary
import com.example.data.CartLineItem
import com.example.data.DiscountType
import com.example.data.ExpiryStatus
import com.example.data.IndustryMode
import com.example.data.InvoiceRecord
import com.example.data.SerializedLineItem
import com.example.data.StoreProfile
import com.example.data.UnitType
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.round

object BillingCalculator {

    private val currencyFormat = DecimalFormat("#,##0.00")
    private val rupeeIntFormat = DecimalFormat("#,##0")

    fun formatInr(amount: Double, showDecimals: Boolean = true): String {
        val fmt = if (showDecimals) currencyFormat else rupeeIntFormat
        return "₹${fmt.format(amount)}"
    }

    fun calculate(
        items: List<CartLineItem>,
        billDiscountValue: Double,
        billDiscountType: DiscountType,
        overrideGstPercent: Double? = null,
        taxInclusive: Boolean = false
    ): BillingSummary {
        if (items.isEmpty()) {
            return BillingSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        }

        val subtotal = items.sumOf { it.grossAmount }
        val itemDiscounts = items.sumOf { it.discountAmount }
        val afterItemDiscounts = (subtotal - itemDiscounts).coerceAtLeast(0.0)

        val billDiscountAmount = when (billDiscountType) {
            DiscountType.PERCENT -> (afterItemDiscounts * billDiscountValue.coerceIn(0.0, 100.0)) / 100.0
            DiscountType.FLAT -> billDiscountValue.coerceIn(0.0, afterItemDiscounts)
        }

        val netAfterDiscount = (afterItemDiscounts - billDiscountAmount).coerceAtLeast(0.0)
        val scale = if (afterItemDiscounts > 0.0) netAfterDiscount / afterItemDiscounts else 0.0

        var totalGst = 0.0
        var taxableTotal = 0.0
        for (line in items) {
            val lineNet = line.taxableAmount * scale
            val rate = overrideGstPercent ?: line.item.gstPercent
            if (taxInclusive && rate > 0.0) {
                val base = lineNet / (1.0 + rate / 100.0)
                taxableTotal += base
                totalGst += (lineNet - base)
            } else {
                taxableTotal += lineNet
                totalGst += lineNet * (rate / 100.0)
            }
        }

        val cgst = round2(totalGst / 2.0)
        val sgst = round2(totalGst / 2.0)
        val rawTotal = if (taxInclusive) netAfterDiscount else taxableTotal + cgst + sgst
        val grandTotal = round(rawTotal)
        val roundOff = round2(grandTotal - rawTotal)
        val effectiveGst = if (taxableTotal > 0.0) round2((totalGst / taxableTotal) * 100.0) else 0.0

        return BillingSummary(
            subtotal = round2(subtotal),
            itemDiscounts = round2(itemDiscounts),
            billDiscountAmount = round2(billDiscountAmount),
            taxableTotal = round2(taxableTotal),
            cgstAmount = cgst,
            sgstAmount = sgst,
            rawTotal = round2(rawTotal),
            roundOff = roundOff,
            grandTotal = grandTotal,
            effectiveGstPercent = effectiveGst
        )
    }

    fun toSerializedLines(
        items: List<CartLineItem>,
        overrideGstPercent: Double? = null
    ): List<SerializedLineItem> = items.map { line ->
        val unitLabel = when (line.item.mode) {
            IndustryMode.PHARMACY -> if (line.selectedUnit == UnitType.LOOSE) "Tab" else "Strip"
            IndustryMode.RESTAURANT -> "Plate"
        }
        SerializedLineItem(
            name = line.item.name,
            sku = line.item.sku,
            qty = line.quantity,
            unitLabel = unitLabel,
            unitPrice = round2(line.unitPrice),
            discountAmount = round2(line.discountAmount),
            gstPercent = overrideGstPercent ?: line.item.gstPercent,
            lineTotal = round2(line.taxableAmount),
            modifiers = line.selectedModifiers,
            batchNumber = line.item.batchNumber,
            expiryDate = line.item.expiryDate,
            isScheduleH = line.item.isScheduleH,
            category = line.item.category
        )
    }

    fun getExpiryStatus(expiryDate: String): ExpiryStatus {
        if (expiryDate.isBlank()) return ExpiryStatus.OK
        return try {
            val parts = expiryDate.split("-")
            if (parts.size < 2) return ExpiryStatus.OK
            val expYear = parts[0].toInt()
            val expMonth = parts[1].toInt() // 1..12
            val cal = Calendar.getInstance()
            val curYear = cal.get(Calendar.YEAR)
            val curMonth = cal.get(Calendar.MONTH) + 1
            val diffMonths = (expYear - curYear) * 12 + (expMonth - curMonth)
            when {
                diffMonths < 0 -> ExpiryStatus.EXPIRED
                diffMonths <= 3 -> ExpiryStatus.NEAR_EXPIRY
                else -> ExpiryStatus.OK
            }
        } catch (_: Exception) {
            ExpiryStatus.OK
        }
    }

    fun formatExpiryDisplay(expiryDate: String): String {
        if (expiryDate.isBlank()) return "--/--"
        val parts = expiryDate.split("-")
        return if (parts.size >= 2) "${parts[1]}/${parts[0].takeLast(2)}" else expiryDate
    }

    fun formatTimestamp(ms: Long): String {
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(ms))
    }

    fun formatShortTime(ms: Long): String {
        return SimpleDateFormat("hh:mm a", Locale.US).format(Date(ms))
    }

    /**
     * Generates a clean monospace thermal receipt string sized for 58mm (32 chars) or 80mm (42 chars).
     */
    fun buildThermalReceiptText(
        invoice: InvoiceRecord,
        profile: StoreProfile,
        fssaiNumber: String = ""
    ): String {
        val width = if (profile.thermalWidthMm <= 58) 32 else 42
        val sep = "-".repeat(width)
        val eq = "=".repeat(width)
        val sb = StringBuilder()

        fun center(text: String): String {
            val trimmed = text.take(width)
            val pad = ((width - trimmed.length) / 2).coerceAtLeast(0)
            return " ".repeat(pad) + trimmed
        }

        fun pair(left: String, right: String): String {
            val maxLeft = (width - right.length - 1).coerceAtLeast(1)
            val l = left.take(maxLeft)
            val spaces = (width - l.length - right.length).coerceAtLeast(1)
            return l + " ".repeat(spaces) + right
        }

        sb.appendLine(center(profile.nameFor(invoice.mode).uppercase()))
        sb.appendLine(center(profile.addressFor(invoice.mode)))
        sb.appendLine(center("GSTIN: ${profile.gstinFor(invoice.mode)}"))
        if (invoice.mode == IndustryMode.RESTAURANT && fssaiNumber.isNotBlank()) {
            sb.appendLine(center("FSSAI: $fssaiNumber"))
        }
        if (invoice.mode == IndustryMode.PHARMACY) {
            sb.appendLine(center("DL: ${profile.pharmacyDrugLicense}"))
        }
        sb.appendLine(center("Ph: ${profile.phoneFor(invoice.mode)}"))
        sb.appendLine(eq)
        sb.appendLine(pair("Bill: ${invoice.invoiceNumber}", formatShortTime(invoice.timestampMs)))
        sb.appendLine(pair("Date: ${SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(invoice.timestampMs))}", invoice.mode.label))
        if (invoice.orderMeta.isNotBlank()) {
            sb.appendLine(invoice.orderMeta.take(width))
        }
        sb.appendLine(sep)
        sb.appendLine(pair("ITEM (QTY)", "AMOUNT"))
        sb.appendLine(sep)

        for (item in invoice.items) {
            val amt = currencyFormat.format(item.lineTotal)
            sb.appendLine(pair(item.name, amt))
            val detail = buildString {
                append("  ${item.qty} ${item.unitLabel} x ${currencyFormat.format(item.unitPrice)}")
                if (item.batchNumber.isNotBlank()) {
                    append(" | B:${item.batchNumber}")
                }
            }
            sb.appendLine(detail.take(width))
            if (item.modifiers.isNotEmpty()) {
                sb.appendLine("  + ${item.modifiers.joinToString(", ")}".take(width))
            }
            if (item.isScheduleH) {
                sb.appendLine("  [Sch H Rx]")
            }
            if (item.discountAmount > 0.0) {
                sb.appendLine(pair("  Item Disc", "-${currencyFormat.format(item.discountAmount)}"))
            }
        }

        sb.appendLine(sep)
        sb.appendLine(pair("Subtotal", currencyFormat.format(invoice.subtotal)))
        if (invoice.totalDiscount > 0.0) {
            sb.appendLine(pair("Discount", "-${currencyFormat.format(invoice.totalDiscount)}"))
        }
        sb.appendLine(pair("CGST", currencyFormat.format(invoice.cgstAmount)))
        sb.appendLine(pair("SGST", currencyFormat.format(invoice.sgstAmount)))
        if (invoice.roundOff != 0.0) {
            val sign = if (invoice.roundOff > 0) "+" else ""
            sb.appendLine(pair("Round Off", "$sign${currencyFormat.format(invoice.roundOff)}"))
        }
        sb.appendLine(eq)
        sb.appendLine(pair("GRAND TOTAL", "Rs. ${rupeeIntFormat.format(invoice.grandTotal)}"))
        sb.appendLine(eq)
        sb.appendLine(pair("Payment", invoice.paymentMethod.label))
        if (invoice.paymentSplits.size > 1) {
            for (split in invoice.paymentSplits) {
                sb.appendLine(pair("  ${split.method.label}", currencyFormat.format(split.amount)))
            }
        }
        sb.appendLine(pair("Sync", invoice.syncStatus.label.uppercase()))
        sb.appendLine(sep)
        sb.appendLine(center("Thank you! Visit Again"))
        sb.appendLine(center("Powered by LedgerPOS"))
        return sb.toString()
    }

    private fun round2(value: Double): Double = round(value * 100.0) / 100.0
}
