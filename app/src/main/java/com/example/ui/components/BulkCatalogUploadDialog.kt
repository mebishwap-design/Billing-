package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BulkImportMode
import com.example.data.BulkParseResult
import com.example.data.CatalogItem
import com.example.data.CatalogSpreadsheetParser
import com.example.data.IndustryMode
import com.example.data.OnboardingDishDraft
import com.example.data.OnboardingMedicineDraft
import com.example.data.ParsedCatalogRow
import com.example.data.TenantConfig
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PharmIndigo
import com.example.ui.theme.PharmIndigoSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.RestOrange
import com.example.ui.theme.RestOrangeSoft
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate900

private val SPREADSHEET_MIME_TYPES = arrayOf(
    "text/csv",
    "text/comma-separated-values",
    "application/csv",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/vnd.ms-excel",
    "application/octet-stream",
    "*/*"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BulkCatalogUploadDialog(
    tenant: TenantConfig,
    existingItemCount: Int,
    onDismiss: () -> Unit,
    onConfirmImport: (items: List<CatalogItem>, mode: BulkImportMode) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val isRest = tenant.businessType == IndustryMode.RESTAURANT
    val accent = if (isRest) RestOrange else PharmIndigo
    val accentSoft = if (isRest) RestOrangeSoft else PharmIndigoSoft
    val actionTitle = if (isRest) "Upload Menu" else "Upload Medicines"
    val itemLabel = if (isRest) "menu items" else "medicines"

    var parseResult by remember { mutableStateOf<BulkParseResult?>(null) }
    var importMode by remember { mutableStateOf(BulkImportMode.APPEND) }
    var localNotice by remember { mutableStateOf<String?>(null) }

    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            localNotice = null
            parseResult = CatalogSpreadsheetParser.readAndParse(
                context = context,
                uri = uri,
                mode = tenant.businessType,
                tenantId = tenant.id,
                defaultKotStations = tenant.kotStations
            )
        }
    }

    val saveTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(CatalogSpreadsheetParser.XLSX_MIME_TYPE)
    ) { uri ->
        if (uri != null) {
            val saved = runCatching {
                val xlsxBytes = CatalogSpreadsheetParser.generateXlsxTemplate(tenant.businessType)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(xlsxBytes)
                }
            }.isSuccess
            val msg = if (saved) {
                "Sample Excel template saved (${CatalogSpreadsheetParser.templateFileName(tenant.businessType)})"
            } else {
                "Could not save sample Excel template."
            }
            localNotice = msg
            onNotify(msg)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .widthIn(max = 680.dp)
                .heightIn(max = 780.dp),
            shape = RoundedCornerShape(20.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Slate900)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRest) Icons.Rounded.Restaurant else Icons.Rounded.LocalPharmacy,
                                    contentDescription = if (isRest) "Restaurant" else "Pharmacy",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "$actionTitle · ${tenant.businessName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(6.dp), color = accent) {
                                    Text(
                                        text = tenant.businessType.name.lowercase(),
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "Current catalog: $existingItemCount $itemLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.78f)
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close upload dialog", tint = PureWhite)
                        }
                    }
                }

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Dropzone + Sample Template Bar
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { openFileLauncher.launch(SPREADSHEET_MIME_TYPES) }
                            .testTag("bulk_upload_dropzone"),
                        shape = RoundedCornerShape(14.dp),
                        color = accentSoft.copy(alpha = 0.55f),
                        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.UploadFile,
                                    contentDescription = "Choose Excel or CSV file",
                                    tint = PureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = parseResult?.fileName ?: "Tap to choose Excel (.xlsx) or CSV (.csv) file",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Slate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val colsHint = if (isRest) {
                                "Columns: Name, Category, Price, GST_Percent, Veg_NonVeg, KOT_Station, Modifiers, In_Stock"
                            } else {
                                "Columns: Brand_Name, Generic_Salt, HSN_Code, Batch_Number, Expiry_Date, Purchase_Price, MRP, GST_Percent, Tablets_Per_Strip, Stock_Qty, Schedule_H"
                            }
                            Text(
                                text = colsHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate600
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                saveTemplateLauncher.launch(CatalogSpreadsheetParser.templateFileName(tenant.businessType))
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accent),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("download_template_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download Sample Template", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (localNotice != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSoft,
                            border = BorderStroke(1.dp, Emerald.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = localNotice.orEmpty(),
                                color = Emerald,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }

                    // Error message if file failed to parse
                    val result = parseResult
                    if (result?.errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RedSoft,
                            border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = RedDanger)
                                Text(result.errorMessage, color = RedDanger, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    // Preview & Validation Section
                    if (result != null && result.rows.isNotEmpty()) {
                        // Summary Badge
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(999.dp), color = EmeraldSoft) {
                                Text(
                                    text = "${result.validCount} Valid Rows · ${result.errorCount} Errors Found",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (result.errorCount > 0) Slate900 else Emerald,
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("bulk_validation_summary")
                                )
                            }
                            if (result.errorCount > 0) {
                                Surface(shape = RoundedCornerShape(999.dp), color = RedSoft) {
                                    Text(
                                        text = "Invalid rows skipped on import",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = RedDanger,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Preview Table
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, tint = Slate600, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Preview Table (${result.rows.size} rows)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            result.rows.forEach { row ->
                                PreviewRowCard(row = row)
                            }
                        }

                        HorizontalDivider(color = Slate200)

                        // Import Mode Selector
                        Text(
                            text = "Import Mode",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        BulkImportMode.entries.forEach { option ->
                            val selected = importMode == option
                            val optionBorder = if (selected) {
                                if (option == BulkImportMode.REPLACE) RedDanger else accent
                            } else Slate200
                            val optionBg = if (selected) {
                                if (option == BulkImportMode.REPLACE) RedSoft.copy(alpha = 0.5f) else accentSoft.copy(alpha = 0.5f)
                            } else Slate50

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { importMode = option }
                                    .testTag("import_mode_${option.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = optionBg,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, optionBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { importMode = option },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = if (option == BulkImportMode.REPLACE) RedDanger else accent
                                        )
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Slate900
                                        )
                                        Text(
                                            text = option.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Slate600
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer Actions
                HorizontalDivider(color = Slate200)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Slate100)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.SemiBold)
                    }
                    val validItems = parseResult?.validRows?.mapNotNull { it.catalogItem }.orEmpty()
                    Button(
                        onClick = { onConfirmImport(validItems, importMode) },
                        enabled = validItems.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = PureWhite),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("confirm_bulk_import_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (validItems.isNotEmpty()) {
                                "Confirm & Import (${validItems.size})"
                            } else {
                                "Confirm & Import to Client"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewRowCard(row: ParsedCatalogRow) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = if (row.isValid) Slate50 else RedSoft,
        border = BorderStroke(1.dp, if (row.isValid) Slate200 else RedDanger.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (row.isValid) EmeraldSoft else RedDanger.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "R${row.rowNumber}",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (row.isValid) Emerald else RedDanger,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = row.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (row.isValid) Slate900 else RedDanger,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = row.displayPrice,
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (row.isValid) Slate900 else RedDanger
                )
            }
            Text(
                text = row.displayMeta,
                style = MaterialTheme.typography.labelSmall,
                color = if (row.isValid) Slate500 else RedDanger.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!row.isValid && row.errors.isNotEmpty()) {
                Text(
                    text = "Error: ${row.errors.joinToString(" · ")}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = RedDanger
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BulkCatalogInlineDropzone(
    mode: IndustryMode,
    defaultKotStations: List<String> = emptyList(),
    onAddDishes: (List<OnboardingDishDraft>) -> Unit = {},
    onAddMedicines: (List<OnboardingMedicineDraft>) -> Unit = {}
) {
    val context = LocalContext.current
    val isRest = mode == IndustryMode.RESTAURANT
    val accent = if (isRest) RestOrange else PharmIndigo
    val accentSoft = if (isRest) RestOrangeSoft else PharmIndigoSoft

    var parseResult by remember { mutableStateOf<BulkParseResult?>(null) }
    var statusNote by remember { mutableStateOf<String?>(null) }

    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            statusNote = null
            parseResult = CatalogSpreadsheetParser.readAndParse(
                context = context,
                uri = uri,
                mode = mode,
                tenantId = "onboarding_draft",
                defaultKotStations = defaultKotStations
            )
        }
    }

    val saveTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(CatalogSpreadsheetParser.XLSX_MIME_TYPE)
    ) { uri ->
        if (uri != null) {
            val saved = runCatching {
                val xlsxBytes = CatalogSpreadsheetParser.generateXlsxTemplate(mode)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(xlsxBytes)
                }
            }.isSuccess
            statusNote = if (saved) {
                "Saved ${CatalogSpreadsheetParser.templateFileName(mode)}"
            } else {
                "Could not save Excel template."
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = accentSoft.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bulk Upload from Excel / CSV",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    Text(
                        text = "Optional · .xlsx or .csv (${if (isRest) "menu dishes" else "medicines"})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate600
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { openFileLauncher.launch(SPREADSHEET_MIME_TYPES) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = PureWhite),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(if (isRest) "wiz_bulk_upload_btn" else "pharm_wiz_bulk_upload_btn")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Choose File", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { saveTemplateLauncher.launch(CatalogSpreadsheetParser.templateFileName(mode)) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accent),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag(if (isRest) "wiz_template_btn" else "pharm_wiz_template_btn")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Template", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            if (statusNote != null) {
                Text(
                    text = statusNote.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Emerald,
                    fontWeight = FontWeight.SemiBold
                )
            }

            val res = parseResult
            if (res?.errorMessage != null) {
                Text(
                    text = res.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = RedDanger,
                    fontWeight = FontWeight.Medium
                )
            } else if (res != null && res.rows.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(shape = RoundedCornerShape(999.dp), color = EmeraldSoft) {
                        Text(
                            text = "${res.validCount} Valid Rows · ${res.errorCount} Errors Found",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (res.errorCount > 0) Slate900 else Emerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                res.invalidRows.take(3).forEach { bad ->
                    Text(
                        text = "Row ${bad.rowNumber}: ${bad.errors.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RedDanger
                    )
                }
                if (res.validCount > 0) {
                    Button(
                        onClick = {
                            if (isRest) {
                                onAddDishes(res.validRows.mapNotNull { it.dishDraft })
                            } else {
                                onAddMedicines(res.validRows.mapNotNull { it.medicineDraft })
                            }
                            statusNote = "Added ${res.validCount} valid items from ${res.fileName}."
                            parseResult = null
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag(if (isRest) "wiz_bulk_apply_btn" else "pharm_wiz_bulk_apply_btn")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add ${res.validCount} Valid Items", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
