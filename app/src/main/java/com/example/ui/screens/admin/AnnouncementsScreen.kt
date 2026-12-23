package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AnnouncementEntity
import com.example.domain.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalStrings
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ANNOUNCEMENT_PRIORITIES = listOf("NORMAL", "IMPORTANT", "URGENT")

fun localizeAnnouncementPriority(priority: String, isUrdu: Boolean): String = when (priority) {
    "URGENT" -> if (isUrdu) "فوری" else "Urgent"
    "IMPORTANT" -> if (isUrdu) "اہم" else "Important"
    else -> if (isUrdu) "عام" else "Normal"
}

private fun formatNoticeTime(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(millis))
}

@Composable
private fun priorityIcon(priority: String): ImageVector = when (priority) {
    "URGENT" -> Icons.Filled.PriorityHigh
    "IMPORTANT" -> Icons.Filled.NotificationsActive
    else -> Icons.Filled.Campaign
}

@Composable
private fun priorityContainerColor(priority: String): Color = when (priority) {
    "URGENT" -> MaterialTheme.colorScheme.errorContainer
    "IMPORTANT" -> MaterialTheme.colorScheme.secondaryContainer
    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
}

@Composable
private fun priorityAccentColor(priority: String): Color = when (priority) {
    "URGENT" -> MaterialTheme.colorScheme.error
    "IMPORTANT" -> MaterialTheme.colorScheme.secondary
    else -> MaterialTheme.colorScheme.primary
}

