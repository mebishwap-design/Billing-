package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Switch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import com.example.data.IndustryMode
import com.example.data.PrinterConfig
import com.example.data.PrinterConnectionType
import com.example.data.PrinterRole
import com.example.data.StoreProfile
import com.example.ui.PosUiState
import com.example.ui.components.PosSurfaceCard
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedDanger
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate900

@Composable
fun SettingsScreen(
    state: PosUiState,
    onSaveProfile: (StoreProfile, String, Boolean) -> Unit,
    onAddPrinter: () -> Unit,
    onEditPrinter: (PrinterConfig) -> Unit,
    onTestPrinter: (PrinterConfig) -> Unit,
    onLogout: () -> Unit,
    onResetDemoData: () -> Unit,
    modifier: Modifier = Modifier,
    onGoogleSignOut: () -> Unit = {}
) {
    val isPharmacy = state.tenantType == IndustryMode.PHARMACY
    val initial = state.effectiveStoreProfile
    val activeTenant = state.activeTenant
    var restName by remember(initial) { mutableStateOf(initial.restaurantName) }
    var restGstin by remember(initial) { mutableStateOf(initial.restaurantGstin) }
    var restFssai by remember(activeTenant?.id, activeTenant?.fssaiNumber) { mutableStateOf(activeTenant?.fssaiNumber.orEmpty()) }
    var restAddress by remember(initial) { mutableStateOf(initial.restaurantAddress) }
    var restPhone by remember(initial) { mutableStateOf(initial.restaurantPhone) }
    var taxInclusive by remember(activeTenant?.id, activeTenant?.taxInclusive) { mutableStateOf(activeTenant?.taxInclusive ?: false) }
    var pharmName by remember(initial) { mutableStateOf(initial.pharmacyName) }
    var pharmGstin by remember(initial) { mutableStateOf(initial.pharmacyGstin) }
    var pharmAddress by remember(initial) { mutableStateOf(initial.pharmacyAddress) }
    var pharmPhone by remember(initial) { mutableStateOf(initial.pharmacyPhone) }
    var pharmDl by remember(initial) { mutableStateOf(initial.pharmacyDrugLicense) }
    var upiId by remember(initial) { mutableStateOf(initial.upiId) }
    var restGst by remember(initial) { mutableDoubleStateOf(initial.defaultRestaurantGst) }
    var pharmGst by remember(initial) { mutableDoubleStateOf(initial.defaultPharmacyGst) }
    var thermalWidth by remember(initial) { mutableIntStateOf(initial.thermalWidthMm) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Go-Live Readiness Checklist (Restaurant Owners/Managers)
            if (!isPharmacy && activeTenant != null) {
                val businessReady = activeTenant.businessName.isNotBlank() &&
                    activeTenant.address.isNotBlank() &&
                    activeTenant.phone.isNotBlank() &&
                    activeTenant.gstin.isNotBlank() &&
                    activeTenant.fssaiNumber.isNotBlank()
                val stationsAndTablesReady = activeTenant.kotStations.isNotEmpty() && state.activeTables.isNotEmpty()
                val menuReady = state.activeCatalog.isNotEmpty() && state.activeCatalog.all { it.price > 0.0 }
                val staffReady = state.tenantStaff.size >= 2 && state.tenantStaff.all { it.pin.isNotBlank() }
                val offlineTestReady = activeTenant.hasCompletedOfflineSyncTest
                val checks = listOf(
                    "Business & GST / FSSAI details completed" to businessReady,
                    "At least 1 KOT station & table configured" to stationsAndTablesReady,
                    "Menu items added (with prices verified)" to menuReady,
                    "Individual staff PINs created" to staffReady,
                    "Test bill punched offline & synced back online" to offlineTestReady
                )
                val doneCount = checks.count { it.second }

                PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionTitle(Icons.AutoMirrored.Rounded.FactCheck, "Go-Live Readiness Checklist")
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (doneCount == checks.size) EmeraldSoft else Slate50
                            ) {
                                Text(
                                    text = "$doneCount / ${checks.size} Ready",
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (doneCount == checks.size) Emerald else Slate600,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        checks.forEach { (label, passed) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = if (passed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (passed) "Complete" else "Pending",
                                    tint = if (passed) Emerald else Slate500,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (passed) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (passed) Slate900 else Slate600
                                )
                            }
                        }
                    }
                }
            }

            // Printers & KOT Setup
            val visiblePrinters = if (isPharmacy) {
                state.tenantPrinters.filter { it.role != PrinterRole.KOT }
            } else {
                state.tenantPrinters
            }
            PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            SectionTitle(
                                Icons.Rounded.Print,
                                if (isPharmacy) "Bill Printer Setup" else "Printers & KOT Setup"
                            )
                            Text(
                                text = if (isPharmacy) {
                                    "Connect Wi-Fi/LAN or Bluetooth thermal receipt printers"
                                } else {
                                    "Assign separate Kitchen KOT and Counter Bill printers"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate500
                            )
                        }
                        OutlinedButton(
                            onClick = onAddPrinter,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_printer_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (visiblePrinters.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Slate50,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Text(
                                text = "No printers added yet. Tap Add to connect a printer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate500,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        visiblePrinters.forEach { printer ->
                            PrinterRowCard(
                                printer = printer,
                                isBusy = state.isPrinting,
                                onEdit = { onEditPrinter(printer) },
                                onTestPrint = { onTestPrinter(printer) }
                            )
                        }
                    }
                }
            }

            // Thermal Printer Width
            PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Print,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Thermal Receipt Width",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                            Text(
                                text = "Formats monospace receipt line width for printers",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate500
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(58 to "58mm Compact", 80 to "80mm Standard").forEach { (w, desc) ->
                            val selected = thermalWidth == w
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { thermalWidth = w }
                                    .testTag("thermal_width_$w"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else Slate50,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Slate200
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${w}mm",
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Slate900
                                    )
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate600
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // GST Rate Preset (STRICTLY current tenant only)
            PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Default GST Rate (CGST + SGST)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    if (!isPharmacy) {
                        GstPresetRow("Restaurant GST Preset", restGst) { restGst = it }
                    } else {
                        GstPresetRow("Pharmacy GST Preset", pharmGst) { pharmGst = it }
                    }
                }
            }

            // Business Profile (STRICTLY current tenant only)
            if (!isPharmacy) {
                PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionTitle(Icons.Rounded.Restaurant, "Business Profile")
                        ProfileField("Restaurant Name", restName) { restName = it }
                        ProfileField("GSTIN", restGstin, monospace = true) { restGstin = it }
                        ProfileField("FSSAI Number", restFssai, monospace = true) { restFssai = it }
                        ProfileField("Address", restAddress) { restAddress = it }
                        ProfileField("Phone", restPhone, monospace = true) { restPhone = it }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tax-Inclusive Menu Pricing", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Slate900)
                                Text(
                                    if (taxInclusive) "GST is included inside dish prices" else "GST added on top of dish prices",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate500
                                )
                            }
                            Switch(checked = taxInclusive, onCheckedChange = { taxInclusive = it })
                        }
                    }
                }
            } else {
                PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionTitle(Icons.Rounded.LocalPharmacy, "Pharmacy Profile")
                        ProfileField("Store Name", pharmName) { pharmName = it }
                        ProfileField("GSTIN", pharmGstin, monospace = true) { pharmGstin = it }
                        ProfileField("Drug License (DL)", pharmDl, monospace = true) { pharmDl = it }
                        ProfileField("Address", pharmAddress) { pharmAddress = it }
                        ProfileField("Phone", pharmPhone, monospace = true) { pharmPhone = it }
                    }
                }
            }

            // UPI Handle
            PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionTitle(Icons.Rounded.Storefront, "UPI Payment Settings")
                    ProfileField("Merchant UPI ID", upiId, monospace = true) { upiId = it }
                }
            }

            // Save & Reset Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onResetDemoData,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("reset_demo_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RedDanger)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset Demo", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        onSaveProfile(
                            StoreProfile(
                                restaurantName = restName.trim(),
                                restaurantGstin = restGstin.trim(),
                                restaurantAddress = restAddress.trim(),
                                restaurantPhone = restPhone.trim(),
                                pharmacyName = pharmName.trim(),
                                pharmacyGstin = pharmGstin.trim(),
                                pharmacyAddress = pharmAddress.trim(),
                                pharmacyPhone = pharmPhone.trim(),
                                pharmacyDrugLicense = pharmDl.trim(),
                                upiId = upiId.trim(),
                                defaultRestaurantGst = restGst,
                                defaultPharmacyGst = pharmGst,
                                thermalWidthMm = thermalWidth
                            ),
                            restFssai.trim(),
                            taxInclusive
                        )
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp)
                        .testTag("save_settings_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = PureWhite
                    )
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Settings", fontWeight = FontWeight.Bold)
                }
            }

            // Cloud Workspace & Google Account
            PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionTitle(
                        if (state.isCloudEnabled && state.isCloudConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        "Cloud Workspace Sync"
                    )
                    Text(
                        text = when {
                            !state.isCloudEnabled -> "Local Offline Mode — google-services.json was not bundled in this APK build."
                            state.isCloudConnected -> "Connected & syncing live across tablets as ${state.operatorEmail}"
                            else -> state.cloudSyncError ?: "Signed in as ${state.operatorEmail} (reconnecting…)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.isCloudEnabled && state.isCloudConnected) Emerald else Slate500
                    )
                    if (state.isCloudEnabled && state.operatorEmail.isNotBlank()) {
                        OutlinedButton(
                            onClick = onGoogleSignOut,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_google_signout_button")
                        ) {
                            Text("Sign Out of Google Cloud Account", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Logout / Switch Account
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_logout_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Slate200),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = PureWhite, contentColor = Slate900)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Logout / Switch Staff Account", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun GstPresetRow(
    label: String,
    selectedRate: Double,
    onSelect: (Double) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = Slate600)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.0, 5.0, 12.0, 18.0).forEach { rate ->
                val active = selectedRate == rate
                FilterChip(
                    selected = active,
                    onClick = { onSelect(rate) },
                    label = {
                        Text(
                            text = "${rate.toInt()}%",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = PureWhite,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Slate900
        )
    }
}

@Composable
private fun ProfileField(
    label: String,
    value: String,
    monospace: Boolean = false,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = if (monospace) JetBrainsMono else MaterialTheme.typography.bodyMedium.fontFamily
        ),
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Slate50,
            unfocusedContainerColor = Slate50,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = Slate200
        )
    )
}

