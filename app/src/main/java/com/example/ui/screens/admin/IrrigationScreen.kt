package com.example.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SolarPower
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MoneyAndDecimal
import com.example.data.local.IrrigationRequestEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalStrings
import com.example.ui.components.StatusBadge
import com.example.ui.components.localizeStatus
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun IrrigationScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddWell by remember { mutableStateOf(false) }
    var showNewRequest by remember { mutableStateOf(false) }
    var scheduleTarget by remember { mutableStateOf<IrrigationRequestEntity?>(null) }
    var completeTarget by remember { mutableStateOf<IrrigationRequestEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { if (selectedTab == 0) showNewRequest = true else showAddWell = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = strings.newRequest) },
                text = { Text(if (selectedTab == 0) strings.newRequest else strings.addTubeWell) }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("${strings.queueTab} (${state.irrigationRequests.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("${strings.tubeWellsTab} (${state.tubeWells.size})") })
            }

            val rules = state.irrigationRules
            Surface(
                color = if (rules.waterRequestsPaused) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${rules.operatingHoursText}  •  ${rules.formatHoursRange(strings.isUrdu)}  •  ${rules.formatActiveRate(strings.isUrdu)}" +
                        if (rules.waterRequestsPaused) (if (strings.isUrdu) "  •  بند" else "  •  PAUSED") else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (rules.waterRequestsPaused) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.irrigationRequests.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.WaterDrop,
                                title = if (strings.isUrdu) "آبپاشی کی قطار خالی ہے" else "Irrigation Queue Empty",
                                message = if (strings.isUrdu) "شریک کسانوں کو مفت سولر پانی یا کمرشل درخواستیں یہاں سے شیڈول کریں۔" else "Schedule participating farmers for free solar water or commercial requests at the configured hourly rate.",
                                ctaLabel = strings.newRequest,
                                onCtaClick = { showNewRequest = true }
                            )
                        }
                    } else {
                        items(state.irrigationRequests, key = { it.id }) { req ->
                            val farmerName = state.farmers.firstOrNull { it.id == req.farmerId }?.fullName ?: req.farmerId
                            val landCode = state.landParcels.firstOrNull { it.id == req.landId }?.landCode ?: req.landId
                            ElevatedCard(
                                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("$farmerName • $landCode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        StatusBadge(req.status)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatusBadge(req.serviceType)
                                        Text("Requested: ${req.requestedMinutes} min", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    if (req.scheduledSlot.isNotBlank()) {
                                        Text("Slot: ${req.scheduledSlot}  •  Operator: ${req.operatorName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (req.status == "COMPLETED") {
                                        Text(
                                            "Actual: ${req.actualMinutes} min  •  Fee: ${if (req.feeMinor > 0) MoneyAndDecimal.formatMinor(req.feeMinor) else "FREE (Participant)"}",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (req.status == "REQUESTED") {
                                            Button(onClick = { scheduleTarget = req }, modifier = Modifier.heightIn(min = 48.dp)) {
                                                Text(strings.scheduleLabel)
                                            }
                                        }
                                        if (req.status in listOf("REQUESTED", "SCHEDULED", "IN_PROGRESS")) {
                                            FilledTonalButton(onClick = { completeTarget = req }, modifier = Modifier.heightIn(min = 48.dp)) {
                                                Text(strings.recordCompleteLabel)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.tubeWells.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.SolarPower,
                                title = if (strings.isUrdu) "کوئی سولر ٹیوب ویل رجسٹر نہیں" else "No Solar Tube Well Registered",
                                message = if (strings.isUrdu) "اپنے گاؤں کے سولر ٹیوب ویل کی گنجائش اور کمرشل فی گھنٹہ ریٹ درج کریں۔" else "Register your village solar-powered tube well with its kW capacity and commercial hourly rate.",
                                ctaLabel = strings.addTubeWell,
                                onCtaClick = { showAddWell = true }
                            )
                        }
                    } else {
                        items(state.tubeWells, key = { it.id }) { well ->
                            ElevatedCard(
                                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(well.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        StatusBadge(well.status)
                                    }
                                    Text("Village: ${well.village}  •  Solar Capacity: ${well.solarCapacityKw} kW", style = MaterialTheme.typography.bodyMedium)
                                    Text("Commercial Rate: ${MoneyAndDecimal.formatMinor(well.commercialRateMinorPerHour, well.currency)} / hour", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddWell) {
        AddTubeWellDialog(
            defaultRatePkr = state.irrigationRules.defaultCommercialRatePkr,
            onDismiss = { showAddWell = false },
            onSave = { name, village, kw, rate ->
                viewModel.registerTubeWell(name, village, kw, rate)
                showAddWell = false
            }
        )
    }

    if (showNewRequest) {
        NewIrrigationRequestDialog(
            state = state,
            onDismiss = { showNewRequest = false },
            onSave = { fId, fUid, lId, cId, wId, type, min, notes ->
                viewModel.submitIrrigationRequest(fId, fUid, lId, cId, wId, type, min, notes)
                showNewRequest = false
            }
        )
    }

    scheduleTarget?.let { req ->
        var slot by remember { mutableStateOf("Tomorrow 07:00 AM") }
        var operator by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { scheduleTarget = null },
            title = { Text("Schedule Water Slot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(slot, { slot = it }, label = { Text("Scheduled Time Slot *") }, singleLine = true)
                    OutlinedTextField(operator, { operator = it }, label = { Text("Operator Name *") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = slot.isNotBlank() && operator.isNotBlank(), onClick = {
                    viewModel.scheduleIrrigation(req, slot, operator)
                    scheduleTarget = null
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { scheduleTarget = null }) { Text("Cancel") } }
        )
    }

    completeTarget?.let { req ->
        var minutesText by remember { mutableStateOf(req.requestedMinutes.toString()) }
        AlertDialog(
            onDismissRequest = { completeTarget = null },
            title = { Text("Complete Irrigation Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Service type: ${req.serviceType}. Commercial sessions automatically generate a receipt and ledger revenue entry.")
                    OutlinedTextField(minutesText, { minutesText = it }, label = { Text("Actual Operating Minutes *") }, singleLine = true)
                }
            },
            confirmButton = {
                val mins = minutesText.toIntOrNull() ?: 0
                Button(enabled = mins > 0, onClick = {
                    viewModel.completeIrrigation(req, mins)
                    completeTarget = null
                }) { Text("Complete") }
            },
            dismissButton = { TextButton(onClick = { completeTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AddTubeWellDialog(
    defaultRatePkr: String,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, String) -> Unit
) {
    var name by remember { mutableStateOf("Solar Tube Well #1") }
    var village by remember { mutableStateOf("") }
    var kw by remember { mutableStateOf("15") }
    var rate by remember(defaultRatePkr) { mutableStateOf(defaultRatePkr) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Solar Tube Well") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Tube Well Name *") }, singleLine = true)
                OutlinedTextField(village, { village = it }, label = { Text("Village *") }, singleLine = true)
                OutlinedTextField(kw, { kw = it }, label = { Text("Solar Capacity (kW) *") }, singleLine = true)
                OutlinedTextField(rate, { rate = it }, label = { Text("Commercial Rate (PKR / hr) *") }, singleLine = true)
            }
        },
        confirmButton = {
            val kwVal = kw.toDoubleOrNull() ?: 0.0
            Button(enabled = name.isNotBlank() && village.isNotBlank() && kwVal > 0, onClick = { onSave(name, village, kwVal, rate) }) {
                Text("Register")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun NewIrrigationRequestDialog(
    state: AwiemsSessionUiState,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Int, String) -> Unit
) {
    val rules = state.irrigationRules
    val farmer = state.farmers.firstOrNull()
    val well = state.tubeWells.firstOrNull()
    val land = state.landParcels.firstOrNull { it.farmerId == farmer?.id } ?: state.landParcels.firstOrNull()
    val defaultHrs = 2.0.coerceIn(rules.minHoursPerRequest, rules.maxHoursPerRequest)
    var hoursText by remember { mutableStateOf(com.example.core.IrrigationRulesConfig.formatCleanDouble(defaultHrs)) }
    var serviceType by remember { mutableStateOf("FREE_PARTICIPANT") }
    var notes by remember { mutableStateOf("") }
    val hrs = hoursText.toDoubleOrNull() ?: 0.0
    val inRange = hrs in rules.minHoursPerRequest..rules.maxHoursPerRequest

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Irrigation Request") },
        text = {
            if (farmer == null || land == null || well == null) {
                Text("Register at least one farmer, land parcel, and solar tube well before logging an irrigation request.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Farmer: ${farmer.fullName}\nParcel: ${land.landCode}\nWell: ${well.name}", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = serviceType == "FREE_PARTICIPANT", onClick = { serviceType = "FREE_PARTICIPANT" }, label = { Text("Free") })
                        if (rules.commercialIrrigationEnabled) {
                            FilterChip(selected = serviceType == "COMMERCIAL", onClick = { serviceType = "COMMERCIAL" }, label = { Text("Commercial") })
                        }
                    }
                    if (serviceType == "COMMERCIAL") {
                        Text(
                            text = "Rate: ${rules.formatActiveRate(isUrdu = false)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    OutlinedTextField(
                        hoursText,
                        { hoursText = it },
                        isError = !inRange,
                        label = { Text("Hours (${rules.formatHoursRange(isUrdu = false)}) *") },
                        singleLine = true
                    )
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes / Crop stage") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = farmer != null && land != null && well != null && inRange,
                onClick = {
                    val mins = kotlin.math.round(hrs * 60.0).toInt().coerceIn(1, 1440)
                    onSave(farmer!!.id, farmer.farmerUid, land!!.id, "", well!!.id, serviceType, mins, notes)
                }
            ) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