@Composable
fun AnnouncementBannerCard(
    item: AnnouncementEntity,
    isUrdu: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = priorityAccentColor(item.priority)
    val bg = priorityContainerColor(item.priority)
    val onBg = when (item.priority) {
        "URGENT" -> MaterialTheme.colorScheme.onErrorContainer
        "IMPORTANT" -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("farmer_notice_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = priorityIcon(item.priority),
                            contentDescription = localizeAnnouncementPriority(item.priority, isUrdu),
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = localizeAnnouncementPriority(item.priority, isUrdu),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatNoticeTime(item.updatedAtMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = onBg.copy(alpha = 0.72f)
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = onBg
            )
            Text(
                text = item.message,
                style = MaterialTheme.typography.bodyMedium,
                color = onBg.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
fun AnnouncementsScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isUrdu = strings.isUrdu
    val isSuperAdmin = state.role == UserRole.SUPER_ADMIN

    var filterMode by remember { mutableIntStateOf(0) } // 0=All, 1=Active, 2=Hidden
    var showComposeDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<AnnouncementEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<AnnouncementEntity?>(null) }

    val activeCount = remember(state.announcements) { state.announcements.count { it.active } }
    val urgentCount = remember(state.announcements) { state.announcements.count { it.active && it.priority == "URGENT" } }

    val filteredItems = remember(state.announcements, filterMode) {
        when (filterMode) {
            1 -> state.announcements.filter { it.active }
            2 -> state.announcements.filter { !it.active }
            else -> state.announcements
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (isSuperAdmin) {
                ExtendedFloatingActionButton(
                    onClick = { showComposeDialog = true },
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = if (isUrdu) "نیا اعلان" else "Post Notice"
                        )
                    },
                    text = { Text(if (isUrdu) "نیا اعلان" else "Post Notice") },
                    modifier = Modifier.testTag("post_announcement_fab")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Summary Header Card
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
                                text = state.announcements.size.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isUrdu) "کل" else "Total",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column {
                            Text(
                                text = activeCount.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isUrdu) "فعال" else "Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column {
                            Text(
                                text = urgentCount.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (urgentCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isUrdu) "فوری" else "Urgent",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { viewModel.refreshAnnouncements() },
                        modifier = Modifier.testTag("refresh_announcements_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = if (isUrdu) "تازہ کریں" else "Refresh Notice Board"
                        )
                    }
                }
            }

            if (!isSuperAdmin) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    ),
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
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Read only",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = if (isUrdu) {
                                "صرف سپر ایڈمن اعلانات شائع، ترمیم یا حذف کر سکتا ہے۔"
                            } else {
                                "Read-only view. Only Super Administrator can post, edit, or delete notices."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterMode == 0,
                    onClick = { filterMode = 0 },
                    label = { Text(if (isUrdu) "سب (${state.announcements.size})" else "All (${state.announcements.size})") },
                    modifier = Modifier.testTag("filter_notices_all")
                )
                FilterChip(
                    selected = filterMode == 1,
                    onClick = { filterMode = 1 },
                    label = { Text(if (isUrdu) "فعال ($activeCount)" else "Active ($activeCount)") },
                    modifier = Modifier.testTag("filter_notices_active")
                )
                val hiddenCount = state.announcements.size - activeCount
                FilterChip(
                    selected = filterMode == 2,
                    onClick = { filterMode = 2 },
                    label = { Text(if (isUrdu) "پوشیدہ ($hiddenCount)" else "Hidden ($hiddenCount)") },
                    modifier = Modifier.testTag("filter_notices_hidden")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredItems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Campaign,
                            title = if (isUrdu) "کوئی اعلان موجود نہیں" else "No Announcements Yet",
                            message = if (isSuperAdmin) {
                                if (isUrdu) "کسانوں کے ہوم اسکرین پر اہم اطلاع بھیجنے کے لیے نیا اعلان شامل کریں۔"
                                else "Tap Post Notice to broadcast updates to every farmer's home screen."
                            } else {
                                if (isUrdu) "جب سپر ایڈمن کوئی اعلان جاری کرے گا تو یہاں ظاہر ہوگا۔"
                                else "Published notices from the Super Administrator will appear here."
                            }
                        )
                    }
                } else {
                    items(filteredItems, key = { it.id }) { item ->
                        AdminAnnouncementCard(
                            item = item,
                            isUrdu = isUrdu,
                            canEdit = isSuperAdmin,
                            onEdit = { editingItem = item },
                            onToggleActive = { viewModel.toggleAnnouncementActive(item) },
                            onDelete = { deleteTarget = item }
                        )
                    }
                }
            }
        }
    }

    if (showComposeDialog) {
        AnnouncementEditorDialog(
            isUrdu = isUrdu,
            existing = null,
            onDismiss = { showComposeDialog = false },
            onSave = { title, message, priority ->
                viewModel.createAnnouncement(title, message, priority)
                showComposeDialog = false
            }
        )
    }

    editingItem?.let { current ->
        AnnouncementEditorDialog(
            isUrdu = isUrdu,
            existing = current,
            onDismiss = { editingItem = null },
            onSave = { title, message, priority ->
                viewModel.updateAnnouncement(current, title, message, priority, current.active)
                editingItem = null
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(if (isUrdu) "اعلان حذف کریں؟" else "Delete Announcement?") },
            text = {
                Text(
                    if (isUrdu) "کیا آپ واقعی \"${target.title}\" کو ہمیشہ کے لیے حذف کرنا چاہتے ہیں؟"
                    else "Permanently remove \"${target.title}\" from the Notice Board and all farmers' screens?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAnnouncement(target)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_announcement_button")
                ) {
                    Text(if (isUrdu) "حذف کریں" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }
}

@Composable
private fun AdminAnnouncementCard(
    item: AnnouncementEntity,
    isUrdu: Boolean,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = priorityAccentColor(item.priority)
    val cardBg = if (item.active) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = cardBg),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_notice_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = priorityIcon(item.priority),
                            contentDescription = localizeAnnouncementPriority(item.priority, isUrdu),
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = localizeAnnouncementPriority(item.priority, isUrdu),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (item.active) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = if (item.active) {
                            if (isUrdu) "فعال" else "Live"
                        } else {
                            if (isUrdu) "پوشیدہ" else "Hidden"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (item.active) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatNoticeTime(item.updatedAtMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (item.active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = item.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (canEdit) {
                HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onToggleActive,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("toggle_notice_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (item.active) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (item.active) "Hide notice" else "Publish notice",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (item.active) {
                                if (isUrdu) "چھپائیں" else "Hide"
                            } else {
                                if (isUrdu) "دکھائیں" else "Publish"
                            }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_notice_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = if (isUrdu) "ترمیم کریں" else "Edit notice",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_notice_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = if (isUrdu) "حذف کریں" else "Delete notice",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementEditorDialog(
    isUrdu: Boolean,
    existing: AnnouncementEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, message: String, priority: String) -> Unit
) {
    val strings = LocalStrings.current
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var message by remember { mutableStateOf(existing?.message.orEmpty()) }
    var priority by remember { mutableStateOf(existing?.priority ?: "NORMAL") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) {
                    if (isUrdu) "نیا اعلان جاری کریں" else "Post New Announcement"
                } else {
                    if (isUrdu) "اعلان میں ترمیم" else "Edit Announcement"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        if (it.length <= 120) {
                            title = it
                            validationError = null
                        }
                    },
                    label = { Text(if (isUrdu) "عنوان" else "Headline / Title") },
                    supportingText = { Text("${title.length}/120") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("announcement_title_input")
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = {
                        if (it.length <= 1000) {
                            message = it
                            validationError = null
                        }
                    },
                    label = { Text(if (isUrdu) "پیغام" else "Announcement Message") },
                    supportingText = { Text("${message.length}/1000") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("announcement_message_input")
                )
                Text(
                    text = if (isUrdu) "اہمیت کی سطح" else "Priority Level",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ANNOUNCEMENT_PRIORITIES.forEach { level ->
                        FilterChip(
                            selected = priority == level,
                            onClick = { priority = level },
                            label = {
                                Text(
                                    text = localizeAnnouncementPriority(level, isUrdu),
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("priority_chip_${level.lowercase()}")
                        )
                    }
                }
                validationError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val t = title.trim()
                    val m = message.trim()
                    when {
                        t.length < 2 -> validationError = if (isUrdu) "عنوان کم از کم 2 حروف کا ہونا چاہیے۔" else "Title must be at least 2 characters."
                        m.length < 2 -> validationError = if (isUrdu) "پیغام کم از کم 2 حروف کا ہونا چاہیے۔" else "Message must be at least 2 characters."
                        else -> onSave(t, m, priority)
                    }
                },
                modifier = Modifier.testTag("save_announcement_button")
            ) {
                Text(
                    text = if (existing == null) {
                        if (isUrdu) "شائع کریں" else "Publish"
                    } else {
                        if (isUrdu) "محفوظ کریں" else "Save Changes"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )
}
