package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.Consumer
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.EmptyState
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.SectionTitle
import java.util.Locale

@Composable
fun PaymentsScreen(viewModel: MainViewModel) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    var payTarget by remember { mutableStateOf<Consumer?>(null) }

    val dues = consumers.map { consumer ->
        val total = entries.filter { it.consumerId == consumer.id }.sumOf { it.amount }
        val paid = payments.filter { it.consumerId == consumer.id }.sumOf { it.amount }
        consumer to (total - paid)
    }

    if (consumers.isEmpty()) {
        EmptyState(
            L(
                "No consumers added yet. Add a member first.",
                "இன்னும் உறுப்பினர்கள் à®šà¯‡à®°à¯à®•à¯à®•à®ªà¯à®ªà®Ÿà®µà®¿à®²à¯à®²à¯ˆ. முதலில் à®‰à®±à¯à®ªà¯à®ªà®¿à®©à®°à¯ˆà®š் à®šேர்க்கவும்.",
            )
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { SectionTitle(L("Balance by member", "உறுப்பினர் வாரியாக à®¨à®¿à®²à¯à®µà¯ˆ")) }
        items(dues, key = { it.first.id }) { (consumer, due) ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${consumer.memberCode} - ${consumer.name}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        )
                        Text(
                            L("Balance", "à®¨à®¿à®²à¯à®µà¯ˆ") + " " +
                                String.format(Locale.US, "₹ %.0f", due),
                            fontSize = 12.sp,
                            color = if (due > 0) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    if (due > 0) {
                        Button(onClick = { payTarget = consumer }) {
                            Text(L("Pay", "à®šெலுத்து"))
                        }
                    } else {
                        Text(
                            L("Paid", "à®šà¯†à®²à¯à®¤à¯à®¤à®ªà¯à®ªà®Ÿà¯à®Ÿது"),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
        }

        item { SectionTitle(L("Recent payments", "à®šமீபத்திய பணம்")) }
        if (payments.isEmpty()) {
            item { EmptyState(L("No payments yet.", "இன்னும் பணம் பதிவு à®‡à®²à¯à®²à¯ˆ.")) }
        } else {
            items(payments, key = { it.id }) { payment ->
                val consumer = consumers.firstOrNull { it.id == payment.consumerId }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                consumer?.let { "${it.memberCode} - ${it.name}" } ?: "-",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                DateUtils.display(payment.dateKey) + " · " +
                                    String.format(Locale.US, "₹ %.0f", payment.amount),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { viewModel.deletePayment(payment) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = L("Delete", "நீக்கு"),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    payTarget?.let { consumer ->
        val due = dues.firstOrNull { it.first.id == consumer.id }?.second ?: 0.0
        PaymentDialog(
            consumer = consumer,
            due = due,
            onDismiss = { payTarget = null },
            onSave = { amount, note ->
                viewModel.addPayment(consumer.id, amount, note)
                payTarget = null
            },
        )
    }
}

@Composable
private fun PaymentDialog(
    consumer: Consumer,
    due: Double,
    onDismiss: () -> Unit,
    onSave: (Double, String) -> Unit,
) {
    var amount by remember { mutableStateOf(String.format(Locale.US, "%.0f", due)) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val amountError = L("Please enter a valid amount.", "சரியான தொகையை உள்ளிடவும்.")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(L("Add payment", "பணம் பதிவு à®šெய்")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${consumer.memberCode} - ${consumer.name}",
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    L("Balance", "à®¨à®¿à®²à¯à®µà¯ˆ") + " " +
                        String.format(Locale.US, "₹ %.0f", due),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(L("Amount", "à®¤à¯Šà®•à¯ˆ")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(L("Note (optional)", "குறிப்பு (விருப்பம்)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = amount.toDoubleOrNull()
                if (parsed == null || parsed <= 0) {
                    error = amountError
                } else {
                    onSave(parsed, note.trim())
                }
            }) { Text(L("Save", "à®šேமி")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(L("Cancel", "ரத்து")) }
        },
    )
}
