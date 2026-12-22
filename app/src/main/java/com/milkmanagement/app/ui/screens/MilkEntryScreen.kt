package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.EmptyState
import com.milkmanagement.app.ui.components.L
import java.util.Locale

@Composable
fun MilkEntryScreen(viewModel: MainViewModel) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()

    var selectedId by remember { mutableStateOf(-1L) }
    var session by remember { mutableStateOf("M") }
    var litres by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (consumers.isEmpty()) {
        EmptyState(
            L(
                "Add a member first, then enter milk details.",
                "à®®à¯à®¤à®²à®¿à®²à¯ à®‰à®±à¯à®ªà¯à®ªà®¿à®©à®°à¯ˆà®šà¯ à®šà¯‡à®°à¯à®•à¯à®•à®µà¯à®®à¯, à®ªà®¿à®±à®•à¯ à®ªà®¾à®²à¯ à®µà®¿à®µà®°à®™à¯à®•à®³à¯ˆà®ªà¯ à®ªà®¤à®¿à®µà¯ à®šà¯†à®¯à¯à®¯à®µà¯à®®à¯.",
            )
        )
        return
    }

    val selected = consumers.firstOrNull { it.id == selectedId }
    val amount = (litres.toDoubleOrNull() ?: 0.0) * (rate.toDoubleOrNull() ?: 0.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            L("Select member", "à®‰à®±à¯à®ªà¯à®ªà®¿à®©à®°à¯ˆà®¤à¯ à®¤à¯‡à®°à¯à®µà¯à®šà¯†à®¯à¯"),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    selected?.let { "${it.memberCode} - ${it.name}" }
                        ?: L("Choose member", "à®‰à®±à¯à®ªà¯à®ªà®¿à®©à®°à¯ˆà®¤à¯ à®¤à¯‡à®°à¯à®¨à¯à®¤à¯†à®Ÿà¯")
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                consumers.forEach { consumer ->
                    DropdownMenuItem(
                        text = { Text("${consumer.memberCode} - ${consumer.name}") },
                        onClick = {
                            selectedId = consumer.id
                            rate = consumer.rate.toString()
                            expanded = false
                        },
                    )
                }
            }
        }

        Text(
            L("Session", "à®¨à¯‡à®°à®®à¯"),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SessionButton(
                label = L("Morning", "à®•à®¾à®²à¯ˆ"),
                selected = session == "M",
                modifier = Modifier.weight(1f),
            ) { session = "M" }
            SessionButton(
                label = L("Evening", "à®®à®¾à®²à¯ˆ"),
                selected = session == "E",
                modifier = Modifier.weight(1f),
            ) { session = "E" }
        }

        OutlinedTextField(
            value = litres,
            onValueChange = { litres = it },
            label = { Text(L("Litres", "à®²à®¿à®Ÿà¯à®Ÿà®°à¯")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = rate,
            onValueChange = { rate = it },
            label = { Text(L("Rate (â‚¹ per litre)", "à®µà®¿à®²à¯ˆ (â‚¹ à®’à®°à¯ à®²à®¿à®Ÿà¯à®Ÿà®°à¯)")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp)) {
                Text(L("Amount", "à®¤à¯Šà®•à¯ˆ"), fontSize = 14.sp)
                Spacer(Modifier.weight(1f))
                Text(
                    String.format(Locale.US, "â‚¹ %.2f", amount),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }

        Button(
            onClick = {
                val parsedLitres = litres.toDoubleOrNull()
                val parsedRate = rate.toDoubleOrNull()
                if (selected == null) {
                    error = L("Please select a member.", "à®‰à®±à¯à®ªà¯à®ªà®¿à®©à®°à¯ˆà®¤à¯ à®¤à¯‡à®°à¯à®µà¯à®šà¯†à®¯à¯à®¯à®µà¯à®®à¯.")
                } else if (parsedLitres == null || parsedLitres <= 0) {
                    error = L("Please enter litres.", "à®²à®¿à®Ÿà¯à®Ÿà®°à¯ˆ à®‰à®³à¯à®³à®¿à®Ÿà®µà¯à®®à¯.")
                } else if (parsedRate == null || parsedRate <= 0) {
                    error = L("Please enter the rate.", "à®µà®¿à®²à¯ˆà®¯à¯ˆ à®‰à®³à¯à®³à®¿à®Ÿà®µà¯à®®à¯.")
                } else {
                    error = null
                    viewModel.addEntry(selected.id, session, parsedLitres, parsedRate) {
                        litres = ""
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            Text(L("Save Milk Entry", "à®ªà®¾à®²à¯ à®ªà®¤à®¿à®µà¯ˆà®šà¯ à®šà¯‡à®®à®¿"), fontSize = 16.sp)
        }

        Text(
            L(
                "Tip: one member can have only one entry per session each day. If it already exists, edit or delete it in Milk Records.",
                "à®•à¯à®±à®¿à®ªà¯à®ªà¯: à®’à®°à¯ à®‰à®±à¯à®ªà¯à®ªà®¿à®©à®°à¯à®•à¯à®•à¯ à®’à®°à¯ à®¨à¯‡à®°à®¤à¯à®¤à®¿à®²à¯ à®’à®°à¯ à®¨à®¾à®³à¯ˆà®•à¯à®•à¯ à®’à®°à¯ à®ªà®¤à®¿à®µà¯ à®®à®Ÿà¯à®Ÿà¯à®®à¯. à®à®±à¯à®•à®©à®µà¯‡ à®‡à®°à¯à®¨à¯à®¤à®¾à®²à¯ à®ªà®¾à®²à¯ à®ªà®¤à®¿à®µà¯à®•à®³à®¿à®²à¯ à®¤à®¿à®°à¯à®¤à¯à®¤à®µà¯à®®à¯ à®…à®²à¯à®²à®¤à¯ à®¨à¯€à®•à¯à®•à®µà¯à®®à¯.",
            ),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SessionButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    if (selected) {
        Button(onClick = onClick, modifier = modifier.height(48.dp)) {
            Text(label)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier.height(48.dp)) {
            Text(label)
        }
    }
}
