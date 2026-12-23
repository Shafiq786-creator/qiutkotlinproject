package com.example.ui.screens.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AuditLogEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalStrings
import com.example.ui.viewmodel.AwiemsSessionUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class AuditDateFilter(val labelEn: String, val labelUr: String) {
    ALL("All Time", "تمام"),
    TODAY("Today", "آج"),
    LAST_7("7 Days", "7 دن"),
    LAST_30("30 Days", "30 دن"),
    CUSTOM("Pick Date", "تاریخ چنیں")
}

private enum class AuditCategoryFilter(val labelEn: String, val labelUr: String) {
    ALL("All", "سب"),
    FARMERS("Farmers & Land", "کسان اور زمین"),
    ROLES("Roles & Access", "کردار اور رسائی"),
    FINANCE("Finance & Receipts", "مالیات اور رسیدیں"),
    INVENTORY("Grain & Crops", "غلہ اور فصلیں"),
    IRRIGATION("Irrigation", "آبپاشی"),
    NOTICES("Notices & Settings", "اعلانات اور ترتیبات")
}

private data class ResolvedActor(
    val displayName: String,
    val subtitle: String,
    val uid: String
)

private fun resolveAuditActor(
    uid: String,
    state: AwiemsSessionUiState,
    isUrdu: Boolean
): ResolvedActor {
    if (uid.isBlank() || uid == "system") {
        return ResolvedActor(
            displayName = if (isUrdu) "سسٹم" else "System",
            subtitle = "",
            uid = uid.ifBlank { "system" }
        )
    }
    val user = state.allUsers.firstOrNull { it.userId == uid }
    if (user != null) {
        return ResolvedActor(
            displayName = user.displayName.ifBlank { user.email },
            subtitle = user.email,
            uid = uid
        )
    }
    val admin = state.adminRecords.firstOrNull { it.userId == uid }
    if (admin != null) {
        return ResolvedActor(
            displayName = admin.email.substringBefore("@").ifBlank { admin.email },
            subtitle = admin.email,
            uid = uid
        )
    }
    val self = state.userProfile
    if (self != null && self.userId == uid) {
        return ResolvedActor(
            displayName = self.displayName.ifBlank { self.email },
            subtitle = self.email,
            uid = uid
        )
    }
    return ResolvedActor(
        displayName = "UID: ${uid.take(10)}${if (uid.length > 10) "…" else ""}",
        subtitle = "",
        uid = uid
    )
}

private fun matchesCategory(log: AuditLogEntity, filter: AuditCategoryFilter): Boolean = when (filter) {
    AuditCategoryFilter.ALL -> true
    AuditCategoryFilter.FARMERS -> log.entityType in setOf("farmer", "land_parcel", "agreement")
    AuditCategoryFilter.ROLES -> log.entityType == "admin_access" || log.action.contains("ADMIN") || log.action == "USER_STATUS" || log.action == "LINK_FARMER"
    AuditCategoryFilter.FINANCE -> log.entityType in setOf("finance", "receipt", "ushr_policy", "ushr_assessment")
    AuditCategoryFilter.INVENTORY -> log.entityType in setOf("inventory", "crop", "harvest")
    AuditCategoryFilter.IRRIGATION -> log.entityType in setOf("tube_well", "irrigation")
    AuditCategoryFilter.NOTICES -> log.entityType in setOf("announcement", "trust_branding", "irrigation_rules", "module_control")
}

private fun formatAuditTimestamp(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.ENGLISH).format(Date(millis))
}

private fun formatAuditDateShort(millis: Long): String {
    return SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(millis))
}

