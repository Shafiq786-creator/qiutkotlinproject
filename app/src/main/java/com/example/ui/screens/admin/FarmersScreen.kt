package com.example.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FarmerEntity
import com.example.domain.model.AreaUnit
import com.example.domain.model.FarmerCategory
import com.example.domain.model.OwnershipType
import com.example.domain.model.ParticipationStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalStrings
import com.example.ui.components.StatusBadge
import com.example.ui.components.localizeStatus
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun FarmersScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddFarmerDialog by remember { mutableStateOf(false) }
    var landTargetFarmer by remember { mutableStateOf<FarmerEntity?>(null) }
    var agreementTargetFarmer by remember { mutableStateOf<FarmerEntity?>(null) }

    val filteredFarmers = remember(state.farmers, searchQuery) {
        if (searchQuery.isBlank()) state.farmers
        else state.farmers.filter {
            it.fullName.contains(searchQuery, ignoreCase = true) ||
                it.farmerCode.contains(searchQuery, ignoreCase = true) ||
                it.village.contains(searchQuery, ignoreCase = true) ||
                it.phone.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddFarmerDialog = true },
                icon = { Icon(Icons.Filled.PersonAdd, contentDescription = strings.addFarmer) },
                text = { Text(strings.addFarmer) },
                modifier = Modifier.testTag("add_farmer_fab")
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("${strings.navFarmers} (${state.farmers.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("${strings.landTab} (${state.landParcels.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("${strings.agreementsTab} (${state.agreements.size})") })
            }

            when (selectedTab) {
                0 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(strings.searchPlaceholder) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = strings.searchPlaceholder) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("farmer_search_input")
                        )
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (filteredFarmers.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Groups,
                                        title = if (strings.isUrdu) "کوئی کسان رجسٹر نہیں" else "No Farmers Registered",
                                        message = if (strings.isUrdu) "کسان اکاؤنٹس صرف ایڈمنسٹریٹر بنا سکتے ہیں۔ آغاز کے لیے پہلا کسان شامل کریں۔" else "Only administrators can register farmer accounts. Add a landowner or tenant to begin onboarding.",
                                        ctaLabel = strings.registerFirstFarmer,
                                        onCtaClick = { showAddFarmerDialog = true }
                                    )
                                }
                            } else {
                                items(filteredFarmers, key = { it.id }) { farmer ->
                                    FarmerCard(
                                        farmer = farmer,
                                        parcelCount = state.landParcels.count { it.farmerId == farmer.id },
                                        onVerify = { viewModel.verifyFarmer(farmer, "VERIFIED") },
                                        onAddLand = { landTargetFarmer = farmer },
                                        onIssueAgreement = { agreementTargetFarmer = farmer }
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.landParcels.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Terrain,
                                    title = "No Land Parcels Yet",
                                    message = "Add owned, rented, or shared land parcels from any farmer card to verify cultivation rights."
                                )
                            }
                        } else {
                            items(state.landParcels, key = { it.id }) { land ->
                                ElevatedCard(
                                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("${land.landCode} • ${land.areaValue} ${land.areaUnit}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            StatusBadge(land.verificationStatus)
                                        }
                                        Text("${land.description} (${land.village})", style = MaterialTheme.typography.bodyMedium)
                                        Text("Owner: ${land.landownerName}  •  Cultivator: ${land.cultivatorName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Type: ${land.ownershipType}  •  Crop Share: ${land.cropOwnershipArrangement}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (land.verificationStatus == "PENDING") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(onClick = { viewModel.verifyLandParcel(land, "VERIFIED") }, modifier = Modifier.heightIn(min = 48.dp)) {
                                                    Text("Verify Land")
                                                }
                                                OutlinedButton(onClick = { viewModel.verifyLandParcel(land, "REJECTED") }, modifier = Modifier.heightIn(min = 48.dp)) {
                                                    Text("Reject")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.agreements.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Gavel,
                                    title = "No Participation Agreements",
                                    message = "Issue versioned participation agreements from a farmer card. Every version is immutable once issued."
                                )
                            }
                        } else {
                            items(state.agreements, key = { it.id }) { agr ->
                                val farmerName = state.farmers.firstOrNull { it.id == agr.farmerId }?.fullName ?: agr.farmerId
                                ElevatedCard(
                                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("$farmerName — Version ${agr.version}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            StatusBadge(agr.status)
                                        }
                                        Text(agr.contentSnapshot, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddFarmerDialog) {
        AddFarmerDialog(
            onDismiss = { showAddFarmerDialog = false },
            onSave = { name, father, phone, email, village, address, cat, part, uid ->
                viewModel.createFarmer(name, father, phone, email, village, address, cat, part, uid)
                showAddFarmerDialog = false
            }
        )
    }

    landTargetFarmer?.let { target ->
        AddLandDialog(
            farmer = target,
            onDismiss = { landTargetFarmer = null },
            onSave = { village, desc, area, unit, owner, cult, type, cropShare ->
                viewModel.createLandParcel(target, village, desc, area, unit, owner, cult, type, cropShare)
                landTargetFarmer = null
            }
        )
    }

    agreementTargetFarmer?.let { target ->
        IssueAgreementDialog(
            farmer = target,
            nextVersion = (state.agreements.filter { it.farmerId == target.id }.maxOfOrNull { it.version } ?: 0) + 1,
            onDismiss = { agreementTargetFarmer = null },
            onSave = { version, snapshot ->
                viewModel.issueAgreement(target, version, snapshot)
                agreementTargetFarmer = null
            }
        )
    }
}

@Composable
private fun FarmerCard(
    farmer: FarmerEntity,
    parcelCount: Int,
    onVerify: () -> Unit,
    onAddLand: () -> Unit,
    onIssueAgreement: () -> Unit
) {
    val strings = LocalStrings.current
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(farmer.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${farmer.fatherName}  •  ${farmer.farmerCode}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusBadge(farmer.verificationStatus)
            }
            Text("${farmer.village}  •  ${farmer.phone}  •  ${localizeStatus(farmer.category, strings.isUrdu)}", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(farmer.participationStatus)
                StatusBadge(farmer.syncStatus)
                Text("$parcelCount ${strings.landTab}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (farmer.verificationStatus == "PENDING") {
                    FilledTonalButton(onClick = onVerify, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(strings.verifyLabel)
                    }
                }
                OutlinedButton(onClick = onAddLand, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("+ ${strings.landTab}")
                }
                OutlinedButton(onClick = onIssueAgreement, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(strings.pendingAgreements)
                }
            }
        }
    }
}

@Composable
private fun AddFarmerDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var linkedUid by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(FarmerCategory.LANDOWNER) }
    var participation by remember { mutableStateOf(ParticipationStatus.PARTICIPATING) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Register Farmer") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                item { OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(fatherName, { fatherName = it }, label = { Text("Father's Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(phone, { phone = it }, label = { Text("Phone *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(village, { village = it }, label = { Text("Village *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(address, { address = it }, label = { Text("Address *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(email, { email = it }, label = { Text("Email (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(linkedUid, { linkedUid = it }, label = { Text("Linked Google UID (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FarmerCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.name.take(6)) }
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ParticipationStatus.PARTICIPATING, ParticipationStatus.NON_PARTICIPATING).forEach { st ->
                            FilterChip(
                                selected = participation == st,
                                onClick = { participation = st },
                                label = { Text(if (st == ParticipationStatus.PARTICIPATING) "Participant" else "Commercial") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = fullName.isNotBlank() && fatherName.isNotBlank() && phone.length >= 5 && village.isNotBlank() && address.isNotBlank(),
                onClick = {
                    onSave(fullName, fatherName, phone, email, village, address, category.name, participation.name, linkedUid)
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddLandDialog(
    farmer: FarmerEntity,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, String, String, String, String, String) -> Unit
) {
    var village by remember { mutableStateOf(farmer.village) }
    var description by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(AreaUnit.ACRE) }
    var owner by remember { mutableStateOf(farmer.fullName) }
    var cultivator by remember { mutableStateOf(farmer.fullName) }
    var ownershipType by remember { mutableStateOf(OwnershipType.OWNED) }
    var cropShare by remember { mutableStateOf("100% Cultivator") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Land Parcel (${farmer.fullName})") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                item { OutlinedTextField(village, { village = it }, label = { Text("Village *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(description, { description = it }, label = { Text("Parcel Description / Plot *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(area, { area = it }, label = { Text("Area *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AreaUnit.entries.forEach { u ->
                            FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u.label) })
                        }
                    }
                }
                item { OutlinedTextField(owner, { owner = it }, label = { Text("Landowner Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(cultivator, { cultivator = it }, label = { Text("Cultivator Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OwnershipType.entries.forEach { t ->
                            FilterChip(selected = ownershipType == t, onClick = { ownershipType = t }, label = { Text(t.name) })
                        }
                    }
                }
                item { OutlinedTextField(cropShare, { cropShare = it }, label = { Text("Crop Ownership Arrangement *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            }
        },
        confirmButton = {
            val parsedArea = area.toDoubleOrNull() ?: 0.0
            Button(
                enabled = description.isNotBlank() && parsedArea > 0 && owner.isNotBlank() && cultivator.isNotBlank(),
                onClick = { onSave(village, description, parsedArea, unit.name, owner, cultivator, ownershipType.name, cropShare) }
            ) { Text("Add Parcel") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun IssueAgreementDialog(
    farmer: FarmerEntity,
    nextVersion: Int,
    onDismiss: () -> Unit,
    onSave: (Int, String) -> Unit
) {
    var content by remember {
        mutableStateOf(
            "Solar Tube-Well Participation Agreement (Version $nextVersion): The trust provides scheduled free irrigation water from the solar tube well subject to solar capacity and fair rotation. Religious Ushr obligations are assessed separately under the approved Shariah policy."
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Issue Agreement v$nextVersion") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Issuing to: ${farmer.fullName} (${farmer.farmerCode})", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Immutable Terms Snapshot") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(enabled = content.length >= 10, onClick = { onSave(nextVersion, content) }) {
                Text("Issue")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
