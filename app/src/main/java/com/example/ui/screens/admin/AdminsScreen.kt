package com.example.ui.screens.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.MoneyAndDecimal
import com.example.data.local.AdminRecordEntity
import com.example.data.local.FarmerEntity
import com.example.data.local.UserProfileEntity
import com.example.data.repository.BOOTSTRAPPED_SUPER_ADMIN_EMAIL_VALUE
import com.example.domain.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalStrings
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun AdminsScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val isSuperAdmin = state.role == UserRole.SUPER_ADMIN
    val currentUid = state.userProfile?.userId.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddAdminDialog by remember { mutableStateOf(false) }
    var roleTargetUser by remember { mutableStateOf<UserProfileEntity?>(null) }
    var roleTargetAdmin by remember { mutableStateOf<AdminRecordEntity?>(null) }
    var revokeTargetAdmin by remember { mutableStateOf<AdminRecordEntity?>(null) }
    var linkFarmerTargetUser by remember { mutableStateOf<UserProfileEntity?>(null) }

    val extraAdmins = remember(state.adminRecords) {
        state.adminRecords.filterNot {
            it.email.equals(BOOTSTRAPPED_SUPER_ADMIN_EMAIL_VALUE, ignoreCase = true)
        }
    }
    val totalAdminCount = extraAdmins.size + 1

    val filteredUsers = remember(state.allUsers, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) state.allUsers
        else state.allUsers.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                it.email.contains(q, ignoreCase = true) ||
                it.userId.contains(q, ignoreCase = true) ||
                it.role.contains(q, ignoreCase = true)
        }
    }

    fun copyUid(uid: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText("Firebase UID", uid))
        Toast.makeText(context, "UID copied", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (isSuperAdmin) {
                ExtendedFloatingActionButton(
                    onClick = { showAddAdminDialog = true },
                    icon = { Icon(Icons.Filled.PersonAdd, contentDescription = strings.addAdmin) },
                    text = { Text(strings.addAdmin) },
                    modifier = Modifier.testTag("add_admin_fab")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Compact roster summary & cloud refresh bar
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = totalAdminCount.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.adminsTab,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column {
                            Text(
                                text = state.allUsers.size.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = strings.usersTab,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column {
                            Text(
                                text = state.allUsers.count { it.farmerId.isNotBlank() }.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = strings.linkedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { viewModel.refreshUsersAndAdmins() },
                        modifier = Modifier.testTag("refresh_admins_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh users and administrators"
                        )
                    }
                }
            }

            if (!isSuperAdmin) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Read-only access",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (strings.isUrdu) {
                                "صرف سپر ایڈمنسٹریٹر ایڈمن رولز اور صارف تک رسائی تبدیل کر سکتا ہے۔"
                            } else {
                                "Read-only view. Only the Super Administrator can assign, revoke, or link accounts."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("${if (strings.isUrdu) "ایڈمنز" else "Admins"} ($totalAdminCount)") },
                    icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Admins tab") },
                    modifier = Modifier.testTag("admins_tab")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("${if (strings.isUrdu) "صارفین" else "Users"} (${state.allUsers.size})") },
                    icon = { Icon(Icons.Filled.ManageAccounts, contentDescription = "Users tab") },
                    modifier = Modifier.testTag("users_tab")
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "bootstrapped_super_admin") {
                        ElevatedCard(
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = "Primary Super Administrator",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = strings.primarySuperAdmin,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    StatusBadge("ACTIVE")
                                }
                                Text(
                                    text = BOOTSTRAPPED_SUPER_ADMIN_EMAIL_VALUE,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusBadge(UserRole.SUPER_ADMIN.name)
                                    StatusBadge("VERIFIED")
                                }
                                Text(
                                    text = strings.protectedAdminNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (extraAdmins.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.AdminPanelSettings,
                                title = if (strings.isUrdu) "کوئی اضافی ایڈمن نہیں" else "No Additional Admins Yet",
                                message = if (strings.isUrdu) {
                                    "صارفین ٹیب سے کسی رجسٹرڈ صارف کو ایڈمن بنائیں یا اوپرAdd Admin سے UID شامل کریں۔"
                                } else {
                                    "Promote a registered member from the Users tab or tap Add Admin to register an Operations or Finance Admin by UID."
                                },
                                ctaLabel = if (isSuperAdmin) "Add Admin" else null,
                                onCtaClick = if (isSuperAdmin) ({ showAddAdminDialog = true }) else null
                            )
                        }
                    } else {
                        items(extraAdmins, key = { it.userId }) { admin ->
                            AdminRecordCard(
                                admin = admin,
                                canManage = isSuperAdmin && admin.userId != currentUid,
                                onCopyUid = { copyUid(admin.userId) },
                                onChangeRole = { roleTargetAdmin = admin },
                                onRevoke = { revokeTargetAdmin = admin }
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(if (strings.isUrdu) "نام، ای میل یا UID تلاش کریں" else "Search name, email, or UID") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search users") },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("users_search_input")
                    )

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (filteredUsers.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Group,
                                    title = if (searchQuery.isBlank()) "No Registered Users Found" else "No Matches",
                                    message = if (searchQuery.isBlank()) {
                                        "Users appear automatically after they sign in with Google at least once. Tap Refresh to sync the latest cloud list."
                                    } else {
                                        "No users match \"$searchQuery\"."
                                    },
                                    ctaLabel = if (searchQuery.isBlank()) "Refresh List" else null,
                                    onCtaClick = if (searchQuery.isBlank()) ({ viewModel.refreshUsersAndAdmins() }) else null
                                )
                            }
                        } else {
                            items(filteredUsers, key = { it.userId }) { user ->
                                val linkedFarmer = state.farmers.firstOrNull {
                                    (user.farmerId.isNotBlank() && it.id == user.farmerId) ||
                                        it.farmerUid == user.userId
                                }
                                UserProfileCard(
                                    user = user,
                                    linkedFarmer = linkedFarmer,
                                    canManage = isSuperAdmin &&
                                        !user.email.equals(BOOTSTRAPPED_SUPER_ADMIN_EMAIL_VALUE, ignoreCase = true),
                                    onCopyUid = { copyUid(user.userId) },
                                    onAssignRole = { roleTargetUser = user },
                                    onToggleStatus = {
                                        val next = if (user.accountStatus == "ACTIVE") "DEACTIVATED" else "ACTIVE"
                                        viewModel.updateUserAccountStatus(user, next)
                                    },
                                    onLinkFarmer = { linkFarmerTargetUser = user }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAdminDialog) {
        AddAdminDialog(
            onDismiss = { showAddAdminDialog = false },
            onSave = { uid, email, role ->
                val existing = state.allUsers.firstOrNull { it.userId == uid.trim() }
                viewModel.assignAdminRole(uid, email, role, existing)
                showAddAdminDialog = false
            }
        )
    }

    roleTargetUser?.let { user ->
        RolePickerDialog(
            title = "Assign Role — ${user.displayName}",
            subtitle = user.email,
            initialRole = UserRole.safeValueOf(user.role).takeIf { it.isAdmin } ?: UserRole.OPERATIONS_ADMIN,
            onDismiss = { roleTargetUser = null },
            onSelect = { role ->
                viewModel.assignAdminRole(user.userId, user.email, role, user)
                roleTargetUser = null
            }
        )
    }

    roleTargetAdmin?.let { admin ->
        RolePickerDialog(
            title = "Change Admin Role",
            subtitle = admin.email,
            initialRole = UserRole.safeValueOf(admin.role).takeIf { it.isAdmin } ?: UserRole.OPERATIONS_ADMIN,
            onDismiss = { roleTargetAdmin = null },
            onSelect = { role ->
                val existing = state.allUsers.firstOrNull { it.userId == admin.userId }
                viewModel.assignAdminRole(admin.userId, admin.email, role, existing)
                roleTargetAdmin = null
            }
        )
    }

    revokeTargetAdmin?.let { admin ->
        AlertDialog(
            onDismissRequest = { revokeTargetAdmin = null },
            icon = { Icon(Icons.Filled.Warning, contentDescription = "Confirm revoke", tint = MaterialTheme.colorScheme.error) },
            title = { Text("Revoke Admin Access?") },
            text = {
                Text("${admin.email} will lose ${UserRole.safeValueOf(admin.role).label} access and revert to a standard Farmer account.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.revokeAdminRole(admin)
                        revokeTargetAdmin = null
                    },
                    modifier = Modifier.testTag("confirm_revoke_admin_button")
                ) {
                    Text("Revoke")
                }
            },
            dismissButton = {
                TextButton(onClick = { revokeTargetAdmin = null }) { Text("Cancel") }
            }
        )
    }

    linkFarmerTargetUser?.let { user ->
        LinkFarmerPickerDialog(
            user = user,
            farmers = state.farmers,
            onDismiss = { linkFarmerTargetUser = null },
            onSelect = { farmer ->
                viewModel.linkUserToFarmer(user, farmer)
                linkFarmerTargetUser = null
            }
        )
    }
}

@Composable
private fun AdminRecordCard(
    admin: AdminRecordEntity,
    canManage: Boolean,
    onCopyUid: () -> Unit,
    onChangeRole: () -> Unit,
    onRevoke: () -> Unit
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = admin.email,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(if (admin.active) "ACTIVE" else "INACTIVE")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(admin.role)
                Text(
                    text = "Updated ${MoneyAndDecimal.formatDateTime(admin.updatedAtMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "UID: ${admin.userId}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCopyUid) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy admin UID",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (canManage) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onChangeRole,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Change Role")
                    }
                    TextButton(
                        onClick = onRevoke,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Revoke")
                    }
                }
            }
        }
    }
}

