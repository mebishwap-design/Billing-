package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class BulkImportMode(val label: String, val description: String) {
    APPEND(
        label = "Append to existing catalog",
        description = "Keeps current items and adds all valid rows from the file"
    ),
    REPLACE(
        label = "Replace entire catalog",
        description = "Replaces only this client's existing menu/medicines with valid rows"
    )
}

data class ParsedCatalogRow(
    val rowNumber: Int,
    val displayName: String,
    val displayPrice: String,
    val displayMeta: String,
    val isValid: Boolean,
    val errors: List<String>,
    val dishDraft: OnboardingDishDraft? = null,
    val medicineDraft: OnboardingMedicineDraft? = null,
    val catalogItem: CatalogItem? = null
)

data class BulkParseResult(
    val fileName: String,
    val mode: IndustryMode,
    val rows: List<ParsedCatalogRow>,
    val errorMessage: String? = null
) {
    val validRows: List<ParsedCatalogRow> get() = rows.filter { it.isValid }
    val invalidRows: List<ParsedCatalogRow> get() = rows.filter { !it.isValid }
    val validCount: Int get() = validRows.size
    val errorCount: Int get() = invalidRows.size
}

object CatalogSpreadsheetParser {

    val RESTAURANT_HEADERS = listOf(
        "Name", "Category", "Price", "GST_Percent", "Veg_NonVeg", "KOT_Station", "Modifiers", "In_Stock"
    )

    val PHARMACY_HEADERS = listOf(
        "Brand_Name", "Generic_Salt", "HSN_Code", "Batch_Number", "Expiry_Date",
        "Purchase_Price", "MRP", "GST_Percent", "Tablets_Per_Strip", "Stock_Qty", "Schedule_H"
    )

    const val XLSX_MIME_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun templateFileName(mode: IndustryMode): String =
        if (mode == IndustryMode.RESTAURANT) "restaurant_menu_template.xlsx"
        else "pharmacy_medicines_template.xlsx"

    fun templateRows(mode: IndustryMode): List<List<String>> = if (mode == IndustryMode.RESTAURANT) {
        listOf(
            RESTAURANT_HEADERS,
            listOf("Paneer Tikka Masala", "Main Course", "290", "5", "Veg", "Main Kitchen", "Less Spicy, Extra Butter", "TRUE"),
            listOf("Tandoori Roti", "Breads", "35", "5", "Veg", "Tandoor", "Butter, Crispy", "TRUE"),
            listOf("Chicken Biryani", "Rice & Biryani", "340", "5", "Non-Veg", "Main Kitchen", "Extra Raita, Less Spicy", "TRUE")
        )
    } else {
        listOf(
            PHARMACY_HEADERS,
            listOf("Crocin Advance 500", "Paracetamol Optizorb 500mg", "300490", "CRC-2601", "2028-06-30", "19", "28", "12", "15", "25", "FALSE"),
            listOf("Augmentin 625 Duo", "Amoxycillin 500mg + Clavulanic 125mg", "300490", "AUG-8812", "2027-11-30", "152", "201", "12", "10", "18", "TRUE"),
            listOf("ORS Electral Sachet", "Oral Rehydration Salts IP", "300490", "ELC-2604", "2028-03-31", "15", "22", "12", "1", "40", "FALSE")
        )
    }

