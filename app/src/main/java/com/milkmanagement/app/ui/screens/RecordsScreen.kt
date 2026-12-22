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
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.Consumer
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.data.MilkEntry
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.ConfirmDialog
import com.milkmanagement.app.ui.components.EmptyState
import com.milkmanagement.app.ui.components.L
import java.util.Locale

@Composable
fun RecordsScreen(viewModel: MainViewModel) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    var deleteTarget by remember { mutableStateOf<MilkEntry?>(null) }
    val byId = consumers.associateBy { it.id }

    if (entries.isEmpty()) {
        EmptyState(
            L(
                "No milk records yet. Enter milk details first.",
                "இன்னும் பால் பதிவுகள் இல்லை. முதலில் பால் விவரங்களைப் பதிவு செய்யவும்.",
            )
        )
        return
    }

    val grouped = entries.groupBy { it.dateKey }.toSortedMap(compareByDescending { it })

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        grouped.forEach { (dateKey, dayEntries) ->
            item(key = "header-$dateKey") {
                Text(
                    DateUtils.display(dateKey),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                )
            }
            items(dayEntries, key = { it.id }) { entry ->
                EntryRow(
                    entry = entry,
                    consumer = byId[entry.consumerId],
                    onDelete = { deleteTarget = entry },
                )
            }
        }
    }

    deleteTarget?.let { target ->
        ConfirmDialog(
            title = L("Delete entry?", "பதிவை நீக்கவா?"),
            text = L(
                "This milk entry will be removed permanently.",
                "இந்தப் பால் பதிவு நிரந்தரமாக நீக்கப்படும்.",
            ),
            confirmLabel = L("Delete", "நீக்கு"),
            onConfirm = { viewModel.deleteEntry(target) },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
fun EntryRow(entry: MilkEntry, consumer: Consumer?, onDelete: (() -> Unit)? = null) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    consumer?.let { "${it.memberCode} - ${it.name}" } ?: "-",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    (if (entry.session == "M") L("Morning", "காலை") else L("Evening", "மாலை")) +
                        " · " + String.format(Locale.US, "%.1f L", entry.litres) +
                        " · ₹" + String.format(Locale.US, "%.0f", entry.amount),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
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
