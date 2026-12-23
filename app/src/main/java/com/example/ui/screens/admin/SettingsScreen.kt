package com.example.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.ui.components.LocalStrings
import com.example.ui.components.StatusBadge
import com.example.ui.components.performSignOut
import com.example.ui.theme.NotoNastaliqUrdu
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun SettingsScreen(
    state: AwiemsSessionUiState,
    languageCode: String,
    darkModeOverride: Boolean?,
    viewModel: MainViewModel,
    onSignedOut: () -> Unit,
    onOpenAdmins: (() -> Unit)? = null,
    onOpenBranding: (() -> Unit)? = null,
    onOpenIrrigationRules: (() -> Unit)? = null,
    onOpenAnnouncements: (() -> Unit)? = null,
    onOpenAuditLogs: (() -> Unit)? = null,
    onOpenModuleControl: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(state.userProfile?.displayName ?: strings.farmerPortal, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(state.userProfile?.email ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge(state.role.name)
                        StatusBadge(state.userProfile?.accountStatus ?: "ACTIVE")
                    }
                }
            }
        }

        if (state.isAdmin) {
            item {
                val synced = state.settingsCloudSyncedAtMillis > 0L
                val syncTimeText = if (synced) {
                    com.example.core.MoneyAndDecimal.formatDateTime(state.settingsCloudSyncedAtMillis)
                } else null
                ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (synced) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (synced) Icons.Filled.CloudDone else Icons.Filled.CloudSync,
                            contentDescription = if (strings.isUrdu) "کلاؤڈ سیٹنگز سنک" else "Cloud-Synced Settings",
                            tint = if (synced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isUrdu) "کلاؤڈ سنک سیٹنگز (تمام موبائل)" else "Cloud-Synced Settings",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (syncTimeText != null) {
                                    if (strings.isUrdu) "آخری سنک: $syncTimeText" else "Live across devices • $syncTimeText"
                                } else {
                                    if (strings.isUrdu) "تمام موبائل پر نافذ کرنے کے لیے سنک کریں" else "Tap Sync to publish/fetch shared rules"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { viewModel.syncCloudSettingsNow() },
                            enabled = !state.isSyncing,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (strings.isUrdu) "سنک" else "Sync")
                        }
                    }
                }
            }
        }

        if (state.isAdmin && onOpenAdmins != null) {
            item {
                ElevatedCard(
                    onClick = onOpenAdmins,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = strings.adminsAndUsers,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.adminsAndUsers,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${state.adminRecords.size + 1} ${strings.adminsTab} • ${state.allUsers.size} ${strings.usersTab}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = strings.adminsAndUsers
                        )
                    }
                }
            }
        }

        if (state.isAdmin && onOpenBranding != null) {
            item {
                ElevatedCard(
                    onClick = onOpenBranding,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BrandingWatermark,
                            contentDescription = "Trust & Receipt Branding",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isUrdu) "ٹرسٹ اور رسید برانڈنگ" else "Trust & Receipt Branding",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.trustBranding.villageName.takeIf { it.isNotBlank() }?.let {
                                    "${state.trustBranding.trustName} • $it"
                                } ?: state.trustBranding.trustName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Open Trust & Receipt Branding"
                        )
                    }
                }
            }
        }

        if (state.isAdmin && onOpenIrrigationRules != null && state.moduleControl.irrigationEnabled) {
            item {
                val rules = state.irrigationRules
                ElevatedCard(
                    onClick = onOpenIrrigationRules,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (rules.waterRequestsPaused) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WaterDrop,
                            contentDescription = "Global Irrigation Rules",
                            tint = if (rules.waterRequestsPaused) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isUrdu) "آبپاشی کے عالمی قواعد" else "Global Irrigation Rules",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${rules.formatHoursRange(strings.isUrdu)} • ${rules.formatActiveRate(strings.isUrdu)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(if (rules.waterRequestsPaused) "OFFLINE" else "ACTIVE")
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Open Global Irrigation Rules"
                        )
                    }
                }
            }
        }

        if (state.isAdmin && onOpenAnnouncements != null && state.moduleControl.announcementsEnabled) {
            item {
                val activeNotices = state.announcements.count { it.active }
                val urgentNotices = state.announcements.count { it.active && it.priority == "URGENT" }
                ElevatedCard(
                    onClick = onOpenAnnouncements,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = if (urgentNotices > 0) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = if (strings.isUrdu) "اعلانات بورڈ" else "Broadcast Announcements",
                            tint = if (urgentNotices > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isUrdu) "اعلانات بورڈ (نوٹس بورڈ)" else "Broadcast Announcements",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (strings.isUrdu) {
                                    "$activeNotices فعال • ${state.announcements.size} کل اعلانات"
                                } else {
                                    "$activeNotices active • ${state.announcements.size} total notices"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (urgentNotices > 0) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.error
                            ) {
                                Text(
                                    text = if (strings.isUrdu) "$urgentNotices فوری" else "$urgentNotices urgent",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Open Notice Board"
                        )
                    }
                }
            }
        }

        if (state.isAdmin && onOpenAuditLogs != null) {
            item {
                ElevatedCard(
                    onClick = onOpenAuditLogs,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = if (strings.isUrdu) "مکمل آڈٹ لاگ" else "Full Audit Log Viewer",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isUrdu) "مکمل آڈٹ لاگ (ہسٹری)" else "Full Audit Log Viewer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (strings.isUrdu) {
                                    "${state.auditLogs.size} مکمل ریکارڈز • تلاش اور تاریخ فلٹر"
                                } else {
                                    "${state.auditLogs.size} recorded actions • Search & date filter"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Open Full Audit Log Viewer"
                        )
                    }
                }
            }
        }

        if (state.isAdmin && onOpenModuleControl != null) {
            item {
                val mc = state.moduleControl
                ElevatedCard(
                    onClick = onOpenModuleControl,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ToggleOn,
                            contentDescription = if (strings.isUrdu) "ماڈیول کنٹرول" else "Feature Toggles (Module Control)",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isUrdu) "ماڈیول کنٹرول (آن / آف)" else "Feature Toggles (Module Control)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (strings.isUrdu) {
                                    "${mc.enabledCount}/${mc.totalCount} ماڈیولز فعال ہیں"
                                } else {
                                    "${mc.enabledCount}/${mc.totalCount} optional modules enabled"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Open Module Control"
                        )
                    }
                }
            }
        }

        item {
            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Translate, contentDescription = strings.languageLabel, tint = MaterialTheme.colorScheme.primary)
                        Text("${strings.languageLabel} (RTL)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = languageCode == "en",
                            onClick = { viewModel.setLanguage("en") },
                            label = { Text("English (LTR)", fontFamily = PlusJakartaSans) }
                        )
                        FilterChip(
                            selected = languageCode == "ur",
                            onClick = { viewModel.setLanguage("ur") },
                            label = { Text("اردو (RTL)", fontFamily = NotoNastaliqUrdu) }
                        )
                    }
                    HorizontalDivider()
                    Text(strings.themeLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = darkModeOverride == null, onClick = { viewModel.setDarkMode(null) }, label = { Text(strings.systemTheme) })
                        FilterChip(selected = darkModeOverride == false, onClick = { viewModel.setDarkMode(false) }, label = { Text(strings.lightTheme) })
                        FilterChip(selected = darkModeOverride == true, onClick = { viewModel.setDarkMode(true) }, label = { Text(strings.darkTheme) })
                    }
                }
            }
        }

        item {
            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.offlineSyncQueue, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusBadge(if (state.isOnline) "ONLINE" else "OFFLINE")
                    }
                    Text("${strings.pendingMutationsLabel}: ${state.pendingSyncCount}", style = MaterialTheme.typography.bodyMedium)
                    Button(
                        enabled = !state.isSyncing,
                        onClick = { viewModel.syncNow(silent = false) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = strings.syncNow, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.isSyncing) strings.syncingLabel else strings.syncNow)
                    }
                }
            }
        }

        if (state.moduleControl.madrasaPreviewEnabled) {
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.MenuBook, contentDescription = strings.madrasaPhase2Title, tint = MaterialTheme.colorScheme.secondary)
                            Text(strings.madrasaPhase2Title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            strings.madrasaPhase2Msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    val cm = CredentialManager.create(context)
                    performSignOut(cm, scope, onSignedOut)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.signOut, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut)
            }
        }
    }
}
