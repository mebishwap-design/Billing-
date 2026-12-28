package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CatalogItem
import com.example.data.DiningTable
import com.example.data.DiscountType
import com.example.data.ExpiryStatus
import com.example.data.IndustryMode
import com.example.data.OrderType
import com.example.data.TableStatus
import com.example.data.UnitType
import com.example.domain.BillingCalculator
import com.example.ui.PosUiState
import com.example.ui.components.CartPanel
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ExpiryBadge
import com.example.ui.components.PosSurfaceCard
import com.example.ui.components.ScheduleHBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.VegIndicator
import com.example.ui.theme.Amber
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.BlueBorder
import com.example.ui.theme.BlueInfo
import com.example.ui.theme.BlueSoft
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RestOrange
import com.example.ui.theme.RestOrangeBorder
import com.example.ui.theme.RestOrangeSoft
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate900

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingPosScreen(
    state: PosUiState,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onOrderTypeChange: (OrderType) -> Unit,
    onTableSelect: (String) -> Unit,
    onTableMarkAvailable: (String) -> Unit,
    onCatalogItemClick: (CatalogItem) -> Unit,
    onQuickAddLoose: (CatalogItem) -> Unit,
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
    onSetMobileCartVisible: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val categories by remember(state.catalog, state.mode) {
        derivedStateOf {
            listOf("All") + state.activeCatalog.map { it.category }.distinct()
        }
    }

    val filteredItems by remember(state.catalog, state.mode, state.searchQuery, state.selectedCategory) {
        derivedStateOf {
            val q = state.searchQuery.trim().lowercase()
            state.activeCatalog.filter { item ->
                val catMatch = state.selectedCategory == "All" || item.category == state.selectedCategory
                val queryMatch = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.sku.lowercase().contains(q) ||
                    item.category.lowercase().contains(q) ||
                    item.genericSalt.lowercase().contains(q) ||
                    item.batchNumber.lowercase().contains(q)
                catMatch && queryMatch
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp

        if (isWide) {
            // Split-Screen Desktop / Tablet POS Workspace
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CatalogPane(
                    state = state,
                    categories = categories,
                    items = filteredItems,
                    isWide = true,
                    onSearchChange = onSearchChange,
                    onCategoryChange = onCategoryChange,
                    onOrderTypeChange = onOrderTypeChange,
                    onTableSelect = onTableSelect,
                    onTableMarkAvailable = onTableMarkAvailable,
                    onCatalogItemClick = onCatalogItemClick,
                    onQuickAddLoose = onQuickAddLoose,
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                )
                CartPanel(
                    state = state,
                    onUpdateQuantity = onUpdateQuantity,
                    onToggleUnit = onToggleUnit,
                    onUpdateLineDiscount = onUpdateLineDiscount,
                    onUpdateBillDiscount = onUpdateBillDiscount,
                    onUpdateBillDiscountReason = onUpdateBillDiscountReason,
                    onDoctorPatientChange = onDoctorPatientChange,
                    onClearCart = onClearCart,
                    onSendKot = onSendKot,
                    onVoidKot = onVoidKot,
                    onGenerateBill = onGenerateBill,
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                )
            }
        } else {
            // Phone layout: Catalog + sticky floating Cart summary bar that opens ModalBottomSheet
            Box(modifier = Modifier.fillMaxSize()) {
                CatalogPane(
                    state = state,
                    categories = categories,
                    items = filteredItems,
                    isWide = false,
                    onSearchChange = onSearchChange,
                    onCategoryChange = onCategoryChange,
                    onOrderTypeChange = onOrderTypeChange,
                    onTableSelect = onTableSelect,
                    onTableMarkAvailable = onTableMarkAvailable,
                    onCatalogItemClick = onCatalogItemClick,
                    onQuickAddLoose = onQuickAddLoose,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp)
                        .padding(top = 10.dp, bottom = if (state.cart.isNotEmpty()) 78.dp else 8.dp)
                )

                // Floating sticky cart bar on mobile
                if (state.cart.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSetMobileCartVisible(true) }
                            .testTag("mobile_cart_bar"),
                        shape = RoundedCornerShape(14.dp),
                        color = Slate900,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "${state.cartItemCount} item${if (state.cartItemCount == 1) "" else "s"} in bill",
                                    color = PureWhite.copy(alpha = 0.8f),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = BillingCalculator.formatInr(state.billingSummary.grandTotal, showDecimals = false),
                                    color = PureWhite,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                            Button(
                                onClick = { onSetMobileCartVisible(true) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = PureWhite
                                )
                            ) {
                                Text("View Bill", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (state.showMobileCartSheet) {
                ModalBottomSheet(
                    onDismissRequest = { onSetMobileCartVisible(false) },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = Slate50
                ) {
                    CartPanel(
                        state = state,
                        onUpdateQuantity = onUpdateQuantity,
                        onToggleUnit = onToggleUnit,
                        onUpdateLineDiscount = onUpdateLineDiscount,
                        onUpdateBillDiscount = onUpdateBillDiscount,
                        onUpdateBillDiscountReason = onUpdateBillDiscountReason,
                        onDoctorPatientChange = onDoctorPatientChange,
                        onClearCart = onClearCart,
                        onSendKot = onSendKot,
                        onVoidKot = onVoidKot,
                        onGenerateBill = onGenerateBill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogPane(
    state: PosUiState,
    categories: List<String>,
    items: List<CatalogItem>,
    isWide: Boolean,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onOrderTypeChange: (OrderType) -> Unit,
    onTableSelect: (String) -> Unit,
    onTableMarkAvailable: (String) -> Unit,
    onCatalogItemClick: (CatalogItem) -> Unit,
    onQuickAddLoose: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Restaurant Order Type & Table Grid Bar
        if (state.mode == IndustryMode.RESTAURANT) {
            RestaurantOrderAndTablesBar(
                orderType = state.orderType,
                tables = state.activeTables,
                selectedTableId = state.selectedTableId,
                onOrderTypeChange = onOrderTypeChange,
                onTableSelect = onTableSelect,
                onTableMarkAvailable = onTableMarkAvailable
            )
        }

        // Fast Search / Barcode Bar
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    text = if (state.mode == IndustryMode.PHARMACY) {
                        "Search brand, generic salt, or barcode…"
                    } else {
                        "Search dishes, category, or code…"
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = if (state.mode == IndustryMode.PHARMACY) {
                        Icons.Rounded.QrCodeScanner
                    } else {
                        Icons.Rounded.Search
                    },
                    contentDescription = "Search catalog",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pos_search_input"),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PureWhite,
                unfocusedContainerColor = PureWhite,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Slate200
            )
        )

        // Category Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                val selected = state.selectedCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { onCategoryChange(cat) },
                    label = { Text(cat, maxLines = 1) },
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

        // Items Grid / List
        if (items.isEmpty()) {
            PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                EmptyStateView(
                    icon = Icons.Rounded.Search,
                    title = "No matching items",
                    subtitle = "Try clearing the search query or picking another category"
                )
            }
        } else if (state.mode == IndustryMode.RESTAURANT) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = if (isWide) 180.dp else 156.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(items, key = { it.id }) { item ->
                    val inCartQty = state.cart.filter { it.item.id == item.id }.sumOf { it.quantity }
                    RestaurantMenuCard(
                        item = item,
                        inCartQty = inCartQty,
                        onClick = { onCatalogItemClick(item) }
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(items, key = { it.id }) { item ->
                    val inCartQty = state.cart.filter { it.item.id == item.id }.sumOf { it.quantity }
                    PharmacyMedicineCard(
                        item = item,
                        inCartQty = inCartQty,
                        onAddStrip = { onCatalogItemClick(item) },
                        onAddLoose = { onQuickAddLoose(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RestaurantOrderAndTablesBar(
    orderType: OrderType,
    tables: List<DiningTable>,
    selectedTableId: String,
    onOrderTypeChange: (OrderType) -> Unit,
    onTableSelect: (String) -> Unit,
    onTableMarkAvailable: (String) -> Unit
) {
    PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Order type tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val options = listOf(
                    Triple(OrderType.DINE_IN, "Dine-In", Icons.Rounded.TableRestaurant),
                    Triple(OrderType.TAKEAWAY, "Takeaway", Icons.Rounded.ShoppingBag),
                    Triple(OrderType.DELIVERY, "Delivery", Icons.Rounded.TwoWheeler)
                )
                options.forEach { (type, label, icon) ->
                    val active = orderType == type
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOrderTypeChange(type) }
                            .testTag("order_type_${type.name}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else Slate50,
                        border = BorderStroke(
                            1.dp,
                            if (active) MaterialTheme.colorScheme.primary else Slate200
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) PureWhite else Slate600,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = label,
                                color = if (active) PureWhite else Slate900,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Table Grid T1–T8 when Dine-In
            if (orderType == OrderType.DINE_IN && tables.isNotEmpty()) {
                val selectedTable = tables.find { it.id == selectedTableId }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tables (${tables.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Slate600
                    )
                    if (selectedTable != null && selectedTable.status != TableStatus.AVAILABLE) {
                        TextButton(
                            onClick = { onTableMarkAvailable(selectedTable.id) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = Emerald
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Free ${selectedTable.label}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Emerald
                            )
                        }
                    }
                }

                // 2 rows of 4 compact color-coded table tiles
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tables.chunked(4).forEach { rowTables ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowTables.forEach { tbl ->
                                TableChip(
                                    table = tbl,
                                    selected = tbl.id == selectedTableId,
                                    onClick = { onTableSelect(tbl.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Compact Legend
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(Emerald, "Available")
                    LegendDot(RestOrange, "Occupied")
                    LegendDot(BlueInfo, "Bill Printed")
                }
            }
        }
    }
}

@Composable
private fun TableChip(
    table: DiningTable,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, border, fg) = when (table.status) {
        TableStatus.AVAILABLE -> Triple(EmeraldSoft, EmeraldBorder, EmeraldDark)
        TableStatus.OCCUPIED -> Triple(RestOrangeSoft, RestOrangeBorder, RestOrange)
        TableStatus.BILL_PRINTED -> Triple(BlueSoft, BlueBorder, BlueInfo)
    }

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag("table_tile_${table.id}"),
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(
            width = if (selected) 2.2.dp else 1.dp,
            color = if (selected) Slate900 else border
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = table.label,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = fg
            )
            Text(
                text = when {
                    table.kotCount > 0 -> "KOT #${table.kotCount}"
                    table.status == TableStatus.AVAILABLE -> "${table.seats} seats"
                    else -> table.status.label
                },
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(color)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = Slate500,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun RestaurantMenuCard(
    item: CatalogItem,
    inCartQty: Int,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = item.isAvailable) { onClick() }
            .testTag("catalog_item_${item.id}"),
        shape = RoundedCornerShape(14.dp),
        color = if (item.isAvailable) PureWhite else Slate50,
        border = BorderStroke(
            width = if (inCartQty > 0) 1.5.dp else 1.dp,
            color = when {
                !item.isAvailable -> Slate200
                inCartQty > 0 -> MaterialTheme.colorScheme.primary
                else -> Slate200
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VegIndicator(item.isVeg)
                    Text(
                        text = item.sku,
                        fontFamily = JetBrainsMono,
                        fontSize = 10.sp,
                        color = Slate500
                    )
                }
                if (!item.isAvailable) {
                    StatusPill(
                        text = "Out",
                        containerColor = com.example.ui.theme.RedSoft,
                        contentColor = RedDanger
                    )
                } else if (inCartQty > 0) {
                    StatusPill(
                        text = "x$inCartQty",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = PureWhite,
                        monospace = true
                    )
                } else if (item.modifiers.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Has modifiers",
                        tint = Slate500,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (item.isAvailable) Slate900 else Slate500,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(36.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = BillingCalculator.formatInr(item.price, showDecimals = false),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (item.isAvailable) Slate900 else Slate500
                    )
                    Text(
                        text = if (item.isAvailable) "GST ${item.gstPercent.toInt()}% · ${item.stockUnits.toInt()} left" else "Unavailable",
                        fontSize = 10.sp,
                        color = if (!item.isAvailable) RedDanger else if (item.stockUnits <= 10) AmberDark else Slate500
                    )
                }
                if (item.isAvailable) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add ${item.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PharmacyMedicineCard(
    item: CatalogItem,
    inCartQty: Int,
    onAddStrip: () -> Unit,
    onAddLoose: () -> Unit
) {
    val expiryStatus = remember(item.expiryDate) {
        BillingCalculator.getExpiryStatus(item.expiryDate)
    }
    val expiryDisplay = remember(item.expiryDate) {
        BillingCalculator.formatExpiryDisplay(item.expiryDate)
    }
    val borderColor = when {
        inCartQty > 0 -> MaterialTheme.colorScheme.primary
        expiryStatus == ExpiryStatus.EXPIRED -> RedDanger.copy(alpha = 0.55f)
        expiryStatus == ExpiryStatus.NEAR_EXPIRY -> Amber.copy(alpha = 0.6f)
        else -> Slate200
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catalog_item_${item.id}"),
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(if (inCartQty > 0) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Medication,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (inCartQty > 0) {
                            StatusPill(
                                text = "x$inCartQty",
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = PureWhite,
                                monospace = true
                            )
                        }
                    }
                    Text(
                        text = item.genericSalt,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = BillingCalculator.formatInr(item.price),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Slate900
                    )
                    Text(
                        text = "Strip of ${item.tabletsPerStrip} · ${BillingCalculator.formatInr(item.looseTabletPrice)}/tab",
                        fontSize = 10.sp,
                        color = Slate500
                    )
                }
            }

            // Metadata chips row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.isScheduleH) {
                    ScheduleHBadge()
                }
                ExpiryBadge(expiryDisplay, expiryStatus)
                StatusPill(
                    text = "Batch ${item.batchNumber}",
                    containerColor = Slate50,
                    contentColor = Slate600,
                    borderColor = Slate200,
                    monospace = true
                )
                StatusPill(
                    text = "${item.fullStripsInStock} strips (${item.stockUnits.toInt()} tabs)",
                    containerColor = if (item.fullStripsInStock <= 5) AmberSoft else Slate50,
                    contentColor = if (item.fullStripsInStock <= 5) AmberDark else Slate600
                )
            }

            // Action row: barcode + Add Strip / Add Loose buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SKU ${item.sku}",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    color = Slate500
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onAddLoose() },
                        shape = RoundedCornerShape(8.dp),
                        color = Slate50,
                        border = BorderStroke(1.dp, Slate200)
                    ) {
                        Text(
                            text = "+ Loose Tab",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate900
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onAddStrip() },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "+ Strip",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                    }
                }
            }
        }
    }
}
