package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.CatalogItem
import com.example.data.IndustryMode
import com.example.ui.theme.Emerald
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedDanger
import com.example.ui.theme.ScheduleHRose
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate900
import java.util.UUID

@Composable
fun AddEditItemDialog(
    mode: IndustryMode,
    existingItem: CatalogItem?,
    defaultGstPercent: Double,
    onDismiss: () -> Unit,
    onSave: (CatalogItem) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val isPharmacy = mode == IndustryMode.PHARMACY
    val isEditing = existingItem != null

    var name by remember(existingItem) { mutableStateOf(existingItem?.name.orEmpty()) }
    var sku by remember(existingItem) {
        mutableStateOf(
            existingItem?.sku ?: if (isPharmacy) "" else "R${(111..999).random()}"
        )
    }
    var category by remember(existingItem) {
        mutableStateOf(
            existingItem?.category ?: if (isPharmacy) "Fever & Pain" else "Main Course"
        )
    }
    var priceText by remember(existingItem) {
        mutableStateOf(
            existingItem?.price?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty()
        )
    }
    var gstPercent by remember(existingItem) {
        mutableDoubleStateOf(existingItem?.gstPercent ?: defaultGstPercent)
    }
    var stockText by remember(existingItem) {
        mutableStateOf(
            when {
                existingItem == null -> if (isPharmacy) "10" else "25"
                isPharmacy -> existingItem.fullStripsInStock.toString()
                else -> existingItem.stockUnits.toInt().toString()
            }
        )
    }
    // Restaurant-only
    var isVeg by remember(existingItem) { mutableStateOf(existingItem?.isVeg ?: true) }
    var isAvailable by remember(existingItem) { mutableStateOf(existingItem?.isAvailable ?: true) }
    var modifiersText by remember(existingItem) {
        mutableStateOf(existingItem?.modifiers?.joinToString(", ").orEmpty())
    }
    // Pharmacy-only
    var genericSalt by remember(existingItem) { mutableStateOf(existingItem?.genericSalt.orEmpty()) }
    var hsnCode by remember(existingItem) { mutableStateOf(existingItem?.hsnCode.orEmpty()) }
    var purchasePriceText by remember(existingItem) {
        mutableStateOf(
            existingItem?.purchasePrice?.takeIf { it > 0 }?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            }.orEmpty()
        )
    }
    var manufacturer by remember(existingItem) { mutableStateOf(existingItem?.manufacturer.orEmpty()) }
    var batchNumber by remember(existingItem) { mutableStateOf(existingItem?.batchNumber.orEmpty()) }
    var expiryDate by remember(existingItem) { mutableStateOf(existingItem?.expiryDate ?: "2028-06") }
    var tabletsPerStripText by remember(existingItem) {
        mutableStateOf((existingItem?.tabletsPerStrip ?: 10).toString())
    }
    var isScheduleH by remember(existingItem) { mutableStateOf(existingItem?.isScheduleH ?: false) }

    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 480.dp),
            shape = RoundedCornerShape(20.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isEditing && isPharmacy -> "Edit Medicine"
                                isEditing -> "Edit Menu Item"
                                isPharmacy -> "Add New Medicine"
                                else -> "Add New Menu Item"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Text(
                            text = if (isPharmacy) "Saves immediately to POS & Inventory" else "Appears instantly on your Restaurant menu",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate500
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close item form")
                    }
                }

                HorizontalDivider(color = Slate200)

                FormField(
                    label = if (isPharmacy) "Brand Name *" else "Dish Name *",
                    value = name,
                    placeholder = if (isPharmacy) "e.g. Crocin Advance" else "e.g. Veg Hakka Noodles",
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    testTag = "item_name_input"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FormField(
                        label = if (isPharmacy) "Barcode / SKU" else "Item Code",
                        value = sku,
                        placeholder = if (isPharmacy) "890123..." else "R115",
                        monospace = true,
                        onValueChange = { sku = it },
                        modifier = Modifier.weight(1f)
                    )
                    FormField(
                        label = "Category",
                        value = category,
                        placeholder = if (isPharmacy) "Antibiotics" else "Starters",
                        onValueChange = { category = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FormField(
                        label = if (isPharmacy) "MRP / Strip (₹) *" else "Price (₹) *",
                        value = priceText,
                        placeholder = "0",
                        keyboardType = KeyboardType.Decimal,
                        monospace = true,
                        onValueChange = {
                            priceText = it.filter { ch -> ch.isDigit() || ch == '.' }
                            errorText = null
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "item_price_input"
                    )
                    FormField(
                        label = if (isPharmacy) "Stock (Strips)" else "Stock (Servings)",
                        value = stockText,
                        placeholder = "10",
                        keyboardType = KeyboardType.Number,
                        monospace = true,
                        onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
                        modifier = Modifier.weight(1f)
                    )
                }

                // GST Rate quick chips
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "GST Rate (CGST + SGST)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate600
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.0, 5.0, 12.0, 18.0).forEach { rate ->
                            val selected = gstPercent == rate
                            FilterChip(
                                selected = selected,
                                onClick = { gstPercent = rate },
                                label = {
                                    Text(
                                        text = "${rate.toInt()}%",
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Slate50,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }

                if (!isPharmacy) {
                    // Restaurant-specific fields
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Food Type",
                            style = MaterialTheme.typography.labelLarge,
                            color = Slate900
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { isVeg = true },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isVeg) Emerald.copy(alpha = 0.12f) else Slate50,
                                border = BorderStroke(1.dp, if (isVeg) Emerald else Slate200)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    VegIndicator(isVeg = true)
                                    Text("Veg", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { isVeg = false },
                                shape = RoundedCornerShape(10.dp),
                                color = if (!isVeg) RedDanger.copy(alpha = 0.12f) else Slate50,
                                border = BorderStroke(1.dp, if (!isVeg) RedDanger else Slate200)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    VegIndicator(isVeg = false)
                                    Text("Non-Veg", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    FormField(
                        label = "Quick Modifiers (comma-separated)",
                        value = modifiersText,
                        placeholder = "Less Spicy, No Onion, Extra Cheese",
                        onValueChange = { modifiersText = it }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Available on Menu", style = MaterialTheme.typography.labelLarge, color = Slate900)
                            Text("Toggle off to mark Out of Stock", style = MaterialTheme.typography.bodySmall, color = Slate500)
                        }
                        Switch(checked = isAvailable, onCheckedChange = { isAvailable = it })
                    }
                } else {
                    // Pharmacy-specific fields
                    FormField(
                        label = "Generic Salt / Composition",
                        value = genericSalt,
                        placeholder = "e.g. Paracetamol 500mg",
                        onValueChange = { genericSalt = it }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FormField(
                            label = "HSN Code",
                            value = hsnCode,
                            placeholder = "300490",
                            monospace = true,
                            onValueChange = { hsnCode = it },
                            modifier = Modifier.weight(1f)
                        )
                        FormField(
                            label = "Purchase Price (₹)",
                            value = purchasePriceText,
                            placeholder = "0",
                            keyboardType = KeyboardType.Decimal,
                            monospace = true,
                            onValueChange = { purchasePriceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FormField(
                            label = "Batch No.",
                            value = batchNumber,
                            placeholder = "BCH-2501",
                            monospace = true,
                            onValueChange = { batchNumber = it },
                            modifier = Modifier.weight(1f)
                        )
                        FormField(
                            label = "Expiry (YYYY-MM)",
                            value = expiryDate,
                            placeholder = "2028-06",
                            monospace = true,
                            onValueChange = { expiryDate = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FormField(
                            label = "Tabs / Strip",
                            value = tabletsPerStripText,
                            placeholder = "10",
                            keyboardType = KeyboardType.Number,
                            monospace = true,
                            onValueChange = { tabletsPerStripText = it.filter { ch -> ch.isDigit() } },
                            modifier = Modifier.weight(0.8f)
                        )
                        FormField(
                            label = "Manufacturer",
                            value = manufacturer,
                            placeholder = "e.g. Cipla Ltd",
                            onValueChange = { manufacturer = it },
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Schedule H (Rx Only)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isScheduleH) ScheduleHRose else Slate900
                            )
                            Text(
                                text = "Prompts for Doctor / Patient name in cart",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate500
                            )
                        }
                        Switch(
                            checked = isScheduleH,
                            onCheckedChange = { isScheduleH = it }
                        )
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = RedDanger,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onDelete != null && existingItem != null) {
                        OutlinedButton(
                            onClick = { onDelete(existingItem.id) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("delete_item_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RedDanger)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete item",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            val trimmedName = name.trim()
                            val parsedPrice = priceText.toDoubleOrNull()
                            if (trimmedName.isEmpty()) {
                                errorText = "Please enter an item name."
                                return@Button
                            }
                            if (parsedPrice == null || parsedPrice <= 0.0) {
                                errorText = "Please enter a valid price greater than 0."
                                return@Button
                            }
                            val tabsPerStrip = (tabletsPerStripText.toIntOrNull() ?: 10).coerceAtLeast(1)
                            val rawStock = stockText.toDoubleOrNull() ?: 0.0
                            val stockUnits = if (isPharmacy) rawStock * tabsPerStrip else rawStock
                            val parsedMods = modifiersText
                                .split(",")
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }

                            val item = CatalogItem(
                                id = existingItem?.id ?: "${if (isPharmacy) "med" else "rest"}_${UUID.randomUUID().toString().take(8)}",
                                mode = mode,
                                sku = sku.trim().ifEmpty { if (isPharmacy) "SKU-${(1000..9999).random()}" else "R${(100..999).random()}" },
                                name = trimmedName,
                                category = category.trim().ifEmpty { if (isPharmacy) "General" else "Menu" },
                                price = parsedPrice,
                                gstPercent = gstPercent,
                                stockUnits = stockUnits,
                                isAvailable = isAvailable,
                                isVeg = isVeg,
                                modifiers = if (isPharmacy) emptyList() else parsedMods,
                                genericSalt = if (isPharmacy) genericSalt.trim() else "",
                                hsnCode = if (isPharmacy) hsnCode.trim() else "",
                                purchasePrice = if (isPharmacy) purchasePriceText.toDoubleOrNull() ?: 0.0 else 0.0,
                                manufacturer = if (isPharmacy) manufacturer.trim() else "",
                                batchNumber = if (isPharmacy) batchNumber.trim().ifEmpty { "BCH-NEW" } else "",
                                expiryDate = if (isPharmacy) expiryDate.trim() else "",
                                tabletsPerStrip = tabsPerStrip,
                                isScheduleH = if (isPharmacy) isScheduleH else false
                            )
                            onSave(item)
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("save_item_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = PureWhite
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isEditing) "Update" else "Add Item",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    monospace: Boolean = false,
    testTag: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        placeholder = { Text(placeholder, color = Slate500) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(10.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = if (monospace) JetBrainsMono else MaterialTheme.typography.bodyMedium.fontFamily
        ),
        modifier = modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Slate50,
            unfocusedContainerColor = Slate50,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = Slate200
        )
    )
}
