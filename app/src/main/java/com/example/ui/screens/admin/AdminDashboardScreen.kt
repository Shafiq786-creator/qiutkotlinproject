package com.example.ui.screens.admin

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.MoneyAndDecimal
import com.example.ui.components.*
import com.example.ui.viewmodel.AwiemsSessionUiState

@Composable
fun AdminDashboardScreen(
    state: AwiemsSessionUiState,
    onNavigate: (String) -> Unit,
    onSyncClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val stats = state.dashboardStats

    // Derived metrics for visual charts
    val requestedCount = state.irrigationRequests.count { it.status == "REQUESTED" }
    val scheduledCount = state.irrigationRequests.count { it.status == "SCHEDULED" || it.status == "IN_PROGRESS" }
    val completedCount = state.irrigationRequests.count { it.status == "COMPLETED" }
    val cancelledCount = state.irrigationRequests.count { it.status == "CANCELLED" }

    val settledUshrCount = state.ushrAssessments.count { it.status == "SETTLED" }
    val partialUshrCount = state.ushrAssessments.count { it.status == "PARTIALLY_COLLECTED" }
    val pendingUshrCount = state.ushrAssessments.count {
        it.status in listOf("DRAFT", "PENDING_APPROVAL", "APPROVED")
    }
    val totalUshrCount = (settledUshrCount + partialUshrCount + pendingUshrCount)
    val ushrCompletionPct = if (totalUshrCount > 0) ((settledUshrCount * 100f) / totalUshrCount).toInt() else 0

    val freeHours = stats.totalFreeIrrigationHours
    val commercialHours = state.irrigationRequests
        .filter { it.serviceType == "COMMERCIAL" && it.status == "COMPLETED" }
        .sumOf { it.actualMinutes } / 60.0
    val totalHours = freeHours + commercialHours

    val restrictedVal = state.financeSummary.restrictedBalanceMinor.coerceAtLeast(0L)
    val unrestrictedVal = state.financeSummary.unrestrictedBalanceMinor.coerceAtLeast(0L)
    val combinedBalance = restrictedVal + unrestrictedVal

    val activeAnnouncements = state.announcements
        .filter { it.active }
        .sortedWith(
            compareBy<com.example.data.local.AnnouncementEntity> {
                when (it.priority) {
                    "URGENT" -> 0
                    "IMPORTANT" -> 1
                    else -> 2
                }
            }.thenByDescending { it.updatedAtMillis }
        )
    val urgentNoticeCount = activeAnnouncements.count { it.priority == "URGENT" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Solar Tube-Well Banner
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_irrigation_banner),
                        contentDescription = "Solar tube well water channel",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xD80A2D1F), Color(0x550A2D1F))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color(0x40FFFFFF),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = localizeRoleLabel(state.role.name, state.role.label, strings.isUrdu),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            SyncStatusPill(
                                isOnline = state.isOnline,
                                pendingCount = state.pendingSyncCount,
                                onSyncClick = onSyncClick
                            )
                        }
                        Column {
                            val bannerTitle = if (state.trustBranding.trustName != "QIUT" && state.trustBranding.trustName.isNotBlank()) {
                                state.trustBranding.trustName
                            } else {
                                "${strings.appTitle} ${strings.operationsTitle}"
                            }
                            val villagePart = state.trustBranding.villageName.takeIf { it.isNotBlank() }?.let { "  •  $it" }.orEmpty()
                            Text(
                                text = bannerTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${strings.seasonLabel}: ${stats.activeSeasonName}  •  ${state.tubeWells.size} ${strings.tubeWellsLabel}$villagePart",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE3F2EB)
                            )
                        }
                    }
                }
            }
        }

        // Active Broadcast Announcements
        if (state.moduleControl.announcementsEnabled && activeAnnouncements.isNotEmpty()) {
            item {
                SectionHeader(
                    title = if (strings.isUrdu) "فعال اعلانات" else "Notice Board",
                    actionLabel = if (strings.isUrdu) "انتظام" else "Manage",
                    onActionClick = { onNavigate("announcements") }
                )
            }
            items(activeAnnouncements.take(3), key = { "dash_notice_${it.id}" }) { notice ->
                AnnouncementBannerCard(
                    item = notice,
                    isUrdu = strings.isUrdu
                )
            }
        }

        // Quick Module Grid
        item {
            val mc = state.moduleControl
            val hubTiles = buildList {
                add(DashboardTileItem(strings.navFarmers, Icons.Filled.Groups, MaterialTheme.colorScheme.primary, "farmers"))
                if (mc.irrigationEnabled) add(DashboardTileItem(strings.navIrrigation, Icons.Filled.WaterDrop, MaterialTheme.colorScheme.tertiary, "irrigation"))
                if (mc.agricultureEnabled) add(DashboardTileItem(strings.navAgriculture, Icons.Filled.Eco, MaterialTheme.colorScheme.primary, "agriculture"))
                if (mc.ushrEnabled) add(DashboardTileItem(strings.navUshr, Icons.Filled.VolunteerActivism, MaterialTheme.colorScheme.secondary, "ushr"))
                if (mc.inventoryEnabled) add(DashboardTileItem(strings.navInventory, Icons.Filled.Warehouse, MaterialTheme.colorScheme.secondary, "inventory"))
                if (mc.financeEnabled) add(DashboardTileItem(strings.navFinance, Icons.Filled.AccountBalance, MaterialTheme.colorScheme.primary, "finance"))
                if (mc.receiptsEnabled) add(DashboardTileItem(strings.navReceipts, Icons.Filled.QrCode2, MaterialTheme.colorScheme.tertiary, "receipts"))
                add(DashboardTileItem(strings.navSettings, Icons.Filled.Settings, MaterialTheme.colorScheme.onSurfaceVariant, "settings"))
            }
            SectionHeader(title = strings.operationsHub)
            Spacer(Modifier.height(8.dp))
            hubTiles.chunked(4).forEachIndexed { rowIdx, rowItems ->
                if (rowIdx > 0) Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { tile ->
                        QuickActionTile(
                            label = tile.label,
                            icon = tile.icon,
                            accent = tile.accent,
                            onClick = { onNavigate(tile.route) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(4 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedCard(
                onClick = { onNavigate("admins") },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = strings.adminsAndUsers,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.adminsAndUsers,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${state.adminRecords.size + 1} ${strings.adminsTab} • ${state.allUsers.size} ${strings.usersTab}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = strings.adminsAndUsers
                    )
                }
            }
            if (state.moduleControl.announcementsEnabled) {
                Spacer(Modifier.height(10.dp))
                OutlinedCard(
                    onClick = { onNavigate("announcements") },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = if (strings.isUrdu) "اعلانات بورڈ" else "Notice Board",
                            tint = if (urgentNoticeCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isUrdu) "اعلانات بورڈ (نوٹس بورڈ)" else "Broadcast Announcements",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (strings.isUrdu) {
                                    "${activeAnnouncements.size} فعال • ${state.announcements.size} کل اعلانات"
                                } else {
                                    "${activeAnnouncements.size} active • ${state.announcements.size} total notices"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (urgentNoticeCount > 0) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.error
                            ) {
                                Text(
                                    text = if (strings.isUrdu) "$urgentNoticeCount فوری" else "$urgentNoticeCount urgent",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = if (strings.isUrdu) "اعلانات بورڈ کھولیں" else "Open Notice Board"
                        )
                    }
                }
            }
        }

        // Visual Analytics & Charts
        item {
            SectionHeader(title = strings.analyticsTitle)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FundDonutChartCard(
                    title = strings.fundAllocationTitle,
                    subtitle = strings.fundAllocationSubtitle,
                    centerLabel = strings.totalBalance,
                    centerValue = MoneyAndDecimal.formatMinor(combinedBalance),
                    segments = listOf(
                        ChartSegment(
                            label = strings.restrictedFund,
                            value = restrictedVal.toFloat(),
                            color = MaterialTheme.colorScheme.primary,
                            formattedValue = MoneyAndDecimal.formatMinor(state.financeSummary.restrictedBalanceMinor)
                        ),
                        ChartSegment(
                            label = strings.unrestrictedFund,
                            value = unrestrictedVal.toFloat(),
                            color = MaterialTheme.colorScheme.secondary,
                            formattedValue = MoneyAndDecimal.formatMinor(state.financeSummary.unrestrictedBalanceMinor)
                        )
                    ),
                    emptyHint = strings.fundEmptyHint
                )

                SegmentedBarCard(
                    title = strings.waterQueuePipeline,
                    badgeText = "${state.irrigationRequests.size}",
                    segments = listOf(
                        ChartSegment(
                            label = strings.requestedLabel,
                            value = requestedCount.toFloat(),
                            color = MaterialTheme.colorScheme.secondary,
                            formattedValue = requestedCount.toString()
                        ),
                        ChartSegment(
                            label = strings.scheduledLabel,
                            value = scheduledCount.toFloat(),
                            color = MaterialTheme.colorScheme.tertiary,
                            formattedValue = scheduledCount.toString()
                        ),
                        ChartSegment(
                            label = strings.completedLabel,
                            value = completedCount.toFloat(),
                            color = MaterialTheme.colorScheme.primary,
                            formattedValue = completedCount.toString()
                        ),
                        ChartSegment(
                            label = strings.cancelledLabel,
                            value = cancelledCount.toFloat(),
                            color = MaterialTheme.colorScheme.error,
                            formattedValue = cancelledCount.toString()
                        )
                    )
                )

                SegmentedBarCard(
                    title = strings.ushrProgressTitle,
                    badgeText = "$ushrCompletionPct%",
                    segments = listOf(
                        ChartSegment(
                            label = strings.settledLabel,
                            value = settledUshrCount.toFloat(),
                            color = MaterialTheme.colorScheme.primary,
                            formattedValue = settledUshrCount.toString()
                        ),
                        ChartSegment(
                            label = localizeStatus("PARTIALLY_COLLECTED", strings.isUrdu),
                            value = partialUshrCount.toFloat(),
                            color = MaterialTheme.colorScheme.tertiary,
                            formattedValue = partialUshrCount.toString()
                        ),
                        ChartSegment(
                            label = strings.pendingVerifications,
                            value = pendingUshrCount.toFloat(),
                            color = MaterialTheme.colorScheme.secondary,
                            formattedValue = pendingUshrCount.toString()
                        )
                    )
                )

                SegmentedBarCard(
                    title = strings.irrigationHoursMix,
                    badgeText = String.format("%.1f h", totalHours),
                    segments = listOf(
                        ChartSegment(
                            label = strings.freeLabel,
                            value = freeHours.toFloat(),
                            color = MaterialTheme.colorScheme.primary,
                            formattedValue = String.format("%.1f h", freeHours)
                        ),
                        ChartSegment(
                            label = strings.commercialLabel,
                            value = commercialHours.toFloat(),
                            color = MaterialTheme.colorScheme.secondary,
                            formattedValue = String.format("%.1f h", commercialHours)
                        )
                    )
                )
            }
        }

        // KPI Grid (2 columns)
        item {
            SectionHeader(title = strings.liveMetrics)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = strings.totalFarmers,
                        value = stats.totalFarmers.toString(),
                        subtitle = "${stats.activeParticipants} ${strings.participants}",
                        icon = Icons.Filled.People,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = strings.totalLand,
                        value = String.format("%.1f ac", stats.totalLandAcresEquivalent),
                        subtitle = "${stats.pendingFarmerVerifications} ${strings.pendingVerifications}",
                        icon = Icons.Filled.Terrain,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = strings.activeRequests,
                        value = stats.activeIrrigationRequests.toString(),
                        subtitle = String.format("%.1f %s", stats.totalFreeIrrigationHours, strings.freeWaterHours),
                        icon = Icons.Filled.Schedule,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = strings.commercialRevenue,
                        value = MoneyAndDecimal.formatMinor(stats.paidIrrigationRevenueMinor),
                        subtitle = "${stats.completedIrrigationSessions} ${strings.completedSessions}",
                        icon = Icons.Filled.Payments,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = strings.ushrCashCollected,
                        value = MoneyAndDecimal.formatMinor(stats.totalCashCollectedMinor),
                        subtitle = "${stats.pendingUshrAssessments} ${strings.pendingAssessments}",
                        icon = Icons.Filled.Savings,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = strings.produceInStore,
                        value = String.format("%.1f kg", stats.totalProduceReceivedKg),
                        subtitle = "${state.inventoryBalances.size}",
                        icon = Icons.Filled.Inventory2,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Recent Activity / Audit Trail
        item {
            SectionHeader(
                title = strings.recentAudit,
                actionLabel = if (strings.isUrdu) "مکمل دیکھیں" else "View All",
                onActionClick = { onNavigate("audit_logs") }
            )
        }

        if (state.auditLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.History,
                    title = strings.readyOnboardingTitle,
                    message = strings.readyOnboardingMsg,
                    ctaLabel = strings.registerFirstFarmer,
                    onCtaClick = { onNavigate("farmers") }
                )
            }
        } else {
            items(state.auditLogs.take(6), key = { it.id }) { log ->
                OutlinedCard(
                    onClick = { onNavigate("audit_logs") },
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatusBadge(log.action.take(14))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                MoneyAndDecimal.formatDateTime(log.createdAtMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class DashboardTileItem(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accent: Color,
    val route: String
)
