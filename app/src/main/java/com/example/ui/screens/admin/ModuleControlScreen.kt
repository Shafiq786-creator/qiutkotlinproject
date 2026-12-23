package com.example.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ModuleControlConfig
import com.example.domain.model.UserRole
import com.example.ui.components.LocalStrings
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun ModuleControlScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isUrdu = strings.isUrdu
    val isSuperAdmin = state.role == UserRole.SUPER_ADMIN
    val saved = state.moduleControl

    var draft by remember(saved) { mutableStateOf(saved) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val hasChanges = draft != saved

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Summary Card
        item {
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ToggleOn,
                        contentDescription = if (isUrdu) "ماڈیول کنٹرول" else "Module Control",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isUrdu) {
                                "${draft.enabledCount} / ${draft.totalCount} ماڈیولز فعال"
                            } else {
                                "${draft.enabledCount} / ${draft.totalCount} Modules Active"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (isUrdu) {
                                "کسی بھی ماڈیول کو بند کرنے سے وہ ڈیش بورڈ اور نیویگیشن سے چھپ جائے گا، مگر ڈیٹا محفوظ رہے گا۔"
                            } else {
                                "Disabling a module hides it from menus & dashboards without deleting any stored data."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        if (!isSuperAdmin) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Read only",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = if (isUrdu) {
                                "صرف سپر ایڈمن ماڈیولز کو آن یا آف کر سکتا ہے۔"
                            } else {
                                "Read-only view. Only Super Administrator can toggle app modules."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Toggle Rows
        item {
            ModuleToggleRow(
                icon = Icons.Filled.WaterDrop,
                title = if (isUrdu) "سولر ٹیوب ویل آبپاشی" else "Solar Tube-Well Irrigation",
                subtitle = if (isUrdu) "پانی کی درخواستیں، شیڈولنگ اور ٹیوب ویلز" else "Water requests, scheduling & tube wells",
                checked = draft.irrigationEnabled,
                enabled = isSuperAdmin,
                isUrdu = isUrdu,
                testTag = "toggle_module_irrigation",
                onCheckedChange = { draft = draft.copy(irrigationEnabled = it) }
            )
        }
        item {
            ModuleToggleRow(
                icon = Icons.Filled.Eco,
                title = if (isUrdu) "زراعت اور فصلیں" else "Agriculture & Harvests",
                subtitle = if (isUrdu) "موسم، فصلوں کا ریکارڈ اور پیداوار" else "Seasons, crop records & harvest logging",
                checked = draft.agricultureEnabled,
                enabled = isSuperAdmin,
                isUrdu = isUrdu,
                testTag = "toggle_module_agriculture",
                onCheckedChange = { draft = draft.copy(agricultureEnabled = it) }
            )
        }
        item {
            ModuleToggleRow(
                icon = Icons.Filled.VolunteerActivism,
                title = if (isUrdu) "عشر اور فلاحی وصولی" else "Ushr Welfare & Contributions",
                subtitle = if (isUrdu) "شرعی پالیسیاں، حساب اور نقد/غلہ وصولی" else "Shariah policies, assessments & collections",
                checked = draft.ushrEnabled,
                enabled = isSuperAdmin,
                isUrdu = isUrdu,
                testTag = "toggle_module_ushr",
                onCheckedChange = { draft = draft.copy(ushrEnabled = it) }
            )
        }
        item {
            ModuleToggleRow(
                icon = Icons.Filled.Warehouse,
                title = if (isUrdu) "غلہ اور گودام انوینٹری" else "Grain & Storage Inventory",
                subtitle = if (isUrdu) "گودام کا ذخیرہ، لاٹس اور اسٹاک ہسٹری" else "Facilities, lot balances & stock movements",
                checked = draft.inventoryEnabled,
                enabled = isSuperAdmin,
                isUrdu = isUrdu,
                testTag = "toggle_module_inventory",
                onCheckedChange = { draft = draft.copy(inventoryEnabled = it) }
            )
        }
        item {
            ModuleToggleRow(
                icon = Icons.Filled.AccountBalance,
                title = if (isUrdu) "مالیاتی کھاتہ (لیجر)" else "Double-Entry Finance Ledger",
                subtitle = if (isUrdu) "مخصوص اور عمومی فنڈز اور اخراجات" else "Restricted & unrestricted funds and expenses",
                checked = draft.financeEnabled,
                enabled = isSuperAdmin,
                isUrdu = isUrdu,
                testTag = "toggle_module_finance",
                onCheckedChange = { draft = draft.copy(financeEnabled = it) }
            )
        }
        item {
            ModuleToggleRow(
                icon = Icons.Filled.QrCode2,
                title = if (isUrdu) "QR اور PDF رسیدیں" else "QR & PDF Receipts",
                subtitle = if (isUrdu) "رسید جاری کرنا، شیئر اور QR تصدیق" else "Issue, share, reverse & verify QR receipts",
                checked = draft.receiptsEnabled,
                enabled = isSuperAdmin,
                isUrdu = isUrdu,
                testTag = "toggle_module_receipts",
                onCheckedChange = { draft = draft.copy(receiptsEnabled = it) }
            )
        }
        item {
            ModuleToggleRow(
                icon = Icons.Filled.Campaign,
                title = if (isUrdu) "اعلانات بورڈ (نوٹس بورڈ)" else "Broadcast Announcements",
                subtitle = if (isUrdu) "ڈیش بورڈ اور کسان ہوم پر نوٹس بورڈ" else "Notice Board banners on Admin & Farmer home",
                checked = draft.announcementsEnabled,
                enabled = isSuperAdmin,
                isUrdu = isUrdu,
                testTag = "toggle_module_announcements",
                onCheckedChange = { draft = draft.copy(announcementsEnabled = it) }
            )
        }
        item {
            ModuleToggleRow(
                icon = Icons.Filled.MenuBook,
                title = if (isUrdu) "مدرسہ ماڈیول کارڈ (مرحلہ 2)" else "Madrasa Module Preview",
                subtitle = if (isUrdu) "سیٹنگز میں مدرسہ فیز 2 کا معلوماتی کارڈ" else "Show upcoming Madrasa Phase 2 info card in Settings",
                checked = draft.madrasaPreviewEnabled,
                enabled = isSuperAdmin,
                isUrdu = isUrdu,
                testTag = "toggle_module_madrasa",
                onCheckedChange = { draft = draft.copy(madrasaPreviewEnabled = it) }
            )
        }

        // Core Always-On Info Card
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = "Core modules protected",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isUrdu) {
                            "ڈیش بورڈ، کسان رجسٹریشن، ایڈمن رسائی، آڈٹ لاگ اور سیٹنگز ہمیشہ فعال رہیں گے تاکہ ایپ لاک نہ ہو۔"
                        } else {
                            "Core modules (Dashboard, Farmers, Admin Access, Audit Log & Settings) always stay enabled to prevent lockout."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (isSuperAdmin) {
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("reset_modules_button")
                    ) {
                        Text(if (isUrdu) "سب فعال کریں" else "Enable All")
                    }
                    Button(
                        onClick = { viewModel.saveModuleControl(draft) },
                        enabled = hasChanges,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("save_modules_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isUrdu) "محفوظ کریں" else "Save Changes")
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(if (isUrdu) "تمام ماڈیولز فعال کریں؟" else "Enable All Modules?") },
            text = {
                Text(
                    if (isUrdu) {
                        "تمام 8 اختیاری ماڈیولز دوبارہ ڈیش بورڈ اور نیویگیشن میں ظاہر ہو جائیں گے۔"
                    } else {
                        "All 8 optional modules will be turned back ON across dashboards and navigation menus."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetModuleControl()
                        draft = ModuleControlConfig()
                        showResetConfirm = false
                    },
                    modifier = Modifier.testTag("confirm_reset_modules_button")
                ) {
                    Text(if (isUrdu) "سب فعال کریں" else "Enable All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }
}

@Composable
private fun ModuleToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    isUrdu: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (checked) {
                MaterialTheme.colorScheme.surfaceContainerLowest
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (checked) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (checked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!checked) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = if (isUrdu) "بند" else "OFF",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
