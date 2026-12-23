package com.example.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MoneyAndDecimal
import com.example.domain.model.FundCategory
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.LocalStrings
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.AwiemsSessionUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun FinanceScreen(
    state: AwiemsSessionUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var showEntryDialog by remember { mutableStateOf(false) }
    val fin = state.financeSummary

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showEntryDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = strings.postLedgerEntry) },
                text = { Text(strings.postLedgerEntry) }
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
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        title = strings.restrictedFund,
                        value = MoneyAndDecimal.formatMinor(fin.restrictedBalanceMinor),
                        subtitle = if (strings.isUrdu) "شرعی محدود فنڈ" else "Shariah-restricted fund",
                        icon = Icons.Filled.AccountBalance,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = strings.unrestrictedFund,
                        value = MoneyAndDecimal.formatMinor(fin.unrestrictedBalanceMinor),
                        subtitle = if (strings.isUrdu) "کمرشل اور عطیات" else "Commercial & donations",
                        icon = Icons.Filled.AccountBalance,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.categoryBreakdown, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        LedgerRow(if (strings.isUrdu) "نقد عشر آمدنی" else "Ushr Cash Income", fin.ushrCashMinor)
                        LedgerRow(if (strings.isUrdu) "غلہ فروخت" else "Produce Sales", fin.produceSaleMinor)
                        LedgerRow(if (strings.isUrdu) "کمرشل پانی آمدنی" else "Commercial Water Revenue", fin.commercialRevenueMinor)
                        LedgerRow(if (strings.isUrdu) "عام عطیات" else "Unrestricted Donations", fin.donationsMinor)
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        LedgerRow(if (strings.isUrdu) "مدرسہ اخراجات" else "Approved Madrasa Expenses", -fin.madrasaExpenseMinor)
                        LedgerRow(if (strings.isUrdu) "ٹیوب ویل مرمت" else "Tube-Well Maintenance", -fin.maintenanceExpenseMinor)
                        LedgerRow(if (strings.isUrdu) "انتظامی اخراجات" else "Administrative Expenses", -fin.adminExpenseMinor)
                    }
                }
            }

            item { SectionHeader(title = "${strings.doubleEntryLedger} (${state.financialTransactions.size})") }

            if (state.financialTransactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.AccountBalance,
                        title = if (strings.isUrdu) "کھاتہ خالی ہے" else "Ledger Is Empty",
                        message = if (strings.isUrdu) "تمام مالیاتی اندراجات محفوظ ڈبل انٹری صورت میں درج ہوتے ہیں۔" else "All financial entries are immutable double-entry records stored in integer minor units (PKR paisa).",
                        ctaLabel = strings.postLedgerEntry,
                        onCtaClick = { showEntryDialog = true }
                    )
                }
            } else {
                items(state.financialTransactions, key = { it.id }) { tx ->
                    val cat = FundCategory.safeValueOf(tx.fundCategory)
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                imageVector = if (cat.isExpense) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                contentDescription = cat.label,
                                tint = if (cat.isExpense) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            Column(Modifier.weight(1f)) {
                                Text(tx.description, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Dr: ${tx.debitAccount}  •  Cr: ${tx.creditAccount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge(if (tx.restricted) "RESTRICTED" else "UNRESTRICTED")
                                    Text(MoneyAndDecimal.formatTimestamp(tx.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                "${if (cat.isExpense) "-" else "+"}${MoneyAndDecimal.formatMinor(tx.amountMinor, tx.currency)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (cat.isExpense) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEntryDialog) {
        var category by remember { mutableStateOf(FundCategory.UNRESTRICTED_DONATION) }
        var amount by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEntryDialog = false },
            title = { Text("Post Double-Entry Transaction") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 360.dp)) {
                    item {
                        FundCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text("${cat.label} (${if (cat.defaultRestricted) "R" else "U"})") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    item { OutlinedTextField(amount, { amount = it }, label = { Text("Amount (PKR) *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(desc, { desc = it }, label = { Text("Description *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                }
            },
            confirmButton = {
                Button(enabled = amount.isNotBlank() && desc.isNotBlank(), onClick = {
                    viewModel.recordFinancialTransaction(category, amount, desc)
                    showEntryDialog = false
                }) { Text("Post Entry") }
            },
            dismissButton = { TextButton(onClick = { showEntryDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LedgerRow(label: String, amountMinor: Long) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(MoneyAndDecimal.formatMinor(amountMinor), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}
