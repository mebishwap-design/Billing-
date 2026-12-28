package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val userId: String,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val userDocRef: DocumentReference
        get() = db.collection("users").document(userId)

    private val tenantsCol: CollectionReference get() = userDocRef.collection("tenants")
    private val staffCol: CollectionReference get() = userDocRef.collection("staff")
    private val catalogCol: CollectionReference get() = userDocRef.collection("catalog")
    private val tablesCol: CollectionReference get() = userDocRef.collection("tables")
    private val invoicesCol: CollectionReference get() = userDocRef.collection("invoices")
    private val printersCol: CollectionReference get() = userDocRef.collection("printers")

    // Tracks doc IDs known to exist remotely so updates preserve immutable createdAt
    private val knownTenants = ConcurrentHashMap.newKeySet<String>()
    private val knownStaff = ConcurrentHashMap.newKeySet<String>()
    private val knownCatalog = ConcurrentHashMap.newKeySet<String>()
    private val knownTables = ConcurrentHashMap.newKeySet<String>()
    private val knownInvoices = ConcurrentHashMap.newKeySet<String>()
    private val knownPrinters = ConcurrentHashMap.newKeySet<String>()

    private fun requireOwnerUid(): String {
        val current = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(current == userId) { "Signed-in user changed; refusing cross-user Firestore operation." }
        return current
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(128).ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    private fun <T> Flow<T>.logFirestoreErrors(path: String, op: OperationType): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(toLog, op, path)
        }
        throw error
    }

    // === Real-Time Cloud Observers ===

    fun observeTenants(): Flow<List<TenantConfig>> =
        tenantsCol.snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    knownTenants.add(doc.id)
                    doc.toTenantConfig()
                }
                knownTenants.retainAll(snapshot.documents.map { it.id }.toSet())
                list.sortedBy { it.createdAtMs }
            }
            .logFirestoreErrors("users/$userId/tenants", OperationType.LIST)

    fun observeStaff(): Flow<List<StaffMember>> =
        staffCol.snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    knownStaff.add(doc.id)
                    doc.toStaffMember()
                }
                knownStaff.retainAll(snapshot.documents.map { it.id }.toSet())
                list.sortedWith(compareBy({ it.businessType.name }, { it.roleLabel }, { it.name }))
            }
            .logFirestoreErrors("users/$userId/staff", OperationType.LIST)

    fun observeCatalog(): Flow<List<CatalogItem>> =
        catalogCol.snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    knownCatalog.add(doc.id)
                    doc.toCatalogItem()
                }
                knownCatalog.retainAll(snapshot.documents.map { it.id }.toSet())
                list.sortedWith(compareBy({ it.mode.name }, { it.category }, { it.name }))
            }
            .logFirestoreErrors("users/$userId/catalog", OperationType.LIST)

    fun observeTables(): Flow<List<DiningTable>> =
        tablesCol.snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    knownTables.add(doc.id)
                    doc.toDiningTable()
                }
                knownTables.retainAll(snapshot.documents.map { it.id }.toSet())
                list.sortedBy { it.id }
            }
            .logFirestoreErrors("users/$userId/tables", OperationType.LIST)

    fun observeInvoices(): Flow<List<InvoiceRecord>> =
        invoicesCol.snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    knownInvoices.add(doc.id)
                    doc.toInvoiceRecord()
                }
                knownInvoices.retainAll(snapshot.documents.map { it.id }.toSet())
                list.sortedByDescending { it.timestampMs }
            }
            .logFirestoreErrors("users/$userId/invoices", OperationType.LIST)

    fun observePrinters(): Flow<List<PrinterConfig>> =
        printersCol.snapshots()
            .map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    knownPrinters.add(doc.id)
                    doc.toPrinterConfig()
                }
                knownPrinters.retainAll(snapshot.documents.map { it.id }.toSet())
                list.sortedWith(compareBy({ it.role.name }, { it.name }))
            }
            .logFirestoreErrors("users/$userId/printers", OperationType.LIST)

    // === Workspace Bootstrap ===

    suspend fun ensureWorkspaceSeeded(
        displayName: String,
        email: String,
        tenants: List<TenantConfig>,
        staff: List<StaffMember>,
        catalog: List<CatalogItem>,
        tables: List<DiningTable>,
        invoices: List<InvoiceRecord>,
        printers: List<PrinterConfig>
    ): Result<Boolean> = try {
        val uid = requireOwnerUid()
        val snap = userDocRef.get().await()
        if (snap.exists() && snap.getBoolean("workspaceSeeded") == true) {
            Result.success(false)
        } else {
            if (!snap.exists()) {
                val profile = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.take(120),
                    "email" to email.take(200),
                    "workspaceSeeded" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDocRef.set(profile).await()
            }

            val batch = db.batch()
            tenants.forEach { t ->
                val id = sanitizeId(t.id)
                batch.set(tenantsCol.document(id), t.toCreateMap())
                knownTenants.add(id)
            }
            staff.forEach { s ->
                val id = sanitizeId(s.id)
                batch.set(staffCol.document(id), s.toCreateMap())
                knownStaff.add(id)
            }
            catalog.forEach { c ->
                val id = sanitizeId(c.id)
                batch.set(catalogCol.document(id), c.toCreateMap())
                knownCatalog.add(id)
            }
            tables.forEach { tb ->
                val id = sanitizeId(tb.id)
                batch.set(tablesCol.document(id), tb.toCreateMap())
                knownTables.add(id)
            }
            invoices.forEach { inv ->
                val id = sanitizeId(inv.invoiceNumber)
                batch.set(invoicesCol.document(id), inv.toCreateMap())
                knownInvoices.add(id)
            }
            printers.forEach { p ->
                val id = sanitizeId(p.id)
                batch.set(printersCol.document(id), p.toCreateMap())
                knownPrinters.add(id)
            }
            batch.update(
                userDocRef,
                mapOf(
                    "displayName" to displayName.take(120),
                    "email" to email.take(200),
                    "workspaceSeeded" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId")
        Result.failure(e)
    }

    suspend fun resetCloudWorkspace(
        displayName: String,
        email: String,
        tenants: List<TenantConfig>,
        staff: List<StaffMember>,
        catalog: List<CatalogItem>,
        tables: List<DiningTable>,
        invoices: List<InvoiceRecord>,
        printers: List<PrinterConfig>
    ): Result<Unit> = try {
        requireOwnerUid()
        listOf(tenantsCol, staffCol, catalogCol, tablesCol, invoicesCol, printersCol).forEach { col ->
            val existingDocs = col.get().await().documents
            if (existingDocs.isNotEmpty()) {
                val delBatch = db.batch()
                existingDocs.forEach { delBatch.delete(it.reference) }
                delBatch.commit().await()
            }
        }
        knownTenants.clear()
        knownStaff.clear()
        knownCatalog.clear()
        knownTables.clear()
        knownInvoices.clear()
        knownPrinters.clear()

        val seedBatch = db.batch()
        tenants.forEach { t ->
            val id = sanitizeId(t.id)
            seedBatch.set(tenantsCol.document(id), t.toCreateMap())
            knownTenants.add(id)
        }
        staff.forEach { s ->
            val id = sanitizeId(s.id)
            seedBatch.set(staffCol.document(id), s.toCreateMap())
            knownStaff.add(id)
        }
        catalog.forEach { c ->
            val id = sanitizeId(c.id)
            seedBatch.set(catalogCol.document(id), c.toCreateMap())
            knownCatalog.add(id)
        }
        tables.forEach { tb ->
            val id = sanitizeId(tb.id)
            seedBatch.set(tablesCol.document(id), tb.toCreateMap())
            knownTables.add(id)
        }
        invoices.forEach { inv ->
            val id = sanitizeId(inv.invoiceNumber)
            seedBatch.set(invoicesCol.document(id), inv.toCreateMap())
            knownInvoices.add(id)
        }
        printers.forEach { p ->
            val id = sanitizeId(p.id)
            seedBatch.set(printersCol.document(id), p.toCreateMap())
            knownPrinters.add(id)
        }
        seedBatch.update(
            userDocRef,
            mapOf(
                "displayName" to displayName.take(120),
                "email" to email.take(200),
                "workspaceSeeded" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        seedBatch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId")
        Result.failure(e)
    }

    // === Tenant Operations ===

    suspend fun upsertTenant(tenant: TenantConfig): Result<Unit> {
        val id = sanitizeId(tenant.id)
        val path = "users/$userId/tenants/$id"
        return try {
            requireOwnerUid()
            val ref = tenantsCol.document(id)
            val exists = knownTenants.contains(id) || ref.get().await().exists()
            if (exists) {
                ref.update(tenant.toUpdateMap()).await()
            } else {
                ref.set(tenant.toCreateMap()).await()
            }
            knownTenants.add(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTenantStatus(tenantId: String, status: TenantStatus): Result<Unit> {
        val id = sanitizeId(tenantId)
        val path = "users/$userId/tenants/$id"
        return try {
            requireOwnerUid()
            tenantsCol.document(id).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markTenantOfflineSyncTestDone(tenantId: String): Result<Unit> {
        val id = sanitizeId(tenantId)
        val path = "users/$userId/tenants/$id"
        return try {
            requireOwnerUid()
            tenantsCol.document(id).update(
                mapOf(
                    "hasCompletedOfflineSyncTest" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun onboardRestaurantTenant(
        tenant: TenantConfig,
        tables: List<DiningTable>,
        items: List<CatalogItem>,
        staff: List<StaffMember>,
        printers: List<PrinterConfig>
    ): Result<Unit> {
        val id = sanitizeId(tenant.id)
        val path = "users/$userId/tenants/$id"
        return try {
            requireOwnerUid()
            val batch = db.batch()
            batch.set(tenantsCol.document(id), tenant.toCreateMap())
            knownTenants.add(id)
            tables.forEach { tb ->
                val tbId = sanitizeId(tb.id)
                batch.set(tablesCol.document(tbId), tb.toCreateMap())
                knownTables.add(tbId)
            }
            items.forEach { item ->
                val itemId = sanitizeId(item.id)
                batch.set(catalogCol.document(itemId), item.toCreateMap())
                knownCatalog.add(itemId)
            }
            staff.forEach { member ->
                val sId = sanitizeId(member.id)
                batch.set(staffCol.document(sId), member.toCreateMap())
                knownStaff.add(sId)
            }
            printers.forEach { p ->
                val pId = sanitizeId(p.id)
                batch.set(printersCol.document(pId), p.toCreateMap())
                knownPrinters.add(pId)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // === Staff Operations ===

    suspend fun upsertStaff(member: StaffMember): Result<Unit> {
        val id = sanitizeId(member.id)
        val path = "users/$userId/staff/$id"
        return try {
            requireOwnerUid()
            val ref = staffCol.document(id)
            val exists = knownStaff.contains(id) || ref.get().await().exists()
            if (exists) {
                ref.update(member.toUpdateMap()).await()
            } else {
                ref.set(member.toCreateMap()).await()
            }
            knownStaff.add(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStaff(staffId: String): Result<Unit> {
        val id = sanitizeId(staffId)
        val path = "users/$userId/staff/$id"
        return try {
            requireOwnerUid()
            staffCol.document(id).delete().await()
            knownStaff.remove(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // === Catalog Operations ===

    suspend fun upsertCatalogItem(item: CatalogItem): Result<Unit> {
        val id = sanitizeId(item.id)
        val path = "users/$userId/catalog/$id"
        return try {
            requireOwnerUid()
            val ref = catalogCol.document(id)
            val exists = knownCatalog.contains(id) || ref.get().await().exists()
            if (exists) {
                ref.update(item.toUpdateMap()).await()
            } else {
                ref.set(item.toCreateMap()).await()
            }
            knownCatalog.add(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateItemStock(itemId: String, stockUnits: Double): Result<Unit> {
        val id = sanitizeId(itemId)
        val path = "users/$userId/catalog/$id"
        return try {
            requireOwnerUid()
            catalogCol.document(id).update(
                mapOf(
                    "stockUnits" to stockUnits.coerceAtLeast(0.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateItemAvailability(itemId: String, available: Boolean): Result<Unit> {
        val id = sanitizeId(itemId)
        val path = "users/$userId/catalog/$id"
        return try {
            requireOwnerUid()
            catalogCol.document(id).update(
                mapOf(
                    "available" to available,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCatalogItem(itemId: String): Result<Unit> {
        val id = sanitizeId(itemId)
        val path = "users/$userId/catalog/$id"
        return try {
            requireOwnerUid()
            catalogCol.document(id).delete().await()
            knownCatalog.remove(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun bulkImportCatalog(
        tenantId: String,
        items: List<CatalogItem>,
        replaceExisting: Boolean
    ): Result<Unit> {
        val cleanTenantId = sanitizeId(tenantId)
        val path = "users/$userId/catalog"
        return try {
            requireOwnerUid()
            if (replaceExisting) {
                val existingDocs = catalogCol.whereEqualTo("tenantId", cleanTenantId).get().await().documents
                existingDocs.chunked(400).forEach { chunk ->
                    val delBatch = db.batch()
                    chunk.forEach { doc ->
                        delBatch.delete(doc.reference)
                        knownCatalog.remove(doc.id)
                    }
                    delBatch.commit().await()
                }
            }
            items.chunked(400).forEach { chunk ->
                val writeBatch = db.batch()
                chunk.forEach { item ->
                    val itemId = sanitizeId(item.id)
                    val scopedItem = item.copy(tenantId = cleanTenantId)
                    writeBatch.set(catalogCol.document(itemId), scopedItem.toCreateMap())
                    knownCatalog.add(itemId)
                }
                writeBatch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // === Dining Table Operations ===

    suspend fun upsertTable(table: DiningTable): Result<Unit> {
        val id = sanitizeId(table.id)
        val path = "users/$userId/tables/$id"
        return try {
            requireOwnerUid()
            val ref = tablesCol.document(id)
            val exists = knownTables.contains(id) || ref.get().await().exists()
            if (exists) {
                ref.update(table.toUpdateMap()).await()
            } else {
                ref.set(table.toCreateMap()).await()
            }
            knownTables.add(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // === Invoice Operations ===

    suspend fun upsertInvoice(invoice: InvoiceRecord): Result<Unit> {
        val id = sanitizeId(invoice.invoiceNumber)
        val path = "users/$userId/invoices/$id"
        return try {
            requireOwnerUid()
            val ref = invoicesCol.document(id)
            val exists = knownInvoices.contains(id) || ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "syncStatus" to invoice.syncStatus.name,
                        "printed" to invoice.isPrinted,
                        "voided" to invoice.isVoided,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(invoice.toCreateMap()).await()
            }
            knownInvoices.add(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInvoiceStatus(
        invoiceNumber: String,
        printed: Boolean? = null,
        voided: Boolean? = null,
        syncStatus: SyncStatus? = null
    ): Result<Unit> {
        val id = sanitizeId(invoiceNumber)
        val path = "users/$userId/invoices/$id"
        return try {
            requireOwnerUid()
            val patch = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            printed?.let { patch["printed"] = it }
            voided?.let { patch["voided"] = it }
            syncStatus?.let { patch["syncStatus"] = it.name }
            invoicesCol.document(id).update(patch).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInvoice(invoiceNumber: String): Result<Unit> {
        val id = sanitizeId(invoiceNumber)
        val path = "users/$userId/invoices/$id"
        return try {
            requireOwnerUid()
            invoicesCol.document(id).delete().await()
            knownInvoices.remove(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // === Printer Operations ===

    suspend fun upsertPrinter(printer: PrinterConfig): Result<Unit> {
        val id = sanitizeId(printer.id)
        val path = "users/$userId/printers/$id"
        return try {
            requireOwnerUid()
            val ref = printersCol.document(id)
            val exists = knownPrinters.contains(id) || ref.get().await().exists()
            if (exists) {
                ref.update(printer.toUpdateMap()).await()
            } else {
                ref.set(printer.toCreateMap()).await()
            }
            knownPrinters.add(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePrinter(printerId: String): Result<Unit> {
        val id = sanitizeId(printerId)
        val path = "users/$userId/printers/$id"
        return try {
            requireOwnerUid()
            printersCol.document(id).delete().await()
            knownPrinters.remove(id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // === Domain -> Firestore Maps (Exact Parity with firestore.rules, NO "id" field) ===

    private fun TenantConfig.toUpdateMap(): Map<String, Any> = mapOf(
        "businessName" to businessName.take(120).ifBlank { "Store" },
        "plan" to plan.name,
        "status" to status.name,
        "renewalDate" to renewalDate.take(32).ifBlank { "2027-03-31" },
        "ownerName" to ownerName.take(120),
        "address" to address.take(300),
        "phone" to phone.take(40),
        "gstin" to gstin.take(32),
        "fssaiNumber" to fssaiNumber.take(40),
        "drugLicense" to drugLicense.take(60),
        "upiId" to upiId.take(120),
        "defaultGstPercent" to defaultGstPercent.coerceIn(0.0, 100.0),
        "taxInclusive" to taxInclusive,
        "thermalWidthMm" to if (thermalWidthMm == 58) 58 else 80,
        "kotStations" to kotStations.take(30).map { it.take(80) },
        "featureKotPrinting" to featureKotPrinting,
        "featureSplitPayments" to featureSplitPayments,
        "featureStaffAccess" to featureStaffAccess,
        "featureWhatsappBills" to featureWhatsappBills,
        "featureOfflineSync" to featureOfflineSync,
        "hasCompletedOfflineSyncTest" to hasCompletedOfflineSyncTest,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun TenantConfig.toCreateMap(): Map<String, Any> = toUpdateMap() + mapOf(
        "businessType" to businessType.name,
        "createdAtMs" to createdAtMs,
        "createdAt" to FieldValue.serverTimestamp()
    )

    private fun StaffMember.toUpdateMap(): Map<String, Any> = mapOf(
        "businessName" to businessName.take(120).ifBlank { "Store" },
        "name" to name.take(120).ifBlank { "Staff" },
        "emailOrPhone" to emailOrPhone.take(160).ifBlank { "staff" },
        "pin" to pin.take(64).ifBlank { "0000" },
        "roleLabel" to roleLabel.take(40).ifBlank { "staff" },
        "active" to isActive,
        "createBill" to createBill,
        "sendKot" to sendKot,
        "applyDiscount" to applyDiscount,
        "voidBill" to voidBill,
        "manageCatalog" to manageCatalog,
        "viewReports" to viewReports,
        "manageStaff" to manageStaff,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun StaffMember.toCreateMap(): Map<String, Any> = toUpdateMap() + mapOf(
        "tenantId" to sanitizeId(tenantId),
        "businessType" to businessType.name,
        "createdAt" to FieldValue.serverTimestamp()
    )

    private fun CatalogItem.toUpdateMap(): Map<String, Any> = mapOf(
        "sku" to sku.take(64),
        "name" to name.take(160).ifBlank { "Item" },
        "category" to category.take(80).ifBlank { "General" },
        "price" to price.coerceIn(0.0, 1_000_000.0),
        "gstPercent" to gstPercent.coerceIn(0.0, 100.0),
        "stockUnits" to stockUnits.coerceIn(0.0, 10_000_000.0),
        "available" to isAvailable,
        "veg" to isVeg,
        "modifiers" to modifiers.take(30).map { it.take(80) },
        "kotStation" to kotStation.take(80),
        "genericSalt" to genericSalt.take(200),
        "hsnCode" to hsnCode.take(32),
        "purchasePrice" to purchasePrice.coerceIn(0.0, 1_000_000.0),
        "manufacturer" to manufacturer.take(120),
        "batchNumber" to batchNumber.take(64),
        "expiryDate" to expiryDate.take(20),
        "tabletsPerStrip" to tabletsPerStrip.coerceIn(1, 1000),
        "scheduleH" to isScheduleH,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun CatalogItem.toCreateMap(): Map<String, Any> = toUpdateMap() + mapOf(
        "tenantId" to sanitizeId(tenantId),
        "mode" to mode.name,
        "createdAt" to FieldValue.serverTimestamp()
    )

    private fun DiningTable.toUpdateMap(): Map<String, Any> = mapOf(
        "label" to label.take(40).ifBlank { "T1" },
        "seats" to seats.coerceIn(1, 50),
        "status" to status.name,
        "kotCount" to kotCount.coerceIn(0, 10_000),
        "activeItems" to activeItemsJsonToMapList(activeItemsJson),
        "activeTotal" to activeTotal.coerceIn(0.0, 10_000_000.0),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun DiningTable.toCreateMap(): Map<String, Any> = toUpdateMap() + mapOf(
        "tenantId" to sanitizeId(tenantId),
        "createdAt" to FieldValue.serverTimestamp()
    )

    private fun InvoiceRecord.toCreateMap(): Map<String, Any> = mapOf(
        "invoiceNumber" to invoiceNumber.take(64),
        "tenantId" to sanitizeId(tenantId),
        "mode" to mode.name,
        "timestampMs" to timestampMs.coerceAtLeast(0L),
        "orderMeta" to orderMeta.take(200),
        "customerOrRef" to customerOrRef.take(200),
        "items" to items.take(150).map { line ->
            mapOf(
                "name" to line.name,
                "sku" to line.sku,
                "qty" to line.qty,
                "unitLabel" to line.unitLabel,
                "unitPrice" to line.unitPrice,
                "discountAmount" to line.discountAmount,
                "gstPercent" to line.gstPercent,
                "lineTotal" to line.lineTotal,
                "modifiers" to line.modifiers,
                "batchNumber" to line.batchNumber,
                "expiryDate" to line.expiryDate,
                "isScheduleH" to line.isScheduleH
            )
        },
        "subtotal" to subtotal.coerceIn(0.0, 10_000_000.0),
        "totalDiscount" to totalDiscount.coerceIn(0.0, 10_000_000.0),
        "cgstAmount" to cgstAmount.coerceIn(0.0, 10_000_000.0),
        "sgstAmount" to sgstAmount.coerceIn(0.0, 10_000_000.0),
        "roundOff" to roundOff.coerceIn(-10.0, 10.0),
        "grandTotal" to grandTotal.coerceIn(0.0, 10_000_000.0),
        "paymentMethod" to paymentMethod.name,
        "paymentSplits" to paymentSplits.take(10).map { sp ->
            mapOf("method" to sp.method.name, "amount" to sp.amount)
        },
        "syncStatus" to syncStatus.name,
        "printed" to isPrinted,
        "voided" to isVoided,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun PrinterConfig.toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.take(100).ifBlank { "Printer" },
        "role" to role.name,
        "connectionType" to connectionType.name,
        "ipAddress" to ipAddress.take(64),
        "port" to port.coerceIn(1, 65535),
        "bluetoothName" to bluetoothName.take(120),
        "bluetoothMac" to bluetoothMac.take(40),
        "paperWidthMm" to if (paperWidthMm == 58) 58 else 80,
        "autoPrint" to autoPrint,
        "enabled" to isEnabled,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun PrinterConfig.toCreateMap(): Map<String, Any> = toUpdateMap() + mapOf(
        "tenantId" to sanitizeId(tenantId),
        "createdAt" to FieldValue.serverTimestamp()
    )

    // Store slim table line-item maps (no JSON strings stored in Firestore)
    private fun activeItemsJsonToMapList(json: String): List<Map<String, Any>> {
        if (json.isBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(json)
            buildList {
                for (i in 0 until arr.length().coerceAtMost(100)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val itemObj = obj.optJSONObject("item")
                    val modsArr = obj.optJSONArray("selectedModifiers")
                    val mods = buildList {
                        if (modsArr != null) {
                            for (j in 0 until modsArr.length()) {
                                add(modsArr.optString(j))
                            }
                        }
                    }
                    add(
                        mapOf(
                            "lineId" to obj.optString("lineId", ""),
                            "itemId" to (itemObj?.optString("id", "") ?: ""),
                            "quantity" to obj.optInt("quantity", 1),
                            "selectedUnit" to obj.optString("selectedUnit", UnitType.STRIP.name),
                            "selectedModifiers" to mods,
                            "discountValue" to obj.optDouble("discountValue", 0.0),
                            "discountType" to obj.optString("discountType", DiscountType.PERCENT.name)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    // === Safe Firestore Snapshot -> Domain Mappers ===

    private fun DocumentSnapshot.toTenantConfig(): TenantConfig? {
        val d = data ?: return null
        return TenantConfig(
            id = id,
            businessName = d["businessName"] as? String ?: return null,
            businessType = safeEnum(d["businessType"] as? String, IndustryMode.RESTAURANT),
            plan = safeEnum(d["plan"] as? String, TenantPlan.PILOT),
            status = safeEnum(d["status"] as? String, TenantStatus.ACTIVE),
            renewalDate = d["renewalDate"] as? String ?: "2027-03-31",
            ownerName = d["ownerName"] as? String ?: "",
            address = d["address"] as? String ?: "",
            phone = d["phone"] as? String ?: "",
            gstin = d["gstin"] as? String ?: "",
            fssaiNumber = d["fssaiNumber"] as? String ?: "",
            drugLicense = d["drugLicense"] as? String ?: "",
            upiId = d["upiId"] as? String ?: "ledgerpos@upi",
            defaultGstPercent = (d["defaultGstPercent"] as? Number)?.toDouble() ?: 5.0,
            taxInclusive = d["taxInclusive"] as? Boolean ?: false,
            thermalWidthMm = (d["thermalWidthMm"] as? Number)?.toInt() ?: 80,
            kotStations = (d["kotStations"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            featureKotPrinting = d["featureKotPrinting"] as? Boolean ?: true,
            featureSplitPayments = d["featureSplitPayments"] as? Boolean ?: true,
            featureStaffAccess = d["featureStaffAccess"] as? Boolean ?: true,
            featureWhatsappBills = d["featureWhatsappBills"] as? Boolean ?: true,
            featureOfflineSync = d["featureOfflineSync"] as? Boolean ?: true,
            hasCompletedOfflineSyncTest = d["hasCompletedOfflineSyncTest"] as? Boolean ?: false,
            createdAtMs = (d["createdAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    private fun DocumentSnapshot.toStaffMember(): StaffMember? {
        val d = data ?: return null
        return StaffMember(
            id = id,
            tenantId = d["tenantId"] as? String ?: return null,
            businessType = safeEnum(d["businessType"] as? String, IndustryMode.RESTAURANT),
            businessName = d["businessName"] as? String ?: "",
            name = d["name"] as? String ?: return null,
            emailOrPhone = d["emailOrPhone"] as? String ?: "",
            pin = d["pin"] as? String ?: "",
            roleLabel = d["roleLabel"] as? String ?: "staff",
            isActive = d["active"] as? Boolean ?: true,
            createBill = d["createBill"] as? Boolean ?: true,
            sendKot = d["sendKot"] as? Boolean ?: false,
            applyDiscount = d["applyDiscount"] as? Boolean ?: false,
            voidBill = d["voidBill"] as? Boolean ?: false,
            manageCatalog = d["manageCatalog"] as? Boolean ?: false,
            viewReports = d["viewReports"] as? Boolean ?: false,
            manageStaff = d["manageStaff"] as? Boolean ?: false
        )
    }

    private fun DocumentSnapshot.toCatalogItem(): CatalogItem? {
        val d = data ?: return null
        return CatalogItem(
            id = id,
            tenantId = d["tenantId"] as? String ?: return null,
            mode = safeEnum(d["mode"] as? String, IndustryMode.RESTAURANT),
            sku = d["sku"] as? String ?: "",
            name = d["name"] as? String ?: return null,
            category = d["category"] as? String ?: "General",
            price = (d["price"] as? Number)?.toDouble() ?: 0.0,
            gstPercent = (d["gstPercent"] as? Number)?.toDouble() ?: 5.0,
            stockUnits = (d["stockUnits"] as? Number)?.toDouble() ?: 0.0,
            isAvailable = d["available"] as? Boolean ?: true,
            isVeg = d["veg"] as? Boolean ?: true,
            modifiers = (d["modifiers"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            kotStation = d["kotStation"] as? String ?: "",
            genericSalt = d["genericSalt"] as? String ?: "",
            hsnCode = d["hsnCode"] as? String ?: "",
            purchasePrice = (d["purchasePrice"] as? Number)?.toDouble() ?: 0.0,
            manufacturer = d["manufacturer"] as? String ?: "",
            batchNumber = d["batchNumber"] as? String ?: "",
            expiryDate = d["expiryDate"] as? String ?: "",
            tabletsPerStrip = (d["tabletsPerStrip"] as? Number)?.toInt() ?: 10,
            isScheduleH = d["scheduleH"] as? Boolean ?: false
        )
    }

    private fun DocumentSnapshot.toDiningTable(): DiningTable? {
        val d = data ?: return null
        return DiningTable(
            id = id,
            tenantId = d["tenantId"] as? String ?: return null,
            label = d["label"] as? String ?: id,
            seats = (d["seats"] as? Number)?.toInt() ?: 4,
            status = safeEnum(d["status"] as? String, TableStatus.AVAILABLE),
            kotCount = (d["kotCount"] as? Number)?.toInt() ?: 0,
            activeItemsJson = "[]",
            activeTotal = (d["activeTotal"] as? Number)?.toDouble() ?: 0.0
        )
    }

    private fun DocumentSnapshot.toInvoiceRecord(): InvoiceRecord? {
        val d = data ?: return null
        val rawItems = d["items"] as? List<*> ?: emptyList<Any>()
        val items = rawItems.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            SerializedLineItem(
                name = m["name"] as? String ?: "",
                sku = m["sku"] as? String ?: "",
                qty = (m["qty"] as? Number)?.toInt() ?: 1,
                unitLabel = m["unitLabel"] as? String ?: "",
                unitPrice = (m["unitPrice"] as? Number)?.toDouble() ?: 0.0,
                discountAmount = (m["discountAmount"] as? Number)?.toDouble() ?: 0.0,
                gstPercent = (m["gstPercent"] as? Number)?.toDouble() ?: 0.0,
                lineTotal = (m["lineTotal"] as? Number)?.toDouble() ?: 0.0,
                modifiers = (m["modifiers"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                batchNumber = m["batchNumber"] as? String ?: "",
                expiryDate = m["expiryDate"] as? String ?: "",
                isScheduleH = m["isScheduleH"] as? Boolean ?: false
            )
        }
        val rawSplits = d["paymentSplits"] as? List<*> ?: emptyList<Any>()
        val splits = rawSplits.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            PaymentSplit(
                method = safeEnum(m["method"] as? String, PaymentMethod.CASH),
                amount = (m["amount"] as? Number)?.toDouble() ?: 0.0
            )
        }
        return InvoiceRecord(
            invoiceNumber = d["invoiceNumber"] as? String ?: id,
            tenantId = d["tenantId"] as? String ?: return null,
            mode = safeEnum(d["mode"] as? String, IndustryMode.RESTAURANT),
            timestampMs = (d["timestampMs"] as? Number)?.toLong() ?: 0L,
            orderMeta = d["orderMeta"] as? String ?: "",
            customerOrRef = d["customerOrRef"] as? String ?: "",
            items = items,
            subtotal = (d["subtotal"] as? Number)?.toDouble() ?: 0.0,
            totalDiscount = (d["totalDiscount"] as? Number)?.toDouble() ?: 0.0,
            cgstAmount = (d["cgstAmount"] as? Number)?.toDouble() ?: 0.0,
            sgstAmount = (d["sgstAmount"] as? Number)?.toDouble() ?: 0.0,
            roundOff = (d["roundOff"] as? Number)?.toDouble() ?: 0.0,
            grandTotal = (d["grandTotal"] as? Number)?.toDouble() ?: 0.0,
            paymentMethod = safeEnum(d["paymentMethod"] as? String, PaymentMethod.CASH),
            paymentSplits = splits,
            syncStatus = safeEnum(d["syncStatus"] as? String, SyncStatus.SYNCED),
            isPrinted = d["printed"] as? Boolean ?: false,
            isVoided = d["voided"] as? Boolean ?: false
        )
    }

    private fun DocumentSnapshot.toPrinterConfig(): PrinterConfig? {
        val d = data ?: return null
        return PrinterConfig(
            id = id,
            tenantId = d["tenantId"] as? String ?: return null,
            name = d["name"] as? String ?: return null,
            role = safeEnum(d["role"] as? String, PrinterRole.BILL),
            connectionType = safeEnum(d["connectionType"] as? String, PrinterConnectionType.SYSTEM_PRINT),
            ipAddress = d["ipAddress"] as? String ?: "192.168.1.100",
            port = (d["port"] as? Number)?.toInt() ?: 9100,
            bluetoothName = d["bluetoothName"] as? String ?: "",
            bluetoothMac = d["bluetoothMac"] as? String ?: "",
            paperWidthMm = (d["paperWidthMm"] as? Number)?.toInt() ?: 80,
            autoPrint = d["autoPrint"] as? Boolean ?: true,
            isEnabled = d["enabled"] as? Boolean ?: true
        )
    }

    private inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == raw } ?: default
}
