package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.remember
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
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.EmptyState
import com.milkmanagement.app.ui.components.L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsumersScreen(viewModel: MainViewModel, onOpenProfile: (Long) -> Unit) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var formOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Consumer?>(null) }

    val filtered = consumers.filter {
        query.isBlank() ||
            it.name.contains(query, ignoreCase = true) ||
            it.memberCode.contains(query, ignoreCase = true)
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                label = {
                    Text(L("Search by name or Member ID", "Ã Â®ÂªÃ Â¯â€ Ã Â®Â¯Ã Â®Â°Ã Â¯Â Ã Â®â€¦Ã Â®Â²Ã Â¯ÂÃ Â®Â²Ã Â®Â¤Ã Â¯Â Ã Â®â€°Ã Â®Â±Ã Â¯ÂÃ Â®ÂªÃ Â¯ÂÃ Â®ÂªÃ Â®Â¿Ã Â®Â©Ã Â®Â°Ã Â¯Â Ã Â®Å½Ã Â®Â£Ã Â¯ÂÃ Â®Â£Ã Â®Â¾Ã Â®Â²Ã Â¯Â Ã Â®Â¤Ã Â¯â€¡Ã Â®Å¸Ã Â¯Â"))
                },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            )

            when {
                consumers.isEmpty() -> EmptyState(
                    L(
                        "No consumers added yet. Tap + to add the first member.",
                        "Ã Â®â€¡Ã Â®Â©Ã Â¯ÂÃ Â®Â©Ã Â¯ÂÃ Â®Â®Ã Â¯Â Ã Â®â€°Ã Â®Â±Ã Â¯ÂÃ Â®ÂªÃ Â¯ÂÃ Â®ÂªÃ Â®Â¿Ã Â®Â©Ã Â®Â°Ã Â¯ÂÃ Â®â€¢Ã Â®Â³Ã Â¯Â Ã Â®Å¡Ã Â¯â€¡Ã Â®Â°Ã Â¯ÂÃ Â®â€¢Ã Â¯ÂÃ Â®â€¢Ã Â®ÂªÃ Â¯ÂÃ Â®ÂªÃ Â®Å¸Ã Â®ÂµÃ Â®Â¿Ã Â®Â²Ã Â¯ÂÃ Â®Â²Ã Â¯Ë†. + Ã Â®â€¦Ã Â®Â´Ã Â¯ÂÃ Â®Â¤Ã Â¯ÂÃ Â®Â¤Ã Â®Â¿ Ã Â®Â®Ã Â¯ÂÃ Â®Â¤Ã Â®Â²Ã Â¯Â Ã Â®â€°Ã Â®Â±Ã Â¯ÂÃ Â®ÂªÃ Â¯ÂÃ Â®ÂªÃ Â®Â¿Ã Â®Â©Ã Â®Â°Ã Â¯Ë†Ã Â®Å¡Ã Â¯Â Ã Â®Å¡Ã Â¯â€¡Ã Â®Â°Ã Â¯ÂÃ Â®â€¢Ã Â¯ÂÃ Â®â€¢Ã Â®ÂµÃ Â¯ÂÃ Â®Â®Ã Â¯Â.",
                    )
                )
                filtered.isEmpty() -> EmptyState(
                    L("No member found for this search.", "Ã Â®â€¡Ã Â®Â¨Ã Â¯ÂÃ Â®Â¤Ã Â®Â¤Ã Â¯Â Ã Â®Â¤Ã Â¯â€¡Ã Â®Å¸Ã Â®Â²Ã Â¯ÂÃ Â®â€¢Ã Â¯ÂÃ Â®â€¢Ã Â¯Â Ã Â®â€°Ã Â®Â±Ã Â¯ÂÃ Â®ÂªÃ Â¯ÂÃ Â®ÂªÃ Â®Â¿Ã Â®Â©Ã Â®Â°Ã Â¯Â Ã Â®â€¡Ã Â®Â²Ã Â¯ÂÃ Â®Â²Ã Â¯Ë†.")
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.id }) { consumer ->
                        Card(
                            onClick = { onOpenProfile(consumer.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        consumer.memberCode,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        consumer.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        consumer.memberCode + " Ã‚Â· " + if (consumer.active) {
                                            L("Active", "Ã Â®â€¡Ã Â®Â¯Ã Â®â€¢Ã Â¯ÂÃ Â®â€¢Ã Â®Â¤Ã Â¯ÂÃ Â®Â¤Ã Â®Â¿Ã Â®Â²Ã Â¯Â")
                                        } else {
                                            L("Inactive", "Ã Â®Â¨Ã Â®Â¿Ã Â®Â±Ã Â¯ÂÃ Â®Â¤Ã Â¯ÂÃ Â®Â¤Ã Â®ÂªÃ Â¯ÂÃ Â®ÂªÃ Â®Å¸Ã Â¯ÂÃ Â®Å¸Ã Â®Â¤Ã Â¯Â")
                                        },
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editing = null
                formOpen = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = L("Add member", "Ã Â®â€°Ã Â®Â±Ã Â¯ÂÃ Â®ÂªÃ Â¯ÂÃ Â®ÂªÃ Â®Â¿Ã Â®Â©Ã Â®Â°Ã Â¯Ë†Ã Â®Å¡Ã Â¯Â Ã Â®Å¡Ã Â¯â€¡Ã Â®Â°Ã Â¯Â"))
        }
    }

    if (formOpen) {
        ConsumerFormDialog(
            initial = editing,
            onDismiss = { formOpen = false },
            onSave = { name, phone, address, bank, account, ifsc, rate ->
                val current = editing
                if (current == null) {
                    viewModel.addConsumer(name, phone, address, bank, account, ifsc, rate)
                } else {
                    viewModel.updateConsumer(
                        current.copy(
                            name = name,
                            phone = phone,
                            address = address,
                            bankName = bank,
                            accountNo = account,
                            ifsc = ifsc,
                            rate = rate,
                        )
                    )
                }
                formOpen = false
            },
        )
    }
}

