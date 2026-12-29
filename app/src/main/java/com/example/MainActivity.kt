package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CloudSyncRepository
import com.example.data.IndustryMode
import com.example.data.PosDatabase
import com.example.data.PosRepository
import com.example.data.UnitType
import com.example.ui.PosTab
import com.example.ui.PosUiState
import com.example.ui.PosViewModel
import com.example.ui.components.AddEditItemDialog
import com.example.ui.components.AddEditPrinterDialog
import com.example.ui.components.BulkCatalogUploadDialog
import com.example.ui.components.KotPreviewDialog
import com.example.ui.components.ModifierPickerDialog
import com.example.ui.components.PaymentModal
import com.example.ui.components.PharmacyOnboardingWizard
import com.example.ui.components.RestaurantOnboardingWizard
import com.example.ui.components.ThermalReceiptDialog
import com.example.ui.components.TopHeaderBar
import com.example.ui.screens.AddEditStaffDialog
import com.example.ui.screens.BillingPosScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.InvoicesScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StaffScreen
import com.example.ui.screens.SuperAdminScreen
import com.example.ui.screens.signOutFromGoogle
import com.example.ui.theme.Amber
import com.example.ui.theme.LedgerPosTheme
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate500
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val hasFirebase = remember { FirebaseApp.getApps(this@MainActivity).isNotEmpty() }
            if (!hasFirebase) {
                LedgerPosTheme(mode = IndustryMode.RESTAURANT) {
                    AuthenticatedLedgerPos(
                        currentUserId = "local_device",
                        operatorEmail = "offline@local.pos",
                        operatorName = "Local POS",
                        useCloud = false
                    )
                }
            } else {
                val auth = remember { Firebase.auth }
                val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
                val user = currentUser

                if (user == null) {
                    LedgerPosTheme(mode = IndustryMode.RESTAURANT) {
                        GoogleAuthScreen(
                            onAuthSuccess = { /* AuthStateListener automatically switches root composition */ }
                        )
                    }
                } else {
                    // Key composition and ViewModel by uid so signing out/switching accounts resets cleanly
                    key(user.uid) {
                        AuthenticatedLedgerPos(
                            currentUserId = user.uid,
                            operatorEmail = user.email.orEmpty(),
                            operatorName = user.displayName.orEmpty().ifBlank { "Operator" },
                            useCloud = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedLedgerPos(
    currentUserId: String,
    operatorEmail: String,
    operatorName: String,
    useCloud: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: PosViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val localDb = PosDatabase.getInstance(app)
                val localRepo = PosRepository(localDb.posDao())
                val cloudRepo = if (useCloud) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    CloudSyncRepository(FirebaseFirestore.getInstance(databaseId), currentUserId)
                } else {
                    null
                }
                PosViewModel(
                    repository = localRepo,
                    cloudRepository = cloudRepo,
                    currentUserId = currentUserId,
                    operatorEmail = operatorEmail,
                    operatorName = operatorName
                )
            }
        }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val onGoogleSignOut: () -> Unit = {
        viewModel.logout()
        if (useCloud) {
            signOutFromGoogle(credentialManager, scope)
        }
    }

    LedgerPosTheme(mode = state.tenantType) {
        val activeUser = state.currentUser
        when {
            state.isSuperAdminLoggedIn -> {
                SuperAdminScreen(
                    tenants = state.tenants,
                    staffMembers = state.staffMembers,
                    operatorEmail = state.operatorEmail,
                    isCloudConnected = state.isCloudConnected,
                    toastMessage = state.toastMessage,
                    onClearToast = viewModel::clearToast,
                    onOpenRestaurantOnboarding = { viewModel.openOnboardingWizard(IndustryMode.RESTAURANT) },
                    onOpenPharmacyOnboarding = { viewModel.openOnboardingWizard(IndustryMode.PHARMACY) },
                    onOpenBulkUpload = viewModel::openBulkUploadModal,
                    onToggleStatus = viewModel::toggleTenantStatus,
                    onUpdateTenant = viewModel::updateTenantConfig,
                    onLogout = viewModel::logout
                )
                when (state.onboardingMode) {
                    IndustryMode.RESTAURANT -> {
                        RestaurantOnboardingWizard(
                            onDismiss = viewModel::dismissOnboardingWizard,
                            onFinish = viewModel::finishRestaurantOnboarding
                        )
                    }
                    IndustryMode.PHARMACY -> {
                        PharmacyOnboardingWizard(
                            onDismiss = viewModel::dismissOnboardingWizard,
                            onFinish = viewModel::finishPharmacyOnboarding
                        )
                    }
                    null -> Unit
                }
                state.bulkUploadTargetTenant?.let { targetTenant ->
                    val existingCount = state.catalog.count {
                        it.tenantId == targetTenant.id && it.mode == targetTenant.businessType
                    }
                    BulkCatalogUploadDialog(
                        tenant = targetTenant,
                        existingItemCount = existingCount,
                        onDismiss = viewModel::dismissBulkUploadModal,
                        onConfirmImport = { items, mode ->
                            viewModel.importBulkCatalogToTenant(targetTenant, items, mode)
                        },
                        onNotify = viewModel::showToast
                    )
                }
            }
            activeUser == null -> {
                LoginScreen(
                    staffMembers = state.staffMembers,
                    tenants = state.tenants,
                    loginError = state.loginError,
                    operatorEmail = state.operatorEmail,
                    isCloudConnected = state.isCloudConnected,
                    cloudSyncError = state.cloudSyncError,
                    onGoogleSignOut = onGoogleSignOut,
                    onCredentialLogin = viewModel::loginWithCredentials,
                    onClearError = viewModel::clearLoginError
                )
            }
            else -> {
                LedgerPosApp(
                    state = state,
                    viewModel = viewModel,
                    onGoogleSignOut = onGoogleSignOut
                )
            }
        }
    }
}

@Composable
private fun LedgerPosApp(
    state: PosUiState,
    viewModel: PosViewModel,
    onGoogleSignOut: () -> Unit
) {
    val activeUser = state.currentUser ?: return
    val tabs = state.visibleTabs
    val snackbarHostState = remember { SnackbarHostState() }
    val appContext = LocalContext.current.applicationContext

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    BackHandler(enabled = state.activeTab != tabs.firstOrNull()) {
        tabs.firstOrNull()?.let(viewModel::selectTab)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 760.dp

        Scaffold(
            containerColor = Slate100,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopHeaderBar(
                    user = activeUser,
                    storeName = state.tenantBusinessName,
                    isOnline = state.isOnline,
                    isSyncing = state.isSyncing,
                    pendingSyncCount = state.pendingSyncCount,
                    onToggleOnline = viewModel::toggleOnline,
                    onTapSyncBanner = {
                        if (state.isOnline) viewModel.syncPendingNow()
                        else viewModel.selectTab(PosTab.INVOICES)
                    },
                    onLogout = viewModel::logout,
                    showOfflineToggle = state.featureOfflineSync
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        HorizontalDivider(color = Slate200)
                        NavigationBar(
                            containerColor = PureWhite,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            tabs.forEach { tab ->
                                val selected = state.activeTab == tab
                                val (icon, label) = navMeta(tab, state.tenantType, selected)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                    icon = {
                                        if (tab == PosTab.INVOICES && state.pendingSyncCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(containerColor = Amber) {
                                                        Text(
                                                            text = state.pendingSyncCount.toString(),
                                                            color = PureWhite,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            ) {
                                                Icon(icon, contentDescription = label)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = label)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            fontSize = 10.sp
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = Slate500,
                                        unselectedTextColor = Slate500
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = PureWhite,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        tabs.forEach { tab ->
                            val selected = state.activeTab == tab
                            val (icon, label) = navMeta(tab, state.tenantType, selected)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                                icon = {
                                    if (tab == PosTab.INVOICES && state.pendingSyncCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = Amber) {
                                                    Text(
                                                        text = state.pendingSyncCount.toString(),
                                                        color = PureWhite,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(icon, contentDescription = label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = label)
                                    }
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = Slate500,
                                    unselectedTextColor = Slate500
                                )
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        NavigationRailItem(
                            selected = false,
                            onClick = viewModel::logout,
                            modifier = Modifier.testTag("rail_logout"),
                            icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Switch Account") },
                            label = { Text("Switch", maxLines = 1) }
                        )
                    }
                    VerticalDivider(color = Slate200)
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (state.activeTab) {
                        PosTab.BILLING -> BillingPosScreen(
                            state = state,
                            onSearchChange = viewModel::updateSearchQuery,
                            onCategoryChange = viewModel::selectCategory,
                            onOrderTypeChange = viewModel::selectOrderType,
                            onTableSelect = viewModel::selectTable,
                            onTableMarkAvailable = viewModel::markTableAvailable,
                            onCatalogItemClick = viewModel::onCatalogItemClicked,
                            onQuickAddLoose = { item ->
                                viewModel.addItemToCart(item, emptyList(), UnitType.LOOSE)
                            },
                            onUpdateQuantity = viewModel::updateLineQuantity,
                            onToggleUnit = viewModel::toggleLineUnit,
                            onUpdateLineDiscount = viewModel::updateLineDiscount,
                            onUpdateBillDiscount = viewModel::updateBillDiscount,
                            onUpdateBillDiscountReason = viewModel::updateBillDiscountReason,
                            onDoctorPatientChange = viewModel::updateDoctorPatientRef,
                            onClearCart = viewModel::clearCart,
                            onSendKot = { viewModel.sendKot(appContext) },
                            onVoidKot = viewModel::voidActiveKot,
                            onGenerateBill = viewModel::openPaymentModal,
                            onSetMobileCartVisible = viewModel::setMobileCartVisible
                        )

                        PosTab.INVOICES -> InvoicesScreen(
                            state = state,
                            onSyncNow = viewModel::syncPendingNow,
                            onOpenReceipt = viewModel::openReceiptPreview,
                            onVoidInvoice = viewModel::voidInvoice,
                            onDeleteInvoice = viewModel::deleteInvoice
                        )

                        PosTab.REPORTS -> ReportsScreen(
                            state = state,
                            onOpenInvoice = viewModel::openReceiptPreview,
                            onAddCashEntry = viewModel::addCashDrawerEntry,
                            onAddSupplierDue = viewModel::addSupplierDue,
                            onRecordSupplierPayment = viewModel::recordSupplierPayment,
                            onNotify = viewModel::showToast
                        )

                        PosTab.INVENTORY -> CatalogScreen(
                            state = state,
                            onAdjustStock = viewModel::adjustStock,
                            onToggleAvailability = viewModel::toggleItemAvailability,
                            onImportCsv = viewModel::importCsvMedicines,
                            onAddItem = viewModel::openAddItemDialog,
                            onEditItem = viewModel::openEditItemDialog
                        )

                        PosTab.STAFF -> StaffScreen(
                            state = state,
                            onAddStaff = viewModel::openAddStaffDialog,
                            onEditStaff = viewModel::openEditStaffDialog
                        )

                        PosTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onSaveProfile = { profile, fssai, taxInc ->
                                viewModel.updateStoreProfile(profile, fssai, taxInc)
                            },
                            onAddPrinter = viewModel::openAddPrinterDialog,
                            onEditPrinter = viewModel::openEditPrinterDialog,
                            onTestPrinter = { printer -> viewModel.testPrint(appContext, printer) },
                            onLogout = viewModel::logout,
                            onGoogleSignOut = onGoogleSignOut,
                            onResetDemoData = viewModel::resetDemoData
                        )
                    }
                }
            }
        }
    }

    // Restaurant quick-modifier dialog
    state.modifierItem?.let { item ->
        ModifierPickerDialog(
            item = item,
            onDismiss = viewModel::dismissModifierDialog,
            onConfirm = { mods ->
                viewModel.addItemToCart(item, mods, UnitType.STRIP)
            }
        )
    }

    // Payment Modal
    if (state.showPaymentModal) {
        PaymentModal(
            grandTotal = state.billingSummary.grandTotal,
            upiId = state.effectiveStoreProfile.upiId,
            isOnline = state.isOnline,
            allowSplitPayment = state.featureSplitPayments,
            onDismiss = viewModel::dismissPaymentModal,
            onConfirmPayment = viewModel::completePayment
        )
    }

    // Thermal Receipt Preview
    state.previewInvoice?.let { invoice ->
        ThermalReceiptDialog(
            invoice = invoice,
            profile = state.effectiveStoreProfile,
            fssaiNumber = state.activeTenant?.fssaiNumber.orEmpty(),
            allowWhatsappShare = state.featureWhatsappBills,
            activeBillPrinter = state.activeBillPrinter,
            onDirectPrint = { viewModel.directPrintInvoice(appContext, invoice) },
            onDismiss = viewModel::dismissReceiptPreview,
            onMarkPrinted = viewModel::markPrinted,
            onToast = viewModel::showToast
        )
    }

    // KOT Print Preview & Error/Retry Dialog
    state.previewKot?.let { kot ->
        KotPreviewDialog(
            kot = kot,
            activeKotPrinter = state.activeKotPrinter,
            isPrinting = state.isPrinting,
            onDismiss = viewModel::dismissKotPreview,
            onRetryPrint = { viewModel.retryKotPrint(appContext) }
        )
    }

    // Add / Edit Printer Dialog
    if (state.showPrinterEditor) {
        AddEditPrinterDialog(
            tenantType = state.tenantType,
            existingPrinter = state.editingPrinter,
            onDismiss = viewModel::dismissPrinterEditor,
            onSave = viewModel::savePrinter,
            onDelete = viewModel::deletePrinter
        )
    }

    // Add / Edit Menu Item or Medicine Dialog
    if (state.showItemEditor) {
        val defaultGst = if (state.tenantType == IndustryMode.RESTAURANT) {
            state.storeProfile.defaultRestaurantGst
        } else {
            state.storeProfile.defaultPharmacyGst
        }
        AddEditItemDialog(
            mode = state.tenantType,
            existingItem = state.editingItem,
            defaultGstPercent = defaultGst,
            onDismiss = viewModel::dismissItemEditor,
            onSave = viewModel::saveCatalogItem,
            onDelete = viewModel::deleteCatalogItem
        )
    }

    // Add / Edit Staff Member Dialog
    if (state.showStaffEditor) {
        AddEditStaffDialog(
            businessType = state.tenantType,
            businessName = state.tenantBusinessName,
            existingMember = state.editingStaff,
            canDelete = state.editingStaff?.id != activeUser.id,
            onDismiss = viewModel::dismissStaffEditor,
            onSave = viewModel::saveStaffMember,
            onDelete = viewModel::deleteStaffMember
        )
    }
}

private fun navMeta(tab: PosTab, mode: IndustryMode, selected: Boolean): Pair<ImageVector, String> = when (tab) {
    PosTab.BILLING -> (if (selected) Icons.Rounded.PointOfSale else Icons.Outlined.PointOfSale) to "POS"
    PosTab.INVOICES -> (if (selected) Icons.AutoMirrored.Rounded.ReceiptLong else Icons.AutoMirrored.Outlined.ReceiptLong) to "Bills"
    PosTab.REPORTS -> (if (selected) Icons.Rounded.Analytics else Icons.Outlined.Analytics) to "Reports"
    PosTab.INVENTORY -> (if (selected) Icons.Rounded.Inventory2 else Icons.Outlined.Inventory2) to
        if (mode == IndustryMode.PHARMACY) "Meds" else "Menu"
    PosTab.STAFF -> (if (selected) Icons.Rounded.Group else Icons.Outlined.Group) to "Staff"
    PosTab.SETTINGS -> (if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings) to "Settings"
}
