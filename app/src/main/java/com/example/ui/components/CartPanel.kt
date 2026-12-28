package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RoomService
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CartLineItem
import com.example.data.DiscountType
import com.example.data.IndustryMode
import com.example.data.OrderType
import com.example.data.UnitType
import com.example.domain.BillingCalculator
import com.example.ui.PosUiState
import com.example.ui.theme.Emerald
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedDanger
import com.example.ui.theme.ScheduleHRose
import com.example.ui.theme.ScheduleHSoft
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate900
import java.util.Locale

@Composable
fun CartPanel(
    state: PosUiState,
    onUpdateQuantity: (String, Int) -> Unit,
    onToggleUnit: (String, UnitType) -> Unit,
    onUpdateLineDiscount: (String, Double, DiscountType) -> Unit,
    onUpdateBillDiscount: (Double, DiscountType) -> Unit,
    onUpdateBillDiscountReason: (String) -> Unit,
    onDoctorPatientChange: (String) -> Unit,
    onClearCart: () -> Unit,
    onSendKot: () -> Unit,
    onVoidKot: (String) -> Unit,
    onGenerateBill: () -> Unit,
    modifier: Modifier = Modifier
) {
    var discountInput by remember(state.billDiscountValue) {
        mutableStateOf(
            if (state.billDiscountValue == 0.0) ""
            else if (state.billDiscountValue % 1.0 == 0.0) state.billDiscountValue.toInt().toString()
            else state.billDiscountValue.toString()
        )
    }
    var showVoidKotDialog by remember { mutableStateOf(false) }
    var voidKotReason by remember { mutableStateOf("Guest changed order") }

    if (showVoidKotDialog) {
        AlertDialog(
            onDismissRequest = { showVoidKotDialog = false },
            containerColor = PureWhite,
            title = { Text("Void Active KOT?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This voids the kitchen order and logs it to the Audit & Loss Prevention report.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Wrong table", "Guest cancelled").forEach { preset ->
                            FilterChip(
                                selected = voidKotReason == preset,
                                onClick = { voidKotReason = preset },
                                label = { Text(preset, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = voidKotReason,
                        onValueChange = { voidKotReason = it },
                        label = { Text("Void Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onVoidKot(voidKotReason)
                        showVoidKotDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger)
                ) {
                    Text("Void KOT", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showVoidKotDialog = false }) { Text("Cancel") }
            }
        )
    }

    PosSurfaceCard(modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cart Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Slate50)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Active Bill (${state.cartItemCount})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate900,
                        fontWeight = FontWeight.Bold
                    )
                    val subtitle = when (state.mode) {
                        IndustryMode.RESTAURANT -> {
                            if (state.orderType == OrderType.DINE_IN) {
                                val tbl = state.selectedTable
                                "Dine-In · ${tbl?.label ?: "T1"}" + if ((tbl?.kotCount ?: 0) > 0) " · KOT #${tbl?.kotCount}" else ""
                            } else {
                                state.orderType.label
                            }
                        }
                        IndustryMode.PHARMACY -> "Retail Pharmacy · Batch GST"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (state.cart.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.canSendKot && state.orderType == OrderType.DINE_IN && (state.selectedTable?.kotCount ?: 0) > 0) {
                            TextButton(
                                onClick = { showVoidKotDialog = true },
                                modifier = Modifier.testTag("void_kot_button"),
                                colors = ButtonDefaults.textButtonColors(contentColor = RedDanger)
                            ) {
                                Text("Void KOT", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        TextButton(
                            onClick = onClearCart,
                            modifier = Modifier.testTag("clear_cart_button"),
                            colors = ButtonDefaults.textButtonColors(contentColor = RedDanger)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Clear cart",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Clear", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            HorizontalDivider(color = Slate200)

            // Schedule H Rx Doctor/Patient input
            AnimatedVisibility(visible = state.hasScheduleHInCart) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ScheduleHSoft.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MedicalServices,
                            contentDescription = null,
                            tint = ScheduleHRose,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Schedule H Medicine Added — Rx Info",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ScheduleHRose
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = state.doctorPatientRef,
                        onValueChange = onDoctorPatientChange,
                        placeholder = {
                            Text(
                                "Doctor / Patient Name",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_h_input"),
                        shape = RoundedCornerShape(10.dp),
                        textStyle = MaterialTheme.typography.bodySmall,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = PureWhite,
                            unfocusedContainerColor = PureWhite,
                            focusedBorderColor = ScheduleHRose,
                            unfocusedBorderColor = ScheduleHRose.copy(alpha = 0.35f)
                        )
                    )
                }
            }

            // Line Items List
            if (state.cart.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.ShoppingCart,
                    title = "Cart is empty",
                    subtitle = if (state.mode == IndustryMode.RESTAURANT) {
                        "Tap any dish to add it with optional kitchen modifiers"
                    } else {
                        "Search brand, salt, or barcode to add medicines"
                    },
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.cart, key = { it.lineId }) { line ->
                        CartLineCard(
                            line = line,
                            canApplyDiscount = state.canApplyDiscount,
                            onUpdateQuantity = { delta -> onUpdateQuantity(line.lineId, delta) },
                            onToggleUnit = { unit -> onToggleUnit(line.lineId, unit) },
                            onQuickDiscount = { pct ->
                                onUpdateLineDiscount(line.lineId, pct, DiscountType.PERCENT)
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = Slate200)

            // Bill-level Discount & GST Breakdown
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Slate50)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Discount control row (guarded by apply_discount permission)
                if (state.canApplyDiscount) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Bill Disc",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate600
                        )
                        // % vs ₹ toggle
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Row {
                                listOf(DiscountType.PERCENT, DiscountType.FLAT).forEach { dtype ->
                                    val active = state.billDiscountType == dtype
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(
                                                if (active) MaterialTheme.colorScheme.primary else PureWhite
                                            )
                                            .clickable {
                                                onUpdateBillDiscount(state.billDiscountValue, dtype)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dtype.symbol,
                                            color = if (active) PureWhite else Slate600,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = discountInput,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() || it == '.' }.take(6)
                                discountInput = clean
                                val parsed = clean.toDoubleOrNull() ?: 0.0
                                onUpdateBillDiscount(parsed, state.billDiscountType)
                            },
                            placeholder = { Text("0", fontSize = 12.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bill_discount_input"),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = PureWhite,
                                unfocusedContainerColor = PureWhite,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Slate200
                            )
                        )
                    }

                    // Quick discount preset chips when cart has items
                    if (state.cart.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.0, 5.0, 10.0).forEach { pct ->
                                val selected = state.billDiscountType == DiscountType.PERCENT && state.billDiscountValue == pct
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            discountInput = if (pct == 0.0) "" else pct.toInt().toString()
                                            onUpdateBillDiscount(pct, DiscountType.PERCENT)
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else PureWhite,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else Slate200
                                    )
                                ) {
                                    Text(
                                        text = if (pct == 0.0) "No Disc" else "${pct.toInt()}% off",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Slate600
                                    )
                                }
                            }
                        }
                        if (state.billingSummary.itemDiscounts + state.billingSummary.billDiscountAmount > 0.0) {
                            OutlinedTextField(
                                value = state.billDiscountReason,
                                onValueChange = onUpdateBillDiscountReason,
                                placeholder = { Text("Discount reason (e.g. Loyalty / Promo)", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("discount_reason_input"),
                                textStyle = MaterialTheme.typography.bodySmall,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = PureWhite,
                                    unfocusedContainerColor = PureWhite,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = Slate200
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                val s = state.billingSummary
                KeyValueRow("Subtotal", BillingCalculator.formatInr(s.subtotal))
                val totalDisc = s.itemDiscounts + s.billDiscountAmount
                if (totalDisc > 0.0) {
                    KeyValueRow(
                        label = "Discount",
                        value = "-${BillingCalculator.formatInr(totalDisc)}",
                        valueColor = Emerald
                    )
                }
                val halfRate = s.effectiveGstPercent / 2.0
                val halfLabel = if (halfRate > 0) " (${trimZero(halfRate)}%)" else ""
                KeyValueRow("CGST$halfLabel", BillingCalculator.formatInr(s.cgstAmount))
                KeyValueRow("SGST$halfLabel", BillingCalculator.formatInr(s.sgstAmount))
                if (s.roundOff != 0.0) {
                    val sign = if (s.roundOff > 0) "+" else ""
                    KeyValueRow("Round Off", "$sign${String.format(Locale.US, "%.2f", s.roundOff)}")
                }

                HorizontalDivider(color = Slate300, modifier = Modifier.padding(vertical = 2.dp))
                KeyValueRow(
                    label = "Grand Total",
                    value = BillingCalculator.formatInr(s.grandTotal, showDecimals = false),
                    labelColor = Slate900,
                    valueColor = MaterialTheme.colorScheme.primary,
                    bold = true
                )

                Spacer(Modifier.height(6.dp))

                if (state.canSendKot) {
                    val kotPrinter = state.activeKotPrinter
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RoomService,
                            contentDescription = null,
                            tint = if (kotPrinter != null) Emerald else Slate500,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (kotPrinter != null) {
                                "KOT Printer: ${kotPrinter.name} (${kotPrinter.endpointSummary})"
                            } else {
                                "KOT Printer: Not set (configure in Settings)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (kotPrinter != null) Emerald else Slate500,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.canSendKot) {
                        OutlinedButton(
                            onClick = onSendKot,
                            enabled = state.cart.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("send_kot_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, if (state.cart.isNotEmpty()) Emerald else Slate300),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Emerald
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RoomService,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Send KOT",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = onGenerateBill,
                        enabled = state.cart.isNotEmpty() && state.canCreateBill,
                        modifier = Modifier
                            .weight(if (state.canSendKot) 1.25f else 1f)
                            .height(48.dp)
                            .testTag("generate_bill_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = PureWhite
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Generate Bill",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartLineCard(
    line: CartLineItem,
    canApplyDiscount: Boolean,
    onUpdateQuantity: (Int) -> Unit,
    onToggleUnit: (UnitType) -> Unit,
    onQuickDiscount: (Double) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, Slate200)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (line.item.mode == IndustryMode.RESTAURANT) {
                            VegIndicator(line.item.isVeg)
                        }
                        Text(
                            text = line.item.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = buildString {
                            append(BillingCalculator.formatInr(line.unitPrice))
                            if (line.item.mode == IndustryMode.PHARMACY) {
                                append(if (line.selectedUnit == UnitType.LOOSE) " / tab" else " / strip")
                                append(" · ${line.item.batchNumber}")
                            } else {
                                append(" · GST ${trimZero(line.item.gstPercent)}%")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMono,
                        color = Slate500
                    )
                    if (line.selectedModifiers.isNotEmpty()) {
                        Text(
                            text = line.selectedModifiers.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = BillingCalculator.formatInr(line.taxableAmount),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    if (line.discountAmount > 0.0) {
                        Text(
                            text = "-${BillingCalculator.formatInr(line.discountAmount)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            color = Emerald
                        )
                    }
                }
            }

            // Bottom row: Qty Stepper + Pharmacy Strip/Loose toggle + Item 5% Disc chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Slate100,
                        border = BorderStroke(1.dp, Slate200)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onUpdateQuantity(-1) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Decrease quantity",
                                    tint = Slate900,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = line.quantity.toString(),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Slate900,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(onClick = { onUpdateQuantity(1) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Increase quantity",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (line.item.mode == IndustryMode.PHARMACY) {
                        // Strip vs Loose unit toggle
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Slate100,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Row(modifier = Modifier.padding(2.dp)) {
                                UnitToggleChip(
                                    label = "Strip",
                                    active = line.selectedUnit == UnitType.STRIP,
                                    onClick = { onToggleUnit(UnitType.STRIP) }
                                )
                                UnitToggleChip(
                                    label = "Loose",
                                    active = line.selectedUnit == UnitType.LOOSE,
                                    onClick = { onToggleUnit(UnitType.LOOSE) }
                                )
                            }
                        }
                    }

                    // Quick item-level 5% toggle (guarded by apply_discount permission)
                    if (canApplyDiscount) {
                        val hasItemDisc = line.discountValue > 0.0
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onQuickDiscount(if (hasItemDisc) 0.0 else 5.0) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (hasItemDisc) MaterialTheme.colorScheme.secondaryContainer else PureWhite,
                            border = BorderStroke(1.dp, if (hasItemDisc) Emerald else Slate200)
                        ) {
                            Text(
                                text = if (hasItemDisc) "${trimZero(line.discountValue)}%" else "-5%",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasItemDisc) Emerald else Slate600
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) MaterialTheme.colorScheme.primary else Slate100)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) PureWhite else Slate600
        )
    }
}

private fun trimZero(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
}
