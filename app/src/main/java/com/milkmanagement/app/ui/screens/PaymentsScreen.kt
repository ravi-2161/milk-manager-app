package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.Consumer
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DairyEmptyState
import com.milkmanagement.app.ui.components.DairyHeader
import com.milkmanagement.app.ui.components.DfDate
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.memberName
import com.milkmanagement.app.ui.components.PillStyle
import com.milkmanagement.app.ui.components.SectionTitle
import com.milkmanagement.app.ui.components.StatusPill
import com.milkmanagement.app.ui.theme.DfError
import com.milkmanagement.app.ui.theme.DfOnPrimary
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOutlineVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfSurfaceLowest
import com.milkmanagement.app.ui.theme.DfText
import java.util.Locale

@Composable
fun PaymentsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    var payTarget by remember { mutableStateOf<Consumer?>(null) }

    val dues = consumers.map { consumer ->
        val total = entries.filter { it.consumerId == consumer.id }.sumOf { it.amount }
        val paid = payments.filter { it.consumerId == consumer.id }.sumOf { it.amount }
        consumer to (total - paid)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface),
    ) {
        DairyHeader(
            title = L("Payments", "பணம் செலுத்துதல்"),
            subtitle = L("Member balances & payouts", "உறுப்பினர் நிலுவை & பணம்"),
            onBack = onBack,
        )

        if (consumers.isEmpty()) {
            Box(Modifier.padding(16.dp)) {
                DairyEmptyState(
                    icon = Icons.Outlined.Payments,
                    title = L("No members yet", "இன்னும் உறுப்பினர்கள் இல்லை"),
                    subtitle = L(
                        "Add members first to track balances and record payouts.",
                        "நிலுவையைக் கண்காணிக்கவும் பணம் பதிவு செய்யவும் முதலில் உறுப்பினர்களைச் சேர்க்கவும்.",
                    ),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { SectionTitle(L("Balance by member", "உறுப்பினர் வாரியாக நிலுவை")) }
                items(dues, key = { it.first.id }) { (consumer, due) ->
                    DairyCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${memberName(consumer.name, consumer.nameTa)} (${consumer.memberCode})",
                                    style = DfText.TitleMd,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = L("Balance: ", "நிலுவை: ") +
                                        String.format(Locale.US, "₹ %.0f", due),
                                    style = DfText.LabelSm.copy(
                                        color = if (due > 0) DfError else DfPrimary,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                            if (due > 0) {
                                Button(
                                    onClick = { payTarget = consumer },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = DfPrimary),
                                    modifier = Modifier.heightIn(min = 40.dp),
                                ) {
                                    Text(
                                        L("Pay", "செலுத்து"),
                                        style = DfText.LabelLg.copy(color = DfOnPrimary),
                                    )
                                }
                            } else {
                                StatusPill(
                                    text = L("Paid", "செலுத்தப்பட்டது"),
                                    style = PillStyle.Success,
                                )
                            }
                        }
                    }
                }

                item { SectionTitle(L("Recent payments", "சமீபத்திய பணம்")) }
                if (payments.isEmpty()) {
                    item {
                        DairyEmptyState(
                            icon = Icons.Outlined.Payments,
                            title = L("No payments yet", "இன்னும் பணம் பதிவு இல்லை"),
                            subtitle = L(
                                "Tap Pay next to a member with a pending balance to record a payment.",
                                "நிலுவை உள்ள உறுப்பினர் அருகில் செலுத்து அழுத்தி பணத்தைப் பதிவு செய்யவும்.",
                            ),
                        )
                    }
                } else {
                    items(payments.sortedByDescending { it.dateKey }, key = { it.id }) { payment ->
                        val consumer = consumers.firstOrNull { it.id == payment.consumerId }
                        DairyCard(contentPadding = 12.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = consumer?.let { "${memberName(it.name, it.nameTa)} (${it.memberCode})" } ?: "—",
                                        style = DfText.TitleMd,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = DfDate.fullDate(payment.dateKey) + " · " +
                                            String.format(Locale.US, "₹ %.0f", payment.amount) +
                                            if (payment.note.isNotBlank()) " · ${payment.note}" else "",
                                        style = DfText.LabelSm.copy(fontFeatureSettings = "tnum"),
                                    )
                                }
                                IconButton(onClick = { viewModel.deletePayment(payment) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = L("Delete", "நீக்கு"),
                                        tint = DfError,
                                    )
                                }
                            }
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
        containerColor = DfSurfaceLowest,
        shape = RoundedCornerShape(16.dp),
        title = { Text(L("Add payment", "பணம் பதிவு செய்"), style = DfText.HeadlineMd) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${memberName(consumer.name, consumer.nameTa)} (${consumer.memberCode})", style = DfText.TitleMd)
                Text(
                    L("Balance: ", "நிலுவை: ") + String.format(Locale.US, "₹ %.0f", due),
                    style = DfText.LabelSm.copy(color = DfOnSurfaceVariant, fontFeatureSettings = "tnum"),
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(L("Amount (₹)", "தொகை (₹)")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DfPrimary,
                        unfocusedBorderColor = DfOutlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(L("Note (optional)", "குறிப்பு (விருப்பம்)")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DfPrimary,
                        unfocusedBorderColor = DfOutlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Text(it, style = DfText.LabelSm.copy(color = DfError))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = amount.toDoubleOrNull()
                    if (parsed == null || parsed <= 0) {
                        error = amountError
                    } else {
                        onSave(parsed, note.trim())
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DfPrimary),
            ) {
                Text(L("Save", "சேமி"), style = DfText.LabelLg.copy(color = DfOnPrimary))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L("Cancel", "ரத்து"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
            }
        },
    )
}
