package com.milkmanagement.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DfDate
import com.milkmanagement.app.ui.components.IconSquare
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.PillStyle
import com.milkmanagement.app.ui.components.StatusPill
import com.milkmanagement.app.ui.theme.DfOnPrimary
import com.milkmanagement.app.ui.theme.DfOnSurface
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOutlineVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSecondary
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfSurfaceLowest
import com.milkmanagement.app.ui.theme.DfText
import com.milkmanagement.app.ui.theme.DfWarning
import java.util.Locale

private data class DashboardStats(
    val todayEntries: List<com.milkmanagement.app.data.MilkEntry>,
    val yesterdayEntries: List<com.milkmanagement.app.data.MilkEntry>,
    val todayMorningEntries: List<com.milkmanagement.app.data.MilkEntry>,
    val todayEveningEntries: List<com.milkmanagement.app.data.MilkEntry>,
    val todayTotal: Double,
    val yesterdayTotal: Double,
    val todayMorning: Double,
    val todayEvening: Double,
    val activeTodayCount: Int,
    val morningMemberCount: Int,
    val eveningMemberCount: Int,
    val delta: Double,
)

@Composable
fun DashboardScreen(viewModel: MainViewModel, onOpen: (String) -> Unit) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val ownerName by viewModel.ownerName.collectAsStateWithLifecycle()
    val centerName by viewModel.centerName.collectAsStateWithLifecycle()

    val todayKey = DateUtils.todayKey()
    val yesterdayKey = DfDate.shiftDays(todayKey, -1)

    val stats = remember(entries, todayKey, yesterdayKey) {
        val today = entries.filter { it.dateKey == todayKey }
        val yesterday = entries.filter { it.dateKey == yesterdayKey }
        val morning = today.filter { it.session == "M" }
        val evening = today.filter { it.session == "E" }
        val total = today.sumOf { it.litres }
        val yTotal = yesterday.sumOf { it.litres }
        DashboardStats(
            todayEntries = today,
            yesterdayEntries = yesterday,
            todayMorningEntries = morning,
            todayEveningEntries = evening,
            todayTotal = total,
            yesterdayTotal = yTotal,
            todayMorning = morning.sumOf { it.litres },
            todayEvening = evening.sumOf { it.litres },
            activeTodayCount = today.map { it.consumerId }.distinct().size,
            morningMemberCount = morning.map { it.consumerId }.distinct().size,
            eveningMemberCount = evening.map { it.consumerId }.distinct().size,
            delta = total - yTotal,
        )
    }
    val todayEntries = stats.todayEntries
    val yesterdayEntries = stats.yesterdayEntries
    val todayMorningEntries = stats.todayMorningEntries
    val todayEveningEntries = stats.todayEveningEntries
    val todayTotal = stats.todayTotal
    val yesterdayTotal = stats.yesterdayTotal
    val todayMorning = stats.todayMorning
    val todayEvening = stats.todayEvening
    val activeTodayCount = stats.activeTodayCount
    val morningMemberCount = stats.morningMemberCount
    val eveningMemberCount = stats.eveningMemberCount
    val delta = stats.delta

    val displayOwner = ownerName.ifBlank { L("Owner", "உரிமையாளர்") }
    val displayCenter = centerName.ifBlank {
        L("My Collection Center", "என் பால் சேகரிப்பு மையம்")
    }

    val listState = rememberLazyListState()
    // Welcome bar hides while scrolling down and returns at the top of the list.
    val showWelcome by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 40
        }
    }

    val deltaText = when {
        todayEntries.isEmpty() && yesterdayEntries.isEmpty() -> L("No entries yet", "இன்னும் பதிவு இல்லை")
        yesterdayEntries.isEmpty() -> String.format(Locale.US, "%d ", todayEntries.size) +
            L("entries today", "இன்றைய பதிவுகள்")
        delta >= 0 -> String.format(Locale.US, "+%.1f L ", delta) +
            L("vs yesterday", "நேற்றை விட")
        else -> String.format(Locale.US, "%.1f L ", delta) +
            L("vs yesterday", "நேற்றை விட")
    }
    val deltaColor = when {
        todayEntries.isEmpty() && yesterdayEntries.isEmpty() -> DfOnSurfaceVariant
        yesterdayEntries.isEmpty() -> DfPrimary
        delta >= 0 -> DfPrimary
        else -> DfOnSurfaceVariant
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface),
    ) {
        // Sticky White Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = DfSurfaceLowest,
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DfPrimary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WaterDrop,
                            contentDescription = null,
                            tint = DfOnPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DairyFlow",
                            style = DfText.TitleMd,
                            maxLines = 1,
                        )
                        Text(
                            text = DfDate.headerDate(todayKey),
                            style = DfText.LabelSm.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                        )
                    }
                    Surface(
                        onClick = { onOpen("settings") },
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = DfSecondary,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = L("Open settings", "அமைப்புகளைத் திற"),
                                tint = DfPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 1.dp,
                    color = DfOutlineVariant,
                )

                AnimatedVisibility(visible = showWelcome) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = L("Welcome, $displayOwner", "வணக்கம், $displayOwner"),
                                    style = DfText.HeadlineMd,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = displayCenter,
                                    style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            StatusPill(
                                text = L("Center Open", "மையம் திறந்துள்ளது"),
                                style = PillStyle.Success,
                                icon = Icons.Outlined.CheckCircle,
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                    }
                }
            }
        }

        // Scrollable Body
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // Today's Summary
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = L("Today's Summary", "இன்றைய சுருக்கம்"),
                            style = DfText.TitleMd,
                        )
                        Text(
                            text = L("View Report", "அறிக்கை பார்"),
                            style = DfText.LabelLg.copy(color = DfPrimary),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpen("reports") }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SummaryMetricCard(
                            label = L("Today's Total Milk", "இன்றைய மொத்த பால்"),
                            icon = Icons.Outlined.WaterDrop,
                            iconTint = DfPrimary,
                            value = String.format(Locale.US, "%.1f L", todayTotal),
                            valueStyle = DfText.DisplayLgMobile,
                            footText = deltaText,
                            footColor = deltaColor,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        SummaryMetricCard(
                            label = L("Today Total Members", "இன்றைய மொத்த உறுப்பினர்"),
                            icon = Icons.Outlined.Groups,
                            iconTint = DfPrimary,
                            value = activeTodayCount.toString(),
                            valueStyle = DfText.DisplayLgMobile,
                            footText = L("Morning", "காலை") + " $morningMemberCount · " +
                                L("Evening", "மாலை") + " $eveningMemberCount",
                            footColor = DfOnSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SummaryMetricCard(
                            label = L("Morning Milk", "காலை பால்"),
                            icon = Icons.Outlined.WbSunny,
                            iconTint = DfWarning,
                            value = String.format(Locale.US, "%.1f L", todayMorning),
                            valueStyle = DfText.HeadlineLg,
                            footText = String.format(Locale.US, "%d ", todayMorningEntries.size) +
                                L("entries", "பதிவுகள்"),
                            footColor = DfOnSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        SummaryMetricCard(
                            label = L("Evening Milk", "மாலை பால்"),
                            icon = Icons.Outlined.NightsStay,
                            iconTint = DfOnSurfaceVariant,
                            value = String.format(Locale.US, "%.1f L", todayEvening),
                            valueStyle = DfText.HeadlineLg,
                            footText = String.format(Locale.US, "%d ", todayEveningEntries.size) +
                                L("entries", "பதிவுகள்"),
                            footColor = DfOnSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }

                    if (consumers.isEmpty() && entries.isEmpty()) {
                        DairyCard(
                            containerColor = DfSecondary,
                            borderColor = DfOutlineVariant,
                            contentPadding = 14.dp,
                        ) {
                            Text(
                                text = L(
                                    "Getting started: add or import members in Settings, then tap Milk Entry to record morning and evening collections.",
                                    "தொடங்குவதற்கு: அமைப்புகளில் உறுப்பினர்களைச் சேர்க்கவும் அல்லது இறக்கவும், பின்னர் பால் பதிவில் காலை மற்றும் மாலை சேகரிப்பைப் பதிவு செய்யுங்கள்.",
                                ),
                                style = DfText.BodyMd.copy(color = DfOnSurface),
                            )
                        }
                    }
                }
            }

            // Quick Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = L("Quick Actions", "விரைவு செயல்கள்"),
                        style = DfText.TitleMd,
                    )

                    // Full-width green primary CTA card: Milk Entry
                    Surface(
                        onClick = { onOpen("entry") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = DfPrimary,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(DfOnPrimary.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddAPhoto,
                                        contentDescription = null,
                                        tint = DfOnPrimary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = L("Milk Entry", "பால் பதிவு"),
                                        style = DfText.TitleMd.copy(color = DfOnPrimary),
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = L(
                                            "Upload receipt or record collection",
                                            "ரசீது பதிவேற்றவும் அல்லது பதிவு செய்யவும்",
                                        ),
                                        style = DfText.BodyMd.copy(color = DfOnPrimary.copy(alpha = 0.92f)),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = DfOnPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    // 2x2 Quick Action Cards (NO Payments tile on Dashboard)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        QuickActionCard(
                            icon = Icons.Outlined.Group,
                            title = L("Members", "உறுப்பினர்கள்"),
                            subtitle = L("Profiles & bank info", "விவரம் & வங்கி"),
                            onClick = { onOpen("consumers") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        QuickActionCard(
                            icon = Icons.Outlined.BarChart,
                            title = L("Reports", "அறிக்கைகள்"),
                            subtitle = L("Daily & monthly totals", "தினசரி & மாதாந்திர"),
                            onClick = { onOpen("reports") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        QuickActionCard(
                            icon = Icons.Outlined.Description,
                            title = L("Documents", "ஆவணங்கள்"),
                            subtitle = L("Statements & slips", "அறிக்கை & ரசீது"),
                            onClick = { onOpen("documents") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        QuickActionCard(
                            icon = Icons.Outlined.Settings,
                            title = L("Settings", "அமைப்புகள்"),
                            subtitle = L("Dairy & preferences", "மையம் & மொழி"),
                            onClick = { onOpen("settings") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    value: String,
    valueStyle: androidx.compose.ui.text.TextStyle,
    footText: String,
    footColor: Color,
    modifier: Modifier = Modifier,
) {
    DairyCard(
        modifier = modifier,
        contentPadding = 16.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = DfText.LabelSm,
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Column {
                Text(
                    text = value,
                    style = valueStyle.copy(color = DfOnSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = footText,
                    style = DfText.LabelSm.copy(
                        color = footColor,
                        fontWeight = if (footColor == DfPrimary) FontWeight.Medium else FontWeight.Normal,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DairyCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = 16.dp,
    ) {
        IconSquare(icon = icon, size = 40.dp, iconSize = 22.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = DfText.TitleMd,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = DfText.LabelSm,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
