package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IndustryMode
import com.example.data.SeedData
import com.example.data.StaffMember
import com.example.data.TenantConfig
import com.example.data.TenantStatus
import com.example.ui.components.PosSurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PharmIndigo
import com.example.ui.theme.PharmIndigoSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedBorder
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
fun LoginScreen(
    staffMembers: List<StaffMember>,
    loginError: String?,
    onCredentialLogin: (String, String) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
    tenants: List<TenantConfig> = emptyList(),
    operatorEmail: String = "",
    isCloudConnected: Boolean = false,
    cloudSyncError: String? = null,
    onGoogleSignOut: () -> Unit = {}
) {
    var userId by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showDemoBox by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Slate100)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Brand Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Slate900),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = "LedgerPOS logo",
                        tint = PureWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "LedgerPOS",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
                Text(
                    text = "Sign in to access your store workspace",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate500
                )
            }

            // Connected Google Cloud Workspace Bar
            if (operatorEmail.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, if (isCloudConnected) Emerald.copy(alpha = 0.4f) else Slate200)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isCloudConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = if (isCloudConnected) "Cloud synced" else "Cloud offline",
                                tint = if (isCloudConnected) Emerald else Slate500,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isCloudConnected) "Cloud Synced" else "Connecting Cloud…",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCloudConnected) Emerald else Slate600
                                )
                                Text(
                                    text = cloudSyncError ?: operatorEmail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (cloudSyncError != null) RedDanger else Slate500,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TextButton(
                            onClick = onGoogleSignOut,
                            modifier = Modifier.testTag("switch_google_account_button")
                        ) {
                            Text("Sign out", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Standard Credential Login Form
            PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Staff Sign In",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Slate900
                    )

                    OutlinedTextField(
                        value = userId,
                        onValueChange = {
                            userId = it
                            if (loginError != null) onClearError()
                        },
                        label = { Text("User ID (username, email, or phone)") },
                        placeholder = { Text("e.g. spice_owner or waiter1") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = Slate600
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_userid_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Slate50,
                            unfocusedContainerColor = Slate50,
                            focusedBorderColor = Slate900,
                            unfocusedBorderColor = Slate200
                        )
                    )

                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            pin = it
                            if (loginError != null) onClearError()
                        },
                        label = { Text("PIN / Password") },
                        placeholder = { Text("Enter your PIN or password") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = Slate600
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("toggle_password_visibility")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = if (passwordVisible) "Hide PIN" else "Show PIN",
                                    tint = Slate600
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { onCredentialLogin(userId, pin) }
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_pin_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Slate50,
                            unfocusedContainerColor = Slate50,
                            focusedBorderColor = Slate900,
                            unfocusedBorderColor = Slate200
                        )
                    )

                    // Inline error banner
                    AnimatedVisibility(visible = loginError != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_error_banner"),
                            shape = RoundedCornerShape(10.dp),
                            color = RedSoft,
                            border = BorderStroke(1.dp, RedBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = RedDanger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = loginError.orEmpty(),
                                    color = RedDanger,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    Button(
                        onClick = { onCredentialLogin(userId, pin) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_submit_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Slate900,
                            contentColor = PureWhite
                        )
                    ) {
                        Text(
                            text = "Sign In",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            // Collapsible Read-Only Demo Test Credentials Reference Box (no auto-login)
            PosSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDemoBox = !showDemoBox }
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                            .testTag("demo_credentials_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = Slate600,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Demo Test Credentials",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate900
                            )
                        }
                        Icon(
                            imageVector = if (showDemoBox) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = if (showDemoBox) "Collapse demo credentials" else "Expand demo credentials",
                            tint = Slate600
                        )
                    }

                    AnimatedVisibility(
                        visible = showDemoBox,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = Slate200)
                            Text(
                                text = "For testing only — type a User ID & PIN above and press Sign In.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate500
                            )
                            DemoCredentialRow(
                                label = "Developer Super Admin (Control Plane)",
                                userId = SeedData.SUPER_ADMIN_USER_ID,
                                pin = SeedData.SUPER_ADMIN_PIN,
                                isActive = true,
                                isSuspended = false,
                                accentColor = Slate900,
                                softColor = Slate100
                            )
                            HorizontalDivider(color = Slate200)
                            staffMembers.forEach { member ->
                                val isRest = member.businessType == IndustryMode.RESTAURANT
                                val isSuspended = tenants.find { it.id == member.tenantId }?.status == TenantStatus.SUSPENDED
                                DemoCredentialRow(
                                    label = "${member.businessName} · ${member.displayRole}",
                                    userId = member.emailOrPhone,
                                    pin = member.pin,
                                    isActive = member.isActive,
                                    isSuspended = isSuspended,
                                    accentColor = if (isRest) RestOrange else PharmIndigo,
                                    softColor = if (isRest) RestOrangeSoft else PharmIndigoSoft
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoCredentialRow(
    label: String,
    userId: String,
    pin: String,
    isActive: Boolean,
    isSuspended: Boolean,
    accentColor: Color,
    softColor: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = Slate50,
        border = BorderStroke(1.dp, Slate200)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isSuspended) {
                    Text(
                        text = "Tenant Suspended",
                        style = MaterialTheme.typography.labelSmall,
                        color = RedDanger,
                        fontWeight = FontWeight.SemiBold
                    )
                } else if (!isActive) {
                    Text(
                        text = "Deactivated",
                        style = MaterialTheme.typography.labelSmall,
                        color = RedDanger,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(
                text = "$userId / $pin",
                containerColor = softColor,
                contentColor = accentColor,
                monospace = true
            )
        }
    }
}
