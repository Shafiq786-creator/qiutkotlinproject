package com.example.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.TrustBrandingConfig
import com.example.domain.model.UserRole
import com.example.ui.components.LocalStrings
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun TrustBrandingScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isSuperAdmin = state.role == UserRole.SUPER_ADMIN
    val current = state.trustBranding

    var trustName by remember(current) { mutableStateOf(current.trustName) }
    var subtitle by remember(current) { mutableStateOf(current.subtitle) }
    var villageName by remember(current) { mutableStateOf(current.villageName) }
    var helplinePhone by remember(current) { mutableStateOf(current.helplinePhone) }
    var receiptTagline by remember(current) { mutableStateOf(current.receiptTagline) }
    var receiptFooter by remember(current) { mutableStateOf(current.receiptFooter) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val contactLine = listOfNotNull(
        villageName.trim().takeIf { it.isNotBlank() },
        helplinePhone.trim().takeIf { it.isNotBlank() }?.let { "Tel: $it" }
    ).joinToString("  •  ")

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
                                "صرف سپر ایڈمنسٹریٹر ٹرسٹ اور رسید کی تفصیلات تبدیل کر سکتا ہے۔"
                            } else {
                                "Read-only preview. Only the Super Administrator can edit Trust & Receipt Branding."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Live PDF Receipt Header & Footer Preview
        item {
            ElevatedCard(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (strings.isUrdu) "رسید کا لائیو پیش نظارہ" else "Live PDF Receipt Preview",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                    // Forest Green PDF Header mockup
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = trustName.ifBlank { "QIUT" },
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "OFFICIAL RECEIPT",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF2C464),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = subtitle.ifBlank { "Agricultural Welfare & Islamic Education Management System" },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE3F0EA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = receiptTagline.ifBlank { "Solar Tube-Well • Ushr • Madrasa" },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD1E8DC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (contactLine.isNotBlank()) {
                            Text(
                                text = contactLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF2C464),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    // Harvest gold accent stripe matching PdfReceiptGenerator
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .height(4.dp)
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                    // Footer preview strip
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                            .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = receiptFooter.ifBlank { "Generated by QIUT" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Editable Fields Card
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
                        text = if (strings.isUrdu) "ٹرسٹ اور رسید کی تفصیلات" else "Trust & Receipt Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = trustName,
                        onValueChange = { trustName = it },
                        enabled = isSuperAdmin,
                        label = { Text(if (strings.isUrdu) "ٹرسٹ / ادارے کا نام" else "Trust / Organization Name") },
                        leadingIcon = { Icon(Icons.Filled.AccountBalance, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("branding_trust_name_input")
                    )

                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        enabled = isSuperAdmin,
                        label = { Text(if (strings.isUrdu) "ذیلی عنوان / مشن لائن" else "Subtitle / Mission Line") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("branding_subtitle_input")
                    )

                    OutlinedTextField(
                        value = villageName,
                        onValueChange = { villageName = it },
                        enabled = isSuperAdmin,
                        label = { Text(if (strings.isUrdu) "گاؤں / پتہ" else "Village / Location") },
                        leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("branding_village_input")
                    )

                    OutlinedTextField(
                        value = helplinePhone,
                        onValueChange = { helplinePhone = it },
                        enabled = isSuperAdmin,
                        label = { Text(if (strings.isUrdu) "ہیلپ لائن / رابطہ نمبر" else "Helpline Phone Number") },
                        leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("branding_phone_input")
                    )

                    OutlinedTextField(
                        value = receiptTagline,
                        onValueChange = { receiptTagline = it },
                        enabled = isSuperAdmin,
                        label = { Text(if (strings.isUrdu) "رسید ہیڈر لائن" else "Receipt Header Tagline") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("branding_tagline_input")
                    )

                    OutlinedTextField(
                        value = receiptFooter,
                        onValueChange = { receiptFooter = it },
                        enabled = isSuperAdmin,
                        label = { Text(if (strings.isUrdu) "رسید فوٹر / وضاحت" else "Receipt Footer / Disclaimer") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("branding_footer_input")
                    )

                    Text(
                        text = if (strings.isUrdu) {
                            "نوٹ: یہ تبدیلیاں فوری طور پر نئی PDF رسیدوں اور شیئر کیے جانے والے عنوانات پر لاگو ہوں گی۔"
                        } else {
                            "Note: Saved locally on this device and immediately applied to every generated PDF receipt and share title."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("reset_branding_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = "Reset defaults", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isUrdu) "ڈیفالٹ کریں" else "Reset")
                    }
                    Button(
                        onClick = {
                            viewModel.saveTrustBranding(
                                TrustBrandingConfig(
                                    trustName = trustName,
                                    subtitle = subtitle,
                                    villageName = villageName,
                                    helplinePhone = helplinePhone,
                                    receiptTagline = receiptTagline,
                                    receiptFooter = receiptFooter
                                )
                            )
                        },
                        modifier = Modifier.weight(1.4f).heightIn(min = 50.dp).testTag("save_branding_button")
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
            title = { Text(if (strings.isUrdu) "ڈیفالٹ سیٹنگز بحال کریں؟" else "Reset to Defaults?") },
            text = {
                Text(
                    if (strings.isUrdu) {
                        "ٹرسٹ کا نام اور رسید کا ہیڈر/فوٹر دوبارہ اصل QIUT سیٹنگز پر آ جائے گا۔"
                    } else {
                        "Trust name, contact info, and receipt header/footer will revert to default QIUT branding."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetTrustBranding()
                        showResetConfirm = false
                    }
                ) { Text(strings.confirmLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(strings.cancelLabel) }
            }
        )
    }
}
