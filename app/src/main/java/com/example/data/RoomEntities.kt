package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tenants")
data class TenantEntity(
    @PrimaryKey val id: String,
    val businessName: String,
    val businessType: String,
    val plan: String,
    val status: String,
    val renewalDate: String,
    val ownerName: String,
    val address: String,
    val phone: String,
    val gstin: String,
    val fssaiNumber: String,
    val drugLicense: String,
    val upiId: String,
    val defaultGstPercent: Double,
    val taxInclusive: Boolean,
    val thermalWidthMm: Int,
    val kotStationsCsv: String,
    val featureKotPrinting: Boolean,
    val featureSplitPayments: Boolean,
    val featureStaffAccess: Boolean,
    val featureWhatsappBills: Boolean,
    val featureOfflineSync: Boolean,
    val hasCompletedOfflineSyncTest: Boolean,
    val createdAtMs: Long
)

@Entity(tableName = "staff_members")
data class StaffEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val businessType: String,
    val businessName: String,
    val name: String,
    val emailOrPhone: String,
    val pin: String,
    val roleLabel: String,
    val isActive: Boolean,
    val createBill: Boolean,
    val sendKot: Boolean,
    val applyDiscount: Boolean,
    val voidBill: Boolean,
    val manageCatalog: Boolean,
    val viewReports: Boolean,
    val manageStaff: Boolean
)

@Entity(tableName = "catalog_items")
data class CatalogItemEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val mode: String,
    val sku: String,
    val name: String,
    val category: String,
    val price: Double,
    val gstPercent: Double,
    val stockUnits: Double,
    val isAvailable: Boolean,
    val isVeg: Boolean,
    val modifiersCsv: String,
    val kotStation: String,
    val genericSalt: String,
    val hsnCode: String,
    val purchasePrice: Double,
    val manufacturer: String,
    val batchNumber: String,
    val expiryDate: String,
    val tabletsPerStrip: Int,
    val isScheduleH: Boolean
)

@Entity(tableName = "dining_tables")
data class TableEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val label: String,
    val seats: Int,
    val status: String,
    val kotCount: Int,
    val activeItemsJson: String,
    val activeTotal: Double
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey val invoiceNumber: String,
    val tenantId: String,
    val mode: String,
    val timestampMs: Long,
    val orderMeta: String,
    val customerOrRef: String,
    val itemsJson: String,
    val subtotal: Double,
    val totalDiscount: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val roundOff: Double,
    val grandTotal: Double,
    val paymentMethod: String,
    val paymentSplitsJson: String,
    val syncStatus: String,
    val isPrinted: Boolean,
    val isVoided: Boolean,
    val cashierName: String = "",
    val voidReason: String = "",
    val voidedBy: String = "",
    val voidedAtMs: Long = 0L,
    val discountLabel: String = "",
    val discountReason: String = "",
    val discountApprovedBy: String = ""
)

@Entity(tableName = "kot_logs")
data class KotLogEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val kotNumber: Int,
    val orderLabel: String,
    val itemsJson: String,
    val totalValue: Double,
    val staffName: String,
    val status: String,
    val voidReason: String,
    val voidedBy: String,
    val voidedAtMs: Long,
    val timestampMs: Long,
    val linkedInvoiceNumber: String
)

@Entity(tableName = "cash_drawer")
data class CashDrawerEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val mode: String,
    val type: String,
    val amount: Double,
    val note: String,
    val staffName: String,
    val timestampMs: Long
)

@Entity(tableName = "supplier_dues")
data class SupplierDueEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val supplierName: String,
    val invoiceRef: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val dueDate: String,
    val notes: String,
    val timestampMs: Long
)

@Entity(tableName = "store_settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val restaurantName: String,
    val restaurantGstin: String,
    val restaurantAddress: String,
    val restaurantPhone: String,
    val pharmacyName: String,
    val pharmacyGstin: String,
    val pharmacyAddress: String,
    val pharmacyPhone: String,
    val pharmacyDrugLicense: String,
    val upiId: String,
    val defaultRestaurantGst: Double,
    val defaultPharmacyGst: Double,
    val thermalWidthMm: Int,
    val isOnline: Boolean
)

@Entity(tableName = "printers")
data class PrinterEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val name: String,
    val role: String,
    val connectionType: String,
    val ipAddress: String,
    val port: Int,
    val bluetoothName: String,
    val bluetoothMac: String,
    val paperWidthMm: Int,
    val autoPrint: Boolean,
    val isEnabled: Boolean
)
