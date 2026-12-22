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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.PersonAdd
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
                L("Manage · Calculate · Generate · Share", "நிர்வகி · கணக்கிடு · உருவாக்கு · பகிர்"),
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
                                "முதலில் உறுப்பினரைச் சேர்த்து, தினமும் பால் விவரங்களைப் பதிவு செய்யுங்கள்.",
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
                        label = L("Today milk", "இன்றைய பால்"),
                        value = if (todayEntries.isEmpty()) {
                            L("No entries", "பதிவு இல்லை")
                        } else {
                            String.format(Locale.US, "%.1f L", todayLitres)
                        },
                    )
                    SummaryBox(
                        modifier = Modifier.weight(1f),
                        label = L("Today amount", "இன்றைய தொகை"),
                        value = if (todayEntries.isEmpty()) {
                            L("No entries", "பதிவு இல்லை")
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
                        label = L("Pending amount", "நிலுவை தொகை"),
                        value = String.format(Locale.US, "₹ %.0f", balance),
                    )
                }
            }
        }

        item { SectionTitle(L("Quick actions", "விரைவு செயல்கள்")) }

        item {
            BigActionCard(
                icon = Icons.Filled.PersonAdd,
                title = L("Add Consumer", "உறுப்பினரைச் சேர்"),
                subtitle = L("Create a new member", "புதிய உறுப்பினர்"),
                onClick = { onOpen("consumers") },
            )
        }
        item {
            BigActionCard(
                icon = Icons.Filled.Search,
                title = L("Search Consumer", "உறுப்பினரைத் தேடு"),
                subtitle = L("Find by name or Member ID", "பெயர் அல்லது எண்ணால் தேடு"),
                onClick = { onOpen("consumers") },
            )
        }
        item {
            BigActionCard(
                icon = Icons.Filled.LocalDrink,
                title = L("Enter Milk Details", "பால் விவரம் பதிவு"),
                subtitle = L("Morning and evening entry", "காலை மற்றும் மாலை பதிவு"),
                onClick = { onOpen("entry") },
            )
        }
        item {
            BigActionCard(
                icon = Icons.Filled.CameraAlt,
                title = L("Scan Milk Bill", "பால் பில் ஸ்கேன்"),
                subtitle = L("Tap to see what is possible", "என்ன முடியும் என்று பார்"),
                onClick = { showScanInfo = true },
            )
        }
        item {
            BigActionCard(
                icon = Icons.Filled.Assessment,
                title = L("View Reports", "அறிக்கைகளைப் பார்"),
                subtitle = L("Monthly totals and statements", "மாத கணக்கு மற்றும் அறிக்கை"),
                onClick = { onOpen("reports") },
            )
        }
        item {
            BigActionCard(
                icon = Icons.Filled.Description,
                title = L("Create Documents", "ஆவணங்களை உருவாக்கு"),
                subtitle = L("Open reports and share them", "அறிக்கையைத் திறந்து பகிர்"),
                onClick = { onOpen("reports") },
            )
        }
        item {
            BigActionCard(
                icon = Icons.Filled.Settings,
                title = L("Settings", "அமைப்புகள்"),
                subtitle = L("Language and app information", "மொழி மற்றும் செயலி விவரம்"),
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
                        "பில் புகைப்படம் மற்றும் OCR இந்த பதிப்பில் இன்னும் இல்லை. இப்போது பால் விவரங்களை கைமுறையாக பதிவு செய்யலாம்.",
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showScanInfo = false
                    onOpen("entry")
                }) { Text(L("Enter manually", "கைமுறையாக பதிவு செய்")) }
            },
            dismissButton = {
                TextButton(onClick = { showScanInfo = false }) {
                    Text(L("Close", "மூடு"))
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
