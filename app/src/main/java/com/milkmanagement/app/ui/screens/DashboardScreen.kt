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
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Alignment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.BigActionCard
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.SectionTitle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
            val actions = listOf(
                Triple(Icons.Filled.Person, L("Add Consumer", "உறுப்பினரைச் சேர்"), "consumers"),
                Triple(Icons.Filled.Search, L("Search Consumer", "உறுப்பினரைத் தேடு"), "consumers"),
                Triple(Icons.Filled.Create, L("Enter Milk Details", "பால் விவரம் பதிவு"), "entry"),
                Triple(Icons.Filled.Info, L("Scan Milk Bill", "பால் பில் ஸ்கேன்"), "bill"),
                Triple(Icons.Filled.List, L("View Reports", "அறிக்கைகளைப் பார்"), "reports"),
                Triple(Icons.Filled.Share, L("Create Documents", "ஆவணங்களை உருவாக்கு"), "reports"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { (icon, title, route) ->
                            ActionTile(icon, title, Modifier.weight(1f)) { onOpen(route) }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                ActionTile(
                    Icons.Filled.Settings,
                    L("Settings", "அமைப்புகள்"),
                    Modifier.fillMaxWidth(),
                ) { onOpen("settings") }
            }
        }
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

@Composable
private fun ActionTile(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier.heightIn(min = 92.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                title,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