@Composable
private fun PrinterRowCard(
    printer: PrinterConfig,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onTestPrint: () -> Unit
) {
    val connIcon = when (printer.connectionType) {
        PrinterConnectionType.NETWORK_TCP -> Icons.Rounded.Wifi
        PrinterConnectionType.BLUETOOTH -> Icons.Rounded.Bluetooth
        PrinterConnectionType.SYSTEM_PRINT -> Icons.Rounded.Print
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (printer.isEnabled) Slate50 else Slate100.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, Slate200)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = connIcon,
                    contentDescription = printer.connectionType.label,
                    tint = if (printer.isEnabled) MaterialTheme.colorScheme.primary else Slate500,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = printer.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (printer.isEnabled) Slate900 else Slate500
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (printer.isEnabled) EmeraldSoft else Slate200
                        ) {
                            Text(
                                text = printer.role.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (printer.isEnabled) Emerald else Slate600,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${printer.endpointSummary} · ${printer.paperWidthMm}mm" +
                            if (!printer.isEnabled) " · Disabled" else if (printer.autoPrint) " · Auto-Print" else "",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono,
                        color = Slate500
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_printer_${printer.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${printer.name}", tint = Slate600, modifier = Modifier.size(18.dp))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onTestPrint,
                    enabled = printer.isEnabled && !isBusy,
                    modifier = Modifier.testTag("test_printer_${printer.id}")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Test Print", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
