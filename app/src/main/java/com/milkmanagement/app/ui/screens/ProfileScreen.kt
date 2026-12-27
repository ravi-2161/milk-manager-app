package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ToggleOff
import androidx.compose.material.icons.outlined.ToggleOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.data.MilkEntry
import com.milkmanagement.app.docs.DocumentGenerator
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.ConfirmDialog
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DairyEmptyState
import com.milkmanagement.app.ui.components.DairyHeader
import com.milkmanagement.app.ui.components.DfDate
import com.milkmanagement.app.ui.components.InfoRow
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.memberName
import com.milkmanagement.app.ui.components.OutlinedDairyButton
import com.milkmanagement.app.ui.components.PillStyle
import com.milkmanagement.app.ui.components.SecondaryMintButton
import com.milkmanagement.app.ui.components.StatusPill
import com.milkmanagement.app.ui.components.showDatePicker
import com.milkmanagement.app.ui.shareText
import com.milkmanagement.app.ui.theme.DfError
import com.milkmanagement.app.ui.theme.DfOnPrimary
import com.milkmanagement.app.ui.theme.DfOnSurface
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOutlineVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSecondary
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfSurfaceLow
import com.milkmanagement.app.ui.theme.DfSurfaceLowest
import com.milkmanagement.app.ui.theme.DfText
import java.io.File
import java.util.Locale

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    consumerId: Long,
    onBack: () -> Unit,
    onOpenStatement: (Long) -> Unit = {},
) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val consumer = consumers.firstOrNull { it.id == consumerId }
    if (consumer == null) {
        Column(Modifier.fillMaxSize().background(DfSurface)) {
            DairyHeader(title = L("Member Profile", "உறுப்பினர் விவரம்"), onBack = onBack)
            Box(Modifier.padding(16.dp)) {
                DairyEmptyState(
                    icon = Icons.Outlined.Person,
                    title = L("Member not found", "உறுப்பினர் இல்லை"),
                    subtitle = L("This member may have been deleted.", "இந்த உறுப்பினர் நீக்கப்பட்டிருக்கலாம்."),
                )
            }
        }
        return
    }

    val memberEntries = entries.filter { it.consumerId == consumerId }
    val memberPayments = payments.filter { it.consumerId == consumerId }

    val currentMonthKey = DateUtils.monthOf(DateUtils.todayKey())
    val availableMonths = remember(memberEntries) {
        (memberEntries.map { DateUtils.monthOf(it.dateKey) } + currentMonthKey)
            .distinct()
            .sortedDescending()
    }

    var selectedMonthKey by remember(consumerId) { mutableLongStateOf(currentMonthKey) }
    var filterDateKey by remember(consumerId) { mutableStateOf<Long?>(null) }
    var monthDropdownOpen by remember { mutableStateOf(false) }

    var menuOpen by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showPayDialog by remember { mutableStateOf(false) }
    var showMoreDetails by remember { mutableStateOf(false) }
    var billPreviewPath by remember { mutableStateOf<String?>(null) }
    var entryDeleteTarget by remember { mutableStateOf<MilkEntry?>(null) }

    val filteredEntries = memberEntries.filter { entry ->
        if (filterDateKey != null) entry.dateKey == filterDateKey
        else DateUtils.monthOf(entry.dateKey) == selectedMonthKey
    }

    val dailyGrouped = filteredEntries
        .groupBy { it.dateKey }
        .toSortedMap(compareByDescending { it })

    val filteredTotalLitres = filteredEntries.sumOf { it.litres }
    val totalLitresAll = memberEntries.sumOf { it.litres }
    val totalAmountAll = memberEntries.sumOf { it.amount }
    val paidAll = memberPayments.sumOf { it.amount }
    val balanceAll = totalAmountAll - paidAll

    fun statementPdf(): File = DocumentGenerator.writePdf(
        context,
        "Member Statement - ${consumer.memberCode}",
        "${consumer.name} · ${DfDate.monthYearFull(selectedMonthKey)}",
        listOf("Date", "Session", "Litres", "Rate", "Amount"),
        memberEntries
            .filter { DateUtils.monthOf(it.dateKey) == selectedMonthKey }
            .sortedByDescending { it.dateKey }
            .map { entry ->
                listOf(
                    DfDate.fullDate(entry.dateKey),
                    if (entry.session == "M") "Morning" else "Evening",
                    String.format(Locale.US, "%.1f", entry.litres),
                    String.format(Locale.US, "%.0f", entry.rate),
                    String.format(Locale.US, "%.0f", entry.amount),
                )
            },
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface),
    ) {
        DairyHeader(
            title = L("Member Profile", "உறுப்பினர் விவரம்"),
            onBack = onBack,
            trailing = {
                Text(
                    text = L("Statement", "அறிக்கை"),
                    style = DfText.LabelLg.copy(color = DfPrimary),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenStatement(consumer.id) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                )
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Identity Card
            DairyCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(DfSecondary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = DfPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = memberName(consumer.name, consumer.nameTa),
                            style = DfText.HeadlineMd,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = consumer.memberCode,
                                style = DfText.MonoMd.copy(color = DfOnSurfaceVariant),
                            )
                            StatusPill(
                                text = if (consumer.active) {
                                    L("Active", "இயக்கத்தில்")
                                } else {
                                    L("Inactive", "நிறுத்தப்பட்டது")
                                },
                                style = if (consumer.active) PillStyle.Success else PillStyle.Neutral,
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = L("Member options", "உறுப்பினர் விருப்பங்கள்"),
                                tint = DfOnSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            modifier = Modifier.background(DfSurfaceLowest),
                        ) {
                            DropdownMenuItem(
                                text = { Text(L("Edit Member", "திருத்து"), style = DfText.BodyMd) },
                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, tint = DfPrimary) },
                                onClick = {
                                    menuOpen = false
                                    showEdit = true
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (consumer.active) L("Mark Inactive", "நிறுத்தப்பட்டதாக்கு")
                                        else L("Mark Active", "இயக்கத்தில் வை"),
                                        style = DfText.BodyMd,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (consumer.active) Icons.Outlined.ToggleOff else Icons.Outlined.ToggleOn,
                                        contentDescription = null,
                                        tint = DfPrimary,
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    viewModel.updateConsumer(consumer.copy(active = !consumer.active))
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(L("Record Payment", "பணம் பதிவு செய்"), style = DfText.BodyMd) },
                                leadingIcon = { Icon(Icons.Outlined.Payments, contentDescription = null, tint = DfPrimary) },
                                onClick = {
                                    menuOpen = false
                                    showPayDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(L("Print Statement", "அறிக்கை அச்சிடு"), style = DfText.BodyMd) },
                                leadingIcon = { Icon(Icons.Outlined.Print, contentDescription = null, tint = DfPrimary) },
                                onClick = {
                                    menuOpen = false
                                    DocumentGenerator.printPdf(context, statementPdf(), "Member Statement")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(L("Share Summary", "சுருக்கம் பகிர்"), style = DfText.BodyMd) },
                                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null, tint = DfPrimary) },
                                onClick = {
                                    menuOpen = false
                                    val summary = buildString {
                                        appendLine("DairyFlow")
                                        appendLine("${consumer.memberCode} - ${consumer.name}")
                                        if (consumer.phone.isNotBlank()) appendLine("Phone: ${consumer.phone}")
                                        appendLine("Total milk: ${String.format(Locale.US, "%.1f", totalLitresAll)} L")
                                        appendLine("Total amount: ₹${String.format(Locale.US, "%.0f", totalAmountAll)}")
                                        appendLine("Paid: ₹${String.format(Locale.US, "%.0f", paidAll)}")
                                        append("Balance: ₹${String.format(Locale.US, "%.0f", balanceAll)}")
                                    }
                                    shareText(context, summary)
                                },
                            )
                            HorizontalDivider(color = DfOutlineVariant)
                            DropdownMenuItem(
                                text = { Text(L("Delete Member", "உறுப்பினரை நீக்கு"), style = DfText.BodyMd.copy(color = DfError)) },
                                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = DfError) },
                                onClick = {
                                    menuOpen = false
                                    confirmDelete = true
                                },
                            )
                        }
                    }
                }
            }

            // Bank Details Card
            DairyCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = DfPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = L("Bank Details", "வங்கி விவரங்கள்"),
                        style = DfText.TitleMd,
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                InfoRow(
                    label = L("Bank Name", "வங்கி பெயர்"),
                    value = consumer.bankName.ifBlank { "—" },
                )
                HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                InfoRow(
                    label = L("Branch Name", "கிளை பெயர்"),
                    value = consumer.branchName.ifBlank { "—" },
                )
                HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                InfoRow(
                    label = L("Account Owner", "கணக்கு உரிமையாளர்"),
                    value = consumer.accountHolder.ifBlank { "—" },
                )
                HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                InfoRow(
                    label = L("Account Number", "கணக்கு எண்"),
                    value = consumer.accountNo.ifBlank { "—" },
                    monoValue = true,
                )
                HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                InfoRow(
                    label = L("IFSC Code", "IFSC குறியீடு"),
                    value = consumer.ifsc.ifBlank { "—" },
                    monoValue = true,
                )
            }

            // Milk Summary Filters & Table
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = L("Milk Summary", "பால் சுருக்கம்"),
                        style = DfText.TitleMd,
                    )
                    Text(
                        text = L("Total: ", "மொத்தம்: ") +
                            String.format(Locale.US, "%.1f L", filteredTotalLitres),
                        style = DfText.LabelSm.copy(
                            color = DfPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }

                // Filters side by side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Filter by Month
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L("Filter by Month", "மாதம் தேர்வு"),
                            style = DfText.LabelSm,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                        Box {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DfSurfaceLowest)
                                    .border(1.dp, DfOutlineVariant, RoundedCornerShape(12.dp))
                                    .clickable { monthDropdownOpen = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = DfDate.monthYearFull(selectedMonthKey),
                                    style = DfText.BodyMd.copy(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = DfOnSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = monthDropdownOpen,
                                onDismissRequest = { monthDropdownOpen = false },
                                modifier = Modifier.background(DfSurfaceLowest),
                            ) {
                                availableMonths.forEach { mk ->
                                    DropdownMenuItem(
                                        text = { Text(DfDate.monthYearFull(mk), style = DfText.BodyMd) },
                                        onClick = {
                                            selectedMonthKey = mk
                                            filterDateKey = null
                                            monthDropdownOpen = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Filter by Date
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L("Filter by Date", "தேதி தேர்வு"),
                            style = DfText.LabelSm,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(DfSurfaceLowest)
                                .border(1.dp, DfOutlineVariant, RoundedCornerShape(12.dp))
                                .clickable {
                                    showDatePicker(
                                        context,
                                        filterDateKey ?: DateUtils.todayKey(),
                                    ) { picked ->
                                        filterDateKey = picked
                                        selectedMonthKey = DateUtils.monthOf(picked)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = filterDateKey?.let { DfDate.slashDate(it) }
                                    ?: L("All days", "எல்லா நாள்"),
                                style = DfText.BodyMd.copy(
                                    color = if (filterDateKey != null) DfOnSurface else DfOnSurfaceVariant,
                                    fontFeatureSettings = "tnum",
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (filterDateKey != null) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = L("Clear date", "தேதியை நீக்கு"),
                                    tint = DfOnSurfaceVariant,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { filterDateKey = null },
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = DfOnSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                // Milk Summary Table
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
                                modifier = Modifier.weight(1.2f),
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

                        if (dailyGrouped.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = L(
                                        "No milk entries for this period.",
                                        "இந்த காலத்திற்கு பால் பதிவுகள் இல்லை.",
                                    ),
                                    style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        } else {
                            val items = dailyGrouped.entries.toList()
                            items.forEachIndexed { idx, (dk, dayEntries) ->
                                val morning = dayEntries.filter { it.session == "M" }.sumOf { it.litres }
                                val evening = dayEntries.filter { it.session == "E" }.sumOf { it.litres }
                                val total = morning + evening
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = DfDate.shortDayMonth(dk),
                                        style = DfText.BodyMd.copy(fontFeatureSettings = "tnum"),
                                        modifier = Modifier.weight(1.2f),
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f L", morning),
                                        style = DfText.BodyMd.copy(fontFeatureSettings = "tnum"),
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f L", evening),
                                        style = DfText.BodyMd.copy(fontFeatureSettings = "tnum"),
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f L", total),
                                        style = DfText.LabelLg.copy(
                                            color = DfPrimary,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (idx < items.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Discreet expandable section so all legacy capabilities remain accessible
            DairyCard(
                onClick = { showMoreDetails = !showMoreDetails },
                contentPadding = 14.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = L(
                            "View More (Contact, Payments & Bills)",
                            "மேலும் பார் (தொடர்பு, பணம் & பில்கள்)",
                        ),
                        style = DfText.LabelLg.copy(color = DfPrimary),
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (showMoreDetails) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = DfPrimary,
                    )
                }
            }

            if (showMoreDetails) {
                // Personal & Account Summary
                DairyCard(contentPadding = 16.dp) {
                    Text(
                        text = L("Contact & Payment Summary", "தொடர்பு & பண சுருக்கம்"),
                        style = DfText.TitleMd,
                    )
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = DfOutlineVariant)
                    InfoRow(L("Phone", "தொலைபேசி"), consumer.phone.ifBlank { "—" })
                    HorizontalDivider(color = DfOutlineVariant)
                    InfoRow(L("Address", "முகவரி"), consumer.address.ifBlank { "—" })
                    HorizontalDivider(color = DfOutlineVariant)
                    InfoRow(L("Joined", "சேர்ந்த தேதி"), DfDate.formatTimestamp(consumer.joinedAt))
                    HorizontalDivider(color = DfOutlineVariant)
                    InfoRow(
                        L("Rate per Litre", "லிட்டர் விலை"),
                        String.format(Locale.US, "₹ %.1f", consumer.rate),
                    )
                    HorizontalDivider(color = DfOutlineVariant)
                    InfoRow(
                        L("All-time Milk", "மொத்த பால்"),
                        String.format(Locale.US, "%.1f L", totalLitresAll),
                    )
                    HorizontalDivider(color = DfOutlineVariant)
                    InfoRow(
                        L("Total Amount", "மொத்த தொகை"),
                        String.format(Locale.US, "₹ %.0f", totalAmountAll),
                    )
                    HorizontalDivider(color = DfOutlineVariant)
                    InfoRow(
                        L("Paid", "செலுத்தியது"),
                        String.format(Locale.US, "₹ %.0f", paidAll),
                    )
                    HorizontalDivider(color = DfOutlineVariant)
                    InfoRow(
                        L("Balance", "நிலுவை"),
                        String.format(Locale.US, "₹ %.0f", balanceAll),
                        valueColor = if (balanceAll > 0) DfError else DfPrimary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SecondaryMintButton(
                            text = L("Record Payment", "பணம் பதிவு"),
                            leadingIcon = Icons.Outlined.Payments,
                            onClick = { showPayDialog = true },
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedDairyButton(
                            text = L("Print", "அச்சிடு"),
                            leadingIcon = Icons.Outlined.Print,
                            onClick = {
                                DocumentGenerator.printPdf(context, statementPdf(), "Member Statement")
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Individual Milk Records with Bill Photo preview & delete
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = L("Individual Entries", "தனிப்பட்ட பதிவுகள்"),
                        style = DfText.TitleMd,
                    )
                    if (memberEntries.isEmpty()) {
                        Text(
                            text = L("No milk records yet.", "பால் பதிவுகள் இல்லை."),
                            style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                        )
                    } else {
                        memberEntries.sortedByDescending { it.dateKey }.forEach { entry ->
                            DairyCard(contentPadding = 12.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = DfDate.fullDate(entry.dateKey) + " · " +
                                                if (entry.session == "M") L("Morning", "காலை") else L("Evening", "மாலை"),
                                            style = DfText.LabelLg.copy(fontFeatureSettings = "tnum"),
                                        )
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%.1f L · ₹%.0f/L · ₹%.0f",
                                                entry.litres,
                                                entry.rate,
                                                entry.amount,
                                            ),
                                            style = DfText.LabelSm.copy(fontFeatureSettings = "tnum"),
                                        )
                                    }
                                    if (!entry.billImagePath.isNullOrBlank() && File(entry.billImagePath).exists()) {
                                        IconButton(onClick = { billPreviewPath = entry.billImagePath }) {
                                            Icon(
                                                imageVector = Icons.Outlined.ReceiptLong,
                                                contentDescription = L("View receipt", "ரசீது பார்"),
                                                tint = DfPrimary,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { entryDeleteTarget = entry }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = L("Delete", "நீக்கு"),
                                            tint = DfError,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Payment History
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = L("Payment History", "பணம் வரலாறு"),
                        style = DfText.TitleMd,
                    )
                    if (memberPayments.isEmpty()) {
                        Text(
                            text = L("No payments recorded yet.", "பணம் பதிவுகள் இல்லை."),
                            style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                        )
                    } else {
                        memberPayments.sortedByDescending { it.dateKey }.forEach { payment ->
                            DairyCard(contentPadding = 12.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = String.format(Locale.US, "₹ %.0f", payment.amount),
                                            style = DfText.TitleMd.copy(
                                                color = DfPrimary,
                                                fontFeatureSettings = "tnum",
                                            ),
                                        )
                                        Text(
                                            text = DfDate.fullDate(payment.dateKey) +
                                                if (payment.note.isNotBlank()) " · ${payment.note}" else "",
                                            style = DfText.LabelSm.copy(fontFeatureSettings = "tnum"),
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deletePayment(payment) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = L("Delete", "நீக்கு"),
                                            tint = DfError,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }

    if (showEdit) {
        ConsumerFormDialog(
            initial = consumer,
            onDismiss = { showEdit = false },
            onSave = { memberCode, name, nameTa, phone, address, bank, branch, accountHolder, account, ifsc, rate ->
                viewModel.updateConsumer(
                    consumer.copy(
                        memberCode = memberCode.ifBlank { consumer.memberCode },
                        name = name,
                        nameTa = nameTa,
                        phone = phone,
                        address = address,
                        bankName = bank,
                        branchName = branch,
                        accountHolder = accountHolder,
                        accountNo = account,
                        ifsc = ifsc,
                        rate = rate,
                    )
                )
                showEdit = false
            },
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = L("Delete member?", "உறுப்பினரை நீக்கவா?"),
            text = L(
                "All milk records and payments of this member will also be deleted.",
                "இந்த உறுப்பினரின் அனைத்து பால் பதிவுகளும் பணமும் நீக்கப்படும்.",
            ),
            confirmLabel = L("Delete", "நீக்கு"),
            onConfirm = {
                viewModel.deleteConsumer(consumer)
                onBack()
            },
            onDismiss = { confirmDelete = false },
        )
    }

    entryDeleteTarget?.let { target ->
        ConfirmDialog(
            title = L("Delete entry?", "பதிவை நீக்கவா?"),
            text = L(
                "This milk entry will be removed permanently.",
                "இந்தப் பால் பதிவு நிரந்தரமாக நீக்கப்படும்.",
            ),
            confirmLabel = L("Delete", "நீக்கு"),
            onConfirm = { viewModel.deleteEntry(target) },
            onDismiss = { entryDeleteTarget = null },
        )
    }

    if (showPayDialog) {
        var amount by remember { mutableStateOf(if (balanceAll > 0) String.format(Locale.US, "%.0f", balanceAll) else "") }
        var note by remember { mutableStateOf("") }
        var payError by remember { mutableStateOf<String?>(null) }
        val amountErr = L("Enter a valid amount.", "சரியான தொகையை உள்ளிடவும்.")

        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            containerColor = DfSurfaceLowest,
            shape = RoundedCornerShape(16.dp),
            title = { Text(L("Record Payment", "பணம் பதிவு செய்"), style = DfText.HeadlineMd) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${memberName(consumer.name, consumer.nameTa)} (${consumer.memberCode})", style = DfText.LabelLg)
                    Text(
                        L("Balance: ", "நிலுவை: ") + String.format(Locale.US, "₹ %.0f", balanceAll),
                        style = DfText.LabelSm.copy(fontFeatureSettings = "tnum"),
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text(L("Amount (₹)", "தொகை (₹)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DfPrimary,
                            unfocusedBorderColor = DfOutlineVariant,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(L("Note (optional)", "குறிப்பு (விருப்பம்)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DfPrimary,
                            unfocusedBorderColor = DfOutlineVariant,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    payError?.let { Text(it, style = DfText.LabelSm.copy(color = DfError)) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = amount.toDoubleOrNull()
                        if (parsed == null || parsed <= 0) payError = amountErr
                        else {
                            viewModel.addPayment(consumer.id, parsed, note.trim())
                            showPayDialog = false
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DfPrimary),
                ) {
                    Text(L("Save", "சேமி"), style = DfText.LabelLg.copy(color = DfOnPrimary))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPayDialog = false }) {
                    Text(L("Cancel", "ரத்து"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
                }
            },
        )
    }

    billPreviewPath?.let { path ->
        val bmp = remember(path) { BillOcrHelper.loadBitmap(path) }
        AlertDialog(
            onDismissRequest = { billPreviewPath = null },
            containerColor = DfSurfaceLowest,
            shape = RoundedCornerShape(16.dp),
            title = { Text(L("Milk Receipt Photo", "பால் ரசீது படம்"), style = DfText.TitleMd) },
            text = {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = L("Bill photo", "பில் படம்"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DfSurfaceLow),
                    )
                } else {
                    Text(
                        L("Image file not found.", "படம் கிடைக்கவில்லை."),
                        style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { billPreviewPath = null }) {
                    Text(L("Close", "மூடு"), style = DfText.LabelLg.copy(color = DfPrimary))
                }
            },
        )
    }
}
