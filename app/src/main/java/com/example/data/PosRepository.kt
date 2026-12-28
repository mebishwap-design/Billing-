package com.example.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PosRepository(private val dao: PosDao) {
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val lineItemsAdapter = moshi.adapter<List<SerializedLineItem>>(
        Types.newParameterizedType(List::class.java, SerializedLineItem::class.java)
    )
    private val splitsAdapter = moshi.adapter<List<PaymentSplit>>(
        Types.newParameterizedType(List::class.java, PaymentSplit::class.java)
    )
    private val cartAdapter = moshi.adapter<List<CartLineItem>>(
        Types.newParameterizedType(List::class.java, CartLineItem::class.java)
    )

    val tenants: Flow<List<TenantConfig>> = dao.observeTenants().map { list ->
        list.map { it.toDomain() }
    }

    val staff: Flow<List<StaffMember>> = dao.observeStaff().map { list ->
        list.map { it.toDomain() }
    }

    val catalog: Flow<List<CatalogItem>> = dao.observeCatalog().map { list ->
        list.map { it.toDomain() }
    }

    val tables: Flow<List<DiningTable>> = dao.observeTables().map { list ->
        list.map { it.toDomain() }
    }

    val invoices: Flow<List<InvoiceRecord>> = dao.observeInvoices().map { list ->
        list.map { it.toDomain() }
    }

    val settings: Flow<SettingsEntity?> = dao.observeSettings()

    val printers: Flow<List<PrinterConfig>> = dao.observePrinters().map { list ->
        list.map { it.toDomain() }
    }

    val kotLogs: Flow<List<KotLogRecord>> = dao.observeKotLogs().map { list ->
        list.map { it.toDomain() }
    }

    val cashDrawerEntries: Flow<List<CashDrawerEntry>> = dao.observeCashDrawer().map { list ->
        list.map { it.toDomain() }
    }

    val supplierDues: Flow<List<SupplierDueRecord>> = dao.observeSupplierDues().map { list ->
        list.map { it.toDomain() }
    }

    private val knownRemoteInvoiceNumbers = mutableSetOf<String>()

    suspend fun ensureSeeded() {
        if (dao.countTenants() == 0) {
            dao.upsertTenants(SeedData.initialTenants().map { it.toEntity() })
        }
        if (dao.countStaff() == 0) {
            dao.upsertStaffList(SeedData.initialStaff().map { it.toEntity() })
        }
        if (dao.countPrinters() == 0) {
            dao.upsertPrinters(SeedData.initialPrinters().map { it.toEntity() })
        }
        if (dao.countCatalog() == 0) {
            dao.upsertCatalogItems(SeedData.initialCatalog().map { it.toEntity() })
            dao.upsertTables(SeedData.initialTables().map { it.toEntity() })
            dao.saveSettings(SeedData.initialSettings())
        }
        if (dao.countInvoices() == 0) {
            dao.insertInvoices(SeedData.initialInvoices())
        }
        if (dao.countKotLogs() == 0) {
            dao.insertKotLogs(SeedData.initialKotLogs())
        }
        if (dao.countCashDrawer() == 0) {
            dao.insertCashDrawerEntries(SeedData.initialCashDrawerEntries())
        }
        if (dao.countSupplierDues() == 0) {
            dao.upsertSupplierDues(SeedData.initialSupplierDues())
        }
    }

    suspend fun resetDemoData() {
        knownRemoteInvoiceNumbers.clear()
        dao.clearTenants()
        dao.clearStaff()
        dao.clearCatalog()
        dao.clearTables()
        dao.clearInvoices()
        dao.clearPrinters()
        dao.clearKotLogs()
        dao.clearCashDrawer()
        dao.clearSupplierDues()
        dao.upsertTenants(SeedData.initialTenants().map { it.toEntity() })
        dao.upsertStaffList(SeedData.initialStaff().map { it.toEntity() })
        dao.upsertCatalogItems(SeedData.initialCatalog().map { it.toEntity() })
        dao.upsertTables(SeedData.initialTables().map { it.toEntity() })
        dao.insertInvoices(SeedData.initialInvoices())
        dao.upsertPrinters(SeedData.initialPrinters().map { it.toEntity() })
        dao.insertKotLogs(SeedData.initialKotLogs())
        dao.insertCashDrawerEntries(SeedData.initialCashDrawerEntries())
        dao.upsertSupplierDues(SeedData.initialSupplierDues())
        dao.saveSettings(SeedData.initialSettings())
    }

    suspend fun seedInitialInvoicesAsRecords(): List<InvoiceRecord> =
        SeedData.initialInvoices().map { it.toDomain() }

    suspend fun replaceTenantsFromCloud(list: List<TenantConfig>) {
        dao.clearTenants()
        if (list.isNotEmpty()) dao.upsertTenants(list.map { it.toEntity() })
    }

    suspend fun replaceStaffFromCloud(list: List<StaffMember>) {
        dao.clearStaff()
        if (list.isNotEmpty()) dao.upsertStaffList(list.map { it.toEntity() })
    }

    suspend fun replaceCatalogFromCloud(list: List<CatalogItem>) {
        dao.clearCatalog()
        if (list.isNotEmpty()) dao.upsertCatalogItems(list.map { it.toEntity() })
    }

    suspend fun replaceTablesFromCloud(list: List<DiningTable>) {
        dao.clearTables()
        if (list.isNotEmpty()) dao.upsertTables(list.map { it.toEntity() })
    }

    suspend fun replacePrintersFromCloud(list: List<PrinterConfig>) {
        dao.clearPrinters()
        if (list.isNotEmpty()) dao.upsertPrinters(list.map { it.toEntity() })
    }

    suspend fun mergeInvoicesFromCloud(remoteInvoices: List<InvoiceRecord>) {
        // Keep locally queued PENDING offline bills & local audit metadata intact
        val existingByNumber = dao.getAllInvoicesOnce().associateBy { it.invoiceNumber }
        val pendingIds = existingByNumber.values
            .filter { it.syncStatus == SyncStatus.PENDING.name }
            .map { it.invoiceNumber }
            .toSet()
        val remoteIds = remoteInvoices.map { it.invoiceNumber }.toSet()
        val deletedRemotely = knownRemoteInvoiceNumbers - remoteIds
        deletedRemotely.forEach { num ->
            if (num !in pendingIds) {
                dao.deleteInvoiceByNumber(num)
            }
        }
        knownRemoteInvoiceNumbers.clear()
        knownRemoteInvoiceNumbers.addAll(remoteIds)

        val mergedRemote = remoteInvoices
            .filterNot { it.invoiceNumber in pendingIds }
            .map { remote ->
                val local = existingByNumber[remote.invoiceNumber]
                if (local == null) {
                    remote.toEntity()
                } else {
                    remote.copy(
                        cashierName = remote.cashierName.ifBlank { local.cashierName },
                        voidReason = remote.voidReason.ifBlank { local.voidReason },
                        voidedBy = remote.voidedBy.ifBlank { local.voidedBy },
                        voidedAtMs = if (remote.voidedAtMs > 0L) remote.voidedAtMs else local.voidedAtMs,
                        discountLabel = remote.discountLabel.ifBlank { local.discountLabel },
                        discountReason = remote.discountReason.ifBlank { local.discountReason },
                        discountApprovedBy = remote.discountApprovedBy.ifBlank { local.discountApprovedBy }
                    ).toEntity()
                }
            }
        if (mergedRemote.isNotEmpty()) {
            dao.insertInvoices(mergedRemote)
        }
    }

    suspend fun getPendingInvoices(tenantId: String? = null): List<InvoiceRecord> {
        val list = if (tenantId != null) {
            dao.getPendingInvoicesForTenant(tenantId)
        } else {
            dao.getPendingInvoices()
        }
        return list.map { it.toDomain() }
    }

    suspend fun saveTenant(tenant: TenantConfig) {
        dao.upsertTenant(tenant.toEntity())
    }

    suspend fun updateTenantStatus(tenantId: String, status: TenantStatus) {
        dao.updateTenantStatus(tenantId, status.name)
    }

    suspend fun markTenantOfflineSyncTestDone(tenantId: String) {
        dao.markTenantOfflineSyncTestDone(tenantId)
    }

    suspend fun onboardRestaurantTenant(
        tenant: TenantConfig,
        tables: List<DiningTable>,
        items: List<CatalogItem>,
        staff: List<StaffMember>,
        printers: List<PrinterConfig>
    ) {
        dao.upsertTenant(tenant.toEntity())
        if (tables.isNotEmpty()) dao.upsertTables(tables.map { it.toEntity() })
        if (items.isNotEmpty()) dao.upsertCatalogItems(items.map { it.toEntity() })
        if (staff.isNotEmpty()) dao.upsertStaffList(staff.map { it.toEntity() })
        if (printers.isNotEmpty()) dao.upsertPrinters(printers.map { it.toEntity() })
    }

    suspend fun savePrinter(printer: PrinterConfig) {
        dao.upsertPrinter(printer.toEntity())
    }

    suspend fun deletePrinter(printerId: String) {
        dao.deletePrinterById(printerId)
    }

    suspend fun saveStaff(member: StaffMember) {
        dao.upsertStaff(member.toEntity())
    }

    suspend fun deleteStaff(staffId: String) {
        dao.deleteStaffById(staffId)
    }

    suspend fun saveSettings(settings: SettingsEntity) {
        dao.saveSettings(settings)
    }

    suspend fun saveTable(table: DiningTable) {
        dao.upsertTable(table.toEntity())
    }

    suspend fun updateItemStock(itemId: String, newStock: Double) {
        dao.updateStock(itemId, newStock.coerceAtLeast(0.0))
    }

    suspend fun updateItemAvailability(itemId: String, available: Boolean) {
        dao.updateAvailability(itemId, available)
    }

    suspend fun saveCatalogItem(item: CatalogItem) {
        dao.upsertCatalogItem(item.toEntity())
    }

    suspend fun saveCatalogItems(items: List<CatalogItem>) {
        dao.upsertCatalogItems(items.map { it.toEntity() })
    }

    suspend fun bulkImportCatalog(
        tenantId: String,
        items: List<CatalogItem>,
        replaceExisting: Boolean
    ) {
        if (replaceExisting) {
            dao.deleteCatalogForTenant(tenantId)
        }
        if (items.isNotEmpty()) {
            dao.upsertCatalogItems(items.map { it.toEntity() })
        }
    }

    suspend fun deleteCatalogItem(itemId: String) {
        dao.deleteCatalogItemById(itemId)
    }

    suspend fun saveInvoice(invoice: InvoiceRecord) {
        dao.insertInvoice(invoice.toEntity())
    }

    private fun InvoiceRecord.toEntity() = InvoiceEntity(
        invoiceNumber = invoiceNumber,
        tenantId = tenantId,
        mode = mode.name,
        timestampMs = timestampMs,
        orderMeta = orderMeta,
        customerOrRef = customerOrRef,
        itemsJson = lineItemsAdapter.toJson(items),
        subtotal = subtotal,
        totalDiscount = totalDiscount,
        cgstAmount = cgstAmount,
        sgstAmount = sgstAmount,
        roundOff = roundOff,
        grandTotal = grandTotal,
        paymentMethod = paymentMethod.name,
        paymentSplitsJson = splitsAdapter.toJson(paymentSplits),
        syncStatus = syncStatus.name,
        isPrinted = isPrinted,
        isVoided = isVoided,
        cashierName = cashierName,
        voidReason = voidReason,
        voidedBy = voidedBy,
        voidedAtMs = voidedAtMs,
        discountLabel = discountLabel,
        discountReason = discountReason,
        discountApprovedBy = discountApprovedBy
    )

    suspend fun syncPendingInvoices(tenantId: String? = null): Int {
        return if (tenantId != null) {
            dao.updateTenantSyncStatus(
                tenantId = tenantId,
                oldStatus = SyncStatus.PENDING.name,
                newStatus = SyncStatus.SYNCED.name
            )
        } else {
            dao.updateAllSyncStatus(
                oldStatus = SyncStatus.PENDING.name,
                newStatus = SyncStatus.SYNCED.name
            )
        }
    }

    suspend fun markInvoicePrinted(invoiceNumber: String) {
        dao.markInvoicePrinted(invoiceNumber)
    }

    suspend fun voidInvoice(invoiceNumber: String, reason: String, voidedBy: String, voidedAtMs: Long) {
        dao.voidInvoice(invoiceNumber, reason, voidedBy, voidedAtMs)
    }

    suspend fun deleteInvoice(invoiceNumber: String) {
        dao.deleteInvoiceByNumber(invoiceNumber)
    }

    suspend fun saveKotLog(log: KotLogRecord) {
        dao.insertKotLog(log.toEntity())
    }

    suspend fun voidKotLog(id: String, reason: String, voidedBy: String, voidedAtMs: Long) {
        dao.voidKotLog(id, reason, voidedBy, voidedAtMs)
    }

    suspend fun saveCashDrawerEntry(entry: CashDrawerEntry) {
        dao.insertCashDrawerEntry(entry.toEntity())
    }

    suspend fun saveSupplierDue(due: SupplierDueRecord) {
        dao.upsertSupplierDue(due.toEntity())
    }

    fun serializeCart(items: List<CartLineItem>): String = cartAdapter.toJson(items)

    fun deserializeCart(json: String): List<CartLineItem> =
        try {
            cartAdapter.fromJson(json).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }

    private fun TenantEntity.toDomain() = TenantConfig(
        id = id,
        businessName = businessName,
        businessType = runCatching { IndustryMode.valueOf(businessType) }.getOrDefault(IndustryMode.RESTAURANT),
        plan = runCatching { TenantPlan.valueOf(plan) }.getOrDefault(TenantPlan.PILOT),
        status = runCatching { TenantStatus.valueOf(status) }.getOrDefault(TenantStatus.ACTIVE),
        renewalDate = renewalDate,
        ownerName = ownerName,
        address = address,
        phone = phone,
        gstin = gstin,
        fssaiNumber = fssaiNumber,
        drugLicense = drugLicense,
        upiId = upiId,
        defaultGstPercent = defaultGstPercent,
        taxInclusive = taxInclusive,
        thermalWidthMm = thermalWidthMm,
        kotStations = kotStationsCsv.split("|").filter { it.isNotBlank() },
        featureKotPrinting = featureKotPrinting,
        featureSplitPayments = featureSplitPayments,
        featureStaffAccess = featureStaffAccess,
        featureWhatsappBills = featureWhatsappBills,
        featureOfflineSync = featureOfflineSync,
        hasCompletedOfflineSyncTest = hasCompletedOfflineSyncTest,
        createdAtMs = createdAtMs
    )

    private fun TenantConfig.toEntity() = TenantEntity(
        id = id,
        businessName = businessName,
        businessType = businessType.name,
        plan = plan.name,
        status = status.name,
        renewalDate = renewalDate,
        ownerName = ownerName,
        address = address,
        phone = phone,
        gstin = gstin,
        fssaiNumber = fssaiNumber,
        drugLicense = drugLicense,
        upiId = upiId,
        defaultGstPercent = defaultGstPercent,
        taxInclusive = taxInclusive,
        thermalWidthMm = thermalWidthMm,
        kotStationsCsv = kotStations.joinToString("|"),
        featureKotPrinting = featureKotPrinting,
        featureSplitPayments = featureSplitPayments,
        featureStaffAccess = featureStaffAccess,
        featureWhatsappBills = featureWhatsappBills,
        featureOfflineSync = featureOfflineSync,
        hasCompletedOfflineSyncTest = hasCompletedOfflineSyncTest,
        createdAtMs = createdAtMs
    )

    private fun StaffEntity.toDomain() = StaffMember(
        id = id,
        tenantId = tenantId,
        businessType = runCatching { IndustryMode.valueOf(businessType) }.getOrDefault(IndustryMode.RESTAURANT),
        businessName = businessName,
        name = name,
        emailOrPhone = emailOrPhone,
        pin = pin,
        roleLabel = roleLabel,
        isActive = isActive,
        createBill = createBill,
        sendKot = sendKot,
        applyDiscount = applyDiscount,
        voidBill = voidBill,
        manageCatalog = manageCatalog,
        viewReports = viewReports,
        manageStaff = manageStaff
    )

    private fun StaffMember.toEntity() = StaffEntity(
        id = id,
        tenantId = tenantId,
        businessType = businessType.name,
        businessName = businessName,
        name = name,
        emailOrPhone = emailOrPhone,
        pin = pin,
        roleLabel = roleLabel,
        isActive = isActive,
        createBill = createBill,
        sendKot = sendKot,
        applyDiscount = applyDiscount,
        voidBill = voidBill,
        manageCatalog = manageCatalog,
        viewReports = viewReports,
        manageStaff = manageStaff
    )

    private fun CatalogItemEntity.toDomain() = CatalogItem(
        id = id,
        tenantId = tenantId,
        mode = runCatching { IndustryMode.valueOf(mode) }.getOrDefault(IndustryMode.RESTAURANT),
        sku = sku,
        name = name,
        category = category,
        price = price,
        gstPercent = gstPercent,
        stockUnits = stockUnits,
        isAvailable = isAvailable,
        isVeg = isVeg,
        modifiers = modifiersCsv.split("|").filter { it.isNotBlank() },
        kotStation = kotStation,
        genericSalt = genericSalt,
        hsnCode = hsnCode,
        purchasePrice = purchasePrice,
        manufacturer = manufacturer,
        batchNumber = batchNumber,
        expiryDate = expiryDate,
        tabletsPerStrip = tabletsPerStrip,
        isScheduleH = isScheduleH
    )

    private fun CatalogItem.toEntity() = CatalogItemEntity(
        id = id,
        tenantId = tenantId,
        mode = mode.name,
        sku = sku,
        name = name,
        category = category,
        price = price,
        gstPercent = gstPercent,
        stockUnits = stockUnits,
        isAvailable = isAvailable,
        isVeg = isVeg,
        modifiersCsv = modifiers.joinToString("|"),
        kotStation = kotStation,
        genericSalt = genericSalt,
        hsnCode = hsnCode,
        purchasePrice = purchasePrice,
        manufacturer = manufacturer,
        batchNumber = batchNumber,
        expiryDate = expiryDate,
        tabletsPerStrip = tabletsPerStrip,
        isScheduleH = isScheduleH
    )

    private fun TableEntity.toDomain() = DiningTable(
        id = id,
        tenantId = tenantId,
        label = label,
        seats = seats,
        status = runCatching { TableStatus.valueOf(status) }.getOrDefault(TableStatus.AVAILABLE),
        kotCount = kotCount,
        activeItemsJson = activeItemsJson,
        activeTotal = activeTotal
    )

    private fun DiningTable.toEntity() = TableEntity(
        id = id,
        tenantId = tenantId,
        label = label,
        seats = seats,
        status = status.name,
        kotCount = kotCount,
        activeItemsJson = activeItemsJson,
        activeTotal = activeTotal
    )

    private fun InvoiceEntity.toDomain() = InvoiceRecord(
        invoiceNumber = invoiceNumber,
        tenantId = tenantId,
        mode = runCatching { IndustryMode.valueOf(mode) }.getOrDefault(IndustryMode.RESTAURANT),
        timestampMs = timestampMs,
        orderMeta = orderMeta,
        customerOrRef = customerOrRef,
        items = runCatching { lineItemsAdapter.fromJson(itemsJson).orEmpty() }.getOrDefault(emptyList()),
        subtotal = subtotal,
        totalDiscount = totalDiscount,
        cgstAmount = cgstAmount,
        sgstAmount = sgstAmount,
        roundOff = roundOff,
        grandTotal = grandTotal,
        paymentMethod = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.CASH),
        paymentSplits = runCatching { splitsAdapter.fromJson(paymentSplitsJson).orEmpty() }.getOrDefault(emptyList()),
        syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.PENDING),
        isPrinted = isPrinted,
        isVoided = isVoided,
        cashierName = cashierName,
        voidReason = voidReason,
        voidedBy = voidedBy,
        voidedAtMs = voidedAtMs,
        discountLabel = discountLabel,
        discountReason = discountReason,
        discountApprovedBy = discountApprovedBy
    )

    private fun KotLogEntity.toDomain() = KotLogRecord(
        id = id,
        tenantId = tenantId,
        kotNumber = kotNumber,
        orderLabel = orderLabel,
        items = runCatching { lineItemsAdapter.fromJson(itemsJson).orEmpty() }.getOrDefault(emptyList()),
        totalValue = totalValue,
        staffName = staffName,
        status = runCatching { KotStatus.valueOf(status) }.getOrDefault(KotStatus.SENT),
        voidReason = voidReason,
        voidedBy = voidedBy,
        voidedAtMs = voidedAtMs,
        timestampMs = timestampMs,
        linkedInvoiceNumber = linkedInvoiceNumber
    )

    private fun KotLogRecord.toEntity() = KotLogEntity(
        id = id,
        tenantId = tenantId,
        kotNumber = kotNumber,
        orderLabel = orderLabel,
        itemsJson = lineItemsAdapter.toJson(items),
        totalValue = totalValue,
        staffName = staffName,
        status = status.name,
        voidReason = voidReason,
        voidedBy = voidedBy,
        voidedAtMs = voidedAtMs,
        timestampMs = timestampMs,
        linkedInvoiceNumber = linkedInvoiceNumber
    )

    private fun CashDrawerEntity.toDomain() = CashDrawerEntry(
        id = id,
        tenantId = tenantId,
        mode = runCatching { IndustryMode.valueOf(mode) }.getOrDefault(IndustryMode.RESTAURANT),
        type = runCatching { CashEntryType.valueOf(type) }.getOrDefault(CashEntryType.CASH_IN),
        amount = amount,
        note = note,
        staffName = staffName,
        timestampMs = timestampMs
    )

    private fun CashDrawerEntry.toEntity() = CashDrawerEntity(
        id = id,
        tenantId = tenantId,
        mode = mode.name,
        type = type.name,
        amount = amount,
        note = note,
        staffName = staffName,
        timestampMs = timestampMs
    )

    private fun SupplierDueEntity.toDomain() = SupplierDueRecord(
        id = id,
        tenantId = tenantId,
        supplierName = supplierName,
        invoiceRef = invoiceRef,
        totalAmount = totalAmount,
        paidAmount = paidAmount,
        dueDate = dueDate,
        notes = notes,
        timestampMs = timestampMs
    )

    private fun SupplierDueRecord.toEntity() = SupplierDueEntity(
        id = id,
        tenantId = tenantId,
        supplierName = supplierName,
        invoiceRef = invoiceRef,
        totalAmount = totalAmount,
        paidAmount = paidAmount,
        dueDate = dueDate,
        notes = notes,
        timestampMs = timestampMs
    )

    private fun PrinterEntity.toDomain() = PrinterConfig(
        id = id,
        tenantId = tenantId,
        name = name,
        role = runCatching { PrinterRole.valueOf(role) }.getOrDefault(PrinterRole.BILL),
        connectionType = runCatching { PrinterConnectionType.valueOf(connectionType) }.getOrDefault(PrinterConnectionType.SYSTEM_PRINT),
        ipAddress = ipAddress,
        port = port,
        bluetoothName = bluetoothName,
        bluetoothMac = bluetoothMac,
        paperWidthMm = paperWidthMm,
        autoPrint = autoPrint,
        isEnabled = isEnabled
    )

    private fun PrinterConfig.toEntity() = PrinterEntity(
        id = id,
        tenantId = tenantId,
        name = name,
        role = role.name,
        connectionType = connectionType.name,
        ipAddress = ipAddress,
        port = port,
        bluetoothName = bluetoothName,
        bluetoothMac = bluetoothMac,
        paperWidthMm = paperWidthMm,
        autoPrint = autoPrint,
        isEnabled = isEnabled
    )
}
