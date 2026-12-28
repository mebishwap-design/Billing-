package com.example.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object SeedData {
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val lineItemsAdapter = moshi.adapter<List<SerializedLineItem>>(
        Types.newParameterizedType(List::class.java, SerializedLineItem::class.java)
    )
    private val splitsAdapter = moshi.adapter<List<PaymentSplit>>(
        Types.newParameterizedType(List::class.java, PaymentSplit::class.java)
    )

    private fun monthOffset(monthsFromNow: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, monthsFromNow)
        return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    }

    const val TENANT_SPICE_HUB = "tenant_spice_hub"
    const val TENANT_APOLLO_MEDS = "tenant_apollo_meds"
    const val SUPER_ADMIN_USER_ID = "super_admin"
    const val SUPER_ADMIN_PIN = "admin999"

    fun initialTenants(): List<TenantConfig> = listOf(
        TenantConfig(
            id = TENANT_SPICE_HUB,
            businessName = "Spice Hub",
            businessType = IndustryMode.RESTAURANT,
            plan = TenantPlan.PRO,
            status = TenantStatus.ACTIVE,
            renewalDate = "2027-06-30",
            ownerName = "Vikram Sharma",
            address = "14 MG Road, Indiranagar, Bengaluru",
            phone = "+91 98450 22190",
            gstin = "27AABCS1429B1Z5",
            fssaiNumber = "11223344001122",
            upiId = "spicehub@upi",
            defaultGstPercent = 5.0,
            taxInclusive = false,
            thermalWidthMm = 80,
            kotStations = listOf("Main Kitchen", "Tandoor", "Bar / Drinks"),
            featureKotPrinting = true,
            featureSplitPayments = true,
            featureStaffAccess = true,
            featureWhatsappBills = true,
            featureOfflineSync = true,
            hasCompletedOfflineSyncTest = true
        ),
        TenantConfig(
            id = TENANT_APOLLO_MEDS,
            businessName = "Apollo Care Meds",
            businessType = IndustryMode.PHARMACY,
            plan = TenantPlan.PRO,
            status = TenantStatus.ACTIVE,
            renewalDate = "2027-05-15",
            ownerName = "Dr. Meera Iyer",
            address = "Shop 4, Harmony Plaza, Pune",
            phone = "+91 98220 44512",
            gstin = "27AAECM9871D1Z2",
            drugLicense = "DL-MH-PZ2-419082",
            upiId = "apollocare@upi",
            defaultGstPercent = 12.0,
            taxInclusive = true,
            thermalWidthMm = 80,
            featureKotPrinting = false,
            featureSplitPayments = true,
            featureStaffAccess = true,
            featureWhatsappBills = true,
            featureOfflineSync = true,
            hasCompletedOfflineSyncTest = false
        )
    )

    fun initialStaff(): List<StaffMember> = listOf(
        // === SPICE HUB (Restaurant Tenant) ===
        StaffMember(
            id = "staff_rest_owner",
            tenantId = TENANT_SPICE_HUB,
            businessType = IndustryMode.RESTAURANT,
            businessName = "Spice Hub",
            name = "Vikram Sharma",
            emailOrPhone = "spice_owner",
            pin = "1234",
            roleLabel = "owner",
            isActive = true,
            createBill = true,
            sendKot = true,
            applyDiscount = true,
            voidBill = true,
            manageCatalog = true,
            viewReports = true,
            manageStaff = true
        ),
        StaffMember(
            id = "staff_rest_waiter",
            tenantId = TENANT_SPICE_HUB,
            businessType = IndustryMode.RESTAURANT,
            businessName = "Spice Hub",
            name = "Rohan Das",
            emailOrPhone = "spice_waiter",
            pin = "1111",
            roleLabel = "waiter",
            isActive = true,
            createBill = true,
            sendKot = true,
            applyDiscount = false,
            voidBill = false,
            manageCatalog = false,
            viewReports = false,
            manageStaff = false
        ),

        // === APOLLO CARE MEDS (Pharmacy Tenant) ===
        StaffMember(
            id = "staff_pharm_owner",
            tenantId = TENANT_APOLLO_MEDS,
            businessType = IndustryMode.PHARMACY,
            businessName = "Apollo Care Meds",
            name = "Dr. Meera Iyer",
            emailOrPhone = "apollo_owner",
            pin = "5678",
            roleLabel = "owner",
            isActive = true,
            createBill = true,
            sendKot = false,
            applyDiscount = true,
            voidBill = true,
            manageCatalog = true,
            viewReports = true,
            manageStaff = true
        ),
        StaffMember(
            id = "staff_pharm_cashier",
            tenantId = TENANT_APOLLO_MEDS,
            businessType = IndustryMode.PHARMACY,
            businessName = "Apollo Care Meds",
            name = "Karan Patel",
            emailOrPhone = "apollo_cashier",
            pin = "2222",
            roleLabel = "cashier",
            isActive = true,
            createBill = true,
            sendKot = false,
            applyDiscount = true,
            voidBill = false,
            manageCatalog = false,
            viewReports = false,
            manageStaff = false
        )
    )

    fun initialCatalog(): List<CatalogItem> = listOf(
        // === RESTAURANT ITEMS (10 Indian dishes) ===
        CatalogItem(
            id = "rest_01",
            tenantId = TENANT_SPICE_HUB,
            mode = IndustryMode.RESTAURANT,
            sku = "R101",
            name = "Paneer Butter Masala",
            category = "Main Course",
            price = 290.0,
            gstPercent = 5.0,
            stockUnits = 42.0,
            isAvailable = true,
            isVeg = true,
            kotStation = "Main Kitchen",
            modifiers = listOf("Less Spicy", "Medium", "Extra Butter", "No Onion", "No Garlic", "Jain Prep")
        ),
        CatalogItem(
            id = "rest_02",
            tenantId = TENANT_SPICE_HUB,
            mode = IndustryMode.RESTAURANT,
            sku = "R102",
            name = "Butter Naan",
            category = "Breads",
            price = 65.0,
            gstPercent = 5.0,
            stockUnits = 120.0,
            isAvailable = true,
            isVeg = true,
            kotStation = "Tandoor",
            modifiers = listOf("Extra Butter", "Crispy", "Less Oil", "Cut into 4")
        ),
        CatalogItem(
            id = "rest_03",
            tenantId = TENANT_SPICE_HUB,
            mode = IndustryMode.RESTAURANT,
            sku = "R103",
            name = "Chicken Dum Biryani",
            category = "Main Course",
            price = 340.0,
            gstPercent = 5.0,
            stockUnits = 28.0,
            isAvailable = true,
            isVeg = false,
            kotStation = "Main Kitchen",
            modifiers = listOf("Less Spicy", "Extra Spicy", "Extra Raita", "Boneless", "No Onion")
        ),
        CatalogItem(
            id = "rest_04",
            tenantId = TENANT_SPICE_HUB,
            mode = IndustryMode.RESTAURANT,
            sku = "R104",
            name = "Mysore Masala Dosa",
            category = "Starters",
            price = 175.0,
            gstPercent = 5.0,
            stockUnits = 35.0,
            isAvailable = true,
            isVeg = true,
            kotStation = "Main Kitchen",
            modifiers = listOf("Extra Cheese", "Less Spicy", "Extra Ghee", "Crispy Roast", "No Onion")
        ),
        CatalogItem(
            id = "rest_05",
            tenantId = TENANT_SPICE_HUB,
            mode = IndustryMode.RESTAURANT,
            sku = "R105",
            name = "Dal Makhani",
            category = "Main Course",
            price = 250.0,
            gstPercent = 5.0,
            stockUnits = 38.0,
            isAvailable = true,
            isVeg = true,
            kotStation = "Main Kitchen",
            modifiers = listOf("Extra Cream", "Less Spicy", "No Garlic", "Extra Butter")
        ),
        CatalogItem(
            id = "rest_06",
            tenantId = TENANT_SPICE_HUB,
            mode = IndustryMode.RESTAURANT,
            sku = "R106",
            name = "Tandoori Paneer Tikka",
            category = "Starters",
            price = 270.0,
            gstPercent = 5.0,
            stockUnits = 22.0,
            isAvailable = true,
            isVeg = true,
            kotStation = "Tandoor",
            modifiers = listOf("Less Spicy", "Extra Mint Chutney", "Well Charred", "No Onion")
        ),
        CatalogItem(
            id = "rest_07",
            tenantId = TENANT_SPICE_HUB,
            mode = IndustryMode.RESTAURANT,
            sku = "R107",
            name = "Garlic Butter Kulcha",
            category = "Breads",
            price = 85.0,
            gstPercent = 5.0,
            stockUnits = 85.0,
            isAvailable = true,
            isVeg = true,
            kotStation = "Tandoor",
            modifiers = listOf("Extra Cheese", "Extra Garlic", "Less Butter")
        ),
        CatalogItem(
            id = "rest_08",
            tenantId = TENANT_SPICE_HUB,
            mode = IndustryMode.RESTAURANT,
            sku = "R108",
            name = "Kadai Chicken",
            category = "Main Course",
            price = 325.0,
            gstPercent = 5.0,
            stockUnits = 19.0,
            isAvailable = true,
            isVeg = false,
            kotStation = "Main Kitchen",
            modifiers = listOf("Less Spicy", "Extra Spicy", "Boneless", "Thick Gravy")
        ),
        CatalogItem(
            id = "rest_09",
            tenantId = TENANT_SPICE_HUB,
            mode = IndustryMode.RESTAURANT,
            sku = "R109",
            name = "Mango Lassi",
            category = "Drinks",
            price = 110.0,
            gstPercent = 5.0,
            stockUnits = 45.0,
            isAvailable = true,
            isVeg = true,
            kotStation = "Bar / Drinks",
            modifiers = listOf("Less Sugar", "No Ice", "Extra Malai", "Dry Fruit Topping")
        ),
        CatalogItem(
            id = "rest_10",
            tenantId = TENANT_SPICE_HUB,
            mode = IndustryMode.RESTAURANT,
            sku = "R110",
            name = "Gulab Jamun (2 Pcs)",
            category = "Drinks",
            price = 95.0,
            gstPercent = 5.0,
            stockUnits = 7.0,
            isAvailable = true,
            isVeg = true,
            kotStation = "Main Kitchen",
            modifiers = listOf("Warm", "With Vanilla Scoop", "Less Syrup")
        ),

        // === PHARMACY ITEMS (10 Indian medicines) ===
        CatalogItem(
            id = "med_01",
            tenantId = TENANT_APOLLO_MEDS,
            mode = IndustryMode.PHARMACY,
            sku = "8901148106501",
            name = "Dolo 650 Tablet",
            category = "Fever & Pain",
            price = 34.0,
            purchasePrice = 24.5,
            hsnCode = "300490",
            gstPercent = 12.0,
            stockUnits = 260.0,
            genericSalt = "Paracetamol 650mg",
            manufacturer = "Micro Labs",
            batchNumber = "BCH-2409",
            expiryDate = monthOffset(14),
            tabletsPerStrip = 15,
            isScheduleH = false
        ),
        CatalogItem(
            id = "med_02",
            tenantId = TENANT_APOLLO_MEDS,
            mode = IndustryMode.PHARMACY,
            sku = "8901296016254",
            name = "Augmentin 625 Duo",
            category = "Antibiotics",
            price = 224.0,
            purchasePrice = 172.0,
            hsnCode = "300410",
            gstPercent = 12.0,
            stockUnits = 90.0,
            genericSalt = "Amoxycillin 500mg + Clavulanic Acid 125mg",
            manufacturer = "GSK Pharma",
            batchNumber = "AUG-8821",
            expiryDate = monthOffset(2),
            tabletsPerStrip = 10,
            isScheduleH = true
        ),
        CatalogItem(
            id = "med_03",
            tenantId = TENANT_APOLLO_MEDS,
            mode = IndustryMode.PHARMACY,
            sku = "8904012019083",
            name = "Pan-D Capsule PR",
            category = "Gastro Care",
            price = 199.0,
            purchasePrice = 145.0,
            hsnCode = "300490",
            gstPercent = 12.0,
            stockUnits = 150.0,
            genericSalt = "Pantoprazole 40mg + Domperidone 30mg",
            manufacturer = "Alkem Labs",
            batchNumber = "PND-5504",
            expiryDate = monthOffset(11),
            tabletsPerStrip = 15,
            isScheduleH = true
        ),
        CatalogItem(
            id = "med_04",
            tenantId = TENANT_APOLLO_MEDS,
            mode = IndustryMode.PHARMACY,
            sku = "8901117025009",
            name = "Azithromycin 500 (Azee)",
            category = "Antibiotics",
            price = 132.0,
            purchasePrice = 96.0,
            hsnCode = "300420",
            gstPercent = 12.0,
            stockUnits = 25.0,
            genericSalt = "Azithromycin 500mg",
            manufacturer = "Cipla Ltd",
            batchNumber = "AZE-1903",
            expiryDate = monthOffset(1),
            tabletsPerStrip = 5,
            isScheduleH = true
        ),
        CatalogItem(
            id = "med_05",
            tenantId = TENANT_APOLLO_MEDS,
            mode = IndustryMode.PHARMACY,
            sku = "8901571010102",
            name = "Montair LC Tablet",
            category = "Allergy & Cold",
            price = 215.0,
            purchasePrice = 160.0,
            hsnCode = "300490",
            gstPercent = 12.0,
            stockUnits = 110.0,
            genericSalt = "Montelukast 10mg + Levocetirizine 5mg",
            manufacturer = "Cipla Ltd",
            batchNumber = "MLC-7312",
            expiryDate = monthOffset(16),
            tabletsPerStrip = 10,
            isScheduleH = true
        ),
        CatalogItem(
            id = "med_06",
            tenantId = TENANT_APOLLO_MEDS,
            mode = IndustryMode.PHARMACY,
            sku = "8901082004207",
            name = "Shelcal 500 Tablet",
            category = "Vitamins & Calcium",
            price = 148.0,
            purchasePrice = 110.0,
            hsnCode = "300450",
            gstPercent = 12.0,
            stockUnits = 210.0,
            genericSalt = "Calcium 500mg + Vitamin D3 250 IU",
            manufacturer = "Torrent Pharma",
            batchNumber = "SHL-4410",
            expiryDate = monthOffset(9),
            tabletsPerStrip = 15,
            isScheduleH = false
        ),
        CatalogItem(
            id = "med_07",
            tenantId = TENANT_APOLLO_MEDS,
            mode = IndustryMode.PHARMACY,
            sku = "8901234008106",
            name = "Cetirizine 10 (Cetzine)",
            category = "Allergy & Cold",
            price = 22.0,
            purchasePrice = 14.0,
            hsnCode = "300490",
            gstPercent = 12.0,
            stockUnits = 180.0,
            genericSalt = "Cetirizine Hydrochloride 10mg",
            manufacturer = "Dr. Reddy's",
            batchNumber = "CTZ-3029",
            expiryDate = monthOffset(-1),
            tabletsPerStrip = 10,
            isScheduleH = false
        ),
        CatalogItem(
            id = "med_08",
            tenantId = TENANT_APOLLO_MEDS,
            mode = IndustryMode.PHARMACY,
            sku = "8906009812015",
            name = "Combiflam Tablet",
            category = "Fever & Pain",
            price = 46.0,
            purchasePrice = 34.0,
            hsnCode = "300490",
            gstPercent = 12.0,
            stockUnits = 160.0,
            genericSalt = "Ibuprofen 400mg + Paracetamol 325mg",
            manufacturer = "Sanofi India",
            batchNumber = "CBF-6102",
            expiryDate = monthOffset(18),
            tabletsPerStrip = 20,
            isScheduleH = false
        ),
        CatalogItem(
            id = "med_09",
            tenantId = TENANT_APOLLO_MEDS,
            mode = IndustryMode.PHARMACY,
            sku = "8904155904103",
            name = "Ecosprin 75 Tablet",
            category = "Cardiac Care",
            price = 18.0,
            purchasePrice = 11.5,
            hsnCode = "300490",
            gstPercent = 12.0,
            stockUnits = 42.0,
            genericSalt = "Aspirin 75mg Gastro-Resistant",
            manufacturer = "USV Pvt Ltd",
            batchNumber = "ECO-9914",
            expiryDate = monthOffset(20),
            tabletsPerStrip = 14,
            isScheduleH = false
        ),
        CatalogItem(
            id = "med_10",
            tenantId = TENANT_APOLLO_MEDS,
            mode = IndustryMode.PHARMACY,
            sku = "8901792006001",
            name = "Metformin SR 500 (Glycomet)",
            category = "Diabetes Care",
            price = 42.0,
            purchasePrice = 29.0,
            hsnCode = "300490",
            gstPercent = 5.0,
            stockUnits = 130.0,
            genericSalt = "Metformin Hydrochloride 500mg",
            manufacturer = "USV Pvt Ltd",
            batchNumber = "GLY-2845",
            expiryDate = monthOffset(12),
            tabletsPerStrip = 10,
            isScheduleH = true
        )
    )

    fun simulatedCsvMedicines(tenantId: String = TENANT_APOLLO_MEDS): List<CatalogItem> = listOf(
        CatalogItem(
            id = "med_csv_1",
            tenantId = tenantId,
            mode = IndustryMode.PHARMACY,
            sku = "8901148999001",
            name = "Crocin Advance 500",
            category = "Fever & Pain",
            price = 28.0,
            purchasePrice = 19.0,
            hsnCode = "300490",
            gstPercent = 12.0,
            stockUnits = 300.0,
            genericSalt = "Paracetamol Optizorb 500mg",
            manufacturer = "Haleon",
            batchNumber = "CRC-2601",
            expiryDate = monthOffset(18),
            tabletsPerStrip = 15,
            isScheduleH = false
        ),
        CatalogItem(
            id = "med_csv_2",
            tenantId = tenantId,
            mode = IndustryMode.PHARMACY,
            sku = "8901148999002",
            name = "ORS Electral Sachet",
            category = "Hydration",
            price = 22.0,
            purchasePrice = 15.0,
            hsnCode = "300490",
            gstPercent = 12.0,
            stockUnits = 50.0,
            genericSalt = "Oral Rehydration Salts IP",
            manufacturer = "FDC Ltd",
            batchNumber = "ELC-2604",
            expiryDate = monthOffset(22),
            tabletsPerStrip = 1,
            isScheduleH = false
        ),
        CatalogItem(
            id = "med_csv_3",
            tenantId = tenantId,
            mode = IndustryMode.PHARMACY,
            sku = "8901148999003",
            name = "Telma 40 Tablet",
            category = "Cardiac Care",
            price = 235.0,
            purchasePrice = 180.0,
            hsnCode = "300490",
            gstPercent = 12.0,
            stockUnits = 150.0,
            genericSalt = "Telmisartan 40mg",
            manufacturer = "Glenmark",
            batchNumber = "TLM-7712",
            expiryDate = monthOffset(15),
            tabletsPerStrip = 15,
            isScheduleH = true
        )
    )

    fun simulatedCsvRestaurantDishes(stations: List<String>, defaultGst: Double = 5.0): List<OnboardingDishDraft> {
        val main = stations.firstOrNull() ?: "Main Kitchen"
        val tandoor = stations.find { it.contains("tandoor", ignoreCase = true) } ?: main
        val bar = stations.find { it.contains("bar", ignoreCase = true) || it.contains("drink", ignoreCase = true) } ?: main
        return listOf(
            OnboardingDishDraft("csv_d1", "Paneer Tikka Masala", "Main Course", 280.0, defaultGst, true, listOf("Less Spicy", "No Onion"), main),
            OnboardingDishDraft("csv_d2", "Garlic Butter Naan", "Breads", 70.0, defaultGst, true, listOf("Extra Butter", "Crispy"), tandoor),
            OnboardingDishDraft("csv_d3", "Veg Hakka Noodles", "Starters", 210.0, defaultGst, true, listOf("Extra Spicy", "No Garlic"), main),
            OnboardingDishDraft("csv_d4", "Chicken Tandoori (Half)", "Starters", 320.0, defaultGst, false, listOf("Well Done", "Extra Mint Chutney"), tandoor),
            OnboardingDishDraft("csv_d5", "Fresh Lime Soda", "Drinks", 90.0, defaultGst, true, listOf("Sweet", "Salted", "No Ice"), bar),
            OnboardingDishDraft("csv_d6", "Cold Coffee", "Drinks", 140.0, defaultGst, true, listOf("Less Sugar", "Extra Cream"), bar)
        )
    }

    fun initialTables(): List<DiningTable> = listOf(
        DiningTable(id = "T1", tenantId = TENANT_SPICE_HUB, label = "T1", seats = 2, status = TableStatus.AVAILABLE),
        DiningTable(id = "T2", tenantId = TENANT_SPICE_HUB, label = "T2", seats = 4, status = TableStatus.OCCUPIED, kotCount = 2, activeTotal = 695.0),
        DiningTable(id = "T3", tenantId = TENANT_SPICE_HUB, label = "T3", seats = 4, status = TableStatus.BILL_PRINTED, kotCount = 1, activeTotal = 465.0),
        DiningTable(id = "T4", tenantId = TENANT_SPICE_HUB, label = "T4", seats = 6, status = TableStatus.AVAILABLE),
        DiningTable(id = "T5", tenantId = TENANT_SPICE_HUB, label = "T5", seats = 2, status = TableStatus.OCCUPIED, kotCount = 1, activeTotal = 340.0),
        DiningTable(id = "T6", tenantId = TENANT_SPICE_HUB, label = "T6", seats = 4, status = TableStatus.AVAILABLE),
        DiningTable(id = "T7", tenantId = TENANT_SPICE_HUB, label = "T7", seats = 6, status = TableStatus.AVAILABLE),
        DiningTable(id = "T8", tenantId = TENANT_SPICE_HUB, label = "T8", seats = 8, status = TableStatus.AVAILABLE)
    )

    fun initialInvoices(): List<InvoiceEntity> {
        val now = System.currentTimeMillis()
        val rItems = listOf(
            SerializedLineItem(
                name = "Paneer Butter Masala",
                sku = "R101",
                qty = 1,
                unitLabel = "Plate",
                unitPrice = 290.0,
                discountAmount = 0.0,
                gstPercent = 5.0,
                lineTotal = 290.0,
                modifiers = listOf("Less Spicy", "Extra Butter")
            ),
            SerializedLineItem(
                name = "Butter Naan",
                sku = "R102",
                qty = 3,
                unitLabel = "Pc",
                unitPrice = 65.0,
                discountAmount = 0.0,
                gstPercent = 5.0,
                lineTotal = 195.0
            )
        )
        val pItems = listOf(
            SerializedLineItem(
                name = "Dolo 650 Tablet",
                sku = "8901148106501",
                qty = 2,
                unitLabel = "Strip",
                unitPrice = 34.0,
                discountAmount = 0.0,
                gstPercent = 12.0,
                lineTotal = 68.0,
                batchNumber = "BCH-2409",
                expiryDate = monthOffset(14)
            ),
            SerializedLineItem(
                name = "Pan-D Capsule PR",
                sku = "8904012019083",
                qty = 1,
                unitLabel = "Strip",
                unitPrice = 199.0,
                discountAmount = 10.0,
                gstPercent = 12.0,
                lineTotal = 189.0,
                batchNumber = "PND-5504",
                expiryDate = monthOffset(11),
                isScheduleH = true
            )
        )

        return listOf(
            InvoiceEntity(
                invoiceNumber = "RST-2612-001",
                tenantId = TENANT_SPICE_HUB,
                mode = IndustryMode.RESTAURANT.name,
                timestampMs = now - 5400_000L,
                orderMeta = "Dine-In · T4 (KOT #2)",
                customerOrRef = "Walk-in Guest",
                itemsJson = lineItemsAdapter.toJson(rItems),
                subtotal = 485.0,
                totalDiscount = 0.0,
                cgstAmount = 12.13,
                sgstAmount = 12.13,
                roundOff = -0.26,
                grandTotal = 509.0,
                paymentMethod = PaymentMethod.UPI.name,
                paymentSplitsJson = splitsAdapter.toJson(listOf(PaymentSplit(PaymentMethod.UPI, 509.0))),
                syncStatus = SyncStatus.SYNCED.name,
                isPrinted = true,
                isVoided = false
            ),
            InvoiceEntity(
                invoiceNumber = "RX-2612-002",
                tenantId = TENANT_APOLLO_MEDS,
                mode = IndustryMode.PHARMACY.name,
                timestampMs = now - 2700_000L,
                orderMeta = "Rx · Dr. Kulkarni / Priya Nair",
                customerOrRef = "Dr. Kulkarni / Priya Nair",
                itemsJson = lineItemsAdapter.toJson(pItems),
                subtotal = 267.0,
                totalDiscount = 10.0,
                cgstAmount = 15.42,
                sgstAmount = 15.42,
                roundOff = 0.16,
                grandTotal = 288.0,
                paymentMethod = PaymentMethod.SPLIT.name,
                paymentSplitsJson = splitsAdapter.toJson(
                    listOf(
                        PaymentSplit(PaymentMethod.CASH, 100.0),
                        PaymentSplit(PaymentMethod.UPI, 188.0)
                    )
                ),
                syncStatus = SyncStatus.PENDING.name,
                isPrinted = false,
                isVoided = false
            )
        )
    }

    fun initialSettings(): SettingsEntity = SettingsEntity(
        id = 1,
        restaurantName = "Spice Hub",
        restaurantGstin = "27AABCS1429B1Z5",
        restaurantAddress = "14 MG Road, Indiranagar, Bengaluru",
        restaurantPhone = "+91 98450 22190",
        pharmacyName = "Apollo Care Meds",
        pharmacyGstin = "27AAECM9871D1Z2",
        pharmacyAddress = "Shop 4, Harmony Plaza, Pune",
        pharmacyPhone = "+91 98220 44512",
        pharmacyDrugLicense = "DL-MH-PZ2-419082",
        upiId = "ledgerpos@upi",
        defaultRestaurantGst = 5.0,
        defaultPharmacyGst = 12.0,
        thermalWidthMm = 80,
        isOnline = true
    )

    fun initialPrinters(): List<PrinterConfig> = listOf(
        PrinterConfig(
            id = "prt_bill_spice",
            tenantId = TENANT_SPICE_HUB,
            name = "Counter Bill Printer",
            role = PrinterRole.BILL,
            connectionType = PrinterConnectionType.SYSTEM_PRINT,
            paperWidthMm = 80,
            autoPrint = false,
            isEnabled = true
        ),
        PrinterConfig(
            id = "prt_kot_spice",
            tenantId = TENANT_SPICE_HUB,
            name = "Kitchen KOT Printer",
            role = PrinterRole.KOT,
            connectionType = PrinterConnectionType.NETWORK_TCP,
            ipAddress = "192.168.1.100",
            port = 9100,
            paperWidthMm = 80,
            autoPrint = true,
            isEnabled = true
        ),
        PrinterConfig(
            id = "prt_bill_apollo",
            tenantId = TENANT_APOLLO_MEDS,
            name = "Pharmacy Receipt Printer",
            role = PrinterRole.BILL,
            connectionType = PrinterConnectionType.SYSTEM_PRINT,
            paperWidthMm = 80,
            autoPrint = false,
            isEnabled = true
        )
    )
}
