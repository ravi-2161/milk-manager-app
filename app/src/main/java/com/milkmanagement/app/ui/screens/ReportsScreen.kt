package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.docs.DocumentGenerator
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DairyEmptyState
import com.milkmanagement.app.ui.components.DairyHeader
import com.milkmanagement.app.ui.components.DfDate
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.SavedDocRecord
import com.milkmanagement.app.ui.components.SavedDocsStore
import com.milkmanagement.app.ui.components.showDatePicker
import com.milkmanagement.app.ui.shareText
import com.milkmanagement.app.ui.theme.DfOnPrimary
import com.milkmanagement.app.ui.theme.DfOnSecondary
import com.milkmanagement.app.ui.theme.DfOnSuccessContainer
import com.milkmanagement.app.ui.theme.DfOnSurface
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOutlineVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSecondary
import com.milkmanagement.app.ui.theme.DfSecondaryContainer
import com.milkmanagement.app.ui.theme.DfSuccessContainer
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfSurfaceLow
import com.milkmanagement.app.ui.theme.DfSurfaceLowest
import com.milkmanagement.app.ui.theme.DfText
import java.util.Locale
import java.util.UUID

private enum class ReportPeriod { Daily, Weekly, Monthly }

private data class ChartBar(
    val label: String,
    val morning: Double,
    val evening: Double,
    val highlighted: Boolean = false,
)

private data class BreakdownRow(
    val label: String,
    val morning: Double,
    val evening: Double,
    /** Monthly-report litres used where a member had no daily entries (monthly period only). */
    val extra: Double = 0.0,
) {
    val total: Double get() = morning + evening + extra
}

