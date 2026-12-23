package com.example.ui.screens.farmer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MoneyAndDecimal
import com.example.data.local.ParticipationAgreementEntity
import com.example.domain.calculator.UshrCalculator
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.LocalStrings
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.localizeStatus
import com.example.ui.screens.admin.AnnouncementBannerCard
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun FarmerHomeScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val profile = state.farmers.firstOrNull()
    var pendingAgreementModal by remember { mutableStateOf<ParticipationAgreementEntity?>(null) }
    val pendingAgr = state.agreements.firstOrNull { it.status == "ISSUED" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                profile?.fullName ?: state.userProfile?.displayName ?: strings.farmerPortal,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                profile?.let { "${it.farmerCode} • ${it.village}" }
                                    ?: strings.awaitingLinkage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        StatusBadge(profile?.participationStatus ?: "PENDING")
                    }
                    if (profile == null) {
                        Text(
                            "${strings.shareEmailPrompt} (${state.userProfile?.email ?: ""})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        if (state.moduleControl.announcementsEnabled && state.announcements.isNotEmpty()) {
            item {
                SectionHeader(
                    title = if (strings.isUrdu) "اہم اعلانات" else "Notice Board"
                )
            }
            items(state.announcements.take(5), key = { "notice_${it.id}" }) { notice ->
                AnnouncementBannerCard(
                    item = notice,
                    isUrdu = strings.isUrdu
                )
            }
        }

        if (pendingAgr != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "${strings.actionRequiredAgreement} v${pendingAgr.version}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(pendingAgr.contentSnapshot, style = MaterialTheme.typography.bodyMedium)
                        Button(
                            onClick = { pendingAgreementModal = pendingAgr },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(strings.acceptAgreement)
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    title = strings.myLand,
                    value = state.landParcels.size.toString(),
                    subtitle = "${state.landParcels.count { it.verificationStatus == "VERIFIED" }} ${localizeStatus("VERIFIED", strings.isUrdu)}",
                    icon = Icons.Filled.Terrain,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = strings.myWaterRequests,
                    value = state.irrigationRequests.size.toString(),
                    subtitle = "${state.irrigationRequests.count { it.status == "SCHEDULED" }} ${localizeStatus("SCHEDULED", strings.isUrdu)}",
                    icon = Icons.Filled.WaterDrop,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    title = strings.myCrops,
                    value = state.crops.size.toString(),
                    subtitle = "${state.harvests.size} ${strings.harvestsTab}",
                    icon = Icons.Filled.Eco,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = strings.myReceipts,
                    value = state.receipts.size.toString(),
                    subtitle = "${state.ushrAssessments.size} ${strings.assessmentsTab}",
                    icon = Icons.Filled.QrCode2,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(
                title = strings.myRegisteredLand,
                actionLabel = if (state.moduleControl.irrigationEnabled) strings.navIrrigation else null,
                onActionClick = if (state.moduleControl.irrigationEnabled) {
                    { onNavigate("irrigation") }
                } else null
            )
        }
        if (state.landParcels.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Terrain,
                    title = strings.noLandLinkedTitle,
                    message = strings.noLandLinkedMsg
                )
            }
        } else {
            items(state.landParcels, key = { it.id }) { land ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${land.landCode} • ${land.areaValue} ${land.areaUnit}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${land.description} (${land.ownershipType})", style = MaterialTheme.typography.bodyMedium)
                        }
                        StatusBadge(land.verificationStatus)
                    }
                }
            }
        }
    }

    pendingAgreementModal?.let { agr ->
        AlertDialog(
            onDismissRequest = { pendingAgreementModal = null },
            title = { Text("${strings.acceptAgreement} v${agr.version}") },
            text = { Text(agr.contentSnapshot) },
            confirmButton = {
                Button(onClick = {
                    viewModel.acceptAgreement(agr)
                    pendingAgreementModal = null
                }) { Text(strings.acceptAgreement) }
            },
            dismissButton = {
                TextButton(onClick = { pendingAgreementModal = null }) { Text(strings.cancelLabel) }
            }
        )
    }
}

