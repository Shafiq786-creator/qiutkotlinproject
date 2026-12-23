package com.example.ui.screens.admin

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.MoneyAndDecimal
import com.example.domain.model.InventoryMovementType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalStrings
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun InventoryScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var showMovementDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showMovementDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = strings.stockMovement) },
                text = { Text(strings.stockMovement) }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Image(
                    painter = painterResource(id = R.drawable.img_harvest_grain),
                    contentDescription = "Agricultural produce storage facility",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(MaterialTheme.shapes.large)
                )
            }

            item { SectionHeader(title = strings.currentStockBalances) }

            if (state.inventoryBalances.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Warehouse,
                        title = if (strings.isUrdu) "گودام خالی ہے" else "Storage Facility Empty",
                        message = if (strings.isUrdu) "اسٹاک بیلنس نقل و حرکت کے کھاتے سے خودکار بنتا ہے۔" else "Balances are strictly derived from traceable stock movements—never overwritten directly.",
                        ctaLabel = strings.stockMovement,
                        onCtaClick = { showMovementDialog = true }
                    )
                }
            } else {
                items(state.inventoryBalances) { bal ->
                    ElevatedCard(
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${bal.cropName} (Grade ${bal.grade})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${bal.facilityName}  •  ${bal.movementCount} movement(s)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "${bal.totalQuantityDecimal} ${bal.unit}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item { SectionHeader(title = "${strings.movementLedger} (${state.inventoryMovements.size})") }
            items(state.inventoryMovements, key = { it.id }) { mov ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${mov.cropName} • ${mov.lotCode} (Gr ${mov.grade})", style = MaterialTheme.typography.labelLarge)
                            Text("${mov.facilityName} • ${MoneyAndDecimal.formatDateTime(mov.createdAtMillis)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            StatusBadge(mov.movementType)
                            Text("${mov.quantityDeltaDecimal} ${mov.unit}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showMovementDialog) {
        var facility by remember { mutableStateOf("Central Grain Store") }
        var crop by remember { mutableStateOf("Wheat") }
        var lot by remember { mutableStateOf("LOT-2026-01") }
        var grade by remember { mutableStateOf("A") }
        var qty by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("kg") }
        var type by remember { mutableStateOf(InventoryMovementType.RECEIVE) }

        AlertDialog(
            onDismissRequest = { showMovementDialog = false },
            title = { Text("Record Inventory Movement") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 380.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(InventoryMovementType.RECEIVE, InventoryMovementType.SALE, InventoryMovementType.DISTRIBUTION, InventoryMovementType.SPOILAGE).forEach { t ->
                                FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.name.take(6)) })
                            }
                        }
                    }
                    item { OutlinedTextField(facility, { facility = it }, label = { Text("Facility *") }, singleLine = true) }
                    item { OutlinedTextField(crop, { crop = it }, label = { Text("Crop *") }, singleLine = true) }
                    item { OutlinedTextField(lot, { lot = it }, label = { Text("Lot Code *") }, singleLine = true) }
                    item { OutlinedTextField(grade, { grade = it }, label = { Text("Grade *") }, singleLine = true) }
                    item { OutlinedTextField(qty, { qty = it }, label = { Text("Quantity *") }, singleLine = true) }
                    item { OutlinedTextField(unit, { unit = it }, label = { Text("Unit (kg, bag) *") }, singleLine = true) }
                }
            },
            confirmButton = {
                Button(enabled = facility.isNotBlank() && crop.isNotBlank() && qty.isNotBlank(), onClick = {
                    viewModel.recordInventoryMovement(facility, crop, lot, grade, type, qty, unit)
                    showMovementDialog = false
                }) { Text("Post Movement") }
            },
            dismissButton = { TextButton(onClick = { showMovementDialog = false }) { Text("Cancel") } }
        )
    }
}
