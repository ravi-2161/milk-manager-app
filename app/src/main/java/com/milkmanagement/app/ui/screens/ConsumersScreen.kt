package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.background
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.Consumer
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.EmptyState
import com.milkmanagement.app.ui.components.L
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsumersScreen(viewModel: MainViewModel, onOpenProfile: (Long) -> Unit) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var formOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Consumer?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() } ?: ""
                }
                viewModel.importMembers(text)
            }
        }
    }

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
                    Text(L("Search by name or Member ID", "பெயர் அல்லது உறுப்பினர் எண்ணால் தேடு"))
                },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = { importLauncher.launch("*/*") }) {
                    Text(
                        L("Import member list (CSV)", "உறுப்பினர் பட்டியலை இறக்கு (CSV)"),
                        fontSize = 12.sp,
                    )
                }
            }

            when {
                consumers.isEmpty() -> EmptyState(
                    L(
                        "No consumers added yet. Tap + to add the first member.",
                        "இன்னும் உறுப்பினர்கள் சேர்க்கப்படவில்லை. + அழுத்தி முதல் உறுப்பினரைச் சேர்க்கவும்.",
                    )
                )
                filtered.isEmpty() -> EmptyState(
                    L("No member found for this search.", "இந்தத் தேடலுக்கு உறுப்பினர் இல்லை.")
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
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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
                                Icon(
                                    Icons.Filled.KeyboardArrowRight,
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
            Icon(Icons.Filled.Add, contentDescription = L("Add member", "உறுப்பினரைச் சேர்"))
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
    val nameError = L("Please enter the name.", "பெயரை உள்ளிடவும்.")
    val rateError = L("Please enter a valid rate.", "சரியான விலையை உள்ளிடவும்.")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) L("Add Consumer", "உறுப்பினரைச் சேர்")
                else L("Edit Consumer", "உறுப்பினரைத் திருத்து")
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
                    label = { Text(L("Name *", "பெயர் *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(L("Phone number", "தொலைபேசி எண்")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(L("Address", "முகவரி")) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bank,
                    onValueChange = { bank = it },
                    label = { Text(L("Bank name", "வங்கி பெயர்")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = account,
                    onValueChange = { account = it },
                    label = { Text(L("Account number", "கணக்கு எண்")) },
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
                    label = { Text(L("Milk rate (₹ per litre)", "பால் விலை (₹ ஒரு லிட்டர்)")) },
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
                    error = nameError
                } else if (parsedRate == null || parsedRate <= 0) {
                    error = rateError
                } else {
                    onSave(
                        name.trim(), phone.trim(), address.trim(),
                        bank.trim(), account.trim(), ifsc.trim(), parsedRate,
                    )
                }
            }) { Text(L("Save", "சேமி")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(L("Cancel", "ரத்து")) }
        },
    )
}
