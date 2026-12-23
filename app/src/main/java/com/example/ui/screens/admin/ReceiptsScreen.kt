package com.example.ui.screens.admin

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MoneyAndDecimal
import com.example.data.local.ReceiptEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalStrings
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel
import com.example.util.PdfReceiptGenerator
import com.example.util.QrCodeGenerator
import kotlinx.coroutines.launch

@Composable
fun ReceiptsScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    isAdmin: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    var verifyInput by remember { mutableStateOf("") }
    var verifyResult by remember { mutableStateOf<String?>(null) }
    var selectedReceipt by remember { mutableStateOf<ReceiptEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // In-app Receipt Verification Box
        item {
            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Verified, contentDescription = strings.verifyReceipt, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.verifyReceipt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = verifyInput,
                            onValueChange = { verifyInput = it },
                            placeholder = { Text(strings.verifyReceiptPlaceholder) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    val found = viewModel.verifyReceiptCode(verifyInput)
                                    verifyResult = if (found != null) {
                                        "${found.receiptNumber} • ${found.farmerName} • ${found.status}"
                                    } else {
                                        strings.noMatches
                                    }
                                }
                            },
                            modifier = Modifier.heightIn(min = 52.dp)
                        ) { Text(strings.verifyLabel) }
                    }
                    verifyResult?.let {
                        Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        if (state.receipts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.QrCode2,
                    title = if (strings.isUrdu) "ابھی کوئی رسید جاری نہیں ہوئی" else "No Receipts Issued Yet",
                    message = if (strings.isUrdu) "نقد عشر، غلہ یا کمرشل پانی کی فیس وصول کرنے پر کیو آر رسید خودکار بنتی ہے۔" else "Receipts are automatically generated with SHA-256 QR verification codes when collecting cash Ushr, produce, or commercial water fees."
                )
            }
        } else {
            items(state.receipts, key = { it.id }) { rcp ->
                ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(rcp.receiptNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusBadge(rcp.status)
                        }
                        Text("${rcp.farmerName}  •  ${rcp.receiptType.replace("_", " ")}", style = MaterialTheme.typography.bodyMedium)
                        val valueDisplay = if (rcp.amountMinor > 0L) {
                            MoneyAndDecimal.formatMinor(rcp.amountMinor, rcp.currency)
                        } else {
                            MoneyAndDecimal.formatDecimal(rcp.produceQuantityDecimal, rcp.produceUnit)
                        }
                        Text(valueDisplay, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { selectedReceipt = rcp },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = strings.viewQr, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.viewQr)
                            }
                            FilledTonalButton(
                                onClick = {
                                    val file = PdfReceiptGenerator.generateReceiptPdf(context, rcp, state.trustBranding)
                                    PdfReceiptGenerator.shareReceiptPdf(context, file, rcp.receiptNumber, state.trustBranding.trustName)
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PDF")
                            }
                            if (isAdmin && rcp.status == "ISSUED") {
                                TextButton(
                                    onClick = { viewModel.reverseReceipt(rcp) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(strings.reverseLabel, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedReceipt?.let { rcp ->
        val qrBitmap = remember(rcp.qrVerificationCode) {
            QrCodeGenerator.generateQrBitmap(rcp.qrVerificationCode, 380)
        }
        AlertDialog(
            onDismissRequest = { selectedReceipt = null },
            title = { Text("Receipt ${rcp.receiptNumber}") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    qrBitmap?.let {
                        Image(bitmap = it.asImageBitmap(), contentDescription = "Receipt QR verification code", modifier = Modifier.size(200.dp))
                    }
                    Text(rcp.qrVerificationCode, style = MaterialTheme.typography.labelMedium)
                    Text("Farmer: ${rcp.farmerName}  •  Status: ${rcp.status}", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val file = PdfReceiptGenerator.generateReceiptPdf(context, rcp, state.trustBranding)
                    PdfReceiptGenerator.shareReceiptPdf(context, file, rcp.receiptNumber, state.trustBranding.trustName)
                }) { Text("Share PDF") }
            },
            dismissButton = { TextButton(onClick = { selectedReceipt = null }) { Text("Close") } }
        )
    }
}
