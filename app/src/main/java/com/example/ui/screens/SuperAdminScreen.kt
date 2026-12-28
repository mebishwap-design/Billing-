package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IndustryMode
import com.example.data.StaffMember
import com.example.data.TenantConfig
import com.example.data.TenantStatus
import com.example.ui.components.PosSurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.Amber
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PharmIndigo
import com.example.ui.theme.PharmIndigoSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.RestOrange
import com.example.ui.theme.RestOrangeSoft
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate900

@Composable
fun SuperAdminScreen(
    tenants: List<TenantConfig>,
    staffMembers: List<StaffMember>,
    operatorEmail: String = "",
    isCloudConnected: Boolean = false,
    toastMessage: String?,
    onClearToast: () -> Unit,
    onOpenRestaurantOnboarding: () -> Unit,
    onOpenPharmacyOnboarding: () -> Unit,
    onOpenBulkUpload: (TenantConfig) -> Unit,
    onToggleStatus: (TenantConfig) -> Unit,
    onUpdateTenant: (TenantConfig) -> Unit,
    onLogout: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearToast()
    }

    val activeCount = tenants.count { it.status == TenantStatus.ACTIVE }
    val suspendedCount = tenants.count { it.status == TenantStatus.SUSPENDED }
    val restCount = tenants.count { it.businessType == IndustryMode.RESTAURANT }
    val pharmCount = tenants.count { it.businessType == IndustryMode.PHARMACY }

    Scaffold(
        containerColor = Slate100,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                color = Slate900,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PureWhite.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = "Super Admin",
                                tint = PureWhite
                            )
                        }
                        Column {
                            Text(
                                text = "Developer Super Admin",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Multi-Tenant Control Plane · ${tenants.size} Clients" +
                                    if (isCloudConnected) " · Cloud Live" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (operatorEmail.isNotBlank()) {
                                Text(
                                    text = operatorEmail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Emerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("super_admin_logout_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Logout", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // KPI Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminStatCard("Total Clients", tenants.size.toString(), Slate900, Slate50)
                    AdminStatCard("Active", activeCount.toString(), Emerald, EmeraldSoft)
                    AdminStatCard("Suspended", suspendedCount.toString(), RedDanger, RedSoft)
                    AdminStatCard("Restaurants", restCount.toString(), RestOrange, RestOrangeSoft)
                    AdminStatCard("Pharmacies", pharmCount.toString(), PharmIndigo, PharmIndigoSoft)
                }

                // Primary Onboarding Action Bar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column {
                        Text(
                            text = "Onboarded Tenants",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Text(
                            text = "Add strictly isolated Restaurant or Pharmacy clients and control feature flags",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate500
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenRestaurantOnboarding,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RestOrange,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("onboard_restaurant_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restaurant,
                                contentDescription = "Add Restaurant",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "+ Add Restaurant",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onOpenPharmacyOnboarding,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PharmIndigo,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("onboard_pharmacy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalPharmacy,
                                contentDescription = "Add Pharmacy",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "+ Add Pharmacy",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Client Cards / Control Table
                tenants.forEach { tenant ->
                    val staffList = staffMembers.filter { it.tenantId == tenant.id }
                    val ownerLogin = staffList.firstOrNull { it.roleLabel.equals("owner", ignoreCase = true) }
                    TenantControlCard(
                        tenant = tenant,
                        staffCount = staffList.size,
                        ownerUserId = ownerLogin?.emailOrPhone.orEmpty(),
                        ownerPin = ownerLogin?.pin.orEmpty(),
                        onOpenBulkUpload = { onOpenBulkUpload(tenant) },
                        onToggleStatus = { onToggleStatus(tenant) },
                        onUpdateFlags = { onUpdateTenant(it) }
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, Slate200)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 120.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Slate500)
            Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                Text(
                    text = value,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TenantControlCard(
    tenant: TenantConfig,
    staffCount: Int,
    ownerUserId: String,
    ownerPin: String,
    onOpenBulkUpload: () -> Unit,
    onToggleStatus: () -> Unit,
    onUpdateFlags: (TenantConfig) -> Unit
) {
    val isRest = tenant.businessType == IndustryMode.RESTAURANT
    val isSuspended = tenant.status == TenantStatus.SUSPENDED
    val (statusBg, statusFg) = when (tenant.status) {
        TenantStatus.ACTIVE -> EmeraldSoft to Emerald
        TenantStatus.SUSPENDED -> RedSoft to RedDanger
        TenantStatus.PILOT -> AmberSoft to Amber
    }

    PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isRest) RestOrangeSoft else PharmIndigoSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRest) Icons.Rounded.Restaurant else Icons.Rounded.LocalPharmacy,
                            contentDescription = null,
                            tint = if (isRest) RestOrange else PharmIndigo
                        )
                    }
                    Column {
                        Text(
                            text = tenant.businessName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(
                                text = tenant.businessType.name.lowercase(),
                                containerColor = if (isRest) RestOrangeSoft else PharmIndigoSoft,
                                contentColor = if (isRest) RestOrange else PharmIndigo,
                                monospace = true
                            )
                            StatusPill(
                                text = "Plan: ${tenant.plan.label}",
                                containerColor = Slate50,
                                contentColor = Slate600,
                                borderColor = Slate200
                            )
                            StatusPill(
                                text = tenant.status.label,
                                containerColor = statusBg,
                                contentColor = statusFg
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val accent = if (isRest) RestOrange else PharmIndigo
                OutlinedButton(
                    onClick = onOpenBulkUpload,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("upload_catalog_${tenant.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = if (isRest) "Upload Menu" else "Upload Medicines",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isRest) "Upload Menu" else "Upload Medicines",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onToggleStatus,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isSuspended) Emerald else RedDanger.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isSuspended) Emerald else RedDanger
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("toggle_status_${tenant.id}")
                ) {
                    Icon(
                        imageVector = if (isSuspended) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isSuspended) "Activate" else "Suspend",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            // Metadata row (Staff count, Renewal Date, Owner Credentials, Pricing)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MetaChip("Staff", staffCount.toString())
                MetaChip("Renewal", tenant.renewalDate)
                if (ownerUserId.isNotBlank()) {
                    MetaChip("Owner Login", "$ownerUserId / $ownerPin")
                }
                if (isRest) {
                    MetaChip("Pricing", if (tenant.taxInclusive) "Tax-Inclusive" else "Tax-Exclusive")
                    MetaChip("Stations", tenant.kotStations.size.toString())
                } else {
                    if (tenant.drugLicense.isNotBlank()) {
                        MetaChip("DL", tenant.drugLicense)
                    }
                    MetaChip("Pricing", if (tenant.taxInclusive) "Tax-Inclusive" else "Tax-Exclusive")
                    val gstLabel = if (tenant.defaultGstPercent % 1.0 == 0.0) {
                        "${tenant.defaultGstPercent.toInt()}%"
                    } else {
                        "${tenant.defaultGstPercent}%"
                    }
                    MetaChip("GST", gstLabel)
                }
            }

            HorizontalDivider(color = Slate200)

            // Feature Flags per Client
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = Slate600, modifier = Modifier.size(16.dp))
                Text(
                    text = "Plan Feature Flags",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isRest) {
                    FeatureFlagChip(
                        label = "KOT Printing",
                        enabled = tenant.featureKotPrinting,
                        onToggle = { onUpdateFlags(tenant.copy(featureKotPrinting = it)) }
                    )
                }
                FeatureFlagChip(
                    label = "Split Payments",
                    enabled = tenant.featureSplitPayments,
                    onToggle = { onUpdateFlags(tenant.copy(featureSplitPayments = it)) }
                )
                FeatureFlagChip(
                    label = "Staff Access Control",
                    enabled = tenant.featureStaffAccess,
                    onToggle = { onUpdateFlags(tenant.copy(featureStaffAccess = it)) }
                )
                FeatureFlagChip(
                    label = "WhatsApp Bills",
                    enabled = tenant.featureWhatsappBills,
                    onToggle = { onUpdateFlags(tenant.copy(featureWhatsappBills = it)) }
                )
                FeatureFlagChip(
                    label = "Offline Sync",
                    enabled = tenant.featureOfflineSync,
                    onToggle = { onUpdateFlags(tenant.copy(featureOfflineSync = it)) }
                )
            }
        }
    }
}

@Composable
private fun MetaChip(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$label:", style = MaterialTheme.typography.labelSmall, color = Slate500)
        Text(value, fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate900)
    }
}

@Composable
private fun FeatureFlagChip(
    label: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) EmeraldSoft.copy(alpha = 0.65f) else Slate50,
        border = BorderStroke(1.dp, if (enabled) Emerald.copy(alpha = 0.45f) else Slate200)
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) Emerald else Slate500
            )
            Switch(
                checked = enabled,
                onCheckedChange = onToggle
            )
        }
    }
}
