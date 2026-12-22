package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.BigActionCard
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.SectionTitle
import java.util.Locale

@Composable
fun DashboardScreen(viewModel: MainViewModel, onOpen: (String) -> Unit) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()

    val todayKey = DateUtils.todayKey()
    val todayEntries = entries.filter { it.dateKey == todayKey }
    val todayLitres = todayEntries.sumOf { it.litres }
    val todayAmount = todayEntries.sumOf { it.amount }
    val balance = entries.sumOf { it.amount } - payments.sumOf { it.amount }

    var showScanInfo by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Milk Manager", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                L("Manage · Calculate · Generate · Share", "நிர்வகி · à®•à®£à®•à¯à®•à®¿à®Ÿு · உருவாக்கு · பகிர்"),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            if (consumers.isEmpty() && entries.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text(
                            L("Welcome!", "வணக்கம்!"),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            L(
                                "Start by adding a member, then enter the milk details each day.",
                                "முதலில் à®‰à®±à¯à®ªà¯à®ªà®¿à®©à®°à¯ˆà®š் à®šேர்த்து, தினமும் பால் à®µà®¿à®µà®°à®™à¯à®•à®³à¯ˆப் பதிவு à®šெய்யுங்கள்.",
                            ),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryBox(
                        modifier = Modifier.weight(1f),
                        label = L("Today milk", "à®‡à®©à¯à®±à¯ˆய பால்"),
                        value = if (todayEntries.isEmpty()) {
                            L("No entries", "பதிவு à®‡à®²à¯à®²à¯ˆ")
                        } else {
                            String.format(Locale.US, "%.1f L", todayLitres)
                        },
                    )
                    SummaryBox(
                        modifier = Modifier.weight(1f),
                        label = L("Today amount", "à®‡à®©à¯à®±à¯ˆய à®¤à¯Šà®•à¯ˆ"),
                        value = if (todayEntries.isEmpty()) {
                            L("No entries", "பதிவு à®‡à®²à¯à®²à¯ˆ")
                        } else {
                            String.format(Locale.US, "₹ %.0f", todayAmount)
                        },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryBox(
                        modifier = Modifier.weight(1f),
                        label = L("Members", "உறுப்பினர்கள்"),
                        value = consumers.size.toString(),
                    )
                    SummaryBox(
                        modifier = Modifier.weight(1f),
                        label = L("Pending amount", "à®¨à®¿à®²à¯à®µà¯ˆ à®¤à¯Šà®•à¯ˆ"),
                        value = String.format(Locale.US, "₹ %.0f", balance),
                    )
                }
            }
        }

        item { SectionTitle(L("Quick actions", "à®µà®¿à®°à¯ˆவு à®šெயல்கள்")) }

        item {
            BigActionCard(
                icon = Icons.Filled.Person,
                title = L("Add Consumer", "à®‰à®±à¯à®ªà¯à®ªà®¿à®©à®°à¯ˆà®š் à®šேர்"),
                subtitle = L("Create a new member", "புதிய உறுப்பினர்"),
                onClick = { onOpen("consumers") },
            )
        }
        item {
            BigActionCard(
                icon = Icons.Filled.Search,
                title = L("Search Consumer", "à®‰à®±à¯à®ªà¯à®ªà®¿à®©à®°à¯ˆத் à®¤à¯‡à®Ÿு"),
                subtitle = L("Find by name or Member ID", "பெயர் அல்லது à®Žண்ணால் à®¤à¯‡à®Ÿு"),
                onClick = { onOpen("consumers") },
            )
        }
        item {
            BigActionCard(
                icon = Icons.Filled.Create,
                title = L("Enter Milk Details", "பால் விவரம் பதிவு"),
                subtitle = L("Morning and evening entry", "à®•à®¾à®²à¯ˆ மற்றும் à®®à®¾à®²à¯ˆ பதிவு"),
                onClick = { onOpen("entry") },
            )
        }
        item {
            BigActionCard(
                icon = Icons.Filled.Info,
                title = L("Scan Milk Bill", "பால் பில் ஸ்கேன்"),
                subtitle = L("Tap to see what is possible", "à®Žன்ன à®®à¯à®Ÿியும் à®Žன்று பார்"),
                onClick = { showScanInfo = true },
            )
        }
        item {
            BigActionCard(
                icon = Icons.Filled.List,
                title = L("View Reports", "à®…à®±à®¿à®•à¯à®•à¯ˆà®•à®³à¯ˆப் பார்"),
                subtitle = L("Monthly totals and statements", "மாத கணக்கு மற்றும் à®…à®±à®¿à®•à¯à®•à¯ˆ"),
                onClick = { onOpen("reports") },
            )
        }
        item {
            BigActionCard(
                icon = Icons.Filled.Share,
                title = L("Create Documents", "à®†à®µà®£à®™à¯à®•à®³à¯ˆ உருவாக்கு"),
                subtitle = L("Open reports and share them", "à®…à®±à®¿à®•à¯à®•à¯ˆà®¯à¯ˆத் திறந்து பகிர்"),
                onClick = { onOpen("reports") },
            )
        }
        item {
            BigActionCard(
                icon = Icons.Filled.Settings,
                title = L("Settings", "à®…à®®à¯ˆப்புகள்"),
                subtitle = L("Language and app information", "à®®à¯Šழி மற்றும் à®šெயலி விவரம்"),
                onClick = { onOpen("settings") },
            )
        }
    }

    if (showScanInfo) {
        AlertDialog(
            onDismissRequest = { showScanInfo = false },
            title = { Text(L("Scan Milk Bill", "பால் பில் ஸ்கேன்")) },
            text = {
                Text(
                    L(
                        "Camera bill scanning and OCR are not in this version yet. You can enter the milk details manually now.",
                        "பில் à®ªà¯à®•à¯ˆà®ªà¯à®ªà®Ÿம் மற்றும் OCR இந்த பதிப்பில் இன்னும் à®‡à®²à¯à®²à¯ˆ. இப்போது பால் à®µà®¿à®µà®°à®™à¯à®•à®³à¯ˆ à®•à¯ˆà®®à¯à®±à¯ˆயாக பதிவு à®šெய்யலாம்.",
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showScanInfo = false
                    onOpen("entry")
                }) { Text(L("Enter manually", "à®•à¯ˆà®®à¯à®±à¯ˆயாக பதிவு à®šெய்")) }
            },
            dismissButton = {
                TextButton(onClick = { showScanInfo = false }) {
                    Text(L("Close", "à®®à¯‚à®Ÿு"))
                }
            },
        )
    }
}

@Composable
private fun SummaryBox(modifier: Modifier = Modifier, label: String, value: String) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                label,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(value, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
    }
}
