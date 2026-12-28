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
import androidx.compose.material.icons.rounded.Restaurant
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
import com.example.data.OnboardingDishDraft
import com.example.data.OnboardingStaffDraft
import com.example.data.SeedData
import com.example.ui.theme.Emerald
import com.example.ui.theme.JetBrainsMono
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
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RestaurantOnboardingWizard(
    onDismiss: () -> Unit,
    onFinish: (
        businessName: String,
        address: String,
        phone: String,
        ownerName: String,
        ownerUserId: String,
        ownerPin: String,
        gstin: String,
        fssaiNumber: String,
        taxInclusive: Boolean,
        thermalWidthMm: Int,
        tableLabels: List<String>,
        kotStations: List<String>,
        dishes: List<OnboardingDishDraft>,
        staffDrafts: List<OnboardingStaffDraft>
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Step 1: Business & Tax
    var businessName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var ownerUserId by remember { mutableStateOf("") }
    var ownerPin by remember { mutableStateOf("1234") }
    var gstin by remember { mutableStateOf("") }
    var fssai by remember { mutableStateOf("") }
    var taxInclusive by remember { mutableStateOf(false) }
    var thermalWidth by remember { mutableIntStateOf(80) }

    // Step 2: Tables & KOT Stations
    val tables = remember { mutableStateListOf("T1", "T2", "T3", "T4", "T5", "T6") }
    var newTableLabel by remember { mutableStateOf("") }
    val stations = remember { mutableStateListOf("Main Kitchen", "Tandoor", "Bar / Drinks") }
    var newStationName by remember { mutableStateOf("") }

    // Step 3: Menu & Station Mapping
    val dishes = remember { mutableStateListOf<OnboardingDishDraft>() }
    var dishName by remember { mutableStateOf("") }
    var dishCategory by remember { mutableStateOf("Main Course") }
    var dishPrice by remember { mutableStateOf("") }
    var dishGst by remember { mutableStateOf("5") }
    var dishIsVeg by remember { mutableStateOf(true) }
    var dishModifiers by remember { mutableStateOf("Less Spicy, No Onion") }
    var dishStation by remember { mutableStateOf("Main Kitchen") }

    // Step 4: Staff Logins & Permissions
    val staffList = remember { mutableStateListOf<OnboardingStaffDraft>() }
    var staffName by remember { mutableStateOf("") }
    var staffUserId by remember { mutableStateOf("") }
    var staffPin by remember { mutableStateOf("") }
    var staffRole by remember { mutableStateOf("Waiter") }
    var pCreateBill by remember { mutableStateOf(true) }
    var pSendKot by remember { mutableStateOf(true) }
    var pDiscount by remember { mutableStateOf(false) }
    var pVoid by remember { mutableStateOf(false) }
    var pCatalog by remember { mutableStateOf(false) }
    var pReports by remember { mutableStateOf(false) }
    var pManageStaff by remember { mutableStateOf(false) }

    fun applyRolePreset(role: String) {
        staffRole = role
        when (role) {
            "Manager" -> {
                pCreateBill = true; pSendKot = true; pDiscount = true; pVoid = true
                pCatalog = true; pReports = true; pManageStaff = false
            }
            "Cashier" -> {
                pCreateBill = true; pSendKot = true; pDiscount = true; pVoid = false
                pCatalog = false; pReports = true; pManageStaff = false
            }
            else -> { // Waiter
                pCreateBill = true; pSendKot = true; pDiscount = false; pVoid = false
                pCatalog = false; pReports = false; pManageStaff = false
            }
        }
    }

    val stepTitles = listOf("Business & Tax", "Tables & KOT", "Menu Mapping", "Staff & Access")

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
                                    imageVector = Icons.Rounded.Restaurant,
                                    contentDescription = "Restaurant",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Add Restaurant Client",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = RestOrange
                                ) {
                                    Text(
                                        text = "restaurant",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Step $step of 4 · ${stepTitles[step - 1]}",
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
                        (1..4).forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        when {
                                            idx < step -> Emerald
                                            idx == step -> RestOrange
                                            else -> PureWhite.copy(alpha = 0.25f)
                                        }
                                    )
                            )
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
                    when (step) {
                        1 -> {
                            WizardField("Restaurant Name *", businessName, { businessName = it; errorMsg = null }, testTag = "wiz_business_name")
                            WizardField("Address", address, { address = it })
                            WizardField("Phone", phone, { phone = it }, keyboardType = KeyboardType.Phone)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WizardField("Owner Name *", ownerName, { ownerName = it; errorMsg = null }, Modifier.weight(1f))
                                WizardField("Owner User ID *", ownerUserId, { ownerUserId = it; errorMsg = null }, Modifier.weight(1f), testTag = "wiz_owner_userid")
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WizardField("Temp PIN / Password *", ownerPin, { ownerPin = it; errorMsg = null }, Modifier.weight(1f), monospace = true, testTag = "wiz_owner_pin")
                                WizardField("GSTIN", gstin, { gstin = it }, Modifier.weight(1f), monospace = true)
                            }
                            WizardField("FSSAI Number", fssai, { fssai = it }, monospace = true)

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Slate50,
                                border = BorderStroke(1.dp, Slate200)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Tax-Inclusive Menu Pricing", fontWeight = FontWeight.SemiBold, color = Slate900)
                                        Text(
                                            if (taxInclusive) "GST is included inside dish prices" else "GST added on top of dish prices (Tax-Exclusive)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Slate500
                                        )
                                    }
                                    Switch(checked = taxInclusive, onCheckedChange = { taxInclusive = it })
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Default Thermal Receipt Width", style = MaterialTheme.typography.labelLarge, color = Slate600)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(58, 80).forEach { w ->
                                        FilterChip(
                                            selected = thermalWidth == w,
                                            onClick = { thermalWidth = w },
                                            label = { Text("${w}mm", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold) }
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            Text("Dine-In Tables", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Slate900)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                WizardField("Add table (e.g. AC-1)", newTableLabel, { newTableLabel = it }, Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        val clean = newTableLabel.trim()
                                        if (clean.isNotEmpty() && !tables.contains(clean)) {
                                            tables.add(clean)
                                            newTableLabel = ""
                                        }
                                    },
                                    modifier = Modifier.height(50.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add table")
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { listOf("AC-1", "AC-2").forEach { if (!tables.contains(it)) tables.add(it) } }) {
                                    Text("+ AC-1, AC-2")
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                tables.forEach { tbl ->
                                    FilterChip(
                                        selected = true,
                                        onClick = { tables.remove(tbl) },
                                        label = { Text(tbl, fontFamily = JetBrainsMono) },
                                        trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Remove $tbl", modifier = Modifier.size(14.dp)) }
                                    )
                                }
                            }

                            HorizontalDivider(color = Slate200)

                            Text("KOT Kitchen Stations", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Slate900)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                WizardField("Add station (e.g. Bakery)", newStationName, { newStationName = it }, Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        val clean = newStationName.trim()
                                        if (clean.isNotEmpty() && !stations.contains(clean)) {
                                            stations.add(clean)
                                            newStationName = ""
                                        }
                                    },
                                    modifier = Modifier.height(50.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add station")
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                stations.forEach { st ->
                                    FilterChip(
                                        selected = true,
                                        onClick = {
                                            if (stations.size > 1) stations.remove(st)
                                        },
                                        label = { Text(st) },
                                        trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Remove $st", modifier = Modifier.size(14.dp)) }
                                    )
                                }
                            }
                        }

                        3 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Add Dishes (${dishes.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Slate900)
                                OutlinedButton(
                                    onClick = {
                                        val imported = SeedData.simulatedCsvRestaurantDishes(stations.toList())
                                        imported.forEach { item ->
                                            if (dishes.none { it.name.equals(item.name, ignoreCase = true) }) {
                                                dishes.add(item.copy(localId = UUID.randomUUID().toString()))
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("wiz_import_csv_button")
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Import CSV")
                                }
                            }

                            BulkCatalogInlineDropzone(
                                mode = IndustryMode.RESTAURANT,
                                defaultKotStations = stations.toList(),
                                onAddDishes = { imported ->
                                    imported.forEach { item ->
                                        if (dishes.none { it.name.equals(item.name, ignoreCase = true) }) {
                                            dishes.add(item.copy(localId = UUID.randomUUID().toString()))
                                        }
                                    }
                                }
                            )

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Slate50,
                                border = BorderStroke(1.dp, Slate200)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WizardField("Dish Name", dishName, { dishName = it })
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        WizardField("Category", dishCategory, { dishCategory = it }, Modifier.weight(1f))
                                        WizardField("Price (₹)", dishPrice, { dishPrice = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.weight(0.7f), keyboardType = KeyboardType.Decimal, monospace = true)
                                        WizardField("GST%", dishGst, { dishGst = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.weight(0.6f), keyboardType = KeyboardType.Decimal, monospace = true)
                                    }
                                    WizardField("Modifiers (comma-separated)", dishModifiers, { dishModifiers = it })
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        FilterChip(
                                            selected = dishIsVeg,
                                            onClick = { dishIsVeg = !dishIsVeg },
                                            label = { Text(if (dishIsVeg) "Veg" else "Non-Veg") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RestOrangeSoft,
                                                selectedLabelColor = RestOrange
                                            )
                                        )
                                        Text("Station:", style = MaterialTheme.typography.labelSmall, color = Slate600)
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        stations.forEach { st ->
                                            FilterChip(
                                                selected = dishStation == st,
                                                onClick = { dishStation = st },
                                                label = { Text(st) }
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            val priceVal = dishPrice.toDoubleOrNull() ?: 0.0
                                            if (dishName.isNotBlank() && priceVal > 0.0) {
                                                dishes.add(
                                                    OnboardingDishDraft(
                                                        localId = UUID.randomUUID().toString(),
                                                        name = dishName.trim(),
                                                        category = dishCategory.trim().ifBlank { "Main Course" },
                                                        price = priceVal,
                                                        gstPercent = dishGst.toDoubleOrNull() ?: 5.0,
                                                        isVeg = dishIsVeg,
                                                        modifiers = dishModifiers.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                                        kotStation = dishStation.ifBlank { stations.firstOrNull().orEmpty() }
                                                    )
                                                )
                                                dishName = ""
                                                dishPrice = ""
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Dish to Menu")
                                    }
                                }
                            }

                            dishes.forEach { d ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = PureWhite,
                                    border = BorderStroke(1.dp, Slate200)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${d.name} · ₹${d.price.toInt()}", fontWeight = FontWeight.SemiBold, color = Slate900)
                                            Text("${d.category} · ${d.kotStation} · GST ${d.gstPercent.toInt()}%", style = MaterialTheme.typography.bodySmall, color = Slate500)
                                        }
                                        IconButton(onClick = { dishes.remove(d) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove ${d.name}", tint = RedDanger)
                                        }
                                    }
                                }
                            }
                        }

                        4 -> {
                            Text("Initial Staff Accounts (${staffList.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Slate900)
                            Text("Owner account '$ownerUserId' will be created automatically with full access.", style = MaterialTheme.typography.bodySmall, color = Slate500)

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Slate50,
                                border = BorderStroke(1.dp, Slate200)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WizardField("Staff Name", staffName, { staffName = it })
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        WizardField("User ID", staffUserId, { staffUserId = it }, Modifier.weight(1f))
                                        WizardField("PIN", staffPin, { staffPin = it }, Modifier.weight(0.7f), monospace = true)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("Manager", "Cashier", "Waiter").forEach { r ->
                                            FilterChip(
                                                selected = staffRole == r,
                                                onClick = { applyRolePreset(r) },
                                                label = { Text(r) }
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        PermCheck("Bill", pCreateBill) { pCreateBill = it }
                                        PermCheck("KOT", pSendKot) { pSendKot = it }
                                        PermCheck("Discount", pDiscount) { pDiscount = it }
                                        PermCheck("Void", pVoid) { pVoid = it }
                                        PermCheck("Catalog", pCatalog) { pCatalog = it }
                                        PermCheck("Reports", pReports) { pReports = it }
                                        PermCheck("Staff", pManageStaff) { pManageStaff = it }
                                    }
                                    Button(
                                        onClick = {
                                            if (staffName.isNotBlank() && staffUserId.isNotBlank() && staffPin.isNotBlank()) {
                                                staffList.add(
                                                    OnboardingStaffDraft(
                                                        localId = UUID.randomUUID().toString(),
                                                        name = staffName.trim(),
                                                        userId = staffUserId.trim(),
                                                        pin = staffPin.trim(),
                                                        roleLabel = staffRole,
                                                        createBill = pCreateBill,
                                                        sendKot = pSendKot,
                                                        applyDiscount = pDiscount,
                                                        voidBill = pVoid,
                                                        manageCatalog = pCatalog,
                                                        viewReports = pReports,
                                                        manageStaff = pManageStaff
                                                    )
                                                )
                                                staffName = ""; staffUserId = ""; staffPin = ""
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Staff Login")
                                    }
                                }
                            }

                            staffList.forEach { s ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = PureWhite,
                                    border = BorderStroke(1.dp, Slate200)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${s.name} (${s.roleLabel})", fontWeight = FontWeight.SemiBold, color = Slate900)
                                            Text("${s.userId} / ${s.pin}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = Slate500)
                                        }
                                        IconButton(onClick = { staffList.remove(s) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove ${s.name}", tint = RedDanger)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    errorMsg?.let { msg ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = RedSoft,
                            border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.4f))
                        ) {
                            Text(msg, color = RedDanger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                }

                HorizontalDivider(color = Slate200)

                // Footer Navigation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Slate50)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (step > 1) {
                        OutlinedButton(
                            onClick = { step -= 1; errorMsg = null },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Back")
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (step < 4) {
                        Button(
                            onClick = {
                                if (step == 1) {
                                    when {
                                        businessName.isBlank() -> { errorMsg = "Restaurant Name is required."; return@Button }
                                        ownerName.isBlank() -> { errorMsg = "Owner Name is required."; return@Button }
                                        ownerUserId.isBlank() -> { errorMsg = "Owner User ID is required."; return@Button }
                                        ownerPin.isBlank() -> { errorMsg = "Temporary PIN / Password is required."; return@Button }
                                    }
                                }
                                if (step == 2 && (tables.isEmpty() || stations.isEmpty())) {
                                    errorMsg = "Add at least 1 table and 1 KOT station."
                                    return@Button
                                }
                                if (step == 2 && dishStation.isBlank()) {
                                    dishStation = stations.first()
                                }
                                errorMsg = null
                                step += 1
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("wiz_next_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RestOrange, contentColor = PureWhite)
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
                                    fssai,
                                    taxInclusive,
                                    thermalWidth,
                                    tables.toList(),
                                    stations.toList(),
                                    dishes.toList(),
                                    staffList.toList()
                                )
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("wiz_finish_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = PureWhite)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Finish & Launch Client", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardField(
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
            focusedBorderColor = Slate900,
            unfocusedBorderColor = Slate200
        )
    )
}

@Composable
private fun PermCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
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
