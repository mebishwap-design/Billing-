package com.example.ui

import com.example.data.BillingSummary
import com.example.data.CartLineItem
import com.example.data.CashDrawerEntry
import com.example.data.CatalogItem
import com.example.data.DiningTable
import com.example.data.DiscountType
import com.example.data.IndustryMode
import com.example.data.InvoiceRecord
import com.example.data.KotLogRecord
import com.example.data.KotTicket
import com.example.data.OrderType
import com.example.data.PrinterConfig
import com.example.data.PrinterRole
import com.example.data.StaffMember
import com.example.data.StoreProfile
import com.example.data.SupplierDueRecord
import com.example.data.SyncStatus
import com.example.data.TenantConfig

enum class PosTab(val label: String) {
    BILLING("POS"),
    INVOICES("Invoices"),
    REPORTS("Reports"),
    INVENTORY("Catalog"),
    STAFF("Staff"),
    SETTINGS("Settings")
}

data class PosUiState(
    val isSuperAdminLoggedIn: Boolean = false,
    val currentUser: StaffMember? = null,
    val loginError: String? = null,
    val mode: IndustryMode = IndustryMode.RESTAURANT,
    val activeTab: PosTab = PosTab.BILLING,
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val tenants: List<TenantConfig> = emptyList(),
    val onboardingMode: IndustryMode? = null,
    val bulkUploadTargetTenant: TenantConfig? = null,
    val staffMembers: List<StaffMember> = emptyList(),
    val catalog: List<CatalogItem> = emptyList(),
    val tables: List<DiningTable> = emptyList(),
    val invoices: List<InvoiceRecord> = emptyList(),
    val storeProfile: StoreProfile = StoreProfile(),
    // Restaurant order state
    val orderType: OrderType = OrderType.DINE_IN,
    val selectedTableId: String = "T1",
    // Pharmacy prescription ref
    val doctorPatientRef: String = "",
    // Shared cart & billing
    val cart: List<CartLineItem> = emptyList(),
    val billDiscountValue: Double = 0.0,
    val billDiscountType: DiscountType = DiscountType.PERCENT,
    val billDiscountReason: String = "",
    val billingSummary: BillingSummary = BillingSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0),
    // Reports, audit & cash ledger data
    val kotLogs: List<KotLogRecord> = emptyList(),
    val cashDrawerEntries: List<CashDrawerEntry> = emptyList(),
    val supplierDues: List<SupplierDueRecord> = emptyList(),
    // Modals & sheets
    val modifierItem: CatalogItem? = null,
    val showPaymentModal: Boolean = false,
    val previewInvoice: InvoiceRecord? = null,
    val showMobileCartSheet: Boolean = false,
    val showItemEditor: Boolean = false,
    val editingItem: CatalogItem? = null,
    val showStaffEditor: Boolean = false,
    val editingStaff: StaffMember? = null,
    // Printers & KOT printing
    val printers: List<PrinterConfig> = emptyList(),
    val showPrinterEditor: Boolean = false,
    val editingPrinter: PrinterConfig? = null,
    val previewKot: KotTicket? = null,
    val isPrinting: Boolean = false,
    // Cloud sync metadata (Firebase Firestore + Google Sign-In)
    val operatorEmail: String = "",
    val isCloudEnabled: Boolean = true,
    val isCloudConnected: Boolean = false,
    val isCloudBootstrapping: Boolean = false,
    val cloudSyncError: String? = null,
    val toastMessage: String? = null
) {
    // Strictly tenant-isolated derived lists (keyed by tenantId!)
    val activeTenantId: String
        get() = currentUser?.tenantId ?: ""

    val activeTenant: TenantConfig?
        get() = tenants.find { it.id == activeTenantId }

    val tenantType: IndustryMode
        get() = activeTenant?.businessType ?: currentUser?.businessType ?: mode

    val tenantBusinessName: String
        get() = activeTenant?.businessName ?: currentUser?.businessName ?: storeProfile.nameFor(tenantType)

    val effectiveStoreProfile: StoreProfile
        get() {
            val t = activeTenant ?: return storeProfile
            return if (t.businessType == IndustryMode.RESTAURANT) {
                storeProfile.copy(
                    restaurantName = t.businessName,
                    restaurantGstin = t.gstin,
                    restaurantAddress = t.address,
                    restaurantPhone = t.phone,
                    upiId = t.upiId,
                    defaultRestaurantGst = t.defaultGstPercent,
                    thermalWidthMm = t.thermalWidthMm
                )
            } else {
                storeProfile.copy(
                    pharmacyName = t.businessName,
                    pharmacyGstin = t.gstin,
                    pharmacyAddress = t.address,
                    pharmacyPhone = t.phone,
                    pharmacyDrugLicense = t.drugLicense,
                    upiId = t.upiId,
                    defaultPharmacyGst = t.defaultGstPercent,
                    thermalWidthMm = t.thermalWidthMm
                )
            }
        }

    val activeCatalog: List<CatalogItem>
        get() = catalog.filter { it.tenantId == activeTenantId && it.mode == tenantType }

    val visibleInvoices: List<InvoiceRecord>
        get() = invoices.filter { it.tenantId == activeTenantId && it.mode == tenantType }

    val tenantStaff: List<StaffMember>
        get() = staffMembers.filter { it.tenantId == activeTenantId }

    val activeTables: List<DiningTable>
        get() = tables.filter { it.tenantId == activeTenantId }

    val tenantPrinters: List<PrinterConfig>
        get() = printers.filter { it.tenantId == activeTenantId }

    val visibleKotLogs: List<KotLogRecord>
        get() = kotLogs.filter { it.tenantId == activeTenantId }

    val visibleCashDrawerEntries: List<CashDrawerEntry>
        get() = cashDrawerEntries.filter { it.tenantId == activeTenantId && it.mode == tenantType }

    val visibleSupplierDues: List<SupplierDueRecord>
        get() = supplierDues.filter { it.tenantId == activeTenantId }

    val pendingSyncCount: Int
        get() = visibleInvoices.count { it.syncStatus == SyncStatus.PENDING && !it.isVoided }

    val hasScheduleHInCart: Boolean
        get() = tenantType == IndustryMode.PHARMACY && cart.any { it.item.isScheduleH }

    val selectedTable: DiningTable?
        get() = activeTables.find { it.id == selectedTableId }

    val cartItemCount: Int
        get() = cart.sumOf { it.quantity }

    val activeKotPrinter: PrinterConfig?
        get() = tenantPrinters.firstOrNull {
            it.isEnabled && (it.role == PrinterRole.KOT || it.role == PrinterRole.BOTH)
        }

    val activeBillPrinter: PrinterConfig?
        get() = tenantPrinters.firstOrNull {
            it.isEnabled && (it.role == PrinterRole.BILL || it.role == PrinterRole.BOTH)
        }

    // Tenant plan feature flags (controlled by Developer Super Admin)
    val featureKotPrinting: Boolean get() = activeTenant?.featureKotPrinting ?: true
    val featureSplitPayments: Boolean get() = activeTenant?.featureSplitPayments ?: true
    val featureStaffAccess: Boolean get() = activeTenant?.featureStaffAccess ?: true
    val featureWhatsappBills: Boolean get() = activeTenant?.featureWhatsappBills ?: true
    val featureOfflineSync: Boolean get() = activeTenant?.featureOfflineSync ?: true

    // Role permission helpers (combined with tenant feature flags)
    val canCreateBill: Boolean get() = currentUser?.createBill ?: false
    val canSendKot: Boolean get() = tenantType == IndustryMode.RESTAURANT && featureKotPrinting && (currentUser?.sendKot ?: false)
    val canApplyDiscount: Boolean get() = currentUser?.applyDiscount ?: false
    val canVoidBill: Boolean get() = currentUser?.voidBill ?: false
    val canManageCatalog: Boolean get() = currentUser?.manageCatalog ?: false
    val canViewReports: Boolean get() = currentUser?.viewReports ?: false
    val canManageStaff: Boolean get() = featureStaffAccess && (currentUser?.manageStaff ?: false)

    val visibleTabs: List<PosTab>
        get() = buildList {
            if (canCreateBill) add(PosTab.BILLING)
            add(PosTab.INVOICES)
            if (canViewReports) add(PosTab.REPORTS)
            if (canManageCatalog || tenantType == IndustryMode.PHARMACY) add(PosTab.INVENTORY)
            if (canManageStaff) add(PosTab.STAFF)
            if ((currentUser?.manageStaff ?: false) || canManageCatalog) add(PosTab.SETTINGS)
        }
}
