package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CatalogItem
import com.example.data.ExpiryStatus
import com.example.data.IndustryMode
import com.example.domain.BillingCalculator
import com.example.ui.PosUiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ExpiryBadge
import com.example.ui.components.PosSurfaceCard
import com.example.ui.components.ScheduleHBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.VegIndicator
import com.example.ui.theme.Amber
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate900

private enum class StockFilter(val label: String) {
    ALL("All"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock"),
    EXPIRY_ALERT("Expiry Alert"),
    SCHEDULE_H("Schedule H")
}

@Composable
fun CatalogScreen(
    state: PosUiState,
    onAdjustStock: (CatalogItem, Double) -> Unit,
    onToggleAvailability: (CatalogItem) -> Unit,
    onImportCsv: () -> Unit,
    onAddItem: () -> Unit,
    onEditItem: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPharmacy = state.tenantType == IndustryMode.PHARMACY
    var query by remember { mutableStateOf("") }
    var stockFilter by remember(state.tenantType) { mutableStateOf(StockFilter.ALL) }

    val availableFilters = remember(isPharmacy) {
        if (isPharmacy) listOf(StockFilter.ALL, StockFilter.LOW_STOCK, StockFilter.EXPIRY_ALERT, StockFilter.SCHEDULE_H)
        else listOf(StockFilter.ALL, StockFilter.LOW_STOCK, StockFilter.OUT_OF_STOCK)
    }

    val filtered by remember(state.catalog, state.tenantType, query, stockFilter) {
        derivedStateOf {
            val q = query.trim().lowercase()
            state.activeCatalog.filter { item ->
                val matchesQuery = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.sku.lowercase().contains(q) ||
                    item.hsnCode.lowercase().contains(q) ||
                    item.genericSalt.lowercase().contains(q) ||
                    item.batchNumber.lowercase().contains(q)
                val matchesFilter = when (stockFilter) {
                    StockFilter.ALL -> true
                    StockFilter.LOW_STOCK -> {
                        if (isPharmacy) item.fullStripsInStock <= 5
                        else item.stockUnits <= 15
                    }
                    StockFilter.OUT_OF_STOCK -> !item.isAvailable
                    StockFilter.EXPIRY_ALERT -> {
                        val status = BillingCalculator.getExpiryStatus(item.expiryDate)
                        status == ExpiryStatus.NEAR_EXPIRY || status == ExpiryStatus.EXPIRED
                    }
                    StockFilter.SCHEDULE_H -> item.isScheduleH
                }
                matchesQuery && matchesFilter
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Action header bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPharmacy) "Medicine Inventory" else "Menu Manager",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )
                    Text(
                        text = if (state.canManageCatalog) {
                            "${state.activeCatalog.size} items · Full edit access"
                        } else {
                            "${state.activeCatalog.size} items · Read-only view"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate500
                    )
                }

                if (state.canManageCatalog) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isPharmacy) {
                            OutlinedButton(
                                onClick = onImportCsv,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("import_csv_button")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Import CSV", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Button(
                            onClick = onAddItem,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("add_catalog_item_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = PureWhite
                            )
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isPharmacy) "Add Med" else "Add Dish",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        if (isPharmacy) {
                            "Filter by brand, salt, HSN, batch, or barcode…"
                        } else {
                            "Filter menu by dish, category, or code…"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search catalog",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inventory_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PureWhite,
                    unfocusedContainerColor = PureWhite,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Slate200
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableFilters.forEach { f ->
                    val selected = stockFilter == f
                    FilterChip(
                        selected = selected,
                        onClick = { stockFilter = f },
                        label = { Text(f.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = PureWhite,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Slate200,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            if (filtered.isEmpty()) {
                PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    EmptyStateView(
                        icon = Icons.Rounded.Inventory2,
                        title = "No items match",
                        subtitle = "Adjust your search or filter to view catalog items"
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        InventoryRowCard(
                            item = item,
                            canManage = state.canManageCatalog,
                            onAdjust = { delta -> onAdjustStock(item, delta) },
                            onToggleAvailability = { onToggleAvailability(item) },
                            onEdit = { onEditItem(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryRowCard(
    item: CatalogItem,
    canManage: Boolean,
    onAdjust: (Double) -> Unit,
    onToggleAvailability: () -> Unit,
    onEdit: () -> Unit
) {
    val isPharmacy = item.mode == IndustryMode.PHARMACY
    val expiryStatus = BillingCalculator.getExpiryStatus(item.expiryDate)
    val stockProgress = if (isPharmacy) {
        (item.fullStripsInStock / 20f).coerceIn(0f, 1f)
    } else {
        (item.stockUnits.toFloat() / 60f).coerceIn(0f, 1f)
    }
    val isLow = if (isPharmacy) item.fullStripsInStock <= 5 else item.stockUnits <= 10
    val barColor = when {
        !item.isAvailable -> RedDanger
        expiryStatus == ExpiryStatus.EXPIRED -> RedDanger
        isLow -> Amber
        else -> Emerald
    }
    val stepDelta = if (isPharmacy) item.tabletsPerStrip.toDouble() else 5.0

    PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        if (!isPharmacy) VegIndicator(item.isVeg)
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isPharmacy) {
                            StatusPill(
                                text = if (item.isAvailable) "In Stock" else "Out of Stock",
                                containerColor = if (item.isAvailable) EmeraldSoft else RedSoft,
                                contentColor = if (item.isAvailable) EmeraldDark else RedDanger
                            )
                        }
                    }
                    Text(
                        text = if (isPharmacy) item.genericSalt else "${item.category} · ${item.sku}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = BillingCalculator.formatInr(item.price),
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Slate900
                        )
                        Text(
                            text = if (isPharmacy && item.purchasePrice > 0) {
                                "Pur ${BillingCalculator.formatInr(item.purchasePrice, false)} · GST ${item.gstPercent.toInt()}%"
                            } else {
                                "GST ${item.gstPercent.toInt()}%"
                            },
                            fontSize = 10.sp,
                            color = Slate500
                        )
                    }
                    if (canManage) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("edit_item_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit ${item.name}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (isPharmacy) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.isScheduleH) ScheduleHBadge()
                    ExpiryBadge(BillingCalculator.formatExpiryDisplay(item.expiryDate), expiryStatus)
                    StatusPill(
                        text = "Batch ${item.batchNumber}",
                        containerColor = Slate50,
                        contentColor = Slate600,
                        borderColor = Slate200,
                        monospace = true
                    )
                    if (item.hsnCode.isNotBlank()) {
                        StatusPill(
                            text = "HSN ${item.hsnCode}",
                            containerColor = Slate50,
                            contentColor = Slate600,
                            borderColor = Slate200,
                            monospace = true
                        )
                    }
                }
            }

            // Bottom stock / availability bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isPharmacy) {
                                "${item.fullStripsInStock} strips (${item.stockUnits.toInt()} tabs)"
                            } else {
                                "${item.stockUnits.toInt()} servings"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isLow) AmberDark else Slate600
                        )
                        if (isLow) {
                            StatusPill(
                                text = "Low Stock",
                                containerColor = AmberSoft,
                                contentColor = AmberDark
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { stockProgress },
                        color = barColor,
                        trackColor = Slate100,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }

                if (canManage) {
                    if (!isPharmacy) {
                        Switch(
                            checked = item.isAvailable,
                            onCheckedChange = { onToggleAvailability() },
                            modifier = Modifier.testTag("availability_toggle_${item.id}")
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Slate50,
                        border = BorderStroke(1.dp, Slate200)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onAdjust(-stepDelta) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Reduce stock",
                                    modifier = Modifier.size(18.dp),
                                    tint = Slate600
                                )
                            }
                            Text(
                                text = if (isPharmacy) "1s" else "5",
                                fontFamily = JetBrainsMono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate600
                            )
                            IconButton(onClick = { onAdjust(stepDelta) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Restock",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
