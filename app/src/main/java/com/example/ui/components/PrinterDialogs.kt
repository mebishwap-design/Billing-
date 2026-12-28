package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.IndustryMode
import com.example.data.KotTicket
import com.example.data.PrinterConfig
import com.example.data.PrinterConnectionType
import com.example.data.PrinterRole
import com.example.domain.EscPosPrinter
import com.example.ui.theme.Amber
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ReceiptInk
import com.example.ui.theme.ReceiptPaper
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditPrinterDialog(
    tenantType: IndustryMode,
    existingPrinter: PrinterConfig?,
    onDismiss: () -> Unit,
    onSave: (PrinterConfig) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    val isPharmacy = tenantType == IndustryMode.PHARMACY

    var name by remember(existingPrinter) {
        mutableStateOf(
            existingPrinter?.name ?: if (isPharmacy) "Counter Bill Printer" else "Kitchen KOT Printer"
        )
    }
    var role by remember(existingPrinter) {
        mutableStateOf(
            existingPrinter?.role ?: if (isPharmacy) PrinterRole.BILL else PrinterRole.KOT
        )
    }
    var connectionType by remember(existingPrinter) {
        mutableStateOf(existingPrinter?.connectionType ?: PrinterConnectionType.NETWORK_TCP)
    }
    var ipAddress by remember(existingPrinter) {
        mutableStateOf(existingPrinter?.ipAddress ?: "192.168.1.100")
    }
    var portText by remember(existingPrinter) {
        mutableStateOf((existingPrinter?.port ?: 9100).toString())
    }
    var btName by remember(existingPrinter) { mutableStateOf(existingPrinter?.bluetoothName.orEmpty()) }
    var btMac by remember(existingPrinter) { mutableStateOf(existingPrinter?.bluetoothMac.orEmpty()) }
    var paperWidthMm by remember(existingPrinter) { mutableIntStateOf(existingPrinter?.paperWidthMm ?: 80) }
    var autoPrint by remember(existingPrinter) { mutableStateOf(existingPrinter?.autoPrint ?: true) }
    var isEnabled by remember(existingPrinter) { mutableStateOf(existingPrinter?.isEnabled ?: true) }

    var pairedDevices by remember { mutableStateOf<List<EscPosPrinter.PairedBtDevice>>(emptyList()) }
    var btStatusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val loadPairedDevices: () -> Unit = {
        val found = EscPosPrinter.listPairedBluetoothPrinters(context)
        pairedDevices = found
        btStatusMessage = if (found.isEmpty()) {
            "No paired Bluetooth devices found. Pair your printer in Android Settings first."
        } else {
            "Select a paired printer below"
        }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            loadPairedDevices()
        } else {
            btStatusMessage = "Bluetooth permission denied. Allow Nearby Devices to pick a printer."
        }
    }

    val availableRoles = if (isPharmacy) {
        listOf(PrinterRole.BILL)
    } else {
        listOf(PrinterRole.KOT, PrinterRole.BILL, PrinterRole.BOTH)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 500.dp),
            shape = RoundedCornerShape(20.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existingPrinter == null) "Add Printer" else "Edit Printer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close printer dialog")
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    label = { Text("Printer Name") },
                    placeholder = { Text("e.g. Kitchen Thermal Printer") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("printer_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Slate50,
                        unfocusedContainerColor = Slate50
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Printer Role", style = MaterialTheme.typography.labelLarge, color = Slate700)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableRoles.forEach { option ->
                            FilterChip(
                                selected = role == option,
                                onClick = { role = option },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("printer_role_${option.name.lowercase()}")
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Connection Type", style = MaterialTheme.typography.labelLarge, color = Slate700)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PrinterConnectionType.entries.forEach { type ->
                            FilterChip(
                                selected = connectionType == type,
                                onClick = { connectionType = type; errorMessage = null },
                                leadingIcon = {
                                    when (type) {
                                        PrinterConnectionType.NETWORK_TCP -> Icon(
                                            Icons.Rounded.Wifi,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        PrinterConnectionType.BLUETOOTH -> Icon(
                                            Icons.Rounded.Bluetooth,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        PrinterConnectionType.SYSTEM_PRINT -> Icon(
                                            Icons.Rounded.Print,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                },
                                label = { Text(type.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("printer_conn_${type.name.lowercase()}")
                            )
                        }
                    }
                }

                when (connectionType) {
                    PrinterConnectionType.NETWORK_TCP -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = ipAddress,
                                onValueChange = { ipAddress = it; errorMessage = null },
                                label = { Text("IP Address") },
                                placeholder = { Text("192.168.1.100") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1.7f)
                                    .testTag("printer_ip_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Slate50,
                                    unfocusedContainerColor = Slate50
                                )
                            )
                            OutlinedTextField(
                                value = portText,
                                onValueChange = { raw ->
                                    portText = raw.filter { it.isDigit() }.take(5)
                                },
                                label = { Text("Port") },
                                placeholder = { Text("9100") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("printer_port_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Slate50,
                                    unfocusedContainerColor = Slate50
                                )
                            )
                        }
                    }

                    PrinterConnectionType.BLUETOOTH -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Slate50,
                            border = BorderStroke(1.dp, Slate200)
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
                                            text = if (btMac.isNotBlank()) btName.ifBlank { btMac } else "No device selected",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Slate900
                                        )
                                        if (btMac.isNotBlank()) {
                                            Text(
                                                text = btMac,
                                                fontFamily = JetBrainsMono,
                                                fontSize = 11.sp,
                                                color = Slate500
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.BLUETOOTH_CONNECT
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (granted) loadPairedDevices()
                                                else btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                            } else {
                                                loadPairedDevices()
                                            }
                                        },
                                        modifier = Modifier.testTag("load_paired_bt_button")
                                    ) {
                                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Paired")
                                    }
                                }

                                btStatusMessage?.let { msg ->
                                    Text(msg, style = MaterialTheme.typography.bodySmall, color = Slate500)
                                }

                                pairedDevices.forEach { device ->
                                    val selected = btMac == device.address
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                btName = device.name
                                                btMac = device.address
                                                if (name.isBlank()) name = device.name
                                                errorMessage = null
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else PureWhite,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else Slate200
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(device.name, fontWeight = FontWeight.SemiBold, color = Slate900)
                                                Text(
                                                    device.address,
                                                    fontFamily = JetBrainsMono,
                                                    fontSize = 11.sp,
                                                    color = Slate500
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PrinterConnectionType.SYSTEM_PRINT -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Slate50,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Text(
                                text = "Uses Android's built-in Print / Save as PDF dialog for printing tickets and bills.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate700,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Paper width
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Paper Width", style = MaterialTheme.typography.labelLarge, color = Slate700)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(58, 80).forEach { w ->
                            FilterChip(
                                selected = paperWidthMm == w,
                                onClick = { paperWidthMm = w },
                                label = {
                                    Text("${w}mm", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-print on Send KOT", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Sends ESC/POS ticket automatically when tapped", style = MaterialTheme.typography.bodySmall, color = Slate500)
                    }
                    Switch(checked = autoPrint, onCheckedChange = { autoPrint = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Printer Enabled", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Disable to temporarily bypass this device", style = MaterialTheme.typography.bodySmall, color = Slate500)
                    }
                    Switch(checked = isEnabled, onCheckedChange = { isEnabled = it })
                }

                errorMessage?.let { err ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = RedSoft,
                        border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.35f))
                    ) {
                        Text(err, color = RedDanger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (existingPrinter != null) {
                        OutlinedButton(
                            onClick = { onDelete(existingPrinter.id) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("delete_printer_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RedDanger)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete printer", modifier = Modifier.size(18.dp))
                        }
                    }

                    Button(
                        onClick = {
                            val trimmedName = name.trim()
                            if (trimmedName.isEmpty()) {
                                errorMessage = "Enter a printer name."
                                return@Button
                            }
                            if (connectionType == PrinterConnectionType.NETWORK_TCP && ipAddress.isBlank()) {
                                errorMessage = "Enter the printer IP address (e.g. 192.168.1.100)."
                                return@Button
                            }
                            if (connectionType == PrinterConnectionType.BLUETOOTH && btMac.isBlank()) {
                                errorMessage = "Select a paired Bluetooth printer."
                                return@Button
                            }
                            val port = portText.toIntOrNull()?.takeIf { it in 1..65535 } ?: 9100
                            onSave(
                                PrinterConfig(
                                    id = existingPrinter?.id ?: "printer_${UUID.randomUUID()}",
                                    name = trimmedName,
                                    role = role,
                                    connectionType = connectionType,
                                    ipAddress = ipAddress.trim(),
                                    port = port,
                                    bluetoothName = btName.trim(),
                                    bluetoothMac = btMac.trim(),
                                    paperWidthMm = paperWidthMm,
                                    autoPrint = autoPrint,
                                    isEnabled = isEnabled
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_printer_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save Printer", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun KotPreviewDialog(
    kot: KotTicket,
    activeKotPrinter: PrinterConfig?,
    isPrinting: Boolean,
    onDismiss: () -> Unit,
    onRetryPrint: () -> Unit
) {
    val context = LocalContext.current
    val widthMm = activeKotPrinter?.paperWidthMm ?: 80
    val ticketText = remember(kot, widthMm) {
        EscPosPrinter.buildKotTicketText(kot, widthMm)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(20.dp),
            color = Slate100,
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "KOT #${kot.kotNumber} · ${kot.orderLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Text(
                            text = kot.printerName?.let { "Target: $it" } ?: "No KOT printer configured",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate500
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close KOT preview")
                    }
                }

                // Status banner
                when {
                    kot.wasSentToPrinter -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSoft,
                            border = BorderStroke(1.dp, Emerald.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Emerald, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Printed successfully on ${kot.printerName ?: "KOT Printer"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Emerald
                                )
                            }
                        }
                    }
                    kot.printError != null -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = RedSoft,
                            border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = RedDanger, modifier = Modifier.size(18.dp))
                                Text(
                                    text = kot.printError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RedDanger
                                )
                            }
                        }
                    }
                    else -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = AmberSoft,
                            border = BorderStroke(1.dp, Amber.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "Preview ready. Tap Print / PDF or configure a Wi-Fi / Bluetooth KOT printer in Settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate900,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                // Monospace KOT slip
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = ReceiptPaper,
                    border = BorderStroke(1.dp, Slate300)
                ) {
                    Box(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = ticketText,
                            fontFamily = JetBrainsMono,
                            fontSize = if (widthMm <= 58) 11.sp else 11.5.sp,
                            lineHeight = 16.sp,
                            color = ReceiptInk
                        )
                    }
                }

                HorizontalDivider(color = Slate200)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val canRetryDirect = activeKotPrinter != null &&
                        activeKotPrinter.connectionType != PrinterConnectionType.SYSTEM_PRINT
                    if (canRetryDirect) {
                        OutlinedButton(
                            onClick = onRetryPrint,
                            enabled = !isPrinting,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("retry_kot_print_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, Emerald),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Emerald,
                                containerColor = PureWhite
                            )
                        ) {
                            if (isPrinting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Emerald)
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (kot.wasSentToPrinter) "Reprint" else "Retry", fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            EscPosPrinter.printViaSystemDialog(
                                context = context,
                                jobName = "KOT_${kot.kotNumber}",
                                plainText = ticketText,
                                paperWidthMm = widthMm
                            )
                        },
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("kot_print_pdf_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print / PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
