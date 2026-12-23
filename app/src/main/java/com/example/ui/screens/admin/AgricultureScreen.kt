package com.example.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MoneyAndDecimal
import com.example.data.local.CropRecordEntity
import com.example.domain.model.AreaUnit
import com.example.domain.model.SeasonType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalStrings
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun AgricultureScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSeasonDialog by remember { mutableStateOf(false) }
    var showCropDialog by remember { mutableStateOf(false) }
    var harvestCropTarget by remember { mutableStateOf<CropRecordEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { if (selectedTab == 2) showSeasonDialog = true else showCropDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = strings.addCrop) },
                text = { Text(if (selectedTab == 2) strings.addSeason else strings.addCrop) }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("${strings.cropsTab} (${state.crops.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("${strings.harvestsTab} (${state.harvests.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("${strings.seasonsTab} (${state.seasons.size})") })
            }

            when (selectedTab) {
                0 -> LazyColumn(contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.crops.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.Eco, "No Crops Registered", "Register seasonal crops linked to verified land parcels to track irrigation and staged harvests.") }
                    } else {
                        items(state.crops, key = { it.id }) { crop ->
                            val farmerName = state.farmers.firstOrNull { it.id == crop.farmerId }?.fullName ?: crop.farmerId
                            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${crop.cropName} — ${crop.seasonName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        StatusBadge(crop.status)
                                    }
                                    Text("$farmerName  •  ${crop.cultivatedArea} ${crop.areaUnit}  •  ${crop.seasonType}", style = MaterialTheme.typography.bodyMedium)
                                    OutlinedButton(onClick = { harvestCropTarget = crop }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("+ ${strings.harvestsTab}")
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> LazyColumn(contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.harvests.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.Grass, if (strings.isUrdu) "کوئی پیداوار درج نہیں" else "No Harvest Records", if (strings.isUrdu) "کسی بھی فصل کارڈ سے پیداوار درج کر کے تصدیق کریں۔" else "Record single or staged harvests from any crop card, then verify to make them eligible for Ushr assessment.") }
                    } else {
                        items(state.harvests, key = { it.id }) { h ->
                            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${h.cropName}: ${MoneyAndDecimal.formatDecimal(h.quantityDecimal, h.unit)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        StatusBadge(h.verificationStatus)
                                    }
                                    Text(MoneyAndDecimal.formatTimestamp(h.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (h.verificationStatus == "PENDING") {
                                        Button(onClick = { viewModel.verifyHarvest(h, "VERIFIED") }, modifier = Modifier.heightIn(min = 48.dp)) {
                                            Text(strings.verifyLabel)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> LazyColumn(contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.seasons.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.Eco, "No Agricultural Seasons", "Add Rabi, Kharif, or custom seasons.", "Add Season", { showSeasonDialog = true }) }
                    } else {
                        items(state.seasons, key = { it.id }) { s ->
                            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(s.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("Type: ${s.seasonType}", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    StatusBadge(if (s.active) "ACTIVE" else "CLOSED")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSeasonDialog) {
        var name by remember { mutableStateOf("Rabi 2026-27") }
        var type by remember { mutableStateOf(SeasonType.RABI) }
        AlertDialog(
            onDismissRequest = { showSeasonDialog = false },
            title = { Text("Add Agricultural Season") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Season Name *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SeasonType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    viewModel.createSeason(name, type.name)
                    showSeasonDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSeasonDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCropDialog) {
        val farmer = state.farmers.firstOrNull()
        val land = state.landParcels.firstOrNull { it.farmerId == farmer?.id } ?: state.landParcels.firstOrNull()
        var cropName by remember { mutableStateOf("") }
        var seasonName by remember { mutableStateOf(state.seasons.firstOrNull()?.name ?: "Rabi 2026") }
        var area by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf(AreaUnit.ACRE) }

        AlertDialog(
            onDismissRequest = { showCropDialog = false },
            title = { Text("Register Crop") },
            text = {
                if (farmer == null || land == null) {
                    Text("Register a farmer and a land parcel first.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Farmer: ${farmer.fullName}  •  Land: ${land.landCode}", style = MaterialTheme.typography.labelLarge)
                        OutlinedTextField(cropName, { cropName = it }, label = { Text("Crop Name (e.g. Wheat, Rice) *") }, singleLine = true)
                        OutlinedTextField(seasonName, { seasonName = it }, label = { Text("Season *") }, singleLine = true)
                        OutlinedTextField(area, { area = it }, label = { Text("Cultivated Area *") }, singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AreaUnit.entries.forEach { u ->
                                FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u.label) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val aVal = area.toDoubleOrNull() ?: 0.0
                Button(
                    enabled = farmer != null && land != null && cropName.isNotBlank() && aVal > 0,
                    onClick = {
                        viewModel.registerCrop(farmer!!, land!!.id, seasonName, "RABI", cropName, aVal, unit.name)
                        showCropDialog = false
                    }
                ) { Text("Save Crop") }
            },
            dismissButton = { TextButton(onClick = { showCropDialog = false }) { Text("Cancel") } }
        )
    }

    harvestCropTarget?.let { crop ->
        var qty by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("kg") }
        AlertDialog(
            onDismissRequest = { harvestCropTarget = null },
            title = { Text("Record Harvest (${crop.cropName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(qty, { qty = it }, label = { Text("Production Quantity *") }, singleLine = true)
                    OutlinedTextField(unit, { unit = it }, label = { Text("Unit (kg, maund, bag) *") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = qty.isNotBlank() && unit.isNotBlank(), onClick = {
                    viewModel.recordHarvest(crop, qty, unit)
                    harvestCropTarget = null
                }) { Text("Save Harvest") }
            },
            dismissButton = { TextButton(onClick = { harvestCropTarget = null }) { Text("Cancel") } }
        )
    }
}