private fun startOfDayLocal(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

private fun utcDatePickerToLocalDayStart(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun localizeAuditAction(action: String, isUrdu: Boolean): String = when (action) {
    "CREATE_FARMER" -> if (isUrdu) "کسان رجسٹر" else "Farmer Registered"
    "VERIFY_FARMER" -> if (isUrdu) "کسان تصدیق" else "Farmer Verified"
    "CREATE_LAND" -> if (isUrdu) "زمین درج" else "Land Added"
    "VERIFY_LAND" -> if (isUrdu) "زمین تصدیق" else "Land Verified"
    "ISSUE_AGREEMENT" -> if (isUrdu) "معاہدہ جاری" else "Agreement Issued"
    "ACCEPT_AGREEMENT" -> if (isUrdu) "معاہدہ منظور" else "Agreement Accepted"
    "ASSIGN_ADMIN" -> if (isUrdu) "ایڈمن مقرر" else "Role Assigned"
    "REVOKE_ADMIN" -> if (isUrdu) "ایڈمن منسوخ" else "Role Revoked"
    "USER_STATUS" -> if (isUrdu) "صارف اسٹیٹس" else "User Status"
    "LINK_FARMER" -> if (isUrdu) "کسان لنک" else "Farmer Linked"
    "REGISTER_TUBEWELL" -> if (isUrdu) "ٹیوب ویل درج" else "Tube Well Added"
    "REQUEST_IRRIGATION" -> if (isUrdu) "پانی کی درخواست" else "Water Requested"
    "SCHEDULE_IRRIGATION" -> if (isUrdu) "باری مقرر" else "Water Scheduled"
    "COMPLETE_IRRIGATION" -> if (isUrdu) "آبپاشی مکمل" else "Irrigation Done"
    "REGISTER_CROP" -> if (isUrdu) "فصل درج" else "Crop Registered"
    "RECORD_HARVEST" -> if (isUrdu) "پیداوار درج" else "Harvest Recorded"
    "CREATE_USHR_POLICY" -> if (isUrdu) "عشر پالیسی" else "Ushr Policy"
    "REVERSE_RECEIPT" -> if (isUrdu) "رسید منسوخ" else "Receipt Reversed"
    "LEDGER_ENTRY" -> if (isUrdu) "مالی اندراج" else "Ledger Entry"
    "CREATE_ANNOUNCEMENT" -> if (isUrdu) "اعلان جاری" else "Notice Posted"
    "UPDATE_ANNOUNCEMENT" -> if (isUrdu) "اعلان ترمیم" else "Notice Updated"
    "TOGGLE_ANNOUNCEMENT" -> if (isUrdu) "اعلان اسٹیٹس" else "Notice Toggled"
    "DELETE_ANNOUNCEMENT" -> if (isUrdu) "اعلان حذف" else "Notice Deleted"
    "UPDATE_BRANDING" -> if (isUrdu) "برانڈنگ اپڈیٹ" else "Branding Updated"
    "RESET_BRANDING" -> if (isUrdu) "برانڈنگ ری سیٹ" else "Branding Reset"
    "UPDATE_IRRIGATION_RULES" -> if (isUrdu) "قواعد اپڈیٹ" else "Rules Updated"
    "RESET_IRRIGATION_RULES" -> if (isUrdu) "قواعد ری سیٹ" else "Rules Reset"
    "UPDATE_MODULE_CONTROL" -> if (isUrdu) "ماڈیول کنٹرول" else "Modules Updated"
    "RESET_MODULE_CONTROL" -> if (isUrdu) "ماڈیول ری سیٹ" else "Modules Reset"
    else -> action.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
}

private fun auditIcon(log: AuditLogEntity): ImageVector = when {
    log.action == "REVERSE_RECEIPT" || log.action == "REVOKE_ADMIN" || log.action == "DELETE_ANNOUNCEMENT" -> Icons.Filled.HistoryToggleOff
    log.entityType == "admin_access" -> Icons.Filled.AdminPanelSettings
    log.entityType == "finance" -> Icons.Filled.AccountBalance
    log.entityType == "receipt" -> Icons.Filled.ReceiptLong
    log.entityType == "inventory" -> Icons.Filled.Warehouse
    log.entityType == "farmer" || log.entityType == "land_parcel" || log.entityType == "agreement" -> Icons.Filled.VerifiedUser
    log.entityType == "irrigation" || log.entityType == "tube_well" -> Icons.Filled.WaterDrop
    log.entityType == "crop" || log.entityType == "harvest" -> Icons.Filled.Eco
    log.entityType == "ushr_policy" || log.entityType == "ushr_assessment" -> Icons.Filled.VolunteerActivism
    log.entityType == "announcement" -> Icons.Filled.Campaign
    log.entityType == "trust_branding" || log.entityType == "irrigation_rules" || log.entityType == "module_control" -> Icons.Filled.Tune
    else -> Icons.Filled.History
}

@Composable
private fun auditAccentColor(log: AuditLogEntity): Color = when {
    log.action == "REVERSE_RECEIPT" || log.action == "REVOKE_ADMIN" || log.action == "DELETE_ANNOUNCEMENT" -> MaterialTheme.colorScheme.error
    log.entityType == "admin_access" -> MaterialTheme.colorScheme.primary
    log.entityType == "finance" || log.entityType == "receipt" -> MaterialTheme.colorScheme.secondary
    log.entityType == "irrigation" || log.entityType == "tube_well" -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogScreen(
    state: AwiemsSessionUiState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val isUrdu = strings.isUrdu

    var searchQuery by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf(AuditDateFilter.ALL) }
    var categoryFilter by remember { mutableStateOf(AuditCategoryFilter.ALL) }
    var customDayStartMillis by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedLog by remember { mutableStateOf<AuditLogEntity?>(null) }

    val todayStart = remember { startOfDayLocal(System.currentTimeMillis()) }
    val todayCount = remember(state.auditLogs, todayStart) {
        state.auditLogs.count { it.createdAtMillis >= todayStart }
    }
    val uniqueActors = remember(state.auditLogs) {
        state.auditLogs.map { it.actorUid }.toSet().size
    }

    val actorMap = remember(state.auditLogs, state.allUsers, state.adminRecords, state.userProfile, isUrdu) {
        state.auditLogs.map { it.actorUid }.distinct().associateWith { uid ->
            resolveAuditActor(uid, state, isUrdu)
        }
    }

    val filteredLogs = remember(state.auditLogs, searchQuery, dateFilter, categoryFilter, customDayStartMillis, actorMap, isUrdu) {
        val q = searchQuery.trim().lowercase()
        val now = System.currentTimeMillis()
        state.auditLogs.filter { log ->
            val matchesDate = when (dateFilter) {
                AuditDateFilter.ALL -> true
                AuditDateFilter.TODAY -> log.createdAtMillis >= todayStart
                AuditDateFilter.LAST_7 -> log.createdAtMillis >= now - (7L * 24 * 60 * 60 * 1000)
                AuditDateFilter.LAST_30 -> log.createdAtMillis >= now - (30L * 24 * 60 * 60 * 1000)
                AuditDateFilter.CUSTOM -> {
                    val start = customDayStartMillis
                    if (start == null) true
                    else log.createdAtMillis >= start && log.createdAtMillis < start + (24L * 60 * 60 * 1000)
                }
            }
            if (!matchesDate) return@filter false
            if (!matchesCategory(log, categoryFilter)) return@filter false
            if (q.isEmpty()) return@filter true

            val actor = actorMap[log.actorUid]
            val localizedAction = localizeAuditAction(log.action, isUrdu).lowercase()
            log.summary.lowercase().contains(q) ||
                log.action.lowercase().contains(q) ||
                localizedAction.contains(q) ||
                log.entityType.lowercase().contains(q) ||
                log.entityId.lowercase().contains(q) ||
                log.actorUid.lowercase().contains(q) ||
                (actor?.displayName?.lowercase()?.contains(q) == true) ||
                (actor?.subtitle?.lowercase()?.contains(q) == true)
        }
    }

    fun copyText(label: String, value: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    fun shareFilteredReport() {
        val lines = buildString {
            appendLine("${state.trustBranding.trustName} — Audit Log Report")
            appendLine("Entries: ${filteredLogs.size} | Filter: ${dateFilter.labelEn} / ${categoryFilter.labelEn}")
            appendLine("----------------------------------------")
            filteredLogs.take(200).forEach { log ->
                val actor = actorMap[log.actorUid]?.displayName ?: log.actorUid
                appendLine("[${formatAuditTimestamp(log.createdAtMillis)}] ${log.action} • $actor")
                appendLine("  ${log.summary}")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${state.trustBranding.trustName} Audit Log Report")
            putExtra(Intent.EXTRA_TEXT, lines)
        }
        context.startActivity(Intent.createChooser(intent, if (isUrdu) "آڈٹ رپورٹ شیئر کریں" else "Share Audit Report"))
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Summary Card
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
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = filteredLogs.size.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isUrdu) "نتائج" else "Showing",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column {
                        Text(
                            text = todayCount.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isUrdu) "آج کے" else "Today",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column {
                        Text(
                            text = uniqueActors.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = if (isUrdu) "ایڈمنز/افراد" else "Actors",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { shareFilteredReport() },
                    enabled = filteredLogs.isNotEmpty(),
                    modifier = Modifier.testTag("share_audit_report_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = if (isUrdu) "رپورٹ شیئر کریں" else "Share Audit Report"
                    )
                }
            }
        }

        // Search Input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isUrdu) "صاف کریں" else "Clear search"
                        )
                    }
                }
            },
            placeholder = {
                Text(
                    text = if (isUrdu) "نام، ای میل، ایکشن یا تفصیل تلاش کریں..." else "Search admin, action, farmer, receipt...",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("audit_search_input")
        )

        Spacer(Modifier.height(8.dp))

        // Date Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AuditDateFilter.entries.forEach { df ->
                val chipLabel = if (df == AuditDateFilter.CUSTOM && dateFilter == AuditDateFilter.CUSTOM && customDayStartMillis != null) {
                    formatAuditDateShort(customDayStartMillis!!)
                } else {
                    if (isUrdu) df.labelUr else df.labelEn
                }
                FilterChip(
                    selected = dateFilter == df,
                    onClick = {
                        if (df == AuditDateFilter.CUSTOM) {
                            showDatePicker = true
                        } else {
                            dateFilter = df
                            customDayStartMillis = null
                        }
                    },
                    leadingIcon = if (df == AuditDateFilter.CUSTOM) {
                        {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    label = { Text(chipLabel, maxLines = 1) },
                    modifier = Modifier.testTag("audit_date_${df.name.lowercase()}")
                )
            }
        }

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AuditCategoryFilter.entries.forEach { cf ->
                FilterChip(
                    selected = categoryFilter == cf,
                    onClick = { categoryFilter = cf },
                    label = { Text(if (isUrdu) cf.labelUr else cf.labelEn, maxLines = 1) },
                    modifier = Modifier.testTag("audit_cat_${cf.name.lowercase()}")
                )
            }
        }

        // Active List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filteredLogs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.History,
                        title = if (isUrdu) "کوئی ریکارڈ نہیں ملا" else "No Audit Records Found",
                        message = if (state.auditLogs.isEmpty()) {
                            if (isUrdu) "کسان تصدیق، کردار کی تبدیلی، مالی اندراج اور رسید منسوخی کی تمام تاریخ یہاں محفوظ ہوگی۔"
                            else "All farmer verifications, role changes, ledger entries, grain movements, and receipt reversals will appear here."
                        } else {
                            if (isUrdu) "منتخب تلاش یا تاریخ کے فلٹر کے مطابق کوئی ریکارڈ نہیں ملا۔"
                            else "No records match the current search, date, or category filter."
                        },
                        ctaLabel = if (searchQuery.isNotEmpty() || dateFilter != AuditDateFilter.ALL || categoryFilter != AuditCategoryFilter.ALL) {
                            if (isUrdu) "فلٹرز صاف کریں" else "Clear Filters"
                        } else null,
                        onCtaClick = if (searchQuery.isNotEmpty() || dateFilter != AuditDateFilter.ALL || categoryFilter != AuditCategoryFilter.ALL) {
                            {
                                searchQuery = ""
                                dateFilter = AuditDateFilter.ALL
                                categoryFilter = AuditCategoryFilter.ALL
                                customDayStartMillis = null
                            }
                        } else null
                    )
                }
            } else {
                items(filteredLogs, key = { it.id }) { log ->
                    val actor = actorMap[log.actorUid] ?: resolveAuditActor(log.actorUid, state, isUrdu)
                    val accent = auditAccentColor(log)
                    ElevatedCard(
                        onClick = { selectedLog = log },
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audit_log_card_${log.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = accent.copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = auditIcon(log),
                                        contentDescription = localizeAuditAction(log.action, isUrdu),
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = accent.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = localizeAuditAction(log.action, isUrdu),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = formatAuditTimestamp(log.createdAtMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = log.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = actor.displayName + if (actor.subtitle.isNotBlank() && actor.subtitle != actor.displayName) " (${actor.subtitle})" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = customDayStartMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { pickedUtc ->
                            customDayStartMillis = utcDatePickerToLocalDayStart(pickedUtc)
                            dateFilter = AuditDateFilter.CUSTOM
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(if (isUrdu) "منتخب کریں" else "Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancelLabel)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    selectedLog?.let { log ->
        val actor = actorMap[log.actorUid] ?: resolveAuditActor(log.actorUid, state, isUrdu)
        AlertDialog(
            onDismissRequest = { selectedLog = null },
            title = {
                Text(localizeAuditAction(log.action, isUrdu))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = log.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    HorizontalDivider()
                    AuditDetailRow(
                        label = if (isUrdu) "وقت اور تاریخ" else "Timestamp",
                        value = formatAuditTimestamp(log.createdAtMillis)
                    )
                    AuditDetailRow(
                        label = if (isUrdu) "ذمہ دار" else "Actor",
                        value = actor.displayName + if (actor.subtitle.isNotBlank() && actor.subtitle != actor.displayName) "\n${actor.subtitle}" else ""
                    )
                    AuditDetailRow(
                        label = if (isUrdu) "ایکشن کوڈ" else "Action Code",
                        value = log.action,
                        mono = true
                    )
                    AuditDetailRow(
                        label = if (isUrdu) "ماڈیول / آئی ڈی" else "Entity",
                        value = "${log.entityType} • ${log.entityId}",
                        mono = true
                    )
                    AuditDetailRow(
                        label = if (isUrdu) "آڈٹ آئی ڈی" else "Audit ID",
                        value = log.id,
                        mono = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { copyText("Actor UID", actor.uid) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy UID",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isUrdu) "UID کاپی کریں" else "Copy Actor UID")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedLog = null }) {
                    Text(if (isUrdu) "بند کریں" else "Close")
                }
            }
        )
    }
}

@Composable
private fun AuditDetailRow(
    label: String,
    value: String,
    mono: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (mono) FontFamily.Monospace else null
        )
    }
}
