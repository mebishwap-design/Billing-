package com.example.data

import com.squareup.moshi.JsonClass

enum class IndustryMode(val label: String) {
    RESTAURANT("Restaurant"),
    PHARMACY("Pharmacy")
}

enum class StaffRolePreset(val label: String, val roleKey: String) {
    OWNER("Owner", "owner"),
    MANAGER("Manager", "manager"),
    CASHIER("Cashier / Pharmacist", "cashier"),
    WAITER("Waiter / Helper", "waiter")
}

data class StaffMember(
    val id: String,
    val tenantId: String = "tenant_spice_hub",
    val businessType: IndustryMode,
    val businessName: String,
    val name: String,
    val emailOrPhone: String,
    val pin: String,
    val roleLabel: String, // "owner", "manager", "waiter", "cashier", "pharmacist"
    val isActive: Boolean = true,
    // Granular permissions
    val createBill: Boolean = true,
    val sendKot: Boolean = false,
    val applyDiscount: Boolean = false,
    val voidBill: Boolean = false,
    val manageCatalog: Boolean = false,
    val viewReports: Boolean = false,
    val manageStaff: Boolean = false
) {
    val displayRole: String
        get() = roleLabel.replaceFirstChar { it.uppercase() }

    val enabledPermissionLabels: List<String>
        get() = buildList {
            if (createBill) add("Bill")
            if (businessType == IndustryMode.RESTAURANT && sendKot) add("KOT")
            if (applyDiscount) add("Discount")
            if (voidBill) add("Void Bill")
            if (manageCatalog) add("Catalog")
            if (viewReports) add("Reports")
            if (manageStaff) add("Staff")
        }
}

enum class OrderType(val label: String) {
    DINE_IN("Dine-In"),
    TAKEAWAY("Takeaway"),
    DELIVERY("Delivery")
}

enum class TableStatus(val label: String) {
    AVAILABLE("Available"),
    OCCUPIED("Occupied"),
    BILL_PRINTED("Bill Printed")
}

enum class UnitType(val label: String) {
    STRIP("Strip"),
    LOOSE("Loose")
}

enum class DiscountType(val symbol: String) {
    PERCENT("%"),
    FLAT("₹")
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    CARD("Card"),
    UPI("UPI"),
    CREDIT("Khata"),
    SPLIT("Split")
}

enum class SyncStatus(val label: String) {
    PENDING("pending"),
    SYNCED("synced")
}

enum class ExpiryStatus {
    OK,
    NEAR_EXPIRY,
    EXPIRED
}

@JsonClass(generateAdapter = true)
data class CatalogItem(
    val id: String,
    val tenantId: String = "tenant_spice_hub",
    val mode: IndustryMode,
    val sku: String,
    val name: String,
    val category: String,
    val price: Double, // Dish price or Pharmacy MRP/Strip price
    val gstPercent: Double,
    val stockUnits: Double, // Count for restaurant or total loose tablets for pharmacy
    val isAvailable: Boolean = true, // One-click In Stock / Out of Stock toggle
    val isVeg: Boolean = true, // Restaurant veg/non-veg indicator
    val modifiers: List<String> = emptyList(), // Restaurant quick-modifier options
    val kotStation: String = "", // Assigned KOT kitchen station (Restaurant)
    // Pharmacy-specific fields
    val genericSalt: String = "",
    val hsnCode: String = "",
    val purchasePrice: Double = 0.0,
    val manufacturer: String = "",
    val batchNumber: String = "",
    val expiryDate: String = "", // YYYY-MM format
    val tabletsPerStrip: Int = 10,
    val isScheduleH: Boolean = false
) {
    val looseTabletPrice: Double
        get() = if (tabletsPerStrip > 0) price / tabletsPerStrip else price
    val fullStripsInStock: Int
        get() = if (mode == IndustryMode.PHARMACY && tabletsPerStrip > 0) {
            (stockUnits / tabletsPerStrip).toInt()
        } else {
            stockUnits.toInt()
        }
}

@JsonClass(generateAdapter = true)
data class CartLineItem(
    val lineId: String,
    val item: CatalogItem,
    val quantity: Int = 1,
    val selectedUnit: UnitType = UnitType.STRIP,
    val selectedModifiers: List<String> = emptyList(),
    val discountValue: Double = 0.0,
    val discountType: DiscountType = DiscountType.PERCENT
) {
    val unitPrice: Double
        get() = if (item.mode == IndustryMode.PHARMACY && selectedUnit == UnitType.LOOSE) {
            item.looseTabletPrice
        } else {
            item.price
        }

    val grossAmount: Double
        get() = unitPrice * quantity

    val discountAmount: Double
        get() = when (discountType) {
            DiscountType.PERCENT -> (grossAmount * discountValue.coerceIn(0.0, 100.0)) / 100.0
            DiscountType.FLAT -> discountValue.coerceIn(0.0, grossAmount)
        }

    val taxableAmount: Double
        get() = (grossAmount - discountAmount).coerceAtLeast(0.0)
}