@Composable
private fun UserProfileCard(
    user: UserProfileEntity,
    linkedFarmer: FarmerEntity?,
    canManage: Boolean,
    onCopyUid: () -> Unit,
    onAssignRole: () -> Unit,
    onToggleStatus: () -> Unit,
    onLinkFarmer: () -> Unit
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.displayName.ifBlank { "Member" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(user.accountStatus)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(user.role)
                if (linkedFarmer != null) {
                    StatusBadge("LINKED: ${linkedFarmer.farmerCode}")
                }
            }
            if (linkedFarmer != null) {
                Text(
                    text = "Farmer Profile: ${linkedFarmer.fullName} (${linkedFarmer.village})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "UID: ${user.userId}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCopyUid) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy user UID",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (canManage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onAssignRole,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("Role", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onLinkFarmer,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("Link Farmer", maxLines = 1)
                    }
                    TextButton(
                        onClick = onToggleStatus,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (user.accountStatus == "ACTIVE") {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(if (user.accountStatus == "ACTIVE") "Disable" else "Activate", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddAdminDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, UserRole) -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.OPERATIONS_ADMIN) }
    val adminRoles = listOf(UserRole.OPERATIONS_ADMIN, UserRole.FINANCE_ADMIN, UserRole.SUPER_ADMIN)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Administrator") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter the user's Firebase Auth UID and Google email address.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it },
                    label = { Text("Firebase Auth UID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_uid_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Google Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_email_input")
                )
                Text("Select Role", style = MaterialTheme.typography.labelLarge)
                adminRoles.forEach { role ->
                    Surface(
                        onClick = { selectedRole = role },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            1.dp,
                            if (selectedRole == role) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        color = if (selectedRole == role) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(selected = selectedRole == role, onClick = null)
                            Text(role.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = uid.trim().isNotEmpty() && email.contains("@"),
                onClick = { onSave(uid, email, selectedRole) },
                modifier = Modifier.testTag("save_admin_button")
            ) {
                Text("Save Admin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RolePickerDialog(
    title: String,
    subtitle: String,
    initialRole: UserRole,
    onDismiss: () -> Unit,
    onSelect: (UserRole) -> Unit
) {
    var selectedRole by remember { mutableStateOf(initialRole) }
    val adminRoles = listOf(UserRole.OPERATIONS_ADMIN, UserRole.FINANCE_ADMIN, UserRole.SUPER_ADMIN)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                adminRoles.forEach { role ->
                    Surface(
                        onClick = { selectedRole = role },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            1.dp,
                            if (selectedRole == role) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        color = if (selectedRole == role) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(selected = selectedRole == role, onClick = null)
                            Text(role.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelect(selectedRole) },
                modifier = Modifier.testTag("confirm_assign_role_button")
            ) {
                Text("Assign")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun LinkFarmerPickerDialog(
    user: UserProfileEntity,
    farmers: List<FarmerEntity>,
    onDismiss: () -> Unit,
    onSelect: (FarmerEntity) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Link Farmer Profile") },
        text = {
            if (farmers.isEmpty()) {
                Text("No registered farmer records found yet. Register a farmer first in the Farmers tab.")
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        Text(
                            "Linking ${user.email}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    items(farmers, key = { it.id }) { farmer ->
                        Surface(
                            onClick = { onSelect(farmer) },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(
                                    "${farmer.fullName} (${farmer.farmerCode})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${farmer.village} • ${farmer.phone}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
