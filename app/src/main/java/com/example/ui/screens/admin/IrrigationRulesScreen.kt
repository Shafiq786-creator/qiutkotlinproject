package com.example.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CommercialRateBasis
import com.example.core.IrrigationRulesConfig
import com.example.domain.model.UserRole
import com.example.ui.components.LocalStrings
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun IrrigationRulesScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isSuperAdmin = state.role == UserRole.SUPER_ADMIN
    val current = state.irrigationRules

    var rateBasis by remember(current) { mutableStateOf(current.rateBasis) }
    var defaultRateHour by remember(current) { mutableStateOf(current.defaultCommercialRatePkr) }
    var defaultRateBigha by remember(current) { mutableStateOf(current.defaultCommercialRatePerBighaPkr) }
    var minHoursText by remember(current) { mutableStateOf(IrrigationRulesConfig.formatCleanDouble(current.minHoursPerRequest)) }
    var maxHoursText by remember(current) { mutableStateOf(IrrigationRulesConfig.formatCleanDouble(current.maxHoursPerRequest)) }
    var operatingHours by remember(current) { mutableStateOf(current.operatingHoursText) }
    var paused by remember(current) { mutableStateOf(current.waterRequestsPaused) }
    var commercialEnabled by remember(current) { mutableStateOf(current.commercialIrrigationEnabled) }
    var rotationNote by remember(current) { mutableStateOf(current.rotationNote) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val parsedMinH = minHoursText.toDoubleOrNull()
    val parsedMaxH = maxHoursText.toDoubleOrNull()
    val hourRateVal = defaultRateHour.toDoubleOrNull()
    val bighaRateVal = defaultRateBigha.toDoubleOrNull()
    val validRange = parsedMinH != null && parsedMaxH != null &&
        parsedMinH in 0.25..24.0 && parsedMaxH in parsedMinH..24.0
    val validRates = (hourRateVal != null && hourRateVal >= 0.0) &&
        (bighaRateVal != null && bighaRateVal >= 0.0)
    val isPerBigha = rateBasis == CommercialRateBasis.PER_BIGHA.key

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!isSuperAdmin) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Super Admin only",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (strings.isUrdu) {
                                "صرف سپر ایڈمنسٹریٹر آبپاشی کے قواعد تبدیل کر سکتا ہے۔"
                            } else {
                                "Read-only view. Only the Super Administrator can edit Global Irrigation Rules."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Live Status Summary Card
        item {
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = if (paused) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (strings.isUrdu) "موجودہ حیثیت" else "Live Tube-Well Policy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StatusBadge(if (paused) "OFFLINE" else "ACTIVE")
                    }
                    Text(
                        text = if (paused) {
                            if (strings.isUrdu) "کسانوں کی نئی پانی درخواستیں عارضی طور پر بند ہیں۔"
                            else "New farmer water requests are currently paused."
                        } else {
                            if (strings.isUrdu) "کسان $operatingHours کے دوران درخواستیں جمع کرا سکتے ہیں۔"
                            else "Accepting requests during $operatingHours."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val rateSummary = if (isPerBigha) {
                        if (strings.isUrdu) "روپے ${defaultRateBigha.ifBlank { "0" }} / بیگھہ" else "PKR ${defaultRateBigha.ifBlank { "0" }}/bigha"
                    } else {
                        if (strings.isUrdu) "روپے ${defaultRateHour.ifBlank { "0" }} / گھنٹہ" else "PKR ${defaultRateHour.ifBlank { "0" }}/hr"
                    }
                    val hoursSummary = "${minHoursText.ifBlank { "0" }}–${maxHoursText.ifBlank { "0" }} " +
                        if (strings.isUrdu) "گھنٹے" else "hrs"
                    Text(
                        text = "$hoursSummary  •  $rateSummary  •  ${if (commercialEnabled) (if (strings.isUrdu) "کمرشل آن" else "Commercial ON") else (if (strings.isUrdu) "کمرشل آف" else "Commercial OFF")}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Master Switches
        item {
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (strings.isUrdu) "ماسٹر کنٹرول" else "Master Controls",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = if (strings.isUrdu) "نئی پانی کی درخواستیں روکیں" else "Pause New Water Requests",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (strings.isUrdu) "مرمت یا بندش کے دوران کسانوں کا Request Water بٹن بند ہو جائے گا۔" else "Temporarily disables the farmer Request Water button during maintenance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = paused,
                            enabled = isSuperAdmin,
                            onCheckedChange = { paused = it },
                            modifier = Modifier.testTag("pause_water_requests_switch")
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = if (strings.isUrdu) "کمرشل (ادا شدہ) آبپاشی فعال رکھیں" else "Allow Commercial Irrigation",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (strings.isUrdu) "غیر شریک کسانوں کے لیے فی گھنٹہ یا فی بیگھہ ریٹ پر پانی۔" else "Allows paid water requests at the configured per-hour or per-bigha rate.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = commercialEnabled,
                            enabled = isSuperAdmin,
                            onCheckedChange = { commercialEnabled = it },
                            modifier = Modifier.testTag("commercial_irrigation_switch")
                        )
                    }
                }
            }
        }

        // Rates (Per Hour & Per Bigha) & Hour Limits
        item {
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (strings.isUrdu) "ریٹ، اوقات اور حدود (گھنٹوں میں)" else "Rates, Hours & Request Limits",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = if (strings.isUrdu) "ڈیفالٹ کمرشل ریٹ کا طریقہ:" else "Default Billing Basis:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isPerBigha,
                            enabled = isSuperAdmin,
                            onClick = { rateBasis = CommercialRateBasis.PER_HOUR.key },
                            label = { Text(if (strings.isUrdu) "فی گھنٹہ (Hour)" else "Per Hour") },
                            modifier = Modifier.testTag("rate_basis_hour_chip")
                        )
                        FilterChip(
                            selected = isPerBigha,
                            enabled = isSuperAdmin,
                            onClick = { rateBasis = CommercialRateBasis.PER_BIGHA.key },
                            label = { Text(if (strings.isUrdu) "فی بیگھہ (Bigha)" else "Per Bigha") },
                            modifier = Modifier.testTag("rate_basis_bigha_chip")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = defaultRateHour,
                            onValueChange = { defaultRateHour = it },
                            enabled = isSuperAdmin,
                            isError = hourRateVal == null || hourRateVal < 0.0,
                            label = { Text(if (strings.isUrdu) "فی گھنٹہ (روپے)" else "PKR / Hour") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("rules_rate_hour_input")
                        )
                        OutlinedTextField(
                            value = defaultRateBigha,
                            onValueChange = { defaultRateBigha = it },
                            enabled = isSuperAdmin,
                            isError = bighaRateVal == null || bighaRateVal < 0.0,
                            label = { Text(if (strings.isUrdu) "فی بیگھہ (روپے)" else "PKR / Bigha") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("rules_rate_bigha_input")
                        )
                    }

                    Text(
                        text = if (strings.isUrdu) "فی درخواست پانی کا دورانیہ (گھنٹوں میں):" else "Request Duration Limits (in Hours):",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = minHoursText,
                            onValueChange = { minHoursText = it },
                            enabled = isSuperAdmin,
                            isError = parsedMinH == null || parsedMinH !in 0.25..24.0,
                            label = { Text(if (strings.isUrdu) "کم از کم گھنٹے" else "Min Hours") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("rules_min_hours_input")
                        )
                        OutlinedTextField(
                            value = maxHoursText,
                            onValueChange = { maxHoursText = it },
                            enabled = isSuperAdmin,
                            isError = !validRange,
                            label = { Text(if (strings.isUrdu) "زیادہ سے زیادہ گھنٹے" else "Max Hours") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("rules_max_hours_input")
                        )
                    }
                    if (!validRange) {
                        Text(
                            text = if (strings.isUrdu) "0.25 سے 24 گھنٹے کے درمیان درست حد درج کریں (Max >= Min)۔" else "Enter valid hours between 0.25 and 24 (Max >= Min).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    OutlinedTextField(
                        value = operatingHours,
                        onValueChange = { operatingHours = it },
                        enabled = isSuperAdmin,
                        label = { Text(if (strings.isUrdu) "ٹیوب ویل اوقات" else "Operating Hours") },
                        leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rules_hours_input")
                    )

                    OutlinedTextField(
                        value = rotationNote,
                        onValueChange = { rotationNote = it },
                        enabled = isSuperAdmin,
                        label = { Text(if (strings.isUrdu) "باری / روٹیشن اصول" else "Fair Rotation Note") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("rules_rotation_input")
                    )
                }
            }
        }

        if (isSuperAdmin) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("reset_irrigation_rules_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = "Reset rules", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isUrdu) "ڈیفالٹ" else "Reset")
                    }
                    Button(
                        enabled = validRange && validRates,
                        onClick = {
                            viewModel.saveIrrigationRules(
                                IrrigationRulesConfig(
                                    rateBasis = rateBasis,
                                    defaultCommercialRatePkr = defaultRateHour,
                                    defaultCommercialRatePerBighaPkr = defaultRateBigha,
                                    minHoursPerRequest = parsedMinH!!,
                                    maxHoursPerRequest = parsedMaxH!!,
                                    operatingHoursText = operatingHours,
                                    waterRequestsPaused = paused,
                                    commercialIrrigationEnabled = commercialEnabled,
                                    rotationNote = rotationNote
                                )
                            )
                        },
                        modifier = Modifier.weight(1.4f).heightIn(min = 50.dp).testTag("save_irrigation_rules_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = strings.saveLabel, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.saveLabel)
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(if (strings.isUrdu) "آبپاشی قواعد ڈیفالٹ کریں؟" else "Reset Irrigation Rules?") },
            text = {
                Text(
                    if (strings.isUrdu) {
                        "تمام ریٹ (گھنٹہ/بیگھہ)، حدود اور اوقات اصل ڈیفالٹ پر واپس آ جائیں گے۔"
                    } else {
                        "All rate defaults (per hour / per bigha), hour limits, operating hours, and toggles will revert to factory defaults."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.resetIrrigationRules()
                    showResetConfirm = false
                }) { Text(strings.confirmLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(strings.cancelLabel) }
            }
        )
    }
}
