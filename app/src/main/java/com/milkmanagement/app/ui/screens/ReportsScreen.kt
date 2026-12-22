package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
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
import com.milkmanagement.app.ui.components.EmptyState
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.SectionTitle
import com.milkmanagement.app.ui.shareText
import java.util.Locale

@Composable
fun ReportsScreen(viewModel: MainViewModel) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var monthKey by remember { mutableStateOf(DateUtils.monthOf(DateUtils.todayKey())) }
    val monthEntries = entries.filter { DateUtils.monthOf(it.dateKey) == monthKey }
    val totalLitres = monthEntries.sumOf { it.litres }
    val totalAmount = monthEntries.sumOf { it.amount }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                IconButton(onClick = { monthKey = DateUtils.shiftMonth(monthKey, -1) }) {
                    Text("‹", fontSize = 22.sp)
                }
                Text(
                    DateUtils.monthLabel(monthKey),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = { monthKey = DateUtils.shiftMonth(monthKey, 1) }) {
                    Text("›", fontSize = 22.sp)
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        L("Total milk", "மொத்த பால்"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        String.format(Locale.US, "%.1f L", totalLitres),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        L("Total amount", "மொத்த தொகை") + " " +
                            String.format(Locale.US, "₹ %.0f", totalAmount),
                        fontSize = 14.sp,
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    val report = buildString {
                        appendLine("Milk Manager - ${DateUtils.monthLabel(monthKey)}")
                        appendLine("Total milk: ${String.format(Locale.US, "%.1f", totalLitres)} L")
                        appendLine("Total amount: ₹${String.format(Locale.US, "%.0f", totalAmount)}")
                        appendLine()
                        consumers.forEach { consumer ->
                            val list = monthEntries.filter { it.consumerId == consumer.id }
                            if (list.isNotEmpty()) {
                                appendLine(
                                    "${consumer.memberCode} ${consumer.name}: " +
                                        "${String.format(Locale.US, "%.1f", list.sumOf { it.litres })} L, " +
                                        "₹${String.format(Locale.US, "%.0f", list.sumOf { it.amount })}"
                                )
                            }
                        }
                    }
                    shareText(context, report)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(L("Share report", "அறிக்கையைப் பகிர்"))
            }
        }

        item {
            val headers = listOf("ID", "Name", "Morning", "Evening", "Total L", "Amount")
            val rows = consumers.mapNotNull { consumer ->
                val list = monthEntries.filter { it.consumerId == consumer.id }
                if (list.isEmpty()) null else listOf(
                    consumer.memberCode,
                    consumer.name,
                    String.format(Locale.US, "%.1f", list.filter { it.session == "M" }.sumOf { it.litres }),
                    String.format(Locale.US, "%.1f", list.filter { it.session == "E" }.sumOf { it.litres }),
                    String.format(Locale.US, "%.1f", list.sumOf { it.litres }),
                    String.format(Locale.US, "%.0f", list.sumOf { it.amount }),
                )
            }
            val title = "Milk Collection Report"
            val subtitle = DateUtils.monthLabel(monthKey)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val file = DocumentGenerator.writePdf(context, title, subtitle, headers, rows)
                        DocumentGenerator.shareFile(context, file, "application/pdf")
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("PDF") }
                OutlinedButton(
                    onClick = {
                        val file = DocumentGenerator.writeDocx(context, title, subtitle, headers, rows)
                        DocumentGenerator.shareFile(
                            context, file,
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Word") }
                OutlinedButton(
                    onClick = {
                        val file = DocumentGenerator.writeXlsx(context, title, headers, rows)
                        DocumentGenerator.shareFile(
                            context, file,
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Excel") }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val file = DocumentGenerator.writePdf(context, title, subtitle, headers, rows)
                    DocumentGenerator.printPdf(context, file, "Milk Report")
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(L("Print", "அச்சிடு")) }
        }

        if (monthEntries.isEmpty()) {
            item {
                EmptyState(
                    L(
                        "No records in this month.",
                        "இந்த மாதத்தில் பதிவுகள் இல்லை.",
                    )
                )
            }
        } else {
            item { SectionTitle(L("By member", "உறுப்பினர் வாரியாக")) }
            items(consumers, key = { it.id }) { consumer ->
                val list = monthEntries.filter { it.consumerId == consumer.id }
                if (list.isNotEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${consumer.memberCode} - ${consumer.name}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                )
                                Text(
                                    String.format(
                                        Locale.US,
                                        "%.1f L · ₹%.0f",
                                        list.sumOf { it.litres },
                                        list.sumOf { it.amount },
                                    ),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
