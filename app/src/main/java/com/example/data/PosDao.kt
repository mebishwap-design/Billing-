package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PosDao {
    // Tenants (Multi-tenant Control Plane)
    @Query("SELECT * FROM tenants ORDER BY createdAtMs ASC")
    fun observeTenants(): Flow<List<TenantEntity>>

    @Query("SELECT COUNT(*) FROM tenants")
    suspend fun countTenants(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTenant(tenant: TenantEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTenants(tenants: List<TenantEntity>)

    @Query("UPDATE tenants SET status = :status WHERE id = :tenantId")
    suspend fun updateTenantStatus(tenantId: String, status: String)

    @Query("UPDATE tenants SET hasCompletedOfflineSyncTest = 1 WHERE id = :tenantId")
    suspend fun markTenantOfflineSyncTestDone(tenantId: String)

    @Query("DELETE FROM tenants")
    suspend fun clearTenants()

    // Staff & Access Control
    @Query("SELECT * FROM staff_members ORDER BY businessType, roleLabel, name")
    fun observeStaff(): Flow<List<StaffEntity>>

    @Query("SELECT COUNT(*) FROM staff_members")
    suspend fun countStaff(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaff(staff: StaffEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaffList(staff: List<StaffEntity>)

    @Query("DELETE FROM staff_members WHERE id = :staffId")
    suspend fun deleteStaffById(staffId: String)

    @Query("DELETE FROM staff_members")
    suspend fun clearStaff()

    // Catalog
    @Query("SELECT * FROM catalog_items ORDER BY mode, category, name")
    fun observeCatalog(): Flow<List<CatalogItemEntity>>

    @Query("SELECT COUNT(*) FROM catalog_items")
    suspend fun countCatalog(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCatalogItems(items: List<CatalogItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCatalogItem(item: CatalogItemEntity)

    @Query("DELETE FROM catalog_items WHERE id = :itemId")
    suspend fun deleteCatalogItemById(itemId: String)

    @Query("UPDATE catalog_items SET stockUnits = :newStock WHERE id = :itemId")
    suspend fun updateStock(itemId: String, newStock: Double)

    @Query("UPDATE catalog_items SET isAvailable = :available WHERE id = :itemId")
    suspend fun updateAvailability(itemId: String, available: Boolean)

    @Query("DELETE FROM catalog_items WHERE tenantId = :tenantId")
    suspend fun deleteCatalogForTenant(tenantId: String)

    @Query("DELETE FROM catalog_items")
    suspend fun clearCatalog()

    // Dining Tables
    @Query("SELECT * FROM dining_tables ORDER BY id")
    fun observeTables(): Flow<List<TableEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTables(tables: List<TableEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTable(table: TableEntity)

    @Query("DELETE FROM dining_tables")
    suspend fun clearTables()

    // Invoices & Sync Queue
    @Query("SELECT * FROM invoices ORDER BY timestampMs DESC")
    fun observeInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT COUNT(*) FROM invoices")
    suspend fun countInvoices(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(invoices: List<InvoiceEntity>)

    @Query("SELECT * FROM invoices ORDER BY timestampMs DESC")
    suspend fun getAllInvoicesOnce(): List<InvoiceEntity>

    @Query("UPDATE invoices SET syncStatus = :newStatus WHERE syncStatus = :oldStatus AND tenantId = :tenantId")
    suspend fun updateTenantSyncStatus(tenantId: String, oldStatus: String, newStatus: String): Int

    @Query("UPDATE invoices SET syncStatus = :newStatus WHERE syncStatus = :oldStatus")
    suspend fun updateAllSyncStatus(oldStatus: String, newStatus: String): Int

    @Query("UPDATE invoices SET isPrinted = 1 WHERE invoiceNumber = :invoiceNumber")
    suspend fun markInvoicePrinted(invoiceNumber: String)

    @Query("UPDATE invoices SET isVoided = 1, voidReason = :reason, voidedBy = :voidedBy, voidedAtMs = :voidedAtMs WHERE invoiceNumber = :invoiceNumber")
    suspend fun voidInvoice(invoiceNumber: String, reason: String, voidedBy: String, voidedAtMs: Long)

    @Query("DELETE FROM invoices WHERE invoiceNumber = :invoiceNumber")
    suspend fun deleteInvoiceByNumber(invoiceNumber: String)

    @Query("SELECT * FROM invoices WHERE syncStatus = 'PENDING' ORDER BY timestampMs ASC")
    suspend fun getPendingInvoices(): List<InvoiceEntity>

    @Query("SELECT * FROM invoices WHERE syncStatus = 'PENDING' AND tenantId = :tenantId ORDER BY timestampMs ASC")
    suspend fun getPendingInvoicesForTenant(tenantId: String): List<InvoiceEntity>

    @Query("DELETE FROM invoices WHERE syncStatus = 'SYNCED'")
    suspend fun clearSyncedInvoices()

    @Query("DELETE FROM invoices")
    suspend fun clearInvoices()

    // KOT Audit Logs
    @Query("SELECT * FROM kot_logs ORDER BY timestampMs DESC")
    fun observeKotLogs(): Flow<List<KotLogEntity>>

    @Query("SELECT COUNT(*) FROM kot_logs")
    suspend fun countKotLogs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKotLog(log: KotLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKotLogs(logs: List<KotLogEntity>)

    @Query("UPDATE kot_logs SET status = 'VOIDED', voidReason = :reason, voidedBy = :voidedBy, voidedAtMs = :voidedAtMs WHERE id = :id")
    suspend fun voidKotLog(id: String, reason: String, voidedBy: String, voidedAtMs: Long)

    @Query("DELETE FROM kot_logs")
    suspend fun clearKotLogs()

    // Cash Drawer & Z-Report Ledger
    @Query("SELECT * FROM cash_drawer ORDER BY timestampMs DESC")
    fun observeCashDrawer(): Flow<List<CashDrawerEntity>>

    @Query("SELECT COUNT(*) FROM cash_drawer")
    suspend fun countCashDrawer(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCashDrawerEntry(entry: CashDrawerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCashDrawerEntries(entries: List<CashDrawerEntity>)

    @Query("DELETE FROM cash_drawer")
    suspend fun clearCashDrawer()

    // Pharmacy Purchase / Supplier Dues
    @Query("SELECT * FROM supplier_dues ORDER BY timestampMs DESC")
    fun observeSupplierDues(): Flow<List<SupplierDueEntity>>

    @Query("SELECT COUNT(*) FROM supplier_dues")
    suspend fun countSupplierDues(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupplierDue(due: SupplierDueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupplierDues(dues: List<SupplierDueEntity>)

    @Query("DELETE FROM supplier_dues")
    suspend fun clearSupplierDues()

    // Settings
    @Query("SELECT * FROM store_settings WHERE id = 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: SettingsEntity)

    // Printers
    @Query("SELECT * FROM printers ORDER BY role, name")
    fun observePrinters(): Flow<List<PrinterEntity>>

    @Query("SELECT COUNT(*) FROM printers")
    suspend fun countPrinters(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrinter(printer: PrinterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrinters(printers: List<PrinterEntity>)

    @Query("DELETE FROM printers WHERE id = :printerId")
    suspend fun deletePrinterById(printerId: String)

    @Query("DELETE FROM printers")
    suspend fun clearPrinters()
}
