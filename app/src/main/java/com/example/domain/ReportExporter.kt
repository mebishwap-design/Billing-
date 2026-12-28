package com.example.domain

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.graphics.toColorInt
import com.example.data.IndustryMode
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    fun buildCsvContent(
        businessName: String,
        snapshot: ReportAnalyticsSnapshot
    ): String {
        val sb = StringBuilder()
        fun esc(raw: String): String = "\"${raw.replace("\"", "\"\"")}\""

        sb.appendLine("LedgerPOS Analytics Export,${esc(businessName)},${esc(snapshot.mode.label)},${esc(snapshot.rangeLabel)}")
        sb.appendLine()
        sb.appendLine("KPI Summary")
        sb.appendLine("Gross Sales,Net Sales,Total Bills,Avg Bill Value,Total Discounts,Total GST,Voided Bills,Voided Amount")
        val k = snapshot.kpi
        sb.appendLine("${k.grossSales},${k.netSales},${k.totalBills},${k.averageBillValue},${k.totalDiscounts},${k.totalGst},${k.voidBillCount},${k.totalVoidAmount}")
        sb.appendLine()

        sb.appendLine("Invoices Breakdown")
        sb.appendLine("Invoice No,Date Time,Status,Cashier,Order Meta,Customer/Rx,Subtotal,Discount,CGST,SGST,Grand Total,Payment,Void Reason")
        snapshot.matchingInvoices.forEach { inv ->
            sb.appendLine(
                listOf(
                    esc(inv.invoiceNumber),
                    esc(BillingCalculator.formatTimestamp(inv.timestampMs)),
                    if (inv.isVoided) "VOIDED" else "ACTIVE",
                    esc(inv.cashierName.ifBlank { "Counter" }),
                    esc(inv.orderMeta),
                    esc(inv.customerOrRef),
                    inv.subtotal.toString(),
                    inv.totalDiscount.toString(),
                    inv.cgstAmount.toString(),
                    inv.sgstAmount.toString(),
                    inv.grandTotal.toString(),
                    esc(inv.paymentMethod.label),
                    esc(inv.voidReason)
                ).joinToString(",")
            )
        }
        sb.appendLine()

        sb.appendLine("GST Slab Summary")
        sb.appendLine("GST Rate %,Taxable Amount,CGST,SGST,Total Tax")
        snapshot.gstSlabs.forEach { slab ->
            sb.appendLine("${slab.gstRatePercent},${slab.taxableAmount},${slab.cgstAmount},${slab.sgstAmount},${slab.totalTax}")
        }
        sb.appendLine()

        sb.appendLine("Z-Report Cash Settlement")
        sb.appendLine("Opening Float,Cash Sales,Cash In,Cash Out,Expected Closing Cash,UPI Total,Card Total,Credit/Khata")
        val z = snapshot.zReport
        sb.appendLine("${z.openingCash},${z.cashSales},${z.cashIn},${z.cashOut},${z.expectedClosingCash},${z.upiTotal},${z.cardTotal},${z.creditTotal}")
        sb.appendLine()

        if (snapshot.mode == IndustryMode.PHARMACY && snapshot.scheduleHRegister.isNotEmpty()) {
            sb.appendLine("Schedule H Register")
            sb.appendLine("Invoice No,Medicine,Batch,Expiry,Qty,Doctor / Patient,Dispensed By")
            snapshot.scheduleHRegister.forEach { row ->
                sb.appendLine(
                    listOf(
                        esc(row.invoice.invoiceNumber),
                        esc(row.medicineName),
                        esc(row.batchNumber),
                        esc(row.expiryDate),
                        esc(row.qtyLabel),
                        esc(row.doctorPatientRef),
                        esc(row.dispensedBy)
                    ).joinToString(",")
                )
            }
        }
        return sb.toString()
    }

    fun buildPdfBytes(
        businessName: String,
        snapshot: ReportAnalyticsSnapshot
    ): ByteArray {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        val titlePaint = Paint().apply {
            color = "#0F172A".toColorInt()
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = "#475569".toColorInt()
            textSize = 10.5f
        }
        val sectionPaint = Paint().apply {
            color = "#1E293B".toColorInt()
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = "#334155".toColorInt()
            textSize = 9.8f
        }
        val monoPaint = Paint().apply {
            color = "#0F172A".toColorInt()
            textSize = 9.5f
            typeface = Typeface.MONOSPACE
        }
        val linePaint = Paint().apply {
            color = "#CBD5E1".toColorInt()
            strokeWidth = 1f
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 44f

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 40f) {
                doc.finishPage(page)
                pageNum += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 44f
            }
        }

        fun drawHeading(title: String) {
            ensureSpace(34f)
            y += 10f
            canvas.drawText(title, margin, y, sectionPaint)
            y += 6f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 14f
        }

        fun drawRow(left: String, right: String, useMono: Boolean = true) {
            ensureSpace(16f)
            val paint = if (useMono) monoPaint else bodyPaint
            canvas.drawText(left.take(62), margin, y, paint)
            val rw = paint.measureText(right)
            canvas.drawText(right, pageWidth - margin - rw, y, paint)
            y += 15f
        }

        // Header
        canvas.drawText("$businessName — Reports & Analytics", margin, y, titlePaint)
        y += 16f
        val generated = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        canvas.drawText(
            "${snapshot.mode.label} · Period: ${snapshot.rangeLabel} · Generated: $generated",
            margin,
            y,
            subtitlePaint
        )
        y += 14f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 18f

        // 1. KPI Summary
        drawHeading("1. KPI Summary")
        val k = snapshot.kpi
        drawRow("Gross Sales", BillingCalculator.formatInr(k.grossSales))
        drawRow("Net Sales (After Disc & Tax)", BillingCalculator.formatInr(k.netSales))
        drawRow("Total Active Bills", "${k.totalBills}")
        drawRow("Average Bill Value (APC)", BillingCalculator.formatInr(k.averageBillValue))
        drawRow("Total Discounts", BillingCalculator.formatInr(k.totalDiscounts))
        drawRow("Total GST Collected", BillingCalculator.formatInr(k.totalGst))
        drawRow("Voided Bills (${k.voidBillCount})", BillingCalculator.formatInr(k.totalVoidAmount))

        // 2. Z-Report Settlement
        drawHeading("2. Day-End Z-Report Settlement")
        val z = snapshot.zReport
        drawRow("Opening Cash Float", BillingCalculator.formatInr(z.openingCash))
        drawRow("Cash Sales (+)", BillingCalculator.formatInr(z.cashSales))
        drawRow("Cash In (+)", BillingCalculator.formatInr(z.cashIn))
        drawRow("Cash Out (-)", BillingCalculator.formatInr(z.cashOut))
        drawRow("Expected Closing Cash", BillingCalculator.formatInr(z.expectedClosingCash))
        drawRow("UPI Collections", BillingCalculator.formatInr(z.upiTotal))
        drawRow("Card Collections", BillingCalculator.formatInr(z.cardTotal))
        drawRow("Credit / Khata", BillingCalculator.formatInr(z.creditTotal))

        // 3. GST Slabs
        drawHeading("3. GST Tax Slabs")
        if (snapshot.gstSlabs.isEmpty()) {
            drawRow("No active taxable bills in selected period", "", useMono = false)
        } else {
            snapshot.gstSlabs.forEach { s ->
                drawRow(
                    "GST ${s.gstRatePercent.toInt()}% (Taxable ${BillingCalculator.formatInr(s.taxableAmount)})",
                    "CGST ${BillingCalculator.formatInr(s.cgstAmount)} | SGST ${BillingCalculator.formatInr(s.sgstAmount)}"
                )
            }
        }

        // 4. Audit & Loss Prevention
        drawHeading("4. Audit & Loss Prevention")
        drawRow("Voided Bills", "${snapshot.voidedInvoices.size}")
        snapshot.voidedInvoices.take(8).forEach { v ->
            drawRow("  ${v.invoiceNumber} · ${v.voidedBy.ifBlank { v.cashierName }}", "${BillingCalculator.formatInr(v.grandTotal)} (${v.voidReason.take(24)})")
        }
        drawRow("Voided KOTs", "${snapshot.voidedKots.size}")
        snapshot.voidedKots.take(8).forEach { kot ->
            drawRow("  KOT #${kot.kotNumber} (${kot.orderLabel})", "${BillingCalculator.formatInr(kot.totalValue)} · ${kot.voidReason.take(22)}")
        }
        drawRow("Discounted Bills", "${snapshot.discountRows.size}")
        snapshot.discountRows.take(8).forEach { d ->
            drawRow("  ${d.invoice.invoiceNumber} (${d.discountLabel})", "-${BillingCalculator.formatInr(d.discountAmount)} · ${d.approvedBy}")
        }

        // 5. Top Selling Items
        drawHeading("5. Top Selling Items")
        snapshot.topItems.take(10).forEach { item ->
            drawRow("${item.name} (${item.qtySold} sold)", BillingCalculator.formatInr(item.revenue))
        }

        doc.finishPage(page)
        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }

    fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(bytes)
            stream.flush()
        } ?: error("Unable to open destination file")
    }
}