    fun generateCsvTemplate(mode: IndustryMode): String = buildString {
        templateRows(mode).forEach { row ->
            appendLine(
                row.joinToString(",") { cell ->
                    if (cell.contains(',') || cell.contains('"') || cell.contains('\n')) {
                        "\"${cell.replace("\"", "\"\"")}\""
                    } else cell
                }
            )
        }
    }

    fun generateXlsxTemplate(mode: IndustryMode): ByteArray {
        val rows = templateRows(mode)
        val sheetName = if (mode == IndustryMode.RESTAURANT) "Menu Template" else "Medicines Template"
        val headerColorHex = if (mode == IndustryMode.RESTAURANT) "FFEA580C" else "FF4F46E5"
        val numericCols = if (mode == IndustryMode.RESTAURANT) setOf(2, 3) else setOf(5, 6, 7, 8, 9)
        val colWidths = if (mode == IndustryMode.RESTAURANT) {
            listOf(24, 18, 12, 14, 14, 18, 28, 12)
        } else {
            listOf(24, 34, 12, 14, 15, 16, 12, 14, 18, 12, 13)
        }

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${escapeXml(sheetName)}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

        val workbookRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="$headerColorHex"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border><left/><right/><top/><bottom style="thin"><color rgb="FFCBD5E1"/></bottom><diagonal/></border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center"/></xf>
  </cellXfs>
  <cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
</styleSheet>"""

        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            append("""<cols>""")
            colWidths.forEachIndexed { idx, width ->
                append("""<col min="${idx + 1}" max="${idx + 1}" width="$width" customWidth="1"/>""")
            }
            append("""</cols>""")
            append("""<sheetData>""")
            rows.forEachIndexed { rowIdx, row ->
                val excelRow = rowIdx + 1
                val isHeader = rowIdx == 0
                val rowAttr = if (isHeader) """ r="$excelRow" ht="24" customHeight="1"""" else """ r="$excelRow" ht="20" customHeight="1""""
                append("<row$rowAttr>")
                row.forEachIndexed { colIdx, value ->
                    val ref = "${columnRef(colIdx)}$excelRow"
                    val styleIdx = if (isHeader) 1 else 0
                    val isNumeric = !isHeader && colIdx in numericCols && value.toDoubleOrNull() != null
                    if (isNumeric) {
                        append("""<c r="$ref" s="$styleIdx"><v>${escapeXml(value)}</v></c>""")
                    } else {
                        append("""<c r="$ref" s="$styleIdx" t="inlineStr"><is><t>${escapeXml(value)}</t></is></c>""")
                    }
                }
                append("</row>")
            }
            append("""</sheetData>""")
            append("""</worksheet>""")
        }

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            fun addEntry(name: String, content: String) {
                val entry = ZipEntry(name)
                zos.putNextEntry(entry)
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            addEntry("[Content_Types].xml", contentTypesXml)
            addEntry("_rels/.rels", rootRelsXml)
            addEntry("xl/workbook.xml", workbookXml)
            addEntry("xl/_rels/workbook.xml.rels", workbookRelsXml)
            addEntry("xl/styles.xml", stylesXml)
            addEntry("xl/worksheets/sheet1.xml", sheetXml)
        }
        return out.toByteArray()
    }

    private fun columnRef(colIdx: Int): String {
        var n = colIdx + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A' + rem))
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    private fun escapeXml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    fun readAndParse(
        context: Context,
        uri: Uri,
        mode: IndustryMode,
        tenantId: String = "preview_tenant",
        defaultKotStations: List<String> = emptyList()
    ): BulkParseResult {
        val fileName = resolveFileName(context, uri)
        val lowerName = fileName.lowercase(Locale.US)
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return BulkParseResult(fileName, mode, emptyList(), "Could not open the selected file.")

            if (bytes.isEmpty()) {
                return BulkParseResult(fileName, mode, emptyList(), "The selected file is empty.")
            }

            // Detect ZIP/XLSX magic bytes ("PK") or extension
            val isZip = bytes.size >= 4 &&
                bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() &&
                bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()

            // Detect legacy binary .xls (OLE2 compound file: D0 CF 11 E0)
            val isOle2 = bytes.size >= 4 &&
                bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte() &&
                bytes[2] == 0x11.toByte() && bytes[3] == 0xE0.toByte()

            val grid: List<List<String>> = when {
                isOle2 -> {
                    return BulkParseResult(
                        fileName = fileName,
                        mode = mode,
                        rows = emptyList(),
                        errorMessage = "Legacy binary .xls detected. Please save the sheet as .xlsx or .csv and upload again."
                    )
                }
                isZip || lowerName.endsWith(".xlsx") -> parseXlsx(ByteArrayInputStream(bytes))
                else -> parseCsv(String(bytes, Charsets.UTF_8))
            }

            parseGrid(fileName, grid, mode, tenantId, defaultKotStations)
        } catch (e: Exception) {
            BulkParseResult(
                fileName = fileName,
                mode = mode,
                rows = emptyList(),
                errorMessage = "Failed to read $fileName: ${e.localizedMessage ?: "Unsupported file format"}"
            )
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = c.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "catalog_upload" } ?: "catalog_upload"
    }

    private fun parseGrid(
        fileName: String,
        grid: List<List<String>>,
        mode: IndustryMode,
        tenantId: String,
        defaultKotStations: List<String>
    ): BulkParseResult {
        val nonEmpty = grid.filter { row -> row.any { it.isNotBlank() } }
        if (nonEmpty.isEmpty()) {
            return BulkParseResult(fileName, mode, emptyList(), "No rows found in $fileName.")
        }
        val headers = nonEmpty.first().map { normalizeHeader(it) }
        val dataRows = nonEmpty.drop(1)
        if (dataRows.isEmpty()) {
            return BulkParseResult(fileName, mode, emptyList(), "File contains only a header row and no items.")
        }

        val parsed = dataRows.mapIndexed { idx, cells ->
            val rowNum = idx + 2 // 1-indexed spreadsheet row (header is row 1)
            val rowMap = LinkedHashMap<String, String>()
            headers.forEachIndexed { colIdx, key ->
                if (key.isNotBlank()) {
                    rowMap[key] = cells.getOrNull(colIdx)?.trim().orEmpty()
                }
            }
            if (mode == IndustryMode.RESTAURANT) {
                parseRestaurantRow(rowNum, rowMap, tenantId, defaultKotStations)
            } else {
                parsePharmacyRow(rowNum, rowMap, tenantId)
            }
        }

        return BulkParseResult(fileName = fileName, mode = mode, rows = parsed)
    }

    private fun parseRestaurantRow(
        rowNumber: Int,
        map: Map<String, String>,
        tenantId: String,
        defaultKotStations: List<String>
    ): ParsedCatalogRow {
        val errors = mutableListOf<String>()

        val name = map.pick("name", "dishname", "itemname", "item", "dish")
        val category = map.pick("category", "group", "section").ifBlank { "Main Course" }
        val rawPrice = map.pick("price", "rate", "sellingprice", "amount")
        val rawGst = map.pick("gstpercent", "gst", "tax", "taxpercent")
        val rawVeg = map.pick("vegnonveg", "veg", "diet", "type", "foodtype")
        val station = map.pick("kotstation", "station", "kitchenstation", "kitchen")
            .ifBlank { defaultKotStations.firstOrNull().orEmpty().ifBlank { "Main Kitchen" } }
        val rawModifiers = map.pick("modifiers", "addons", "notes", "options")
        val rawInStock = map.pick("instock", "available", "stock", "isavailable")

        if (name.isBlank()) errors.add("Missing Name")

        val price = parseDoubleClean(rawPrice)
        if (price == null || price <= 0.0) errors.add("Invalid Price")

        val gst = if (rawGst.isBlank()) 5.0 else parseDoubleClean(rawGst)
        if (gst == null || gst < 0.0 || gst > 100.0) errors.add("Invalid GST%")

        val isVeg = when (rawVeg.lowercase(Locale.US).replace("-", "").replace(" ", "")) {
            "nonveg", "nv", "false", "0", "meat", "chicken" -> false
            else -> true
        }

        val inStock = when (rawInStock.lowercase(Locale.US)) {
            "false", "no", "0", "out", "outofstock", "n" -> false
            else -> true
        }

        val modifiers = rawModifiers
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val valid = errors.isEmpty()
        val safePrice = price ?: 0.0
        val safeGst = (gst ?: 5.0).coerceIn(0.0, 100.0)
        val itemId = "${tenantId}_bulk_${UUID.randomUUID().toString().take(8)}"

        val draft = if (valid) {
            OnboardingDishDraft(
                localId = UUID.randomUUID().toString(),
                name = name,
                category = category,
                price = safePrice,
                gstPercent = safeGst,
                isVeg = isVeg,
                modifiers = modifiers,
                kotStation = station
            )
        } else null

        val catalogItem = if (valid) {
            CatalogItem(
                id = itemId,
                tenantId = tenantId,
                mode = IndustryMode.RESTAURANT,
                sku = "M-${rowNumber}",
                name = name,
                category = category,
                price = safePrice,
                gstPercent = safeGst,
                stockUnits = if (inStock) 50.0 else 0.0,
                isAvailable = inStock,
                isVeg = isVeg,
                modifiers = modifiers,
                kotStation = station
            )
        } else null

        val meta = buildString {
            append(category)
            append(" · ")
            append(if (isVeg) "Veg" else "Non-Veg")
            append(" · GST ${formatShortNumber(safeGst)}%")
            if (station.isNotBlank()) append(" · $station")
            if (!inStock) append(" · Out of Stock")
        }

        return ParsedCatalogRow(
            rowNumber = rowNumber,
            displayName = name.ifBlank { "(Blank Name)" },
            displayPrice = if (price != null && price > 0.0) "₹${formatShortNumber(price)}" else rawPrice.ifBlank { "—" },
            displayMeta = meta,
            isValid = valid,
            errors = errors,
            dishDraft = draft,
            catalogItem = catalogItem
        )
    }

    private fun parsePharmacyRow(
        rowNumber: Int,
        map: Map<String, String>,
        tenantId: String
    ): ParsedCatalogRow {
        val errors = mutableListOf<String>()

        val name = map.pick("brandname", "name", "medicinename", "brand", "medicine", "product")
        val salt = map.pick("genericsalt", "salt", "composition", "generic")
        val hsn = map.pick("hsncode", "hsn").ifBlank { "300490" }
        val batch = map.pick("batchnumber", "batch", "batchno")
        val rawExpiry = map.pick("expirydate", "expiry", "expdate", "exp")
        val rawPurchase = map.pick("purchaseprice", "costprice", "cost", "ptr", "purchase")
        val rawMrp = map.pick("mrp", "price", "sellingprice", "rate")
        val rawGst = map.pick("gstpercent", "gst", "tax", "taxpercent")
        val rawTabs = map.pick("tabletsperstrip", "tabsperstrip", "tablets", "packsize", "strip")
        val rawStock = map.pick("stockqty", "stock", "qty", "quantity", "strips")
        val rawSchedH = map.pick("scheduleh", "rx", "prescription", "isscheduleh")
        val category = map.pick("category", "group").ifBlank { "General" }

        if (name.isBlank()) errors.add("Missing Brand Name")

        val mrp = parseDoubleClean(rawMrp)
        if (mrp == null || mrp <= 0.0) errors.add("Invalid MRP")

        val purchasePrice = if (rawPurchase.isBlank()) 0.0 else parseDoubleClean(rawPurchase)
        if (purchasePrice == null || purchasePrice < 0.0) errors.add("Invalid Purchase Price")

        val gst = if (rawGst.isBlank()) 12.0 else parseDoubleClean(rawGst)
        if (gst == null || gst < 0.0 || gst > 100.0) errors.add("Invalid GST%")

        val tablets = if (rawTabs.isBlank()) 10 else parseDoubleClean(rawTabs)?.toInt()
        if (tablets == null || tablets < 1 || tablets > 1000) errors.add("Invalid Tablets/Strip")

        val stockQty = if (rawStock.isBlank()) 10 else parseDoubleClean(rawStock)?.toInt()
        if (stockQty == null || stockQty < 0) errors.add("Invalid Stock Qty")

        val normalizedExpiry = normalizeExpiryDate(rawExpiry)
        if (rawExpiry.isNotBlank() && normalizedExpiry == null) {
            errors.add("Invalid Expiry Date (use YYYY-MM-DD)")
        }

        val isScheduleH = when (rawSchedH.lowercase(Locale.US)) {
            "true", "yes", "1", "y", "rx", "scheduleh" -> true
            else -> false
        }

        val valid = errors.isEmpty()
        val safeMrp = mrp ?: 0.0
        val safePurchase = (purchasePrice ?: 0.0).coerceAtLeast(0.0)
        val safeGst = (gst ?: 12.0).coerceIn(0.0, 100.0)
        val safeTabs = (tablets ?: 10).coerceIn(1, 1000)
        val safeStock = (stockQty ?: 10).coerceAtLeast(0)
        val expiryValue = normalizedExpiry.orEmpty()
        val itemId = "${tenantId}_bulk_${UUID.randomUUID().toString().take(8)}"

        val draft = if (valid) {
            OnboardingMedicineDraft(
                localId = UUID.randomUUID().toString(),
                name = name,
                category = category,
                genericSalt = salt,
                hsnCode = hsn,
                price = safeMrp,
                gstPercent = safeGst,
                tabletsPerStrip = safeTabs,
                batchNumber = batch,
                expiryDate = expiryValue,
                isScheduleH = isScheduleH,
                stockStrips = safeStock
            )
        } else null

        val catalogItem = if (valid) {
            CatalogItem(
                id = itemId,
                tenantId = tenantId,
                mode = IndustryMode.PHARMACY,
                sku = "RX-${rowNumber}",
                name = name,
                category = category,
                price = safeMrp,
                purchasePrice = safePurchase,
                hsnCode = hsn,
                gstPercent = safeGst,
                stockUnits = (safeStock * safeTabs).toDouble(),
                isAvailable = safeStock > 0,
                genericSalt = salt,
                batchNumber = batch,
                expiryDate = expiryValue,
                tabletsPerStrip = safeTabs,
                isScheduleH = isScheduleH,
                modifiers = emptyList(),
                kotStation = ""
            )
        } else null

        val meta = buildString {
            if (salt.isNotBlank()) append("$salt · ")
            if (batch.isNotBlank()) append("Batch $batch · ")
            if (expiryValue.isNotBlank()) append("Exp $expiryValue · ")
            else if (rawExpiry.isNotBlank()) append("Exp '$rawExpiry' · ")
            append("GST ${formatShortNumber(safeGst)}% · $safeTabs tabs · Qty $safeStock")
            if (isScheduleH) append(" · Rx")
        }

        return ParsedCatalogRow(
            rowNumber = rowNumber,
            displayName = name.ifBlank { "(Blank Brand Name)" },
            displayPrice = if (mrp != null && mrp > 0.0) "₹${formatShortNumber(mrp)}" else rawMrp.ifBlank { "—" },
            displayMeta = meta,
            isValid = valid,
            errors = errors,
            medicineDraft = draft,
            catalogItem = catalogItem
        )
    }

    private fun normalizeHeader(raw: String): String =
        raw.replace("\uFEFF", "")
            .trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]"), "")

    private fun Map<String, String>.pick(vararg keys: String): String {
        for (k in keys) {
            val v = this[k]
            if (!v.isNullOrBlank()) return v.trim()
        }
        return ""
    }

    private fun parseDoubleClean(raw: String): Double? {
        if (raw.isBlank()) return null
        val cleaned = raw.replace("₹", "")
            .replace("Rs.", "", ignoreCase = true)
            .replace("INR", "", ignoreCase = true)
            .replace(",", "")
            .replace("%", "")
            .trim()
        return cleaned.toDoubleOrNull()
    }

    private fun normalizeExpiryDate(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""

        // Convert Excel serial date number (e.g. 46753) if sheet stores date as numeric serial
        val serial = trimmed.toDoubleOrNull()
        if (serial != null && serial > 20000 && serial < 90000) {
            val cal = Calendar.getInstance(Locale.US).apply {
                set(1899, Calendar.DECEMBER, 30, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, serial.toInt())
            }
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }

        val ymd = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").matchEntire(trimmed)
        if (ymd != null) {
            val month = ymd.groupValues[2].toInt()
            val day = ymd.groupValues[3].toInt()
            return if (month in 1..12 && day in 1..31) trimmed else null
        }

        val ym = Regex("^(\\d{4})-(\\d{2})$").matchEntire(trimmed)
        if (ym != null) {
            val month = ym.groupValues[2].toInt()
            return if (month in 1..12) "$trimmed-01" else null
        }

        return null
    }

    private fun formatShortNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')

    // === Pure Kotlin RFC-4180 CSV Parser ===
    internal fun parseCsv(input: String): List<List<String>> {
        val text = input.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            field.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(field.toString())
                    field.setLength(0)
                }
                ch == '\r' -> {
                    currentRow.add(field.toString())
                    field.setLength(0)
                    rows.add(currentRow.toList())
                    currentRow.clear()
                    if (i + 1 < text.length && text[i + 1] == '\n') i++
                }
                ch == '\n' -> {
                    currentRow.add(field.toString())
                    field.setLength(0)
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> field.append(ch)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }

    // === Pure Kotlin OpenXML (.xlsx) Reader via ZipInputStream + XmlPullParser ===
    private fun parseXlsx(stream: InputStream): List<List<String>> {
        var sharedStringsBytes: ByteArray? = null
        var firstSheetBytes: ByteArray? = null
        var firstSheetName: String? = null

        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val entryName = entry.name.lowercase(Locale.US)
                when {
                    entryName == "xl/sharedstrings.xml" -> {
                        sharedStringsBytes = readEntryBytes(zis)
                    }
                    entryName == "xl/worksheets/sheet1.xml" -> {
                        firstSheetBytes = readEntryBytes(zis)
                        firstSheetName = entryName
                    }
                    firstSheetBytes == null &&
                        entryName.startsWith("xl/worksheets/sheet") &&
                        entryName.endsWith(".xml") -> {
                        val currentSheetName = firstSheetName
                        if (currentSheetName == null || entryName < currentSheetName) {
                            firstSheetBytes = readEntryBytes(zis)
                            firstSheetName = entryName
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sheetData = firstSheetBytes
            ?: throw IllegalArgumentException("No worksheet found inside .xlsx archive.")
        val sharedStrings = sharedStringsBytes?.let { parseSharedStrings(it) } ?: emptyList()
        return parseWorksheetXml(sheetData, sharedStrings)
    }

    private fun readEntryBytes(zis: ZipInputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var read = zis.read(buf)
        while (read != -1) {
            out.write(buf, 0, read)
            read = zis.read(buf)
        }
        return out.toByteArray()
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val strings = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var inSi = false
        var inT = false
        val current = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            inSi = true
                            current.setLength(0)
                        }
                        "t" -> if (inSi) inT = true
                    }
                }
                XmlPullParser.TEXT -> if (inSi && inT) current.append(parser.text)
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> inT = false
                        "si" -> {
                            strings.add(current.toString())
                            inSi = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return strings
    }

    private fun parseWorksheetXml(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var currentRow: MutableMap<Int, String>? = null
        var maxCol = 0
        var cellType: String? = null
        var cellColIndex = 0
        var inValue = false
        var inInlineText = false
        val cellText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            currentRow = mutableMapOf()
                            maxCol = 0
                        }
                        "c" -> {
                            cellType = parser.getAttributeValue(null, "t")
                            val ref = parser.getAttributeValue(null, "r")
                            cellColIndex = if (ref != null) columnIndexFromRef(ref) else (currentRow?.size ?: 0)
                            if (cellColIndex > maxCol) maxCol = cellColIndex
                            cellText.setLength(0)
                        }
                        "v" -> inValue = true
                        "t" -> if (cellType == "inlineStr") inInlineText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inValue || inInlineText) cellText.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> inValue = false
                        "t" -> inInlineText = false
                        "c" -> {
                            val raw = cellText.toString()
                            val resolved = when (cellType) {
                                "s" -> {
                                    val idx = raw.trim().toIntOrNull()
                                    if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                                }
                                "b" -> if (raw.trim() == "1") "TRUE" else "FALSE"
                                else -> raw
                            }
                            currentRow?.put(cellColIndex, resolved)
                            cellType = null
                        }
                        "row" -> {
                            val rowMap = currentRow
                            if (rowMap != null && rowMap.isNotEmpty()) {
                                val list = List(maxCol + 1) { col -> rowMap[col].orEmpty() }
                                rows.add(list)
                            }
                            currentRow = null
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun columnIndexFromRef(cellRef: String): Int {
        var index = 0
        for (ch in cellRef) {
            if (ch.isLetter()) {
                index = index * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return (index - 1).coerceAtLeast(0)
    }
}