@Composable
fun ReportsScreen(viewModel: MainViewModel) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val monthlyReports by viewModel.monthlyReports.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var period by remember { mutableStateOf(ReportPeriod.Daily) }
    var filterDateKey by remember { mutableLongStateOf(DateUtils.todayKey()) }
    var exportDialogOpen by remember { mutableStateOf(false) }
    var exportToast by remember { mutableStateOf<String?>(null) }

    val selectedMonthKey = DateUtils.monthOf(filterDateKey)

    // Filter entries for the 3 summary metric cards
    val periodEntries = remember(entries, period, filterDateKey) {
        when (period) {
            ReportPeriod.Daily -> entries.filter { it.dateKey == filterDateKey }
            ReportPeriod.Weekly -> {
                val startKey = DfDate.shiftDays(filterDateKey, -6)
                entries.filter { it.dateKey in startKey..filterDateKey }
            }
            ReportPeriod.Monthly -> entries.filter { DateUtils.monthOf(it.dateKey) == selectedMonthKey }
        }
    }

    val statMorning = periodEntries.filter { it.session == "M" }.sumOf { it.litres }
    val statEvening = periodEntries.filter { it.session == "E" }.sumOf { it.litres }

    // Precedence rule: daily entries always win; monthly data is used only for
    // members that have no daily entries at all in the selected month.
    val monthlyFallback = remember(entries, monthlyReports, period, filterDateKey) {
        if (period != ReportPeriod.Monthly) emptyList()
        else {
            val withDaily = entries
                .filter { DateUtils.monthOf(it.dateKey) == selectedMonthKey }
                .map { it.consumerId }
                .toSet()
            monthlyReports.filter {
                it.monthKey == selectedMonthKey && it.consumerId !in withDaily
            }
        }
    }
    val fallbackLitres = monthlyFallback.sumOf { it.litres }
    val statTotal = statMorning + statEvening + fallbackLitres

    // Chart bars built strictly from real Room entries
    val chartBars = remember(entries, period, filterDateKey) {
        when (period) {
            ReportPeriod.Daily -> {
                (-2..2).map { offset ->
                    val dk = DfDate.shiftDays(filterDateKey, offset)
                    val list = entries.filter { it.dateKey == dk }
                    ChartBar(
                        label = DfDate.dayOfWeekShort(dk),
                        morning = list.filter { it.session == "M" }.sumOf { it.litres },
                        evening = list.filter { it.session == "E" }.sumOf { it.litres },
                        highlighted = offset == 0,
                    )
                }
            }
            ReportPeriod.Weekly -> {
                (3 downTo 0).map { weeksAgo ->
                    val endDk = DfDate.shiftDays(filterDateKey, -weeksAgo * 7)
                    val startDk = DfDate.shiftDays(endDk, -6)
                    val list = entries.filter { it.dateKey in startDk..endDk }
                    ChartBar(
                        label = DfDate.shortDayMonth(endDk),
                        morning = list.filter { it.session == "M" }.sumOf { it.litres },
                        evening = list.filter { it.session == "E" }.sumOf { it.litres },
                        highlighted = weeksAgo == 0,
                    )
                }
            }
            ReportPeriod.Monthly -> {
                (4 downTo 0).map { monthsAgo ->
                    val mk = DateUtils.shiftMonth(selectedMonthKey, -monthsAgo)
                    val list = entries.filter { DateUtils.monthOf(it.dateKey) == mk }
                    ChartBar(
                        label = DfDate.monthShort(mk),
                        morning = list.filter { it.session == "M" }.sumOf { it.litres },
                        evening = list.filter { it.session == "E" }.sumOf { it.litres },
                        highlighted = monthsAgo == 0,
                    )
                }
            }
        }
    }

    // Breakdown rows from real entries
    val breakdownRows = remember(entries, period, filterDateKey) {
        when (period) {
            ReportPeriod.Daily -> {
                entries
                    .filter { it.dateKey <= filterDateKey }
                    .groupBy { it.dateKey }
                    .toSortedMap(compareByDescending { it })
                    .entries
                    .take(10)
                    .map { (dk, list) ->
                        BreakdownRow(
                            label = DfDate.shortDayMonth(dk),
                            morning = list.filter { it.session == "M" }.sumOf { it.litres },
                            evening = list.filter { it.session == "E" }.sumOf { it.litres },
                        )
                    }
            }
            ReportPeriod.Weekly -> {
                (0..3).mapNotNull { weeksAgo ->
                    val endDk = DfDate.shiftDays(filterDateKey, -weeksAgo * 7)
                    val startDk = DfDate.shiftDays(endDk, -6)
                    val list = entries.filter { it.dateKey in startDk..endDk }
                    if (list.isEmpty()) null else BreakdownRow(
                        label = "${DfDate.shortDayMonth(startDk)} – ${DfDate.shortDayMonth(endDk)}",
                        morning = list.filter { it.session == "M" }.sumOf { it.litres },
                        evening = list.filter { it.session == "E" }.sumOf { it.litres },
                    )
                }
            }
            ReportPeriod.Monthly -> {
                val dailyByMonth = entries.groupBy { DateUtils.monthOf(it.dateKey) }
                val withDaily = entries
                    .map { DateUtils.monthOf(it.dateKey) to it.consumerId }
                    .toSet()
                val extraByMonth = monthlyReports
                    .filter { (it.monthKey to it.consumerId) !in withDaily }
                    .groupBy { it.monthKey }
                (dailyByMonth.keys + extraByMonth.keys)
                    .sortedDescending()
                    .take(12)
                    .map { mk ->
                        val list = dailyByMonth[mk].orEmpty()
                        BreakdownRow(
                            label = DfDate.monthYearFull(mk),
                            morning = list.filter { it.session == "M" }.sumOf { it.litres },
                            evening = list.filter { it.session == "E" }.sumOf { it.litres },
                            extra = extraByMonth[mk].orEmpty().sumOf { it.litres },
                        )
                    }
            }
        }
    }

    val chartTitle = when (period) {
        ReportPeriod.Daily -> L("Daily Collection Split", "தினசரி சேகரிப்பு")
        ReportPeriod.Weekly -> L("Weekly Collection Split", "வாராந்திர சேகரிப்பு")
        ReportPeriod.Monthly -> L("Monthly Collection Split", "மாதாந்திர சேகரிப்பு")
    }

    val periodLabel = when (period) {
        ReportPeriod.Daily -> L("Daily", "தினசரி")
        ReportPeriod.Weekly -> L("Weekly", "வாராந்திர")
        ReportPeriod.Monthly -> L("Monthly", "மாதாந்திர")
    }

    val reportSubtitle = when (period) {
        ReportPeriod.Daily -> DfDate.fullDate(filterDateKey)
        ReportPeriod.Weekly -> "${DfDate.shortDayMonth(DfDate.shiftDays(filterDateKey, -6))} – ${DfDate.fullDate(filterDateKey)}"
        ReportPeriod.Monthly -> DfDate.monthYearFull(selectedMonthKey)
    }

    fun exportHeaders() = listOf("ID", "Name", "Morning L", "Evening L", "Total L", "Amount")

    fun exportRows() = consumers.mapNotNull { consumer ->
        val list = periodEntries.filter { it.consumerId == consumer.id }
        if (list.isNotEmpty()) {
            listOf(
                consumer.memberCode,
                consumer.name,
                String.format(Locale.US, "%.1f", list.filter { it.session == "M" }.sumOf { it.litres }),
                String.format(Locale.US, "%.1f", list.filter { it.session == "E" }.sumOf { it.litres }),
                String.format(Locale.US, "%.1f", list.sumOf { it.litres }),
                String.format(Locale.US, "%.0f", list.sumOf { it.amount }),
            )
        } else if (period == ReportPeriod.Monthly) {
            // Daily missing → monthly data is used for this member.
            monthlyFallback.find { it.consumerId == consumer.id }?.let { mr ->
                listOf(
                    consumer.memberCode,
                    consumer.name,
                    "-",
                    "-",
                    String.format(Locale.US, "%.1f", mr.litres),
                    String.format(Locale.US, "%.0f", mr.amount),
                )
            }
        } else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface),
    ) {
        // White Sticky Header with Export button and Period Tabs
        DairyHeader(
            title = L("Reports", "அறிக்கைகள்"),
            subtitle = L("Milk collection totals & trends", "பால் சேகரிப்பு மொத்தம் & போக்கு"),
            trailing = {
                Button(
                    onClick = { exportDialogOpen = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DfPrimary,
                        contentColor = DfOnPrimary,
                    ),
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = L("Export Report", "ஏற்றுமதி"),
                        style = DfText.LabelLg.copy(color = DfOnPrimary),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            },
            extraContent = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DfSurfaceLow)
                        .border(1.dp, DfOutlineVariant, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PeriodTab(
                        label = L("Daily", "தினசரி"),
                        selected = period == ReportPeriod.Daily,
                        onClick = { period = ReportPeriod.Daily },
                        modifier = Modifier.weight(1f),
                    )
                    PeriodTab(
                        label = L("Weekly", "வாராந்திர"),
                        selected = period == ReportPeriod.Weekly,
                        onClick = { period = ReportPeriod.Weekly },
                        modifier = Modifier.weight(1f),
                    )
                    PeriodTab(
                        label = L("Monthly", "மாதாந்திர"),
                        selected = period == ReportPeriod.Monthly,
                        onClick = { period = ReportPeriod.Monthly },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (exportToast != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = DfSuccessContainer,
                        border = BorderStroke(1.dp, DfPrimary),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = DfPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = exportToast!!,
                                style = DfText.BodyMd.copy(color = DfOnSuccessContainer),
                            )
                        }
                    }
                }
            }

            // Filter Date Card
            item {
                DairyCard(
                    onClick = {
                        showDatePicker(context, filterDateKey) { filterDateKey = it }
                    },
                    contentPadding = 14.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = L("Filter Date", "தேதி தேர்வு"),
                            style = DfText.LabelLg,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = DfDate.slashDate(filterDateKey),
                                style = DfText.BodyMd.copy(fontFeatureSettings = "tnum"),
                            )
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = DfOnSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // 3 Metric Cards
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ReportMetricCard(
                        label = L("Morning", "காலை"),
                        value = String.format(Locale.US, "%.1f L", statMorning),
                        isMint = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    ReportMetricCard(
                        label = L("Evening", "மாலை"),
                        value = String.format(Locale.US, "%.1f L", statEvening),
                        isMint = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    ReportMetricCard(
                        label = L("Total Milk", "மொத்த பால்"),
                        value = String.format(Locale.US, "%.1f L", statTotal),
                        isMint = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }

            // Monthly data note — shown only when monthly report data filled missing daily entries.
            if (period == ReportPeriod.Monthly && monthlyFallback.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = DfSecondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = DfPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = L(
                                    "Monthly data used for ${monthlyFallback.size} member(s) with no daily entries. Daily entries take priority when both exist.",
                                    "தினசரி பதிவு இல்லாத ${monthlyFallback.size} உறுப்பினர்களுக்கு மாதாந்திர தரவு பயன்படுத்தப்பட்டது. இரண்டும் இருக்கும்போது தினசரி பதிவே முன்னுரிமை.",
                                ),
                                style = DfText.LabelSm.copy(color = DfOnSurface),
                            )
                        }
                    }
                }
            }

            // Bar Chart Card
            item {
                DairyCard(contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = chartTitle,
                            style = DfText.TitleMd,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LegendDot(color = DfPrimary, label = L("Morning", "காலை"))
                            LegendDot(color = DfSecondaryContainer, label = L("Evening", "மாலை"))
                        }
                    }
                    Spacer(Modifier.height(14.dp))

                    val maxVal = chartBars.maxOfOrNull { maxOf(it.morning, it.evening) } ?: 0.0
                    if (maxVal <= 0.0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BarChart,
                                    contentDescription = null,
                                    tint = DfOnSurfaceVariant,
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = L(
                                        "No milk entries in this range yet.",
                                        "இந்த காலத்தில் பால் பதிவுகள் இல்லை.",
                                    ),
                                    style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(116.dp),
                            ) {
                                val baselineY = size.height - 2.dp.toPx()
                                drawLine(
                                    color = DfOutlineVariant,
                                    start = Offset(0f, baselineY),
                                    end = Offset(size.width, baselineY),
                                    strokeWidth = 1.dp.toPx(),
                                )
                                val groupWidth = size.width / chartBars.size
                                val barWidth = 14.dp.toPx().coerceAtMost(groupWidth * 0.28f)
                                val gap = 3.dp.toPx()
                                val maxHeight = (baselineY - 8.dp.toPx()).coerceAtLeast(1f)

                                chartBars.forEachIndexed { idx, bar ->
                                    val centerX = groupWidth * idx + groupWidth / 2f
                                    val mHeight = ((bar.morning / maxVal) * maxHeight).toFloat()
                                    val eHeight = ((bar.evening / maxVal) * maxHeight).toFloat()

                                    if (mHeight > 0f) {
                                        drawRoundRect(
                                            color = DfPrimary,
                                            topLeft = Offset(
                                                x = centerX - gap / 2f - barWidth,
                                                y = baselineY - mHeight,
                                            ),
                                            size = Size(barWidth, mHeight),
                                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                        )
                                    }
                                    if (eHeight > 0f) {
                                        drawRoundRect(
                                            color = DfSecondaryContainer,
                                            topLeft = Offset(
                                                x = centerX + gap / 2f,
                                                y = baselineY - eHeight,
                                            ),
                                            size = Size(barWidth, eHeight),
                                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                chartBars.forEach { bar ->
                                    Text(
                                        text = bar.label,
                                        style = DfText.LabelSm.copy(
                                            fontSize = 11.sp,
                                            color = if (bar.highlighted) DfOnSurface else DfOnSurfaceVariant,
                                            fontWeight = if (bar.highlighted) FontWeight.SemiBold else FontWeight.Medium,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Collection Breakdown Table
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = L("Collection Breakdown", "சேகரிப்பு விவரம்"),
                        style = DfText.TitleMd,
                    )

                    if (breakdownRows.isEmpty()) {
                        DairyEmptyState(
                            icon = Icons.Outlined.BarChart,
                            title = L("No records yet", "இன்னும் பதிவுகள் இல்லை"),
                            subtitle = L(
                                "Record morning or evening milk entries to see daily, weekly, and monthly totals here.",
                                "தினசரி, வாராந்திர மற்றும் மாதாந்திர மொத்தங்களைக் காண பால் பதிவுகளைச் சேர்க்கவும்.",
                            ),
                        )
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = DfSurfaceLowest,
                            border = BorderStroke(1.dp, DfOutlineVariant),
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DfSurfaceLow)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = L("Date", "தேதி"),
                                        style = DfText.LabelSm,
                                        modifier = Modifier.weight(1.3f),
                                    )
                                    Text(
                                        text = L("Morning", "காலை"),
                                        style = DfText.LabelSm,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = L("Evening", "மாலை"),
                                        style = DfText.LabelSm,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = L("Total", "மொத்தம்"),
                                        style = DfText.LabelSm,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                                breakdownRows.forEachIndexed { idx, row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = row.label,
                                            style = DfText.BodyMd.copy(fontFeatureSettings = "tnum"),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1.3f),
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f L", row.morning),
                                            style = DfText.BodyMd.copy(fontFeatureSettings = "tnum"),
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f L", row.evening),
                                            style = DfText.BodyMd.copy(fontFeatureSettings = "tnum"),
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f L", row.total),
                                            style = DfText.LabelLg.copy(
                                                color = DfPrimary,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (idx < breakdownRows.lastIndex) {
                                        HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (exportDialogOpen) {
        val headers = exportHeaders()
        val rows = exportRows()
        val title = "$periodLabel Milk Report"
        val docReadyMsg = L("Report generated and saved to Documents.", "அறிக்கை உருவாக்கப்பட்டு ஆவணங்களில் சேமிக்கப்பட்டது.")

        AlertDialog(
            onDismissRequest = { exportDialogOpen = false },
            containerColor = DfSurfaceLowest,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = L("Export Report", "அறிக்கையை ஏற்றுமதி செய்"),
                    style = DfText.HeadlineMd,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "$periodLabel · $reportSubtitle",
                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    )
                    ExportOptionRow(Icons.Outlined.PictureAsPdf, L("Export PDF & Share", "PDF ஏற்றுமதி & பகிர்")) {
                        val file = DocumentGenerator.writePdf(context, title, reportSubtitle, headers, rows)
                        SavedDocsStore.add(
                            context,
                            SavedDocRecord(
                                id = UUID.randomUUID().toString(),
                                title = "$periodLabel Report — $reportSubtitle",
                                filePath = file.absolutePath,
                                format = "PDF",
                                mimeType = "application/pdf",
                                createdAt = System.currentTimeMillis(),
                            ),
                        )
                        exportDialogOpen = false
                        exportToast = docReadyMsg
                        DocumentGenerator.shareFile(context, file, "application/pdf")
                    }
                    ExportOptionRow(Icons.Outlined.Description, L("Export Word (.docx)", "Word (.docx) ஏற்றுமதி")) {
                        val mime = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                        val file = DocumentGenerator.writeDocx(context, title, reportSubtitle, headers, rows)
                        SavedDocsStore.add(
                            context,
                            SavedDocRecord(
                                id = UUID.randomUUID().toString(),
                                title = "$periodLabel Report — $reportSubtitle",
                                filePath = file.absolutePath,
                                format = "DOCX",
                                mimeType = mime,
                                createdAt = System.currentTimeMillis(),
                            ),
                        )
                        exportDialogOpen = false
                        exportToast = docReadyMsg
                        DocumentGenerator.shareFile(context, file, mime)
                    }
                    ExportOptionRow(Icons.Outlined.TableChart, L("Export Excel (.xlsx)", "Excel (.xlsx) ஏற்றுமதி")) {
                        val mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        val file = DocumentGenerator.writeXlsx(context, title, headers, rows)
                        SavedDocsStore.add(
                            context,
                            SavedDocRecord(
                                id = UUID.randomUUID().toString(),
                                title = "$periodLabel Report — $reportSubtitle",
                                filePath = file.absolutePath,
                                format = "XLSX",
                                mimeType = mime,
                                createdAt = System.currentTimeMillis(),
                            ),
                        )
                        exportDialogOpen = false
                        exportToast = docReadyMsg
                        DocumentGenerator.shareFile(context, file, mime)
                    }
                    ExportOptionRow(Icons.Outlined.Print, L("Print PDF", "PDF அச்சிடு")) {
                        val file = DocumentGenerator.writePdf(context, title, reportSubtitle, headers, rows)
                        exportDialogOpen = false
                        DocumentGenerator.printPdf(context, file, title)
                    }
                    ExportOptionRow(Icons.Outlined.Share, L("Share Text Summary", "உரை சுருக்கம் பகிர்")) {
                        val text = buildString {
                            appendLine("DairyFlow — $periodLabel Report ($reportSubtitle)")
                            appendLine("Morning: ${String.format(Locale.US, "%.1f L", statMorning)}")
                            appendLine("Evening: ${String.format(Locale.US, "%.1f L", statEvening)}")
                            appendLine("Total: ${String.format(Locale.US, "%.1f L", statTotal)}")
                            appendLine()
                            consumers.forEach { c ->
                                val list = periodEntries.filter { it.consumerId == c.id }
                                if (list.isNotEmpty()) {
                                    appendLine(
                                        "${c.memberCode} ${c.name}: " +
                                            "${String.format(Locale.US, "%.1f L", list.sumOf { it.litres })}, " +
                                            "₹${String.format(Locale.US, "%.0f", list.sumOf { it.amount })}"
                                    )
                                } else {
                                    val mr = monthlyFallback.find { it.consumerId == c.id }
                                    if (mr != null) {
                                        appendLine(
                                            "${c.memberCode} ${c.name}: " +
                                                "${String.format(Locale.US, "%.1f L", mr.litres)}, " +
                                                "₹${String.format(Locale.US, "%.0f", mr.amount)} (monthly)"
                                        )
                                    }
                                }
                            }
                        }
                        exportDialogOpen = false
                        shareText(context, text)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { exportDialogOpen = false }) {
                    Text(L("Close", "மூடு"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
                }
            },
        )
    }
}

@Composable
private fun PeriodTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) DfPrimary else DfSurfaceLow,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = DfText.LabelLg.copy(
                    color = if (selected) DfOnPrimary else DfOnSurfaceVariant
                ),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun ReportMetricCard(
    label: String,
    value: String,
    isMint: Boolean,
    modifier: Modifier = Modifier,
) {
    DairyCard(
        modifier = modifier,
        containerColor = if (isMint) DfSecondary else DfSurfaceLowest,
        contentPadding = 12.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = label,
                style = DfText.LabelSm.copy(
                    color = if (isMint) DfOnSecondary else DfOnSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = DfText.TitleMd.copy(
                    color = if (isMint) DfPrimary else DfOnSurface,
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(text = label, style = DfText.LabelSm)
    }
}

@Composable
private fun ExportOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DfSurfaceLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DfPrimary,
                modifier = Modifier.size(20.dp),
            )
            Text(text = label, style = DfText.LabelLg)
        }
    }
}
