package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.IndustryMode
import com.example.data.StaffMember
import com.example.data.StaffRolePreset
import com.example.ui.PosUiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PosSurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate900
import java.util.UUID

@Composable
fun StaffScreen(
    state: PosUiState,
    onAddStaff: () -> Unit,
    onEditStaff: (StaffMember) -> Unit,
    modifier: Modifier = Modifier
) {
    val staff = state.tenantStaff

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Staff & Access Control",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Text(
                            text = "${state.tenantBusinessName} · ${staff.size} team member${if (staff.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate500
                        )
                    }
                    Button(
                        onClick = onAddStaff,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("add_staff_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Staff", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (staff.isEmpty()) {
                PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    EmptyStateView(
                        icon = Icons.Rounded.Group,
                        title = "No staff accounts yet",
                        subtitle = "Add managers, cashiers, or waiters with custom permissions"
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(staff, key = { it.id }) { member ->
                        StaffRowCard(
                            member = member,
                            isCurrentUser = state.currentUser?.id == member.id,
                            onEdit = { onEditStaff(member) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffRowCard(
    member: StaffMember,
    isCurrentUser: Boolean,
    onEdit: () -> Unit
) {
    PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        StatusPill(
                            text = member.displayRole,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                            icon = Icons.Rounded.Shield
                        )
                        if (isCurrentUser) {
                            StatusPill(
                                text = "You",
                                containerColor = Slate50,
                                contentColor = Slate600,
                                borderColor = Slate200
                            )
                        }
                        StatusPill(
                            text = if (member.isActive) "Active" else "Deactivated",
                            containerColor = if (member.isActive) EmeraldSoft else RedSoft,
                            contentColor = if (member.isActive) EmeraldDark else RedDanger
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "ID: ${member.emailOrPhone} · PIN: ${member.pin}",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        color = Slate500
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_staff_${member.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${member.name}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                member.enabledPermissionLabels.forEach { perm ->
                    StatusPill(
                        text = perm,
                        containerColor = Slate50,
                        contentColor = Slate600,
                        borderColor = Slate200
                    )
                }
            }
        }
    }
}

@Composable
fun AddEditStaffDialog(
    businessType: IndustryMode,
    businessName: String,
    existingMember: StaffMember?,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (StaffMember) -> Unit,
    onDelete: (String) -> Unit
) {
    val isRestaurant = businessType == IndustryMode.RESTAURANT
    val isEditing = existingMember != null

    var name by remember(existingMember) { mutableStateOf(existingMember?.name.orEmpty()) }
    var emailOrPhone by remember(existingMember) { mutableStateOf(existingMember?.emailOrPhone.orEmpty()) }
    var pin by remember(existingMember) { mutableStateOf(existingMember?.pin ?: "1234") }
    var roleLabel by remember(existingMember) { mutableStateOf(existingMember?.roleLabel ?: if (isRestaurant) "waiter" else "cashier") }
    var isActive by remember(existingMember) { mutableStateOf(existingMember?.isActive ?: true) }

    var createBill by remember(existingMember) { mutableStateOf(existingMember?.createBill ?: true) }
    var sendKot by remember(existingMember) { mutableStateOf(existingMember?.sendKot ?: isRestaurant) }
    var applyDiscount by remember(existingMember) { mutableStateOf(existingMember?.applyDiscount ?: !isRestaurant) }
    var voidBill by remember(existingMember) { mutableStateOf(existingMember?.voidBill ?: false) }
    var manageCatalog by remember(existingMember) { mutableStateOf(existingMember?.manageCatalog ?: false) }
    var viewReports by remember(existingMember) { mutableStateOf(existingMember?.viewReports ?: false) }
    var manageStaff by remember(existingMember) { mutableStateOf(existingMember?.manageStaff ?: false) }

    var errorText by remember { mutableStateOf<String?>(null) }

    fun applyPreset(preset: StaffRolePreset) {
        roleLabel = preset.roleKey
        when (preset) {
            StaffRolePreset.OWNER -> {
                createBill = true; sendKot = isRestaurant; applyDiscount = true
                voidBill = true; manageCatalog = true; viewReports = true; manageStaff = true
            }
            StaffRolePreset.MANAGER -> {
                createBill = true; sendKot = isRestaurant; applyDiscount = true
                voidBill = true; manageCatalog = true; viewReports = true; manageStaff = false
            }
            StaffRolePreset.CASHIER -> {
                createBill = true; sendKot = isRestaurant; applyDiscount = true
                voidBill = false; manageCatalog = false; viewReports = false; manageStaff = false
            }
            StaffRolePreset.WAITER -> {
                createBill = true; sendKot = isRestaurant; applyDiscount = false
                voidBill = false; manageCatalog = false; viewReports = false; manageStaff = false
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 480.dp),
            shape = RoundedCornerShape(20.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEditing) "Edit Staff Member" else "Add Staff Member",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Text(
                            text = businessName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider(color = Slate200)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Slate50,
                        unfocusedContainerColor = Slate50,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Slate200
                    )
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = emailOrPhone,
                        onValueChange = { emailOrPhone = it; errorText = null },
                        label = { Text("User ID (username/email) *") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("staff_email_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Slate50,
                            unfocusedContainerColor = Slate50,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Slate200
                        )
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it },
                        label = { Text("PIN / Pass *") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                        modifier = Modifier
                            .weight(0.85f)
                            .testTag("staff_pin_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Slate50,
                            unfocusedContainerColor = Slate50,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Slate200
                        )
                    )
                }

                // Account Active toggle (prevents Owner from locking self out)
                if (canDelete || !isEditing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Account Active", style = MaterialTheme.typography.labelLarge, color = Slate900)
                            Text("Deactivated users cannot sign in", style = MaterialTheme.typography.bodySmall, color = Slate500)
                        }
                        Switch(
                            checked = isActive,
                            onCheckedChange = { isActive = it },
                            modifier = Modifier.testTag("staff_active_switch")
                        )
                    }
                }

                // Role Presets
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Role Preset",
                        style = MaterialTheme.typography.labelLarge,
                        color = Slate600
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val presets = listOf(
                            StaffRolePreset.MANAGER,
                            StaffRolePreset.CASHIER,
                            StaffRolePreset.WAITER
                        )
                        presets.forEach { preset ->
                            FilterChip(
                                selected = roleLabel == preset.roleKey,
                                onClick = { applyPreset(preset) },
                                label = { Text(preset.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Slate50,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = Slate200)

                Text(
                    text = "Granular Permissions",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )

                PermissionCheckRow("Create Bills / Take Orders", "create_bill", createBill) { createBill = it }
                if (isRestaurant) {
                    PermissionCheckRow("Send KOT to Kitchen", "send_kot", sendKot) { sendKot = it }
                }
                PermissionCheckRow("Apply Discounts", "apply_discount", applyDiscount) { applyDiscount = it }
                PermissionCheckRow("Void / Delete Invoices", "void_bill", voidBill) { voidBill = it }
                PermissionCheckRow("Add / Edit Menu or Medicines", "manage_catalog", manageCatalog) { manageCatalog = it }
                PermissionCheckRow("View Sales & GST Reports", "view_reports", viewReports) { viewReports = it }
                PermissionCheckRow("Manage Staff & Permissions", "manage_staff", manageStaff) { manageStaff = it }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = RedDanger,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canDelete && existingMember != null) {
                        OutlinedButton(
                            onClick = { onDelete(existingMember.id) },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RedDanger)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove staff", modifier = Modifier.size(18.dp))
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (name.isBlank() || emailOrPhone.isBlank()) {
                                errorText = "Name and Email/Phone are required."
                                return@Button
                            }
                            onSave(
                                StaffMember(
                                    id = existingMember?.id ?: "staff_${UUID.randomUUID().toString().take(8)}",
                                    businessType = businessType,
                                    businessName = businessName,
                                    name = name.trim(),
                                    emailOrPhone = emailOrPhone.trim(),
                                    pin = pin.trim().ifEmpty { "1234" },
                                    roleLabel = roleLabel,
                                    isActive = isActive,
                                    createBill = createBill,
                                    sendKot = if (isRestaurant) sendKot else false,
                                    applyDiscount = applyDiscount,
                                    voidBill = voidBill,
                                    manageCatalog = manageCatalog,
                                    viewReports = viewReports,
                                    manageStaff = manageStaff
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("save_staff_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEditing) "Update" else "Add Staff", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionCheckRow(
    title: String,
    code: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = Slate900)
            Text(text = code, fontFamily = JetBrainsMono, fontSize = 10.sp, color = Slate500)
        }
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
    }
}