@Composable
fun ConsumerFormDialog(
    initial: Consumer?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Double) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var bank by remember { mutableStateOf(initial?.bankName ?: "") }
    var account by remember { mutableStateOf(initial?.accountNo ?: "") }
    var ifsc by remember { mutableStateOf(initial?.ifsc ?: "") }
    var rate by remember { mutableStateOf(initial?.rate?.toString() ?: "40") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) L("Add Consumer", "Ã Â®â€°Ã Â®Â±Ã Â¯ÂÃ Â®ÂªÃ Â¯ÂÃ Â®ÂªÃ Â®Â¿Ã Â®Â©Ã Â®Â°Ã Â¯Ë†Ã Â®Å¡Ã Â¯Â Ã Â®Å¡Ã Â¯â€¡Ã Â®Â°Ã Â¯Â")
                else L("Edit Consumer", "Ã Â®â€°Ã Â®Â±Ã Â¯ÂÃ Â®ÂªÃ Â¯ÂÃ Â®ÂªÃ Â®Â¿Ã Â®Â©Ã Â®Â°Ã Â¯Ë†Ã Â®Â¤Ã Â¯Â Ã Â®Â¤Ã Â®Â¿Ã Â®Â°Ã Â¯ÂÃ Â®Â¤Ã Â¯ÂÃ Â®Â¤Ã Â¯Â")
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(L("Name *", "Ã Â®ÂªÃ Â¯â€ Ã Â®Â¯Ã Â®Â°Ã Â¯Â *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(L("Phone number", "Ã Â®Â¤Ã Â¯Å Ã Â®Â²Ã Â¯Ë†Ã Â®ÂªÃ Â¯â€¡Ã Â®Å¡Ã Â®Â¿ Ã Â®Å½Ã Â®Â£Ã Â¯Â")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(L("Address", "Ã Â®Â®Ã Â¯ÂÃ Â®â€¢Ã Â®ÂµÃ Â®Â°Ã Â®Â¿")) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bank,
                    onValueChange = { bank = it },
                    label = { Text(L("Bank name", "Ã Â®ÂµÃ Â®â„¢Ã Â¯ÂÃ Â®â€¢Ã Â®Â¿ Ã Â®ÂªÃ Â¯â€ Ã Â®Â¯Ã Â®Â°Ã Â¯Â")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = account,
                    onValueChange = { account = it },
                    label = { Text(L("Account number", "Ã Â®â€¢Ã Â®Â£Ã Â®â€¢Ã Â¯ÂÃ Â®â€¢Ã Â¯Â Ã Â®Å½Ã Â®Â£Ã Â¯Â")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = ifsc,
                    onValueChange = { ifsc = it },
                    label = { Text("IFSC") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = rate,
                    onValueChange = { rate = it },
                    label = { Text(L("Milk rate (Ã¢â€šÂ¹ per litre)", "Ã Â®ÂªÃ Â®Â¾Ã Â®Â²Ã Â¯Â Ã Â®ÂµÃ Â®Â¿Ã Â®Â²Ã Â¯Ë† (Ã¢â€šÂ¹ Ã Â®â€™Ã Â®Â°Ã Â¯Â Ã Â®Â²Ã Â®Â¿Ã Â®Å¸Ã Â¯ÂÃ Â®Å¸Ã Â®Â°Ã Â¯Â)")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsedRate = rate.toDoubleOrNull()
                if (name.isBlank()) {
                    error = L("Please enter the name.", "Ã Â®ÂªÃ Â¯â€ Ã Â®Â¯Ã Â®Â°Ã Â¯Ë† Ã Â®â€°Ã Â®Â³Ã Â¯ÂÃ Â®Â³Ã Â®Â¿Ã Â®Å¸Ã Â®ÂµÃ Â¯ÂÃ Â®Â®Ã Â¯Â.")
                } else if (parsedRate == null || parsedRate <= 0) {
                    error = L("Please enter a valid rate.", "Ã Â®Å¡Ã Â®Â°Ã Â®Â¿Ã Â®Â¯Ã Â®Â¾Ã Â®Â© Ã Â®ÂµÃ Â®Â¿Ã Â®Â²Ã Â¯Ë†Ã Â®Â¯Ã Â¯Ë† Ã Â®â€°Ã Â®Â³Ã Â¯ÂÃ Â®Â³Ã Â®Â¿Ã Â®Å¸Ã Â®ÂµÃ Â¯ÂÃ Â®Â®Ã Â¯Â.")
                } else {
                    onSave(
                        name.trim(), phone.trim(), address.trim(),
                        bank.trim(), account.trim(), ifsc.trim(), parsedRate,
                    )
                }
            }) { Text(L("Save", "Ã Â®Å¡Ã Â¯â€¡Ã Â®Â®Ã Â®Â¿")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(L("Cancel", "Ã Â®Â°Ã Â®Â¤Ã Â¯ÂÃ Â®Â¤Ã Â¯Â")) }
        },
    )
}
