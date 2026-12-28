package com.example.ui.components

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.IndustryMode
import com.example.data.OnboardingMedicineDraft
import com.example.data.OnboardingStaffDraft
import com.example.data.SeedData
import com.example.ui.theme.Emerald
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PharmIndigo
import com.example.ui.theme.PharmIndigoSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate900
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PharmacyOnboardingWizard(
    onDismiss: () -> Unit,
    onFinish: (
        businessName: String,
        address: String,
        phone: String,
        ownerName: String,
        ownerUserId: String,
        ownerPin: String,
        gstin: String,
        drugLicense: String,
        taxInclusive: Boolean,
        defaultGstPercent: Double,
        thermalWidthMm: Int,
        medicines: List<OnboardingMedicineDraft>,
        staffDrafts: List<OnboardingStaffDraft>
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Step 1: Store & License Details (Pharmacy-only)
    var businessName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var ownerUserId by remember { mutableStateOf("") }
    var ownerPin by remember { mutableStateOf("1234") }
    var gstin by remember { mutableStateOf("") }
    var drugLicense by remember { mutableStateOf("") }
    var taxInclusive by remember { mutableStateOf(true) }
    var defaultGstPercent by remember { mutableDoubleStateOf(12.0) }
    var thermalWidth by remember { mutableIntStateOf(80) }

    // Step 2: Initial Medicine Inventory
    val medicines = remember { mutableStateListOf<OnboardingMedicineDraft>() }
    var medName by remember { mutableStateOf("") }
    var medCategory by remember { mutableStateOf("Fever & Pain") }
    var medSalt by remember { mutableStateOf("") }
    var medHsn by remember { mutableStateOf("300490") }
    var medPrice by remember { mutableStateOf("") }
    var medGst by remember { mutableStateOf("12") }
    var medTablets by remember { mutableStateOf("10") }
    var medBatch by remember { mutableStateOf("") }
    var medExpiry by remember { mutableStateOf("") }
    var medStockStrips by remember { mutableStateOf("20") }
    var medScheduleH by remember { mutableStateOf(false) }

    // Step 3: Staff Logins & Permissions (NO KOT permission for Pharmacy)
    val staffList = remember { mutableStateListOf<OnboardingStaffDraft>() }
    var staffName by remember { mutableStateOf("") }
    var staffUserId by remember { mutableStateOf("") }
    var staffPin by remember { mutableStateOf("") }
    var staffRole by remember { mutableStateOf("Pharmacist") }
    var pCreateBill by remember { mutableStateOf(true) }
    var pDiscount by remember { mutableStateOf(true) }
    var pVoid by remember { mutableStateOf(false) }
    var pCatalog by remember { mutableStateOf(true) }
    var pReports by remember { mutableStateOf(false) }
    var pManageStaff by remember { mutableStateOf(false) }

    fun applyPharmacyRolePreset(role: String) {
        staffRole = role
        when (role) {
            "Manager" -> {
                pCreateBill = true; pDiscount = true; pVoid = true
                pCatalog = true; pReports = true; pManageStaff = false
            }
            "Cashier" -> {
                pCreateBill = true; pDiscount = false; pVoid = false
                pCatalog = false; pReports = true; pManageStaff = false
            }
            else -> { // Pharmacist
                pCreateBill = true; pDiscount = true; pVoid = false
                pCatalog = true; pReports = false; pManageStaff = false
            }
        }
    }

    val stepTitles = listOf("Store & License", "Medicine Inventory", "Staff & Access")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .widthIn(max = 640.dp)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(20.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header & Progress Stepper
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Slate900)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    imageVector = Icons.Rounded.LocalPharmacy,
                                    contentDescription = "Pharmacy",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Add Pharmacy Client",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = PharmIndigo
                                ) {
                                    Text(
                                        text = "pharmacy",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Step $step of 3 · ${stepTitles[step - 1]}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.78f)
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close wizard", tint = PureWhite)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..3).forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        when {
                                            idx < step -> Emerald
                                            idx == step -> PharmIndigo
                                            else -> PureWhite.copy(alpha = 0.25f)
                                        }
                                    )
                            )
                        }
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (step) {
                        1 -> {
                            PharmWizardField(
                                label = "Pharmacy Store Name *",
                                value = businessName,
                                onValueChange = { businessName = it; errorMsg = null },
                                testTag = "pharm_wiz_store_name"
                            )
                            PharmWizardField("Store Address", address, { address = it })
                            PharmWizardField("Phone", phone, { phone = it }, keyboardType = KeyboardType.Phone)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PharmWizardField(
                                    label = "Owner Name *",
                                    value = ownerName,
                                    onValueChange = { ownerName = it; errorMsg = null },
                                    modifier = Modifier.weight(1f)
                                )
                                PharmWizardField(
                                    label = "Owner User ID *",
                                    value = ownerUserId,
                                    onValueChange = { ownerUserId = it; errorMsg = null },
                                    modifier = Modifier.weight(1f),
                                    monospace = true,
                                    testTag = "pharm_wiz_owner_userid"
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PharmWizardField(
                                    label = "Temp PIN / Password *",
                                    value = ownerPin,
                                    onValueChange = { ownerPin = it; errorMsg = null },
                                    modifier = Modifier.weight(1f),
                                    monospace = true,
                                    testTag = "pharm_wiz_owner_pin"
                                )
                                PharmWizardField(
                                    label = "GSTIN",
                                    value = gstin,
                                    onValueChange = { gstin = it },
                                    modifier = Modifier.weight(1f),
                                    monospace = true
                                )
                            }
                            PharmWizardField(
                                label = "Drug License (DL) Number",
                                value = drugLicense,
                                onValueChange = { drugLicense = it },
                                monospace = true,
                                testTag = "pharm_wiz_drug_license"
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PharmIndigoSoft.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, PharmIndigo.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (taxInclusive) "MRP / Tax-Inclusive Pricing" else "Tax-Exclusive Pricing",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Slate900
                                        )
                                        Text(
                                            text = if (taxInclusive) "GST is included inside strip MRP" else "GST is added on top of strip price",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Slate600
                                        )
                                    }
                                    Switch(checked = taxInclusive, onCheckedChange = { taxInclusive = it })
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Default GST%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Slate900)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0.0, 5.0, 12.0, 18.0).forEach { pct ->
                                        FilterChip(
                                            selected = defaultGstPercent == pct,
                                            onClick = {
                                                defaultGstPercent = pct
                                                medGst = pct.toInt().toString()
                                            },
                                            label = { Text("${pct.toInt()}%", fontWeight = FontWeight.SemiBold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = PharmIndigo,
                                                selectedLabelColor = PureWhite
                                            )
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Receipt Width:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Slate900)
                                listOf(58, 80).forEach { w ->
                                    FilterChip(
                                        selected = thermalWidth == w,
                                        onClick = { thermalWidth = w },
                                        label = { Text("${w}mm", fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PharmIndigo,
                                            selectedLabelColor = PureWhite
                                        )
                                    )
                                }
                            }
                        }

                        2 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Quick-Add Medicines", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Slate900)
                                    Text("Add initial strips or import sample medicines", style = MaterialTheme.typography.bodySmall, color = Slate500)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val existingNames = medicines.map { it.name.lowercase() }.toSet()
                                        SeedData.simulatedCsvMedicines("seed_preview")
                                            .filter { it.name.lowercase() !in existingNames }
                                            .forEach { med ->
                                                val tabs = med.tabletsPerStrip.coerceAtLeast(1)
                                                medicines.add(
                                                    OnboardingMedicineDraft(
                                                        localId = UUID.randomUUID().toString(),
                                                        name = med.name,
                                                        category = med.category,
                                                        genericSalt = med.genericSalt,
                                                        hsnCode = med.hsnCode,
                                                        price = med.price,
                                                        gstPercent = med.gstPercent,
                                                        tabletsPerStrip = tabs,
                                                        batchNumber = med.batchNumber,
                                                        expiryDate = med.expiryDate,
                                                        isScheduleH = med.isScheduleH,
                                                        stockStrips = (med.stockUnits / tabs).toInt().coerceAtLeast(1)
                                                    )
                                                )
                                            }
                                        errorMsg = null
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, PharmIndigo),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PharmIndigo),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("pharm_wiz_import_csv_button")
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Import CSV", fontWeight = FontWeight.Bold)
                                }
                            }

                            BulkCatalogInlineDropzone(
                                mode = IndustryMode.PHARMACY,
                                onAddMedicines = { imported ->
                                    imported.forEach { med ->
                                        if (medicines.none { it.name.equals(med.name, ignoreCase = true) }) {
                                            medicines.add(med.copy(localId = UUID.randomUUID().toString()))
                                        }
                                    }
                                    errorMsg = null
                                }
                            )

                            PharmWizardField("Medicine Name", medName, { medName = it; errorMsg = null })
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PharmWizardField("Category", medCategory, { medCategory = it }, modifier = Modifier.weight(1f))
                                PharmWizardField("HSN Code", medHsn, { medHsn = it }, modifier = Modifier.weight(0.75f), monospace = true)
                            }
                            PharmWizardField("Generic Salt / Composition", medSalt, { medSalt = it })
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PharmWizardField("MRP / Strip (₹)", medPrice, { medPrice = it }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal, monospace = true)
                                PharmWizardField("GST%", medGst, { medGst = it }, modifier = Modifier.weight(0.65f), keyboardType = KeyboardType.Decimal, monospace = true)
                                PharmWizardField("Tabs/Strip", medTablets, { medTablets = it }, modifier = Modifier.weight(0.75f), keyboardType = KeyboardType.Number, monospace = true)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PharmWizardField("Batch #", medBatch, { medBatch = it }, modifier = Modifier.weight(1f), monospace = true)
                                PharmWizardField("Expiry (YYYY-MM)", medExpiry, { medExpiry = it }, modifier = Modifier.weight(1f), monospace = true)
                                PharmWizardField("Strips", medStockStrips, { medStockStrips = it }, modifier = Modifier.weight(0.65f), keyboardType = KeyboardType.Number, monospace = true)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = medScheduleH,
                                    onClick = { medScheduleH = !medScheduleH },
                                    label = { Text(if (medScheduleH) "Schedule H (Rx)" else "OTC / General", fontWeight = FontWeight.SemiBold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RedSoft,
                                        selectedLabelColor = RedDanger
                                    )
                                )
                                Button(
                                    onClick = {
                                        val price = medPrice.toDoubleOrNull()
                                        if (medName.isBlank() || price == null || price <= 0.0) {
                                            errorMsg = "Enter a medicine name and valid MRP / strip price"
                                        } else {
                                            medicines.add(
                                                OnboardingMedicineDraft(
                                                    localId = UUID.randomUUID().toString(),
                                                    name = medName.trim(),
                                                    category = medCategory.trim().ifBlank { "General" },
                                                    genericSalt = medSalt.trim(),
                                                    hsnCode = medHsn.trim().ifBlank { "300490" },
                                                    price = price,
                                                    gstPercent = medGst.toDoubleOrNull() ?: defaultGstPercent,
                                                    tabletsPerStrip = (medTablets.toIntOrNull() ?: 10).coerceIn(1, 1000),
                                                    batchNumber = medBatch.trim(),
                                                    expiryDate = medExpiry.trim(),
                                                    isScheduleH = medScheduleH,
                                                    stockStrips = (medStockStrips.toIntOrNull() ?: 20).coerceAtLeast(0)
                                                )
                                            )
                                            medName = ""; medSalt = ""; medPrice = ""; medBatch = ""; medExpiry = ""
                                            medScheduleH = false
                                            errorMsg = null
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PharmIndigo, contentColor = PureWhite),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Medicine", fontWeight = FontWeight.Bold)
                                }
                            }

                            HorizontalDivider(color = Slate200)
                            Text("Added Medicines (${medicines.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Slate900)
                            if (medicines.isEmpty()) {
                                Text("No medicines yet. Add one above or tap Import CSV.", style = MaterialTheme.typography.bodySmall, color = Slate500)
                            }
                            medicines.forEach { med ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Slate50,
                                    border = BorderStroke(1.dp, Slate200)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(med.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Slate900)
                                                if (med.isScheduleH) {
                                                    Surface(shape = RoundedCornerShape(4.dp), color = RedSoft) {
                                                        Text(
                                                            "Rx",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = RedDanger,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            val meta = buildString {
                                                append("₹${med.price.toInt()} · GST ${med.gstPercent.toInt()}% · ${med.tabletsPerStrip} tabs/strip")
                                                if (med.batchNumber.isNotBlank()) append(" · ${med.batchNumber}")
                                                if (med.expiryDate.isNotBlank()) append(" (${med.expiryDate})")
                                            }
                                            Text(meta, style = MaterialTheme.typography.labelSmall, color = Slate500)
                                        }
                                        IconButton(onClick = { medicines.removeAll { it.localId == med.localId } }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove ${med.name}", tint = RedDanger)
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            Text(
                                text = "Owner account ($ownerUserId / $ownerPin) is created automatically with full Pharmacy access.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                            Text("Role Presets", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Slate900)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Pharmacist", "Cashier", "Manager").forEach { role ->
                                    FilterChip(
                                        selected = staffRole == role,
                                        onClick = { applyPharmacyRolePreset(role) },
                                        label = { Text(role, fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PharmIndigo,
                                            selectedLabelColor = PureWhite
                                        )
                                    )
                                }
                            }
                            PharmWizardField("Staff Name", staffName, { staffName = it; errorMsg = null })
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PharmWizardField("User ID", staffUserId, { staffUserId = it }, modifier = Modifier.weight(1f), monospace = true)
                                PharmWizardField("PIN", staffPin, { staffPin = it }, modifier = Modifier.weight(0.7f), monospace = true, keyboardType = KeyboardType.NumberPassword)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                PharmPermCheck("Bill", pCreateBill) { pCreateBill = it }
                                PharmPermCheck("Discount", pDiscount) { pDiscount = it }
                                PharmPermCheck("Void", pVoid) { pVoid = it }
                                PharmPermCheck("Catalog", pCatalog) { pCatalog = it }
                                PharmPermCheck("Reports", pReports) { pReports = it }
                                PharmPermCheck("Staff", pManageStaff) { pManageStaff = it }
                            }
                            Button(
                                onClick = {
                                    if (staffName.isBlank() || staffUserId.isBlank() || staffPin.length < 3) {
                                        errorMsg = "Enter staff name, User ID, and PIN (min 3 chars)"
                                    } else {
                                        staffList.add(
                                            OnboardingStaffDraft(
                                                localId = UUID.randomUUID().toString(),
                                                name = staffName.trim(),
                                                userId = staffUserId.trim().lowercase(),
                                                pin = staffPin.trim(),
                                                roleLabel = staffRole,
                                                createBill = pCreateBill,
                                                sendKot = false,
                                                applyDiscount = pDiscount,
                                                voidBill = pVoid,
                                                manageCatalog = pCatalog,
                                                viewReports = pReports,
                                                manageStaff = pManageStaff
                                            )
                                        )
                                        staffName = ""; staffUserId = ""; staffPin = ""
                                        errorMsg = null
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PharmIndigo, contentColor = PureWhite),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Staff Login", fontWeight = FontWeight.Bold)
                            }

                            HorizontalDivider(color = Slate200)
                            Text("Additional Staff (${staffList.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Slate900)
                            staffList.forEach { st ->
                                Surface(shape = RoundedCornerShape(10.dp), color = Slate50, border = BorderStroke(1.dp, Slate200)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${st.name} (${st.roleLabel})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Slate900)
                                            Text("${st.userId} / ${st.pin}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMono, color = Slate500)
                                        }
                                        IconButton(onClick = { staffList.removeAll { it.localId == st.localId } }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove ${st.name}", tint = RedDanger)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (errorMsg != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RedSoft,
                            border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = errorMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = RedDanger,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }
                }

                // Footer Navigation Bar
                HorizontalDivider(color = Slate200)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Slate100)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 1) {
                        OutlinedButton(
                            onClick = { errorMsg = null; step -= 1 },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Back", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    if (step < 3) {
                        Button(
                            onClick = {
                                if (step == 1) {
                                    if (businessName.isBlank() || ownerName.isBlank() || ownerUserId.isBlank() || ownerPin.length < 3) {
                                        errorMsg = "Fill Store Name, Owner Name, User ID, and temporary PIN (min 3 chars)"
                                        return@Button
                                    }
                                }
                                errorMsg = null
                                step += 1
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pharm_wiz_next_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PharmIndigo, contentColor = PureWhite)
                        ) {
                            Text("Next", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        Button(
                            onClick = {
                                onFinish(
                                    businessName,
                                    address,
                                    phone,
                                    ownerName,
                                    ownerUserId,
                                    ownerPin,
                                    gstin,
                                    drugLicense,
                                    taxInclusive,
                                    defaultGstPercent,
                                    thermalWidth,
                                    medicines.toList(),
                                    staffList.toList()
                                )
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pharm_wiz_finish_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = PureWhite)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Finish & Launch Pharmacy", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PharmWizardField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    monospace: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String? = null
) {
    val baseMod = if (modifier === Modifier) Modifier.fillMaxWidth() else modifier
    val fieldMod = if (testTag != null) baseMod.testTag(testTag) else baseMod
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(10.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = if (monospace) JetBrainsMono else MaterialTheme.typography.bodyMedium.fontFamily
        ),
        modifier = fieldMod,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Slate50,
            unfocusedContainerColor = Slate50,
            focusedBorderColor = PharmIndigo,
            unfocusedBorderColor = Slate200
        )
    )
}

@Composable
private fun PharmPermCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onChange(!checked) }
            .padding(end = 6.dp)
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Slate900)
    }
}