@JsonClass(generateAdapter = true)
data class DiningTable(
    val id: String,
    val tenantId: String = "tenant_spice_hub",
    val label: String,
    val seats: Int,
    val status: TableStatus = TableStatus.AVAILABLE,
    val kotCount: Int = 0,
    val activeItemsJson: String = "[]",
    val activeTotal: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class PaymentSplit(
    val method: PaymentMethod,
    val amount: Double
)

@JsonClass(generateAdapter = true)
data class SerializedLineItem(
    val name: String,
    val sku: String,
    val qty: Int,
    val unitLabel: String,
    val unitPrice: Double,
    val discountAmount: Double,
    val gstPercent: Double,
    val lineTotal: Double,
    val modifiers: List<String> = emptyList(),
    val batchNumber: String = "",
    val expiryDate: String = "",
    val isScheduleH: Boolean = false,
    val category: String = ""
)

data class BillingSummary(
    val subtotal: Double,
    val itemDiscounts: Double,
    val billDiscountAmount: Double,
    val taxableTotal: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val rawTotal: Double,
    val roundOff: Double,
    val grandTotal: Double,
    val effectiveGstPercent: Double
)

data class StoreProfile(
    val restaurantName: String = "Spice Hub",
    val restaurantGstin: String = "27AABCS1429B1Z5",
    val restaurantAddress: String = "14 MG Road, Indiranagar, Bengaluru",
    val restaurantPhone: String = "+91 98450 22190",
    val pharmacyName: String = "Apollo Care Meds",
    val pharmacyGstin: String = "27AAECM9871D1Z2",
    val pharmacyAddress: String = "Shop 4, Harmony Plaza, Pune",
    val pharmacyPhone: String = "+91 98220 44512",
    val pharmacyDrugLicense: String = "DL-MH-PZ2-419082",
    val upiId: String = "ledgerpos@upi",
    val defaultRestaurantGst: Double = 5.0,
    val defaultPharmacyGst: Double = 12.0,
    val thermalWidthMm: Int = 80
) {
    fun nameFor(mode: IndustryMode) =
        if (mode == IndustryMode.RESTAURANT) restaurantName else pharmacyName

    fun gstinFor(mode: IndustryMode) =
        if (mode == IndustryMode.RESTAURANT) restaurantGstin else pharmacyGstin

    fun addressFor(mode: IndustryMode) =
        if (mode == IndustryMode.RESTAURANT) restaurantAddress else pharmacyAddress

    fun phoneFor(mode: IndustryMode) =
        if (mode == IndustryMode.RESTAURANT) restaurantPhone else pharmacyPhone
}

data class InvoiceRecord(
    val invoiceNumber: String,
    val tenantId: String = "tenant_spice_hub",
    val mode: IndustryMode,
    val timestampMs: Long,
    val orderMeta: String,
    val customerOrRef: String,
    val items: List<SerializedLineItem>,
    val subtotal: Double,
    val totalDiscount: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val roundOff: Double,
    val grandTotal: Double,
    val paymentMethod: PaymentMethod,
    val paymentSplits: List<PaymentSplit>,
    val syncStatus: SyncStatus,
    val isPrinted: Boolean = false,
    val isVoided: Boolean = false,
    val cashierName: String = "",
    val voidReason: String = "",
    val voidedBy: String = "",
    val voidedAtMs: Long = 0L,
    val discountLabel: String = "",
    val discountReason: String = "",
    val discountApprovedBy: String = ""
)

enum class KotStatus(val label: String) {
    SENT("Sent"),
    VOIDED("Voided")
}

data class KotLogRecord(
    val id: String,
    val tenantId: String,
    val kotNumber: Int,
    val orderLabel: String,
    val items: List<SerializedLineItem>,
    val totalValue: Double,
    val staffName: String,
    val status: KotStatus = KotStatus.SENT,
    val voidReason: String = "",
    val voidedBy: String = "",
    val voidedAtMs: Long = 0L,
    val timestampMs: Long,
    val linkedInvoiceNumber: String = ""
)

enum class CashEntryType(val label: String) {
    OPENING_FLOAT("Opening Float"),
    CASH_IN("Cash In"),
    CASH_OUT("Cash Out")
}

data class CashDrawerEntry(
    val id: String,
    val tenantId: String,
    val mode: IndustryMode,
    val type: CashEntryType,
    val amount: Double,
    val note: String,
    val staffName: String,
    val timestampMs: Long
)

data class SupplierDueRecord(
    val id: String,
    val tenantId: String,
    val supplierName: String,
    val invoiceRef: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val dueDate: String,
    val notes: String = "",
    val timestampMs: Long
) {
    val balanceDue: Double get() = (totalAmount - paidAmount).coerceAtLeast(0.0)
    val isSettled: Boolean get() = balanceDue <= 0.01
}

enum class PrinterRole(val label: String) {
    BILL("Bill / Receipt"),
    KOT("Kitchen KOT"),
    BOTH("Bill + KOT")
}

enum class PrinterConnectionType(val label: String) {
    NETWORK_TCP("Wi-Fi / LAN (IP)"),
    BLUETOOTH("Bluetooth"),
    SYSTEM_PRINT("System Print / PDF")
}

data class PrinterConfig(
    val id: String,
    val tenantId: String = "tenant_spice_hub",
    val name: String,
    val role: PrinterRole,
    val connectionType: PrinterConnectionType,
    val ipAddress: String = "192.168.1.100",
    val port: Int = 9100,
    val bluetoothName: String = "",
    val bluetoothMac: String = "",
    val paperWidthMm: Int = 80,
    val autoPrint: Boolean = true,
    val isEnabled: Boolean = true
) {
    val endpointSummary: String
        get() = when (connectionType) {
            PrinterConnectionType.NETWORK_TCP -> "$ipAddress:$port"
            PrinterConnectionType.BLUETOOTH -> bluetoothName.ifBlank { bluetoothMac.ifBlank { "Paired BT Printer" } }
            PrinterConnectionType.SYSTEM_PRINT -> "Android Print Dialog / PDF"
        }
}

data class KotTicket(
    val kotNumber: Int,
    val restaurantName: String,
    val orderLabel: String, // e.g. "Dine-In · T2" or "Takeaway"
    val waiterName: String,
    val timestampMs: Long,
    val items: List<CartLineItem>,
    val printerName: String? = null,
    val printError: String? = null,
    val wasSentToPrinter: Boolean = false
)

enum class TenantStatus(val label: String) {
    ACTIVE("Active"),
    SUSPENDED("Suspended"),
    PILOT("Pilot")
}

enum class TenantPlan(val label: String) {
    PILOT("Pilot"),
    STARTER("Starter"),
    PRO("Pro")
}

data class TenantConfig(
    val id: String,
    val businessName: String,
    val businessType: IndustryMode,
    val plan: TenantPlan = TenantPlan.PILOT,
    val status: TenantStatus = TenantStatus.ACTIVE,
    val renewalDate: String = "2027-03-31",
    val ownerName: String = "",
    val address: String = "",
    val phone: String = "",
    val gstin: String = "",
    val fssaiNumber: String = "",
    val drugLicense: String = "",
    val upiId: String = "ledgerpos@upi",
    val defaultGstPercent: Double = 5.0,
    val taxInclusive: Boolean = false,
    val thermalWidthMm: Int = 80,
    val kotStations: List<String> = emptyList(),
    // Plan Feature Flags
    val featureKotPrinting: Boolean = true,
    val featureSplitPayments: Boolean = true,
    val featureStaffAccess: Boolean = true,
    val featureWhatsappBills: Boolean = true,
    val featureOfflineSync: Boolean = true,
    // Go-Live tracking
    val hasCompletedOfflineSyncTest: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class OnboardingDishDraft(
    val localId: String,
    val name: String,
    val category: String,
    val price: Double,
    val gstPercent: Double,
    val isVeg: Boolean,
    val modifiers: List<String>,
    val kotStation: String
)

data class OnboardingStaffDraft(
    val localId: String,
    val name: String,
    val userId: String,
    val pin: String,
    val roleLabel: String,
    val createBill: Boolean = true,
    val sendKot: Boolean = true,
    val applyDiscount: Boolean = false,
    val voidBill: Boolean = false,
    val manageCatalog: Boolean = false,
    val viewReports: Boolean = false,
    val manageStaff: Boolean = false
)

data class OnboardingMedicineDraft(
    val localId: String,
    val name: String,
    val category: String,
    val genericSalt: String,
    val hsnCode: String,
    val price: Double,
    val gstPercent: Double,
    val tabletsPerStrip: Int,
    val batchNumber: String,
    val expiryDate: String,
    val isScheduleH: Boolean,
    val stockStrips: Int
)
