package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.docs.DocumentGenerator
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.ConfirmDialog
import com.milkmanagement.app.ui.components.EmptyState
import com.milkmanagement.app.ui.components.InfoRow
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.SectionTitle
import com.milkmanagement.app.ui.shareText
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    consumerId: Long,
    onBack: () -> Unit,
) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val consumer = consumers.firstOrNull { it.id == consumerId }
    if (consumer == null) {
        EmptyState(L("Member not found.", "உறுப்பினர் இல்லை."))
        return
    }

    val memberEntries = entries.filter { it.consumerId == consumerId }
    val memberPayments = payments.filter { it.consumerId == consumerId }
    val totalLitres = memberEntries.sumOf { it.litres }
    val totalAmount = memberEntries.sumOf { it.amount }
    val paid = memberPayments.sumOf { it.amount }
    val balance = totalAmount - paid

    var showEdit by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun statementPdf(): File = DocumentGenerator.writePdf(
        context,
        "Member Statement - ${consumer.memberCode}",
        consumer.name,
        listOf("Date", "Session", "Litres", "Rate", "Amount"),
        memberEntries.map { entry ->
            listOf(
                DateUtils.display(entry.dateKey),
                if (entry.session == "M") "Morning" else "Evening",
                String.format(Locale.US, "%.1f", entry.litres),
                String.format(Locale.US, "%.0f", entry.rate),
                String.format(Locale.US, "%.0f", entry.amount),
            )
        },
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        consumer.memberCode,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        consumer.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        consumer.memberCode + " · " + if (consumer.active) {
                            L("Active", "இயக்கத்தில்")
                        } else {
                            L("Inactive", "நிறுத்தப்பட்டது")
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Card {
            Column(Modifier.padding(16.dp)) {
                SectionTitle(L("Personal details", "தனிப்பட்ட விவரம்"))
                InfoRow(L("Phone", "தொலைபேசி"), consumer.phone.ifBlank { "-" })
                InfoRow(L("Address", "முகவரி"), consumer.address.ifBlank { "-" })
                InfoRow(
                    L("Joined", "சேர்ந்த தேதி"),
                    SimpleDateFormat("dd-MM-yyyy", Locale.US)
                        .format(Date(consumer.joinedAt)),
                )
            }
        }

        Card {
            Column(Modifier.padding(16.dp)) {
                SectionTitle(L("Bank details", "வங்கி விவரம்"))
                InfoRow(L("Bank", "வங்கி"), consumer.bankName.ifBlank { "-" })
                InfoRow(L("A/C No", "கணக்கு எண்"), consumer.accountNo.ifBlank { "-" })
                InfoRow("IFSC", consumer.ifsc.ifBlank { "-" })
            }
        }

        Card {
            Column(Modifier.padding(16.dp)) {
                SectionTitle(L("Milk summary", "பால் கணக்கு"))
                InfoRow(L("Total litres", "மொத்த லிட்டர்"), String.format(Locale.US, "%.1f L", totalLitres))
                InfoRow(L("Total amount", "மொத்த தொகை"), String.format(Locale.US, "₹ %.0f", totalAmount))
                InfoRow(L("Paid", "செலுத்தியது"), String.format(Locale.US, "₹ %.0f", paid))
                InfoRow(L("Balance", "நிலுவை"), String.format(Locale.US, "₹ %.0f", balance))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    DocumentGenerator.shareFile(context, statementPdf(), "application/pdf")
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("PDF")
            }
            OutlinedButton(
                onClick = {
                    DocumentGenerator.printPdf(context, statementPdf(), "Member Statement")
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(L("Print", "அச்சிடு"))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { showEdit = true }, modifier = Modifier.weight(1f)) {
                Text(L("Edit", "திருத்து"))
            }
            OutlinedButton(
                onClick = {
                    val statement = buildString {
                        appendLine("Milk Manager")
                        appendLine("${consumer.memberCode} - ${consumer.name}")
                        appendLine("Phone: ${consumer.phone}")
                        appendLine("Total milk: ${String.format(Locale.US, "%.1f", totalLitres)} L")
                        appendLine("Total amount: ₹${String.format(Locale.US, "%.0f", totalAmount)}")
                        appendLine("Paid: ₹${String.format(Locale.US, "%.0f", paid)}")
                        append("Balance: ₹${String.format(Locale.US, "%.0f", balance)}")
                    }
                    shareText(context, statement)
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(L("Share", "பகிர்"))
            }
            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f)) {
                Text(L("Delete", "நீக்கு"), color = MaterialTheme.colorScheme.error)
            }
        }

        SectionTitle(L("Milk records", "பால் பதிவுகள்"))
        if (memberEntries.isEmpty()) {
            EmptyState(L("No milk records for this member yet.", "இந்த உறுப்பினருக்கு பால் பதிவு இல்லை."))
        } else {
            memberEntries.forEach { entry ->
                EntryRow(entry = entry, consumer = consumer, onDelete = { viewModel.deleteEntry(entry) })
            }
        }

        SectionTitle(L("Payment history", "பணம் வரலாறு"))
        if (memberPayments.isEmpty()) {
            EmptyState(L("No payments for this member yet.", "இந்த உறுப்பினருக்கு பணம் பதிவு இல்லை."))
        } else {
            memberPayments.forEach { payment ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                String.format(Locale.US, "₹ %.0f", payment.amount),
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                DateUtils.display(payment.dateKey),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEdit) {
        ConsumerFormDialog(
            initial = consumer,
            onDismiss = { showEdit = false },
            onSave = { name, phone, address, bank, account, ifsc, rate ->
                viewModel.updateConsumer(
                    consumer.copy(
                        name = name,
                        phone = phone,
                        address = address,
                        bankName = bank,
                        accountNo = account,
                        ifsc = ifsc,
                        rate = rate,
                    )
                )
                showEdit = false
            },
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = L("Delete member?", "உறுப்பினரை நீக்கவா?"),
            text = L(
                "All milk records and payments of this member will also be deleted.",
                "இந்த உறுப்பினரின் அனைத்து பால் பதிவுகளும் பணமும் நீக்கப்படும்.",
            ),
            confirmLabel = L("Delete", "நீக்கு"),
            onConfirm = {
                viewModel.deleteConsumer(consumer)
                onBack()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