@Composable
fun FarmerIrrigationScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var showRequestDialog by remember { mutableStateOf(false) }
    val farmer = state.farmers.firstOrNull()
    val well = state.tubeWells.firstOrNull()
    val land = state.landParcels.firstOrNull()
    val rules = state.irrigationRules
    val canRequest = farmer != null && well != null && land != null
    val canSubmitNew = canRequest && !rules.waterRequestsPaused

    Scaffold(
        floatingActionButton = {
            if (canSubmitNew) {
                ExtendedFloatingActionButton(
                    onClick = { showRequestDialog = true },
                    icon = { Icon(Icons.Filled.WaterDrop, contentDescription = strings.requestWater) },
                    text = { Text(strings.requestWater) }
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (rules.waterRequestsPaused) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PauseCircle,
                                contentDescription = "Water requests paused",
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = if (strings.isUrdu) {
                                    "ایڈمنسٹریٹر نے نئی پانی کی درخواستیں عارضی طور پر بند کر دی ہیں۔"
                                } else {
                                    "New water requests are currently paused by the administrator."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            } else {
                item {
                    ElevatedCard(
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${rules.operatingHoursText}  •  ${rules.formatHoursRange(strings.isUrdu)}  •  ${rules.formatActiveRate(strings.isUrdu)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = rules.rotationNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!canRequest) {
                item {
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (strings.isUrdu) "پانی کی درخواست سے پہلے ضروری مراحل" else "Setup Required Before Requesting Water",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            SetupChecklistRow(done = farmer != null, label = if (strings.isUrdu) "کسان پروفائل کا گوگل اکاؤنٹ سے لنک" else "Google account linked to Farmer profile")
                            SetupChecklistRow(done = land != null, label = if (strings.isUrdu) "کم از کم ایک زرعی زمین کا اندراج" else "At least one land parcel registered")
                            SetupChecklistRow(done = well != null, label = if (strings.isUrdu) "سولر ٹیوب ویل کا اندراج" else "Solar tube well registered by admin")
                        }
                    }
                }
            }

            if (state.irrigationRequests.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.WaterDrop,
                        title = strings.noIrrigationReqTitle,
                        message = if (farmer == null) strings.awaitingLinkage else strings.noIrrigationReqMsg
                    )
                }
            } else {
                items(state.irrigationRequests, key = { it.id }) { req ->
                    ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${req.requestedMinutes} min • ${localizeStatus(req.serviceType, strings.isUrdu)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusBadge(req.status)
                            }
                            if (req.scheduledSlot.isNotBlank()) {
                                Text(
                                    "${strings.scheduledLabel}: ${req.scheduledSlot} (${req.operatorName})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (req.status == "COMPLETED") {
                                Text("${strings.completedLabel}: ${req.actualMinutes} min", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRequestDialog && farmer != null && well != null && land != null) {
        val defaultHrs = 2.0.coerceIn(rules.minHoursPerRequest, rules.maxHoursPerRequest)
        var hoursText by remember { mutableStateOf(com.example.core.IrrigationRulesConfig.formatCleanDouble(defaultHrs)) }
        var notes by remember { mutableStateOf("") }
        val h = hoursText.toDoubleOrNull() ?: 0.0
        val inRange = h in rules.minHoursPerRequest..rules.maxHoursPerRequest
        val svc = if (farmer.participationStatus == "PARTICIPATING") "FREE_PARTICIPANT" else "COMMERCIAL"
        val commercialBlocked = svc == "COMMERCIAL" && !rules.commercialIrrigationEnabled

        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            title = { Text(strings.requestWater) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${well.name}\n${land.landCode} (${land.areaValue} ${land.areaUnit})")
                    if (svc == "COMMERCIAL") {
                        Text(
                            text = "${if (strings.isUrdu) "کمرشل ریٹ" else "Commercial Rate"}: ${rules.formatActiveRate(strings.isUrdu)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    OutlinedTextField(
                        hoursText,
                        { hoursText = it },
                        isError = !inRange,
                        label = {
                            Text(
                                if (strings.isUrdu) "مطلوبہ گھنٹے (${rules.formatHoursRange(isUrdu = true)}) *"
                                else "Hours (${rules.formatHoursRange(isUrdu = false)}) *"
                            )
                        },
                        singleLine = true
                    )
                    if (commercialBlocked) {
                        Text(
                            text = if (strings.isUrdu) "کمرشل آبپاشی فی الحال بند ہے۔" else "Commercial irrigation requests are currently disabled.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    OutlinedTextField(
                        notes,
                        { notes = it },
                        label = { Text(if (strings.isUrdu) "فصل / نوٹس" else "Crop / Notes") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(enabled = inRange && !commercialBlocked, onClick = {
                    val minutes = kotlin.math.round(h * 60.0).toInt().coerceIn(1, 1440)
                    viewModel.submitIrrigationRequest(farmer.id, farmer.farmerUid, land.id, "", well.id, svc, minutes, notes)
                    showRequestDialog = false
                }) { Text(strings.submitLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showRequestDialog = false }) { Text(strings.cancelLabel) }
            }
        )
    }
}

@Composable
private fun SetupChecklistRow(done: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = label,
            tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun FarmerCropsScreen(state: AwiemsSessionUiState, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader("${strings.myCrops} (${state.crops.size})") }
        if (state.crops.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.Eco, strings.noCropsTitle, strings.noCropsMsg) }
        } else {
            items(state.crops, key = { it.id }) { c ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("${c.cropName} (${c.seasonName})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${c.cultivatedArea} ${c.areaUnit}", style = MaterialTheme.typography.bodyMedium)
                        }
                        StatusBadge(c.status)
                    }
                }
            }
        }
        item { SectionHeader("${strings.myHarvests} (${state.harvests.size})") }
        items(state.harvests, key = { it.id }) { h ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("${h.cropName}: ${MoneyAndDecimal.formatDecimal(h.quantityDecimal, h.unit)}", style = MaterialTheme.typography.titleMedium)
                        Text(MoneyAndDecimal.formatTimestamp(h.createdAtMillis), style = MaterialTheme.typography.labelSmall)
                    }
                    StatusBadge(h.verificationStatus)
                }
            }
        }
    }
}

@Composable
fun FarmerContributionsScreen(state: AwiemsSessionUiState, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader(strings.myUshrAssessments) }
        if (state.ushrAssessments.isEmpty()) {
            item { EmptyStateCard(Icons.Filled.VolunteerActivism, strings.noAssessmentsTitle, strings.noAssessmentsMsg) }
        } else {
            items(state.ushrAssessments, key = { it.id }) { a ->
                ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${a.cropName} • v${a.policyVersion}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusBadge(a.status)
                        }
                        Text("${UshrCalculator.formatRatePercent(a.rateBps)}  •  ${a.assessedQuantityDecimal} ${a.unit}", style = MaterialTheme.typography.bodyMedium)
                        Text("${strings.settledLabel}: ${a.collectedQuantityDecimal} ${a.unit}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
