package com.example.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MoneyAndDecimal
import com.example.data.local.UshrAssessmentEntity
import com.example.domain.calculator.UshrCalculator
import com.example.domain.model.IrrigationClass
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalStrings
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun UshrScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var showAssessDialog by remember { mutableStateOf(false) }
    var cashTarget by remember { mutableStateOf<UshrAssessmentEntity?>(null) }
    var produceTarget by remember { mutableStateOf<UshrAssessmentEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { if (selectedTab == 1) showPolicyDialog = true else showAssessDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = strings.newAssessment) },
                text = { Text(if (selectedTab == 1) strings.newPolicy else strings.newAssessment) }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("${strings.assessmentsTab} (${state.ushrAssessments.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("${strings.policiesTab} (${state.ushrPolicies.size})") })
            }

            if (selectedTab == 0) {
                LazyColumn(contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.ushrAssessments.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.VolunteerActivism,
                                title = "No Ushr Assessments",
                                message = "Assessments always reference a versioned, Mufti-approved Shariah policy. No rate is hardcoded.",
                                ctaLabel = "Create Assessment",
                                onCtaClick = { showAssessDialog = true }
                            )
                        }
                    } else {
                        items(state.ushrAssessments, key = { it.id }) { a ->
                            val farmerName = state.farmers.firstOrNull { it.id == a.farmerId }?.fullName ?: a.farmerId
                            val remaining = UshrCalculator.computeRemainingQuantity(a.assessedQuantityDecimal, a.collectedQuantityDecimal)
                            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("$farmerName • ${a.cropName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        StatusBadge(a.status)
                                    }
                                    Text(
                                        "Production: ${MoneyAndDecimal.formatDecimal(a.totalProductionDecimal, a.unit)}  •  Policy v${a.policyVersion} (${UshrCalculator.formatRatePercent(a.rateBps)})",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        "Assessed: ${MoneyAndDecimal.formatDecimal(a.assessedQuantityDecimal, a.unit)}  •  Collected: ${a.collectedQuantityDecimal}  •  Remaining: $remaining ${a.unit}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (a.status != "SETTLED" && a.status != "REVERSED") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { produceTarget = a }, modifier = Modifier.heightIn(min = 48.dp)) {
                                                Text(strings.collectProduce)
                                            }
                                            OutlinedButton(onClick = { cashTarget = a }, modifier = Modifier.heightIn(min = 48.dp)) {
                                                Text(strings.collectCash)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (state.ushrPolicies.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Policy,
                                title = "No Approved Ushr Policies",
                                message = "Configure crop-specific irrigation rates formally approved by the designated Mufti.",
                                ctaLabel = "Add Shariah Policy",
                                onCtaClick = { showPolicyDialog = true }
                            )
                        }
                    } else {
                        items(state.ushrPolicies, key = { it.id }) { p ->
                            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${p.policyName} (v${p.version})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        StatusBadge(if (p.active) "ACTIVE" else "INACTIVE")
                                    }
                                    Text("Crop: ${p.cropName}  •  Class: ${p.irrigationClass}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Approved Rate: ${UshrCalculator.formatRatePercent(p.rateBps)}  •  Mufti: ${p.approvedByMufti}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPolicyDialog) {
        var name by remember { mutableStateOf("Solar Tube-Well Wheat Policy") }
        var crop by remember { mutableStateOf("Wheat") }
        var ratePct by remember { mutableStateOf("5") }
        var mufti by remember { mutableStateOf("") }
        var irrClass by remember { mutableStateOf(IrrigationClass.ARTIFICIAL_SOLAR) }
        val nextVer = (state.ushrPolicies.maxOfOrNull { it.version } ?: 0) + 1

        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            title = { Text("New Shariah Policy (v$nextVer)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Policy Name *") }, singleLine = true)
                    OutlinedTextField(crop, { crop = it }, label = { Text("Crop Name *") }, singleLine = true)
                    OutlinedTextField(ratePct, { ratePct = it }, label = { Text("Approved Rate (%) *") }, singleLine = true)
                    OutlinedTextField(mufti, { mufti = it }, label = { Text("Approved By (Mufti Name) *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(IrrigationClass.ARTIFICIAL_SOLAR, IrrigationClass.NATURAL_RAIN, IrrigationClass.EXEMPT).forEach { c ->
                            FilterChip(selected = irrClass == c, onClick = { irrClass = c }, label = { Text(c.name.take(8)) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank() && crop.isNotBlank() && mufti.isNotBlank() && ratePct.isNotBlank(),
                    onClick = {
                        viewModel.createUshrPolicy(name, crop, irrClass.name, ratePct, mufti, nextVer)
                        showPolicyDialog = false
                    }
                ) { Text("Save Policy") }
            },
            dismissButton = { TextButton(onClick = { showPolicyDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAssessDialog) {
        val harvest = state.harvests.firstOrNull { it.verificationStatus == "VERIFIED" } ?: state.harvests.firstOrNull()
        val policy = state.ushrPolicies.firstOrNull { it.active }
        AlertDialog(
            onDismissRequest = { showAssessDialog = false },
            title = { Text("Generate Ushr Assessment") },
            text = {
                if (harvest == null || policy == null) {
                    Text("Record a harvest and configure at least one Mufti-approved Ushr policy first.")
                } else {
                    val preview = UshrCalculator.calculateAssessedQuantity(harvest.quantityDecimal, policy.rateBps)
                    Text(
                        "Harvest: ${harvest.cropName} (${harvest.quantityDecimal} ${harvest.unit})\n" +
                            "Policy: ${policy.policyName} v${policy.version}\n" +
                            "Approved Rate: ${UshrCalculator.formatRatePercent(policy.rateBps)}\n" +
                            "Computed Assessment: $preview ${harvest.unit}"
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = harvest != null && policy != null,
                    onClick = {
                        viewModel.createUshrAssessment(harvest!!, policy!!)
                        showAssessDialog = false
                    }
                ) { Text("Create Assessment") }
            },
            dismissButton = { TextButton(onClick = { showAssessDialog = false }) { Text("Cancel") } }
        )
    }

    cashTarget?.let { a ->
        var amount by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { cashTarget = null },
            title = { Text("Collect Cash Ushr (${a.cropName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Monetary amounts are stored strictly separately from produce quantities (PKR integer minor units).")
                    OutlinedTextField(amount, { amount = it }, label = { Text("Amount (PKR) *") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = amount.isNotBlank(), onClick = {
                    viewModel.collectCash(a, amount)
                    cashTarget = null
                }) { Text("Issue Receipt") }
            },
            dismissButton = { TextButton(onClick = { cashTarget = null }) { Text("Cancel") } }
        )
    }

    produceTarget?.let { a ->
        var qty by remember { mutableStateOf(UshrCalculator.computeRemainingQuantity(a.assessedQuantityDecimal, a.collectedQuantityDecimal).toPlainString()) }
        var facility by remember { mutableStateOf(state.facilities.firstOrNull()?.name ?: "Central Grain Store") }
        var grade by remember { mutableStateOf("A") }
        AlertDialog(
            onDismissRequest = { produceTarget = null },
            title = { Text("Collect Produce (${a.cropName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(qty, { qty = it }, label = { Text("Quantity (${a.unit}) *") }, singleLine = true)
                    OutlinedTextField(facility, { facility = it }, label = { Text("Storage Facility *") }, singleLine = true)
                    OutlinedTextField(grade, { grade = it }, label = { Text("Quality / Grade *") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = qty.isNotBlank() && facility.isNotBlank(), onClick = {
                    viewModel.collectProduce(a, qty, facility, grade)
                    produceTarget = null
                }) { Text("Store & Issue Receipt") }
            },
            dismissButton = { TextButton(onClick = { produceTarget = null }) { Text("Cancel") } }
        )
    }
}
