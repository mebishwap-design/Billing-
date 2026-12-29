package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BulkImportMode
import com.example.data.CartLineItem
import com.example.data.CashDrawerEntry
import com.example.data.CashEntryType
import com.example.data.CatalogItem
import com.example.data.CloudSyncRepository
import com.example.data.DiscountType
import com.example.data.IndustryMode
import com.example.data.InvoiceRecord
import com.example.data.KotLogRecord
import com.example.data.KotStatus
import com.example.data.KotTicket
import com.example.data.OnboardingDishDraft
import com.example.data.OnboardingMedicineDraft
import com.example.data.OnboardingStaffDraft
import com.example.data.OrderType
import com.example.data.PaymentMethod
import com.example.data.PaymentSplit
import com.example.data.PosRepository
import com.example.data.PrinterConfig
import com.example.data.PrinterConnectionType
import com.example.data.PrinterRole
import com.example.data.DiningTable
import com.example.data.SeedData
import com.example.data.SettingsEntity
import com.example.data.StaffMember
import com.example.data.StoreProfile
import com.example.data.SupplierDueRecord
import com.example.data.SyncStatus
import com.example.data.TableStatus
import com.example.data.TenantConfig
import com.example.data.TenantPlan
import com.example.data.TenantStatus
import com.example.data.UnitType
import com.example.domain.BillingCalculator
import com.example.domain.EscPosPrinter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class PosViewModel(
    private val repository: PosRepository,
    private val cloudRepository: CloudSyncRepository?,
    private val currentUserId: String,
    private val operatorEmail: String,
    private val operatorName: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PosUiState(
            operatorEmail = operatorEmail,
            isCloudEnabled = cloudRepository != null,
            isCloudBootstrapping = cloudRepository != null
        )
    )
    val uiState: StateFlow<PosUiState> = _uiState.asStateFlow()

    private var lastSettingsEntity: SettingsEntity? = null
    private var nonTableKotSeq = 0

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            bootstrapCloudAndAttachListeners()
        }

        viewModelScope.launch {
            repository.tenants.collect { list ->
                _uiState.update { current ->
                    val activeUser = current.currentUser
                    val nextTenant = list.find { it.id == activeUser?.tenantId }
                    // Remote suspend enforcement across tablets!
                    if (activeUser != null && nextTenant?.status == TenantStatus.SUSPENDED) {
                        current.copy(
                            tenants = list,
                            currentUser = null,
                            loginError = "Account suspended — please contact support or renew your subscription.",
                            cart = emptyList(),
                            showPaymentModal = false,
                            previewInvoice = null,
                            previewKot = null,
                            toastMessage = "Session ended: ${nextTenant.businessName} was suspended remotely."
                        )
                    } else {
                        current.copy(
                            tenants = list,
                            billingSummary = BillingCalculator.calculate(
                                current.cart,
                                current.billDiscountValue,
                                current.billDiscountType,
                                taxInclusive = nextTenant?.taxInclusive ?: false
                            )
                        )
                    }
                }
            }
        }

        viewModelScope.launch {
            repository.printers.collect { list ->
                _uiState.update { it.copy(printers = list) }
            }
        }

        viewModelScope.launch {
            repository.kotLogs.collect { list ->
                _uiState.update { it.copy(kotLogs = list) }
            }
        }

        viewModelScope.launch {
            repository.cashDrawerEntries.collect { list ->
                _uiState.update { it.copy(cashDrawerEntries = list) }
            }
        }

        viewModelScope.launch {
            repository.supplierDues.collect { list ->
                _uiState.update { it.copy(supplierDues = list) }
            }
        }

        viewModelScope.launch {
            combine(
                repository.staff,
                repository.catalog,
                repository.tables,
                repository.invoices,
                repository.settings
            ) { staff, catalog, tables, invoices, settings ->
                Quint(staff, catalog, tables, invoices, settings)
            }.collect { (staff, catalog, tables, invoices, settings) ->
                lastSettingsEntity = settings
                val profile = settings?.toProfile() ?: StoreProfile()
                _uiState.update { current ->
                    val refreshedUser = current.currentUser?.let { active ->
                        staff.find { it.id == active.id } ?: active
                    }
                    val lockedMode = refreshedUser?.businessType ?: current.mode
                    val resolvedOnline = settings?.isOnline ?: current.isOnline
                    val taxInc = current.tenants.find { it.id == refreshedUser?.tenantId }?.taxInclusive ?: false
                    current.copy(
                        currentUser = refreshedUser,
                        mode = lockedMode,
                        isOnline = resolvedOnline,
                        staffMembers = staff,
                        catalog = catalog,
                        tables = tables,
                        invoices = invoices,
                        storeProfile = profile,
                        billingSummary = BillingCalculator.calculate(
                            current.cart,
                            current.billDiscountValue,
                            current.billDiscountType,
                            taxInclusive = taxInc
                        )
                    )
                }
            }
        }
    }

    private fun <T> observeCloudStream(
        flow: Flow<T>,
        label: String,
        onData: suspend (T) -> Unit
    ) {
        viewModelScope.launch {
            flow.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                _uiState.update {
                    it.copy(
                        isCloudConnected = false,
                        cloudSyncError = "Cloud sync ($label): ${rootError.localizedMessage ?: "Unavailable"}"
                    )
                }
            }.collect { data ->
                _uiState.update {
                    it.copy(
                        isCloudConnected = true,
                        cloudSyncError = null
                    )
                }
                onData(data)
            }
        }
    }

    private suspend fun bootstrapCloudAndAttachListeners() {
        val cloud = cloudRepository
        if (cloud == null) {
            _uiState.update {
                it.copy(
                    isCloudBootstrapping = false,
                    isCloudConnected = false,
                    cloudSyncError = null
                )
            }
            return
        }
        val seedResult = cloud.ensureWorkspaceSeeded(
            displayName = operatorName,
            email = operatorEmail,
            tenants = SeedData.initialTenants(),
            staff = SeedData.initialStaff(),
            catalog = SeedData.initialCatalog(),
            tables = SeedData.initialTables(),
            invoices = repository.seedInitialInvoicesAsRecords(),
            printers = SeedData.initialPrinters()
        )
        seedResult.onFailure { err ->
            _uiState.update {
                it.copy(
                    isCloudBootstrapping = false,
                    isCloudConnected = false,
                    cloudSyncError = "Offline or cloud error: ${err.localizedMessage ?: "Unable to reach Firestore"}"
                )
            }
        }.onSuccess {
            _uiState.update {
                it.copy(
                    isCloudBootstrapping = false,
                    isCloudConnected = true,
                    cloudSyncError = null
                )
            }
        }

        // Attach real-time Firestore snapshot listeners regardless so recovery is automatic
        observeCloudStream(cloud.observeTenants(), "tenants") { list ->
            if (list.isNotEmpty()) repository.replaceTenantsFromCloud(list)
        }
        observeCloudStream(cloud.observeStaff(), "staff") { list ->
            if (list.isNotEmpty()) repository.replaceStaffFromCloud(list)
        }
        observeCloudStream(cloud.observeCatalog(), "catalog") { list ->
            if (list.isNotEmpty()) repository.replaceCatalogFromCloud(list)
        }
        observeCloudStream(cloud.observeTables(), "tables") { list ->
            if (list.isNotEmpty()) repository.replaceTablesFromCloud(list)
        }
        observeCloudStream(cloud.observeInvoices(), "invoices") { list ->
            repository.mergeInvoicesFromCloud(list)
        }
        observeCloudStream(cloud.observePrinters(), "printers") { list ->
            if (list.isNotEmpty()) repository.replacePrintersFromCloud(list)
        }
    }

    private fun reportCloudWriteResult(result: Result<Unit>) {
        result.onFailure { err ->
            _uiState.update {
                it.copy(cloudSyncError = err.localizedMessage ?: "Cloud write failed")
            }
        }
    }

    // === AUTHENTICATION & TENANT LOCKING ===
    private fun loginAs(user: StaffMember) {
        val state = _uiState.value
        val tenantTables = state.tables.filter { it.tenantId == user.tenantId }
        val defaultTableId = tenantTables.firstOrNull()?.id ?: ""
        val defaultTab = if (user.createBill) PosTab.BILLING else PosTab.INVOICES
        _uiState.update {
            it.copy(
                isSuperAdminLoggedIn = false,
                currentUser = user,
                loginError = null,
                mode = user.businessType,
                activeTab = defaultTab,
                selectedTableId = defaultTableId,
                searchQuery = "",
                selectedCategory = "All",
                cart = emptyList(),
                billDiscountValue = 0.0,
                billDiscountReason = "",
                doctorPatientRef = "",
                modifierItem = null,
                showPaymentModal = false,
                showItemEditor = false,
                showStaffEditor = false,
                showPrinterEditor = false,
                previewKot = null,
                billingSummary = BillingCalculator.calculate(emptyList(), 0.0, DiscountType.PERCENT),
                toastMessage = "Signed in as ${user.name} (${user.displayRole}) · ${user.businessName}"
            )
        }
    }

    fun loginWithCredentials(userId: String, pin: String) {
        val cleanId = userId.trim().lowercase()
        val cleanPin = pin.trim()
        if (cleanId.isEmpty() || cleanPin.isEmpty()) {
            _uiState.update { it.copy(loginError = "Invalid User ID or PIN/Password") }
            return
        }
        // Developer Super Admin Control Plane login
        if (cleanId == SeedData.SUPER_ADMIN_USER_ID && cleanPin == SeedData.SUPER_ADMIN_PIN) {
            _uiState.update {
                it.copy(
                    isSuperAdminLoggedIn = true,
                    currentUser = null,
                    loginError = null,
                    onboardingMode = null,
                    bulkUploadTargetTenant = null,
                    toastMessage = "Signed in to Developer Super Admin Control Plane"
                )
            }
            return
        }
        val state = _uiState.value
        val match = state.staffMembers.find {
            it.emailOrPhone.trim().lowercase() == cleanId && it.pin == cleanPin
        }
        if (match == null) {
            _uiState.update { it.copy(loginError = "Invalid User ID or PIN/Password") }
            return
        }
        val tenant = state.tenants.find { it.id == match.tenantId }
        when {
            tenant?.status == TenantStatus.SUSPENDED -> {
                _uiState.update {
                    it.copy(loginError = "Account suspended — please contact support or renew your subscription.")
                }
            }
            !match.isActive -> {
                _uiState.update { it.copy(loginError = "Account deactivated by Owner") }
            }
            else -> loginAs(match)
        }
    }

    fun clearLoginError() {
        _uiState.update { it.copy(loginError = null) }
    }

    fun logout() {
        _uiState.update {
            it.copy(
                isSuperAdminLoggedIn = false,
                currentUser = null,
                loginError = null,
                onboardingMode = null,
                bulkUploadTargetTenant = null,
                cart = emptyList(),
                searchQuery = "",
                selectedCategory = "All",
                billDiscountValue = 0.0,
                billDiscountReason = "",
                doctorPatientRef = "",
                modifierItem = null,
                showPaymentModal = false,
                previewInvoice = null,
                showItemEditor = false,
                showStaffEditor = false,
                showPrinterEditor = false,
                previewKot = null,
                showMobileCartSheet = false,
                billingSummary = BillingCalculator.calculate(emptyList(), 0.0, DiscountType.PERCENT)
            )
        }
    }

    fun selectTab(tab: PosTab) {
        val state = _uiState.value
        if (!state.visibleTabs.contains(tab)) return
        _uiState.update { it.copy(activeTab = tab) }
    }

    // === ONLINE / OFFLINE & SYNC ===
    fun toggleOnline(online: Boolean) {
        val wasOnline = _uiState.value.isOnline
        if (wasOnline == online) return

        _uiState.update { it.copy(isOnline = online) }
        persistSettingsPatch(isOnline = online)

        if (!online) {
            showToast("Offline Mode — bills will queue locally")
        } else {
            val pending = _uiState.value.pendingSyncCount
            if (pending > 0) {
                triggerAutoSync(pending)
            } else {
                showToast("Back online — all bills are synced")
            }
        }
    }

    fun syncPendingNow() {
        val state = _uiState.value
        if (!state.isOnline) {
            showToast("Cannot sync while offline. Switch to Online first.")
            return
        }
        if (state.pendingSyncCount == 0) {
            showToast("Sync queue is already up to date")
            return
        }
        triggerAutoSync(state.pendingSyncCount)
    }

    private fun triggerAutoSync(count: Int) {
        val cloud = cloudRepository
        if (cloud == null) {
            showToast("Local-only mode active (cloud sync disabled in this build)")
            return
        }
        val tenantId = _uiState.value.activeTenantId.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSyncing = true,
                    toastMessage = "Syncing $count pending bill${if (count == 1) "" else "s"}…"
                )
            }
            delay(400)
            val pending = repository.getPendingInvoices(tenantId)
            var syncedCount = 0
            pending.forEach { inv ->
                val result = cloud.upsertInvoice(inv.copy(syncStatus = SyncStatus.SYNCED))
                if (result.isSuccess) {
                    syncedCount += 1
                } else {
                    reportCloudWriteResult(result)
                }
            }
            val updated = if (syncedCount > 0 || pending.isEmpty()) {
                repository.syncPendingInvoices(tenantId)
            } else {
                0
            }
            if (updated > 0 && tenantId != null) {
                repository.markTenantOfflineSyncTestDone(tenantId)
                reportCloudWriteResult(cloud.markTenantOfflineSyncTestDone(tenantId))
            }
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    toastMessage = if (syncedCount > 0) {
                        "Synced $syncedCount bill${if (syncedCount == 1) "" else "s"} to cloud"
                    } else if (pending.isEmpty()) {
                        "All bills are already synced to cloud"
                    } else {
                        "Cloud sync retry needed — check connection"
                    }
                )
            }
        }
    }

    // === POS SEARCH & ORDER STATE ===
    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectOrderType(orderType: OrderType) {
        _uiState.update { it.copy(orderType = orderType) }
    }

    fun selectTable(tableId: String) {
        val state = _uiState.value
        val target = state.activeTables.find { it.id == tableId } ?: return
        val restored = if (target.activeItemsJson.isNotBlank() && target.activeItemsJson != "[]") {
            repository.deserializeCart(target.activeItemsJson)
        } else {
            emptyList()
        }
        val taxInc = state.activeTenant?.taxInclusive ?: false
        _uiState.update {
            it.copy(
                selectedTableId = tableId,
                orderType = OrderType.DINE_IN,
                cart = restored,
                billingSummary = BillingCalculator.calculate(restored, it.billDiscountValue, it.billDiscountType, taxInclusive = taxInc)
            )
        }
    }

    fun updateDoctorPatientRef(value: String) {
        _uiState.update { it.copy(doctorPatientRef = value) }
    }

    fun onCatalogItemClicked(item: CatalogItem) {
        val state = _uiState.value
        if (!state.canCreateBill) {
            showToast("Your role does not have billing permission")
            return
        }
        if (!item.isAvailable) {
            showToast("${item.name} is currently Out of Stock")
            return
        }
        if (item.mode == IndustryMode.RESTAURANT && item.modifiers.isNotEmpty()) {
            _uiState.update { it.copy(modifierItem = item) }
        } else {
            addItemToCart(item, emptyList(), UnitType.STRIP)
        }
    }

    fun dismissModifierDialog() {
        _uiState.update { it.copy(modifierItem = null) }
    }

    fun addItemToCart(
        item: CatalogItem,
        modifiers: List<String> = emptyList(),
        unitType: UnitType = UnitType.STRIP
    ) {
        val state = _uiState.value
        if (!state.canCreateBill || !item.isAvailable) return
        val modKey = modifiers.sorted().joinToString(",")
        val existing = state.cart.find {
            it.item.id == item.id &&
                it.selectedUnit == unitType &&
                it.selectedModifiers.sorted().joinToString(",") == modKey
        }
        val newCart = if (existing != null) {
            state.cart.map {
                if (it.lineId == existing.lineId) it.copy(quantity = it.quantity + 1) else it
            }
        } else {
            state.cart + CartLineItem(
                lineId = UUID.randomUUID().toString(),
                item = item,
                quantity = 1,
                selectedUnit = unitType,
                selectedModifiers = modifiers
            )
        }
        updateCart(newCart, clearModifier = true)
    }

    fun updateLineQuantity(lineId: String, delta: Int) {
        val newCart = _uiState.value.cart.mapNotNull { line ->
            if (line.lineId == lineId) {
                val next = line.quantity + delta
                if (next <= 0) null else line.copy(quantity = next)
            } else {
                line
            }
        }
        updateCart(newCart)
    }

    fun toggleLineUnit(lineId: String, unitType: UnitType) {
        val newCart = _uiState.value.cart.map { line ->
            if (line.lineId == lineId) line.copy(selectedUnit = unitType) else line
        }
        updateCart(newCart)
    }

    fun updateLineDiscount(lineId: String, value: Double, type: DiscountType) {
        if (!_uiState.value.canApplyDiscount) {
            showToast("Discount permission required")
            return
        }
        val newCart = _uiState.value.cart.map { line ->
            if (line.lineId == lineId) line.copy(discountValue = value.coerceAtLeast(0.0), discountType = type) else line
        }
        updateCart(newCart)
    }

    fun updateBillDiscount(value: Double, type: DiscountType) {
        if (!_uiState.value.canApplyDiscount) {
            showToast("Your role cannot apply discounts")
            return
        }
        _uiState.update { state ->
            val taxInc = state.activeTenant?.taxInclusive ?: false
            state.copy(
                billDiscountValue = value.coerceAtLeast(0.0),
                billDiscountType = type,
                billingSummary = BillingCalculator.calculate(state.cart, value.coerceAtLeast(0.0), type, taxInclusive = taxInc)
            )
        }
    }

    fun updateBillDiscountReason(reason: String) {
        _uiState.update { it.copy(billDiscountReason = reason.take(80)) }
    }

    fun clearCart() {
        updateCart(emptyList())
        _uiState.update { it.copy(billDiscountValue = 0.0, billDiscountReason = "", doctorPatientRef = "") }
    }

    private fun updateCart(newCart: List<CartLineItem>, clearModifier: Boolean = false) {
        _uiState.update {
            val taxInc = it.activeTenant?.taxInclusive ?: false
            it.copy(
                cart = newCart,
                modifierItem = if (clearModifier) null else it.modifierItem,
                billingSummary = BillingCalculator.calculate(newCart, it.billDiscountValue, it.billDiscountType, taxInclusive = taxInc)
            )
        }
    }

    fun sendKot(context: Context) {
        val state = _uiState.value
        if (!state.canSendKot) {
            showToast("Permission denied: Send KOT not enabled for your role")
            return
        }
        if (state.cart.isEmpty()) {
            showToast("Add items before sending a KOT")
            return
        }

        val now = System.currentTimeMillis()
        val kotNumber: Int
        val orderLabel: String

        if (state.orderType == OrderType.DINE_IN) {
            val table = state.selectedTable ?: return
            kotNumber = table.kotCount + 1
            orderLabel = "Dine-In · ${table.label}"
            val serialized = repository.serializeCart(state.cart)
            val updated = table.copy(
                status = TableStatus.OCCUPIED,
                kotCount = kotNumber,
                activeItemsJson = serialized,
                activeTotal = state.billingSummary.grandTotal
            )
            viewModelScope.launch {
                repository.saveTable(updated)
                if (state.isOnline) cloudRepository?.let { reportCloudWriteResult(it.upsertTable(updated)) }
            }
        } else {
            nonTableKotSeq += 1
            kotNumber = nonTableKotSeq
            orderLabel = state.orderType.label
        }

        val ticket = KotTicket(
            kotNumber = kotNumber,
            restaurantName = state.tenantBusinessName,
            orderLabel = orderLabel,
            waiterName = state.currentUser?.name.orEmpty(),
            timestampMs = now,
            items = state.cart
        )

        val serializedKotLines = BillingCalculator.toSerializedLines(state.cart)
        val kotLog = KotLogRecord(
            id = "kot_${now}_${UUID.randomUUID().toString().take(6)}",
            tenantId = state.activeTenantId,
            kotNumber = kotNumber,
            orderLabel = orderLabel,
            items = serializedKotLines,
            totalValue = serializedKotLines.sumOf { it.lineTotal },
            staffName = state.currentUser?.name.orEmpty().ifBlank { "Staff" },
            status = KotStatus.SENT,
            timestampMs = now
        )
        viewModelScope.launch { repository.saveKotLog(kotLog) }

        val kotPrinter = state.activeKotPrinter
        if (kotPrinter != null && kotPrinter.autoPrint && kotPrinter.connectionType != PrinterConnectionType.SYSTEM_PRINT) {
            _uiState.update { it.copy(isPrinting = true) }
            val kotText = EscPosPrinter.buildKotTicketText(ticket, kotPrinter.paperWidthMm)
            viewModelScope.launch {
                val result = EscPosPrinter.sendRawPrint(
                    context = context.applicationContext,
                    printer = kotPrinter,
                    plainText = kotText,
                    jobLabel = "KOT_$kotNumber"
                )
                when (result) {
                    is EscPosPrinter.PrintResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isPrinting = false,
                                previewKot = ticket.copy(
                                    printerName = kotPrinter.name,
                                    wasSentToPrinter = true,
                                    printError = null
                                ),
                                toastMessage = "KOT #$kotNumber printed on ${kotPrinter.name}"
                            )
                        }
                    }
                    is EscPosPrinter.PrintResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                isPrinting = false,
                                previewKot = ticket.copy(
                                    printerName = kotPrinter.name,
                                    wasSentToPrinter = false,
                                    printError = result.error
                                ),
                                toastMessage = "KOT #$kotNumber saved — printer unreachable"
                            )
                        }
                    }
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    previewKot = ticket.copy(
                        printerName = kotPrinter?.name,
                        wasSentToPrinter = false,
                        printError = null
                    ),
                    toastMessage = if (kotPrinter != null) {
                        "KOT #$kotNumber ready for ${kotPrinter.name}"
                    } else {
                        "KOT #$kotNumber created — configure a KOT printer in Settings"
                    }
                )
            }
        }
    }

    fun retryKotPrint(context: Context) {
        val ticket = _uiState.value.previewKot ?: return
        val kotPrinter = _uiState.value.activeKotPrinter
        if (kotPrinter == null) {
            showToast("No active KOT printer configured in Settings")
            return
        }
        _uiState.update { it.copy(isPrinting = true) }
        val kotText = EscPosPrinter.buildKotTicketText(ticket, kotPrinter.paperWidthMm)
        viewModelScope.launch {
            val result = EscPosPrinter.sendRawPrint(
                context = context.applicationContext,
                printer = kotPrinter,
                plainText = kotText,
                jobLabel = "KOT_${ticket.kotNumber}"
            )
            when (result) {
                is EscPosPrinter.PrintResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isPrinting = false,
                            previewKot = ticket.copy(
                                printerName = kotPrinter.name,
                                wasSentToPrinter = true,
                                printError = null
                            ),
                            toastMessage = result.message
                        )
                    }
                }
                is EscPosPrinter.PrintResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isPrinting = false,
                            previewKot = ticket.copy(
                                printerName = kotPrinter.name,
                                wasSentToPrinter = false,
                                printError = result.error
                            ),
                            toastMessage = result.error
                        )
                    }
                }
            }
        }
    }

    fun dismissKotPreview() {
        _uiState.update { it.copy(previewKot = null) }
    }

    fun openPaymentModal() {
        val state = _uiState.value
        if (!state.canCreateBill) {
            showToast("Your role cannot generate bills")
            return
        }
        if (state.cart.isEmpty()) {
            showToast("Add items to cart before billing")
            return
        }
        _uiState.update { it.copy(showPaymentModal = true, showMobileCartSheet = false) }
    }

    fun dismissPaymentModal() {
        _uiState.update { it.copy(showPaymentModal = false) }
    }

    fun setMobileCartVisible(visible: Boolean) {
        _uiState.update { it.copy(showMobileCartSheet = visible) }
    }

    fun completePayment(method: PaymentMethod, splits: List<PaymentSplit>) {
        val state = _uiState.value
        if (state.cart.isEmpty() || !state.canCreateBill) return

        val now = System.currentTimeMillis()
        val prefix = if (state.tenantType == IndustryMode.RESTAURANT) "RST" else "RX"
        val dateCode = SimpleDateFormat("yyMM", Locale.US).format(Date(now))
        val maxSeq = state.invoices.mapNotNull { it.invoiceNumber.substringAfterLast("-").toIntOrNull() }.maxOrNull() ?: 0
        val seq = (maxSeq + 1).toString().padStart(3, '0')
        val invNum = "$prefix-$dateCode-$seq"

        val orderMeta = when (state.tenantType) {
            IndustryMode.RESTAURANT -> {
                if (state.orderType == OrderType.DINE_IN) {
                    val tbl = state.selectedTable
                    val kotInfo = if ((tbl?.kotCount ?: 0) > 0) " (KOT #${tbl?.kotCount})" else ""
                    "Dine-In · ${tbl?.label ?: "T1"}$kotInfo"
                } else {
                    state.orderType.label
                }
            }
            IndustryMode.PHARMACY -> {
                if (state.doctorPatientRef.isNotBlank()) "Rx · ${state.doctorPatientRef.trim()}"
                else "OTC / Retail Pharmacy"
            }
        }

        val summary = state.billingSummary
        val totalDisc = summary.itemDiscounts + summary.billDiscountAmount
        val discLabel = when {
            state.billDiscountValue > 0.0 && state.billDiscountType == DiscountType.PERCENT ->
                "${state.billDiscountValue.toInt()}% off"
            state.billDiscountValue > 0.0 ->
                "${BillingCalculator.formatInr(state.billDiscountValue, showDecimals = false)} flat"
            summary.itemDiscounts > 0.0 -> "Item disc"
            else -> ""
        }
        val staffName = state.currentUser?.name.orEmpty().ifBlank { "Staff" }
        val invoice = InvoiceRecord(
            invoiceNumber = invNum,
            tenantId = state.activeTenantId,
            mode = state.tenantType,
            timestampMs = now,
            orderMeta = orderMeta,
            customerOrRef = state.doctorPatientRef.ifBlank { "Walk-in Customer" },
            items = BillingCalculator.toSerializedLines(state.cart),
            subtotal = summary.subtotal,
            totalDiscount = totalDisc,
            cgstAmount = summary.cgstAmount,
            sgstAmount = summary.sgstAmount,
            roundOff = summary.roundOff,
            grandTotal = summary.grandTotal,
            paymentMethod = method,
            paymentSplits = splits.ifEmpty { listOf(PaymentSplit(method, summary.grandTotal)) },
            syncStatus = if (state.isOnline) SyncStatus.SYNCED else SyncStatus.PENDING,
            isPrinted = false,
            isVoided = false,
            cashierName = staffName,
            discountLabel = discLabel,
            discountReason = if (totalDisc > 0.0) state.billDiscountReason.ifBlank { "Counter Discount" } else "",
            discountApprovedBy = if (totalDisc > 0.0) staffName else ""
        )

        val cartSnapshot = state.cart
        viewModelScope.launch {
            repository.saveInvoice(invoice)
            if (state.isOnline) {
                cloudRepository?.let { reportCloudWriteResult(it.upsertInvoice(invoice)) }
            }
            for (line in cartSnapshot) {
                val deduction = if (line.item.mode == IndustryMode.PHARMACY && line.selectedUnit == UnitType.STRIP) {
                    (line.quantity * line.item.tabletsPerStrip).toDouble()
                } else {
                    line.quantity.toDouble()
                }
                val nextStock = (line.item.stockUnits - deduction).coerceAtLeast(0.0)
                repository.updateItemStock(line.item.id, nextStock)
                if (state.isOnline) {
                    cloudRepository?.let { reportCloudWriteResult(it.updateItemStock(line.item.id, nextStock)) }
                }
            }
            if (state.tenantType == IndustryMode.RESTAURANT && state.orderType == OrderType.DINE_IN) {
                state.selectedTable?.let { tbl ->
                    val updatedTbl = tbl.copy(
                        status = TableStatus.BILL_PRINTED,
                        activeItemsJson = "[]",
                        activeTotal = invoice.grandTotal
                    )
                    repository.saveTable(updatedTbl)
                    if (state.isOnline) {
                        cloudRepository?.let { reportCloudWriteResult(it.upsertTable(updatedTbl)) }
                    }
                }
            }
        }

        _uiState.update {
            it.copy(
                cart = emptyList(),
                billDiscountValue = 0.0,
                billDiscountReason = "",
                doctorPatientRef = "",
                showPaymentModal = false,
                previewInvoice = invoice,
                billingSummary = BillingCalculator.calculate(emptyList(), 0.0, DiscountType.PERCENT),
                toastMessage = if (state.isOnline) {
                    "Bill $invNum saved & synced"
                } else {
                    "Offline: Bill $invNum queued locally"
                }
            )
        }
    }

    fun voidActiveKot(reason: String) {
        val state = _uiState.value
        if (state.tenantType != IndustryMode.RESTAURANT) return
        val tbl = if (state.orderType == OrderType.DINE_IN) state.selectedTable else null
        val kotNumber = tbl?.kotCount ?: (nonTableKotSeq.coerceAtLeast(1))
        val orderLabel = if (tbl != null) "Dine-In · ${tbl.label}" else state.orderType.label
        val lines = BillingCalculator.toSerializedLines(state.cart)
        val now = System.currentTimeMillis()
        val voidedBy = state.currentUser?.name.orEmpty().ifBlank { "Manager" }
        val cleanReason = reason.trim().ifBlank { "Cancelled at POS" }

        val voidLog = KotLogRecord(
            id = "kot_void_${now}_${UUID.randomUUID().toString().take(6)}",
            tenantId = state.activeTenantId,
            kotNumber = kotNumber.coerceAtLeast(1),
            orderLabel = orderLabel,
            items = lines,
            totalValue = lines.sumOf { it.lineTotal },
            staffName = voidedBy,
            status = KotStatus.VOIDED,
            voidReason = cleanReason,
            voidedBy = voidedBy,
            voidedAtMs = now,
            timestampMs = now
        )
        viewModelScope.launch {
            repository.saveKotLog(voidLog)
            if (tbl != null) {
                val clearedTbl = tbl.copy(
                    status = TableStatus.AVAILABLE,
                    kotCount = 0,
                    activeItemsJson = "[]",
                    activeTotal = 0.0
                )
                repository.saveTable(clearedTbl)
                if (state.isOnline) cloudRepository?.let { reportCloudWriteResult(it.upsertTable(clearedTbl)) }
            }
        }
        _uiState.update {
            it.copy(
                cart = emptyList(),
                billDiscountValue = 0.0,
                billDiscountReason = "",
                billingSummary = BillingCalculator.calculate(emptyList(), 0.0, DiscountType.PERCENT),
                toastMessage = "KOT #$kotNumber voided & logged in Audit"
            )
        }
    }

    fun markTableAvailable(tableId: String) {
        val tbl = _uiState.value.activeTables.find { it.id == tableId } ?: return
        val updated = tbl.copy(
            status = TableStatus.AVAILABLE,
            kotCount = 0,
            activeItemsJson = "[]",
            activeTotal = 0.0
        )
        viewModelScope.launch {
            repository.saveTable(updated)
            if (_uiState.value.isOnline) cloudRepository?.let { reportCloudWriteResult(it.upsertTable(updated)) }
        }
        showToast("${tbl.label} cleared and marked available")
    }

    // === INVOICES ===
    fun openReceiptPreview(invoice: InvoiceRecord) {
        _uiState.update { it.copy(previewInvoice = invoice) }
    }

    fun dismissReceiptPreview() {
        _uiState.update { it.copy(previewInvoice = null) }
    }

    fun markPrinted(invoiceNumber: String) {
        viewModelScope.launch {
            repository.markInvoicePrinted(invoiceNumber)
            if (_uiState.value.isOnline) {
                cloudRepository?.let { reportCloudWriteResult(it.updateInvoiceStatus(invoiceNumber, printed = true)) }
            }
        }
        _uiState.update { state ->
            state.copy(
                previewInvoice = state.previewInvoice?.let {
                    if (it.invoiceNumber == invoiceNumber) it.copy(isPrinted = true) else it
                }
            )
        }
    }

    fun voidInvoice(invoiceNumber: String, reason: String = "Voided at counter") {
        if (!_uiState.value.canVoidBill) {
            showToast("Permission denied: cannot void bills")
            return
        }
        val staff = _uiState.value.currentUser?.name.orEmpty().ifBlank { "Manager" }
        val cleanReason = reason.trim().ifBlank { "Voided at counter" }
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repository.voidInvoice(invoiceNumber, cleanReason, staff, now)
            if (_uiState.value.isOnline) {
                cloudRepository?.let { reportCloudWriteResult(it.updateInvoiceStatus(invoiceNumber, voided = true)) }
            }
        }
        showToast("Invoice $invoiceNumber marked as VOID")
    }

    // === REPORTS / Z-REPORT / SUPPLIER DUES ACTIONS ===
    fun addCashDrawerEntry(type: CashEntryType, amount: Double, note: String) {
        val state = _uiState.value
        if (amount <= 0.0 || state.activeTenantId.isBlank()) return
        val entry = CashDrawerEntry(
            id = "cash_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}",
            tenantId = state.activeTenantId,
            mode = state.tenantType,
            type = type,
            amount = amount,
            note = note.trim().ifBlank { type.label },
            staffName = state.currentUser?.name.orEmpty().ifBlank { "Owner" },
            timestampMs = System.currentTimeMillis()
        )
        viewModelScope.launch { repository.saveCashDrawerEntry(entry) }
        showToast("${type.label} (${BillingCalculator.formatInr(amount, false)}) recorded")
    }

    fun addSupplierDue(
        supplierName: String,
        invoiceRef: String,
        totalAmount: Double,
        paidAmount: Double,
        dueDate: String,
        notes: String
    ) {
        val state = _uiState.value
        if (supplierName.isBlank() || totalAmount <= 0.0 || state.activeTenantId.isBlank()) return
        val due = SupplierDueRecord(
            id = "sup_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}",
            tenantId = state.activeTenantId,
            supplierName = supplierName.trim(),
            invoiceRef = invoiceRef.trim().ifBlank { "PUR-${(100..999).random()}" },
            totalAmount = totalAmount,
            paidAmount = paidAmount.coerceIn(0.0, totalAmount),
            dueDate = dueDate.trim(),
            notes = notes.trim(),
            timestampMs = System.currentTimeMillis()
        )
        viewModelScope.launch { repository.saveSupplierDue(due) }
        showToast("Added purchase bill from ${due.supplierName}")
    }

    fun recordSupplierPayment(dueId: String, payAmount: Double) {
        val existing = _uiState.value.supplierDues.find { it.id == dueId } ?: return
        if (payAmount <= 0.0) return
        val updated = existing.copy(
            paidAmount = (existing.paidAmount + payAmount).coerceAtMost(existing.totalAmount)
        )
        viewModelScope.launch { repository.saveSupplierDue(updated) }
        showToast("Paid ${BillingCalculator.formatInr(payAmount, false)} to ${existing.supplierName}")
    }

    fun deleteInvoice(invoiceNumber: String) {
        if (!_uiState.value.canVoidBill) {
            showToast("Permission denied: cannot delete invoices")
            return
        }
        viewModelScope.launch {
            repository.deleteInvoice(invoiceNumber)
            if (_uiState.value.isOnline) {
                cloudRepository?.let { reportCloudWriteResult(it.deleteInvoice(invoiceNumber)) }
            }
        }
        showToast("Deleted invoice $invoiceNumber")
    }

    // === CATALOG / MENU / MEDICINE MANAGER ===
    fun adjustStock(item: CatalogItem, deltaUnits: Double) {
        if (!_uiState.value.canManageCatalog) {
            showToast("Permission denied: catalog management required")
            return
        }
        val next = (item.stockUnits + deltaUnits).coerceAtLeast(0.0)
        viewModelScope.launch {
            repository.updateItemStock(item.id, next)
            if (_uiState.value.isOnline) {
                cloudRepository?.let { reportCloudWriteResult(it.updateItemStock(item.id, next)) }
            }
        }
        showToast("Stock updated for ${item.name}")
    }

    fun toggleItemAvailability(item: CatalogItem) {
        if (!_uiState.value.canManageCatalog) {
            showToast("Permission denied: catalog management required")
            return
        }
        val next = !item.isAvailable
        viewModelScope.launch {
            repository.updateItemAvailability(item.id, next)
            if (_uiState.value.isOnline) {
                cloudRepository?.let { reportCloudWriteResult(it.updateItemAvailability(item.id, next)) }
            }
        }
        showToast("${item.name} marked ${if (next) "In Stock" else "Out of Stock"}")
    }

    fun importCsvMedicines() {
        val state = _uiState.value
        if (!state.canManageCatalog || state.tenantType != IndustryMode.PHARMACY) {
            showToast("Permission denied")
            return
        }
        val csvItems = SeedData.simulatedCsvMedicines(state.activeTenantId)
        viewModelScope.launch {
            repository.saveCatalogItems(csvItems)
            if (state.isOnline) {
                cloudRepository?.let { cloud ->
                    csvItems.forEach { reportCloudWriteResult(cloud.upsertCatalogItem(it)) }
                }
            }
        }
        showToast("Imported ${csvItems.size} medicines from CSV")
    }

    fun openAddItemDialog() {
        if (!_uiState.value.canManageCatalog) {
            showToast("Permission denied: catalog management required")
            return
        }
        _uiState.update { it.copy(showItemEditor = true, editingItem = null) }
    }

    fun openEditItemDialog(item: CatalogItem) {
        if (!_uiState.value.canManageCatalog) {
            showToast("Permission denied: catalog management required")
            return
        }
        _uiState.update { it.copy(showItemEditor = true, editingItem = item) }
    }

    fun dismissItemEditor() {
        _uiState.update { it.copy(showItemEditor = false, editingItem = null) }
    }

    fun saveCatalogItem(item: CatalogItem) {
        val state = _uiState.value
        if (!state.canManageCatalog) return
        val isNew = state.editingItem == null
        val scoped = item.copy(tenantId = state.activeTenantId)
        viewModelScope.launch {
            repository.saveCatalogItem(scoped)
            if (state.isOnline) {
                cloudRepository?.let { reportCloudWriteResult(it.upsertCatalogItem(scoped)) }
            }
        }
        _uiState.update {
            it.copy(
                showItemEditor = false,
                editingItem = null,
                toastMessage = if (isNew) "Added ${item.name}" else "Updated ${item.name}"
            )
        }
    }

    fun deleteCatalogItem(itemId: String) {
        if (!_uiState.value.canManageCatalog) return
        val name = _uiState.value.catalog.find { it.id == itemId }?.name ?: "item"
        viewModelScope.launch {
            repository.deleteCatalogItem(itemId)
            if (_uiState.value.isOnline) {
                cloudRepository?.let { reportCloudWriteResult(it.deleteCatalogItem(itemId)) }
            }
        }
        _uiState.update { state ->
            val updatedCart = state.cart.filterNot { it.item.id == itemId }
            val taxInc = state.activeTenant?.taxInclusive ?: false
            state.copy(
                showItemEditor = false,
                editingItem = null,
                cart = updatedCart,
                billingSummary = BillingCalculator.calculate(updatedCart, state.billDiscountValue, state.billDiscountType, taxInclusive = taxInc),
                toastMessage = "Deleted $name"
            )
        }
    }

    // === STAFF & ACCESS CONTROL ===
    fun openAddStaffDialog() {
        if (!_uiState.value.canManageStaff) return
        _uiState.update { it.copy(showStaffEditor = true, editingStaff = null) }
    }

    fun openEditStaffDialog(member: StaffMember) {
        if (!_uiState.value.canManageStaff) return
        _uiState.update { it.copy(showStaffEditor = true, editingStaff = member) }
    }

    fun dismissStaffEditor() {
        _uiState.update { it.copy(showStaffEditor = false, editingStaff = null) }
    }

    fun saveStaffMember(member: StaffMember) {
        val state = _uiState.value
        if (!state.canManageStaff) return
        val isNew = state.editingStaff == null
        val scoped = member.copy(tenantId = state.activeTenantId, businessName = state.tenantBusinessName)
        viewModelScope.launch {
            repository.saveStaff(scoped)
            if (state.isOnline) cloudRepository?.let { reportCloudWriteResult(it.upsertStaff(scoped)) }
        }
        _uiState.update {
            it.copy(
                showStaffEditor = false,
                editingStaff = null,
                toastMessage = if (isNew) "Added ${member.name} (${member.displayRole})" else "Updated ${member.name}'s access"
            )
        }
    }

    fun deleteStaffMember(staffId: String) {
        val state = _uiState.value
        if (!state.canManageStaff) return
        if (state.currentUser?.id == staffId) {
            showToast("Cannot delete the currently logged-in owner account")
            return
        }
        val name = state.staffMembers.find { it.id == staffId }?.name ?: "staff member"
        viewModelScope.launch {
            repository.deleteStaff(staffId)
            if (state.isOnline) cloudRepository?.let { reportCloudWriteResult(it.deleteStaff(staffId)) }
        }
        _uiState.update { it.copy(showStaffEditor = false, editingStaff = null, toastMessage = "Removed $name") }
    }

    // === PRINTER MANAGEMENT ===
    fun openAddPrinterDialog() {
        _uiState.update { it.copy(showPrinterEditor = true, editingPrinter = null) }
    }

    fun openEditPrinterDialog(printer: PrinterConfig) {
        _uiState.update { it.copy(showPrinterEditor = true, editingPrinter = printer) }
    }

    fun dismissPrinterEditor() {
        _uiState.update { it.copy(showPrinterEditor = false, editingPrinter = null) }
    }

    fun savePrinter(printer: PrinterConfig) {
        val state = _uiState.value
        val isNew = state.editingPrinter == null
        val scoped = printer.copy(tenantId = state.activeTenantId)
        viewModelScope.launch {
            repository.savePrinter(scoped)
            if (state.isOnline) cloudRepository?.let { reportCloudWriteResult(it.upsertPrinter(scoped)) }
        }
        _uiState.update {
            it.copy(
                showPrinterEditor = false,
                editingPrinter = null,
                toastMessage = if (isNew) "Added printer ${printer.name}" else "Updated printer ${printer.name}"
            )
        }
    }

    fun deletePrinter(printerId: String) {
        val name = _uiState.value.printers.find { it.id == printerId }?.name ?: "printer"
        viewModelScope.launch {
            repository.deletePrinter(printerId)
            if (_uiState.value.isOnline) cloudRepository?.let { reportCloudWriteResult(it.deletePrinter(printerId)) }
        }
        _uiState.update {
            it.copy(
                showPrinterEditor = false,
                editingPrinter = null,
                toastMessage = "Removed printer $name"
            )
        }
    }

    fun testPrint(context: Context, printer: PrinterConfig) {
        _uiState.update { it.copy(isPrinting = true) }
        val slip = EscPosPrinter.buildTestSlipText(printer)
        viewModelScope.launch {
            val result = EscPosPrinter.sendRawPrint(
                context = context.applicationContext,
                printer = printer,
                plainText = slip,
                jobLabel = "TestPrint_${printer.name.replace(" ", "_")}"
            )
            _uiState.update {
                it.copy(
                    isPrinting = false,
                    toastMessage = when (result) {
                        is EscPosPrinter.PrintResult.Success -> result.message
                        is EscPosPrinter.PrintResult.Failure -> result.error
                    }
                )
            }
        }
    }

    fun directPrintInvoice(context: Context, invoice: InvoiceRecord) {
        val state = _uiState.value
        val billPrinter = state.activeBillPrinter
        if (billPrinter == null) {
            showToast("No active Bill printer configured in Settings")
            return
        }
        _uiState.update { it.copy(isPrinting = true) }
        val receiptText = BillingCalculator.buildThermalReceiptText(
            invoice = invoice,
            profile = state.effectiveStoreProfile,
            fssaiNumber = state.activeTenant?.fssaiNumber.orEmpty()
        )
        viewModelScope.launch {
            val result = EscPosPrinter.sendRawPrint(
                context = context.applicationContext,
                printer = billPrinter,
                plainText = receiptText,
                jobLabel = "Receipt_${invoice.invoiceNumber}"
            )
            when (result) {
                is EscPosPrinter.PrintResult.Success -> {
                    repository.markInvoicePrinted(invoice.invoiceNumber)
                    if (_uiState.value.isOnline) {
                        cloudRepository?.let { reportCloudWriteResult(it.updateInvoiceStatus(invoice.invoiceNumber, printed = true)) }
                    }
                    _uiState.update { cur ->
                        cur.copy(
                            isPrinting = false,
                            previewInvoice = cur.previewInvoice?.let {
                                if (it.invoiceNumber == invoice.invoiceNumber) it.copy(isPrinted = true) else it
                            },
                            toastMessage = result.message
                        )
                    }
                }
                is EscPosPrinter.PrintResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isPrinting = false,
                            toastMessage = result.error
                        )
                    }
                }
            }
        }
    }

    // === SUPER ADMIN CONTROL PLANE & ONBOARDING ===
    fun toggleTenantStatus(tenant: TenantConfig) {
        val next = if (tenant.status == TenantStatus.SUSPENDED) TenantStatus.ACTIVE else TenantStatus.SUSPENDED
        viewModelScope.launch {
            repository.updateTenantStatus(tenant.id, next)
            cloudRepository?.let { reportCloudWriteResult(it.updateTenantStatus(tenant.id, next)) }
        }
        showToast("${tenant.businessName} marked ${next.label}")
    }

    fun updateTenantConfig(updated: TenantConfig) {
        viewModelScope.launch {
            repository.saveTenant(updated)
            cloudRepository?.let { reportCloudWriteResult(it.upsertTenant(updated)) }
        }
    }

    fun openOnboardingWizard(mode: IndustryMode) {
        _uiState.update { it.copy(onboardingMode = mode) }
    }

    fun dismissOnboardingWizard() {
        _uiState.update { it.copy(onboardingMode = null) }
    }

    fun finishRestaurantOnboarding(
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
    ) {
        val slug = businessName.lowercase().filter { it.isLetterOrDigit() }.take(12).ifBlank { "rest" }
        val shortId = UUID.randomUUID().toString().take(5)
        val tenantId = "tenant_${slug}_$shortId"
        val renewal = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(
            Date(System.currentTimeMillis() + 365L * 24 * 60 * 60 * 1000)
        )

        val tenant = TenantConfig(
            id = tenantId,
            businessName = businessName.trim(),
            businessType = IndustryMode.RESTAURANT,
            plan = TenantPlan.PILOT,
            status = TenantStatus.ACTIVE,
            renewalDate = renewal,
            ownerName = ownerName.trim(),
            address = address.trim(),
            phone = phone.trim(),
            gstin = gstin.trim(),
            fssaiNumber = fssaiNumber.trim(),
            upiId = "$slug@upi",
            defaultGstPercent = 5.0,
            taxInclusive = taxInclusive,
            thermalWidthMm = thermalWidthMm,
            kotStations = kotStations.filter { it.isNotBlank() },
            featureKotPrinting = true,
            featureSplitPayments = true,
            featureStaffAccess = true,
            featureWhatsappBills = true,
            featureOfflineSync = true,
            hasCompletedOfflineSyncTest = false
        )

        val diningTables = tableLabels.filter { it.isNotBlank() }.mapIndexed { idx, label ->
            DiningTable(
                id = "${tenantId}_tbl_${idx + 1}",
                tenantId = tenantId,
                label = label.trim(),
                seats = 4,
                status = TableStatus.AVAILABLE
            )
        }

        val catalogItems = dishes.mapIndexed { idx, dish ->
            CatalogItem(
                id = "${tenantId}_dish_${idx + 1}",
                tenantId = tenantId,
                mode = IndustryMode.RESTAURANT,
                sku = "M${(101 + idx)}",
                name = dish.name.trim(),
                category = dish.category.trim().ifBlank { "Main Course" },
                price = dish.price,
                gstPercent = dish.gstPercent,
                stockUnits = 50.0,
                isAvailable = true,
                isVeg = dish.isVeg,
                modifiers = dish.modifiers,
                kotStation = dish.kotStation
            )
        }

        val ownerAccount = StaffMember(
            id = "${tenantId}_owner",
            tenantId = tenantId,
            businessType = IndustryMode.RESTAURANT,
            businessName = tenant.businessName,
            name = ownerName.trim(),
            emailOrPhone = ownerUserId.trim(),
            pin = ownerPin.trim(),
            roleLabel = "owner",
            isActive = true,
            createBill = true,
            sendKot = true,
            applyDiscount = true,
            voidBill = true,
            manageCatalog = true,
            viewReports = true,
            manageStaff = true
        )

        val staffAccounts = listOf(ownerAccount) + staffDrafts.mapIndexed { idx, s ->
            StaffMember(
                id = "${tenantId}_staff_${idx + 1}",
                tenantId = tenantId,
                businessType = IndustryMode.RESTAURANT,
                businessName = tenant.businessName,
                name = s.name.trim(),
                emailOrPhone = s.userId.trim(),
                pin = s.pin.trim(),
                roleLabel = s.roleLabel.lowercase(),
                isActive = true,
                createBill = s.createBill,
                sendKot = s.sendKot,
                applyDiscount = s.applyDiscount,
                voidBill = s.voidBill,
                manageCatalog = s.manageCatalog,
                viewReports = s.viewReports,
                manageStaff = s.manageStaff
            )
        }

        val defaultPrinters = listOf(
            PrinterConfig(
                id = "${tenantId}_prt_bill",
                tenantId = tenantId,
                name = "Counter Bill Printer",
                role = PrinterRole.BILL,
                connectionType = PrinterConnectionType.SYSTEM_PRINT,
                paperWidthMm = thermalWidthMm,
                autoPrint = false,
                isEnabled = true
            ),
            PrinterConfig(
                id = "${tenantId}_prt_kot",
                tenantId = tenantId,
                name = "Kitchen KOT Printer",
                role = PrinterRole.KOT,
                connectionType = PrinterConnectionType.NETWORK_TCP,
                ipAddress = "192.168.1.100",
                port = 9100,
                paperWidthMm = thermalWidthMm,
                autoPrint = true,
                isEnabled = true
            )
        )

        viewModelScope.launch {
            repository.onboardRestaurantTenant(
                tenant = tenant,
                tables = diningTables,
                items = catalogItems,
                staff = staffAccounts,
                printers = defaultPrinters
            )
            cloudRepository?.let { cloud ->
                reportCloudWriteResult(
                    cloud.onboardRestaurantTenant(
                        tenant = tenant,
                        tables = diningTables,
                        items = catalogItems,
                        staff = staffAccounts,
                        printers = defaultPrinters
                    )
                )
            }
        }

        _uiState.update {
            it.copy(
                onboardingMode = null,
                toastMessage = "Launched ${tenant.businessName} (Restaurant)! Owner login: ${ownerAccount.emailOrPhone} / ${ownerAccount.pin}"
            )
        }
    }

    fun finishPharmacyOnboarding(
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
    ) {
        val slug = businessName.lowercase().filter { it.isLetterOrDigit() }.take(12).ifBlank { "pharm" }
        val shortId = UUID.randomUUID().toString().take(5)
        val tenantId = "tenant_${slug}_$shortId"
        val renewal = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(
            Date(System.currentTimeMillis() + 365L * 24 * 60 * 60 * 1000)
        )

        val tenant = TenantConfig(
            id = tenantId,
            businessName = businessName.trim(),
            businessType = IndustryMode.PHARMACY,
            plan = TenantPlan.PILOT,
            status = TenantStatus.ACTIVE,
            renewalDate = renewal,
            ownerName = ownerName.trim(),
            address = address.trim(),
            phone = phone.trim(),
            gstin = gstin.trim(),
            fssaiNumber = "",
            drugLicense = drugLicense.trim(),
            upiId = "$slug@upi",
            defaultGstPercent = defaultGstPercent,
            taxInclusive = taxInclusive,
            thermalWidthMm = thermalWidthMm,
            kotStations = emptyList(),
            featureKotPrinting = false,
            featureSplitPayments = true,
            featureStaffAccess = true,
            featureWhatsappBills = true,
            featureOfflineSync = true,
            hasCompletedOfflineSyncTest = false
        )

        val catalogItems = medicines.mapIndexed { idx, med ->
            val tablets = med.tabletsPerStrip.coerceIn(1, 1000)
            CatalogItem(
                id = "${tenantId}_med_${idx + 1}",
                tenantId = tenantId,
                mode = IndustryMode.PHARMACY,
                sku = "RX${(1001 + idx)}",
                name = med.name.trim(),
                category = med.category.trim().ifBlank { "General" },
                price = med.price,
                hsnCode = med.hsnCode.trim().ifBlank { "300490" },
                gstPercent = med.gstPercent,
                stockUnits = (med.stockStrips.coerceAtLeast(0) * tablets).toDouble(),
                isAvailable = true,
                genericSalt = med.genericSalt.trim(),
                batchNumber = med.batchNumber.trim(),
                expiryDate = med.expiryDate.trim(),
                tabletsPerStrip = tablets,
                isScheduleH = med.isScheduleH,
                modifiers = emptyList(),
                kotStation = ""
            )
        }

        val ownerAccount = StaffMember(
            id = "${tenantId}_owner",
            tenantId = tenantId,
            businessType = IndustryMode.PHARMACY,
            businessName = tenant.businessName,
            name = ownerName.trim(),
            emailOrPhone = ownerUserId.trim(),
            pin = ownerPin.trim(),
            roleLabel = "owner",
            isActive = true,
            createBill = true,
            sendKot = false,
            applyDiscount = true,
            voidBill = true,
            manageCatalog = true,
            viewReports = true,
            manageStaff = true
        )

        val staffAccounts = listOf(ownerAccount) + staffDrafts.mapIndexed { idx, s ->
            StaffMember(
                id = "${tenantId}_staff_${idx + 1}",
                tenantId = tenantId,
                businessType = IndustryMode.PHARMACY,
                businessName = tenant.businessName,
                name = s.name.trim(),
                emailOrPhone = s.userId.trim(),
                pin = s.pin.trim(),
                roleLabel = s.roleLabel.lowercase(),
                isActive = true,
                createBill = s.createBill,
                sendKot = false,
                applyDiscount = s.applyDiscount,
                voidBill = s.voidBill,
                manageCatalog = s.manageCatalog,
                viewReports = s.viewReports,
                manageStaff = s.manageStaff
            )
        }

        val defaultPrinters = listOf(
            PrinterConfig(
                id = "${tenantId}_prt_bill",
                tenantId = tenantId,
                name = "Counter Receipt Printer",
                role = PrinterRole.BILL,
                connectionType = PrinterConnectionType.SYSTEM_PRINT,
                paperWidthMm = thermalWidthMm,
                autoPrint = false,
                isEnabled = true
            )
        )

        viewModelScope.launch {
            repository.onboardRestaurantTenant(
                tenant = tenant,
                tables = emptyList(),
                items = catalogItems,
                staff = staffAccounts,
                printers = defaultPrinters
            )
            cloudRepository?.let { cloud ->
                reportCloudWriteResult(
                    cloud.onboardRestaurantTenant(
                        tenant = tenant,
                        tables = emptyList(),
                        items = catalogItems,
                        staff = staffAccounts,
                        printers = defaultPrinters
                    )
                )
            }
        }

        _uiState.update {
            it.copy(
                onboardingMode = null,
                toastMessage = "Launched ${tenant.businessName} (Pharmacy)! Owner login: ${ownerAccount.emailOrPhone} / ${ownerAccount.pin}"
            )
        }
    }

    fun openBulkUploadModal(tenant: TenantConfig) {
        _uiState.update { it.copy(bulkUploadTargetTenant = tenant) }
    }

    fun dismissBulkUploadModal() {
        _uiState.update { it.copy(bulkUploadTargetTenant = null) }
    }

    fun importBulkCatalogToTenant(
        tenant: TenantConfig,
        items: List<CatalogItem>,
        mode: BulkImportMode
    ) {
        if (items.isEmpty()) {
            showToast("No valid items to import.")
            return
        }
        val prefix = if (tenant.businessType == IndustryMode.RESTAURANT) "dish" else "med"
        val scopedItems = items.map { raw ->
            raw.copy(
                id = "${tenant.id}_${prefix}_${UUID.randomUUID().toString().take(8)}",
                tenantId = tenant.id,
                mode = tenant.businessType,
                kotStation = if (tenant.businessType == IndustryMode.RESTAURANT) raw.kotStation else "",
                isScheduleH = if (tenant.businessType == IndustryMode.PHARMACY) raw.isScheduleH else false
            )
        }
        val replaceExisting = mode == BulkImportMode.REPLACE
        viewModelScope.launch {
            repository.bulkImportCatalog(
                tenantId = tenant.id,
                items = scopedItems,
                replaceExisting = replaceExisting
            )
            cloudRepository?.let { cloud ->
                reportCloudWriteResult(
                    cloud.bulkImportCatalog(
                        tenantId = tenant.id,
                        items = scopedItems,
                        replaceExisting = replaceExisting
                    )
                )
            }
        }
        _uiState.update {
            it.copy(
                bulkUploadTargetTenant = null,
                toastMessage = "Imported ${scopedItems.size} items into ${tenant.businessName}."
            )
        }
    }

    // === SETTINGS ===
    fun updateStoreProfile(
        profile: StoreProfile,
        fssaiNumber: String = "",
        taxInclusive: Boolean? = null
    ) {
        val state = _uiState.value
        val activeTenant = state.activeTenant
        if (activeTenant != null) {
            val isRest = activeTenant.businessType == IndustryMode.RESTAURANT
            val updatedTenant = activeTenant.copy(
                businessName = if (isRest) profile.restaurantName else profile.pharmacyName,
                gstin = if (isRest) profile.restaurantGstin else profile.pharmacyGstin,
                address = if (isRest) profile.restaurantAddress else profile.pharmacyAddress,
                phone = if (isRest) profile.restaurantPhone else profile.pharmacyPhone,
                fssaiNumber = if (isRest) fssaiNumber else activeTenant.fssaiNumber,
                drugLicense = if (!isRest) profile.pharmacyDrugLicense else activeTenant.drugLicense,
                upiId = profile.upiId,
                defaultGstPercent = if (isRest) profile.defaultRestaurantGst else profile.defaultPharmacyGst,
                taxInclusive = taxInclusive ?: activeTenant.taxInclusive,
                thermalWidthMm = profile.thermalWidthMm
            )
            viewModelScope.launch {
                repository.saveTenant(updatedTenant)
                if (state.isOnline) cloudRepository?.let { reportCloudWriteResult(it.upsertTenant(updatedTenant)) }
            }
        }
        val base = lastSettingsEntity ?: SeedData.initialSettings()
        val updated = base.copy(
            restaurantName = profile.restaurantName,
            restaurantGstin = profile.restaurantGstin,
            restaurantAddress = profile.restaurantAddress,
            restaurantPhone = profile.restaurantPhone,
            pharmacyName = profile.pharmacyName,
            pharmacyGstin = profile.pharmacyGstin,
            pharmacyAddress = profile.pharmacyAddress,
            pharmacyPhone = profile.pharmacyPhone,
            pharmacyDrugLicense = profile.pharmacyDrugLicense,
            upiId = profile.upiId,
            defaultRestaurantGst = profile.defaultRestaurantGst,
            defaultPharmacyGst = profile.defaultPharmacyGst,
            thermalWidthMm = profile.thermalWidthMm
        )
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
        showToast("Store settings saved")
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.resetDemoData()
            cloudRepository?.let { cloud ->
                reportCloudWriteResult(
                    cloud.resetCloudWorkspace(
                        displayName = operatorName,
                        email = operatorEmail,
                        tenants = SeedData.initialTenants(),
                        staff = SeedData.initialStaff(),
                        catalog = SeedData.initialCatalog(),
                        tables = SeedData.initialTables(),
                        invoices = repository.seedInitialInvoicesAsRecords(),
                        printers = SeedData.initialPrinters()
                    )
                )
            }
        }
        _uiState.update {
            it.copy(
                cart = emptyList(),
                billDiscountValue = 0.0,
                doctorPatientRef = "",
                toastMessage = "Cloud & local demo accounts, catalog, and invoices reset"
            )
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun persistSettingsPatch(isOnline: Boolean? = null) {
        val base = lastSettingsEntity ?: SeedData.initialSettings()
        val updated = base.copy(isOnline = isOnline ?: base.isOnline)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    private fun SettingsEntity.toProfile() = StoreProfile(
        restaurantName = restaurantName,
        restaurantGstin = restaurantGstin,
        restaurantAddress = restaurantAddress,
        restaurantPhone = restaurantPhone,
        pharmacyName = pharmacyName,
        pharmacyGstin = pharmacyGstin,
        pharmacyAddress = pharmacyAddress,
        pharmacyPhone = pharmacyPhone,
        pharmacyDrugLicense = pharmacyDrugLicense,
        upiId = upiId,
        defaultRestaurantGst = defaultRestaurantGst,
        defaultPharmacyGst = defaultPharmacyGst,
        thermalWidthMm = thermalWidthMm
    )

    private data class Quint<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
