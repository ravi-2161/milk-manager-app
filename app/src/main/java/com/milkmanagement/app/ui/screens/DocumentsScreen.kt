package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.docs.DocumentGenerator
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DairyEmptyState
import com.milkmanagement.app.ui.components.DairyHeader
import com.milkmanagement.app.ui.components.DfDate
import com.milkmanagement.app.ui.components.IconSquare
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.SavedDocRecord
import com.milkmanagement.app.ui.components.SavedDocsStore
import com.milkmanagement.app.ui.theme.DfError
import com.milkmanagement.app.ui.theme.DfOnPrimary
import com.milkmanagement.app.ui.theme.DfOnSecondary
import com.milkmanagement.app.ui.theme.DfOnSuccessContainer
import com.milkmanagement.app.ui.theme.DfOnSurface
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOutlineVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSecondary
import com.milkmanagement.app.ui.theme.DfSuccessContainer
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfSurfaceLow
import com.milkmanagement.app.ui.theme.DfSurfaceLowest
import com.milkmanagement.app.ui.theme.DfText
import java.io.File
import java.util.Locale
import java.util.UUID

private enum class DocTemplate { MonthlyStatement, PayoutSlip }

@Composable
fun DocumentsScreen(
    viewModel: MainViewModel,
    initialMemberId: Long = -1L,
) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var selectedMemberId by remember(initialMemberId) { mutableLongStateOf(initialMemberId) }
    LaunchedEffect(consumers, initialMemberId) {
        if (initialMemberId > 0 && consumers.any { it.id == initialMemberId }) {
            selectedMemberId = initialMemberId
        } else if (selectedMemberId <= 0 && consumers.isNotEmpty()) {
            selectedMemberId = consumers.first().id
        }
    }

    var memberDropdownOpen by remember { mutableStateOf(false) }
    var activeTemplateDialog by remember { mutableStateOf<DocTemplate?>(null) }
    var generatedBannerText by remember { mutableStateOf<String?>(null) }
    var lastGeneratedDoc by remember { mutableStateOf<SavedDocRecord?>(null) }
    var savedDocs by remember { mutableStateOf(SavedDocsStore.list(context)) }
    var viewingDoc by remember { mutableStateOf<SavedDocRecord?>(null) }
    var noMemberWarning by remember { mutableStateOf(false) }

    val selectedMember = consumers.firstOrNull { it.id == selectedMemberId }
    val currentMonthKey = DateUtils.monthOf(DateUtils.todayKey())

    fun generateDocument(template: DocTemplate, format: String, printNow: Boolean = false) {
        val member = selectedMember
        if (member == null) {
            noMemberWarning = true
            return
        }
        noMemberWarning = false

        val monthLabel = DfDate.monthYearFull(currentMonthKey)
        val monthShort = DfDate.monthShort(currentMonthKey)
        val memberMonthEntries = entries
            .filter { it.consumerId == member.id && DateUtils.monthOf(it.dateKey) == currentMonthKey }
            .sortedByDescending { it.dateKey }
        val memberMonthPayments = payments
            .filter { it.consumerId == member.id && DateUtils.monthOf(it.dateKey) == currentMonthKey }

        val title: String
        val subtitle: String
        val headers: List<String>
        val rows: List<List<String>>
        val docDisplayTitle: String

        when (template) {
            DocTemplate.MonthlyStatement -> {
                title = "Monthly Milk Statement"
                subtitle = "${member.name} (${member.memberCode}) · $monthLabel"
                docDisplayTitle = "$monthShort Statement — ${member.name}"
                headers = listOf("Date", "Morning L", "Evening L", "Total L", "Amount")
                val grouped = memberMonthEntries
                    .groupBy { it.dateKey }
                    .toSortedMap(compareByDescending { it })
                rows = grouped.map { (dk, list) ->
                    val m = list.filter { it.session == "M" }.sumOf { it.litres }
                    val e = list.filter { it.session == "E" }.sumOf { it.litres }
                    val amt = list.sumOf { it.amount }
                    listOf(
                        DfDate.shortDayMonth(dk),
                        String.format(Locale.US, "%.1f", m),
                        String.format(Locale.US, "%.1f", e),
                        String.format(Locale.US, "%.1f", m + e),
                        String.format(Locale.US, "%.0f", amt),
                    )
                }.ifEmpty {
                    listOf(listOf(monthLabel, "0.0", "0.0", "0.0", "0"))
                }
            }

            DocTemplate.PayoutSlip -> {
                val totalLitres = memberMonthEntries.sumOf { it.litres }
                val totalAmount = memberMonthEntries.sumOf { it.amount }
                val paidAmount = memberMonthPayments.sumOf { it.amount }
                val balance = totalAmount - paidAmount
                title = "Member Payout Slip"
                subtitle = "${member.name} (${member.memberCode}) · $monthLabel"
                docDisplayTitle = "$monthShort Payout — ${member.name}"
                headers = listOf("Field", "Value")
                rows = listOf(
                    listOf("Member ID", member.memberCode),
                    listOf("Member Name", member.name),
                    listOf("Bank Name", member.bankName.ifBlank { "-" }),
                    listOf("Account Number", member.accountNo.ifBlank { "-" }),
                    listOf("IFSC Code", member.ifsc.ifBlank { "-" }),
                    listOf("Period", monthLabel),
                    listOf("Total Quantity", String.format(Locale.US, "%.1f L", totalLitres)),
                    listOf("Gross Amount", String.format(Locale.US, "Rs %.2f", totalAmount)),
                    listOf("Paid This Month", String.format(Locale.US, "Rs %.2f", paidAmount)),
                    listOf("Balance Payable", String.format(Locale.US, "Rs %.2f", balance)),
                )
            }
        }

        val (file, mime) = when (format) {
            "DOCX" -> DocumentGenerator.writeDocx(context, title, subtitle, headers, rows) to
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "XLSX" -> DocumentGenerator.writeXlsx(context, title, headers, rows) to
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            else -> DocumentGenerator.writePdf(context, title, subtitle, headers, rows) to
                "application/pdf"
        }

        val record = SavedDocRecord(
            id = UUID.randomUUID().toString(),
            title = docDisplayTitle,
            filePath = file.absolutePath,
            format = format,
            mimeType = mime,
            createdAt = System.currentTimeMillis(),
        )
        SavedDocsStore.add(context, record)
        savedDocs = SavedDocsStore.list(context)
        lastGeneratedDoc = record
        generatedBannerText = if (template == DocTemplate.MonthlyStatement) {
            "Monthly Milk Statement for ${member.name} (${member.memberCode}) added to Saved Documents."
        } else {
            "Member Payout Slip for ${member.name} (${member.memberCode}) added to Saved Documents."
        }

        activeTemplateDialog = null
        if (printNow && format == "PDF") {
            DocumentGenerator.printPdf(context, file, docDisplayTitle)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface),
    ) {
        DairyHeader(
            title = L("Documents", "ஆவணங்கள்"),
            subtitle = L("Customer statements & templates", "வாடிக்கையாளர் அறிக்கைகள் & வார்ப்புருக்கள்"),
            trailing = {
                Button(
                    onClick = {
                        if (selectedMember == null) noMemberWarning = true
                        else activeTemplateDialog = DocTemplate.MonthlyStatement
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DfPrimary,
                        contentColor = DfOnPrimary,
                    ),
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NoteAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = L("Generate New", "புதிது உருவாக்கு"),
                        style = DfText.LabelLg.copy(color = DfOnPrimary),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Generation Success Banner
            if (generatedBannerText != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = DfSuccessContainer,
                        border = BorderStroke(1.dp, DfPrimary),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = DfPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L("Document Generated", "ஆவணம் உருவாக்கப்பட்டது"),
                                    style = DfText.TitleMd.copy(color = DfOnSuccessContainer),
                                )
                                Text(
                                    text = generatedBannerText!!,
                                    style = DfText.BodyMd.copy(color = DfOnSuccessContainer),
                                )
                                lastGeneratedDoc?.let { doc ->
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = L("Share File", "கோப்பைப் பகிர்"),
                                        style = DfText.LabelLg.copy(color = DfPrimary),
                                        modifier = Modifier.clickable {
                                            DocumentGenerator.shareFile(
                                                context,
                                                File(doc.filePath),
                                                doc.mimeType,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Customer Details Card
            item {
                DairyCard(contentPadding = 16.dp) {
                    Text(
                        text = L("Customer Details", "வாடிக்கையாளர் விவரம்"),
                        style = DfText.TitleMd,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = L("Select Member", "உறுப்பினரைத் தேர்ந்தெடு"),
                        style = DfText.LabelSm,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    if (consumers.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = DfSurfaceLow,
                        ) {
                            Text(
                                text = L(
                                    "No members added yet. Add a member in the Members tab to generate statements.",
                                    "இன்னும் உறுப்பினர்கள் இல்லை. அறிக்கைகளை உருவாக்க உறுப்பினர்கள் பிரிவில் உறுப்பினரைச் சேர்க்கவும்.",
                                ),
                                style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    } else {
                        Box {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DfSurfaceLowest)
                                    .border(1.dp, DfOutlineVariant, RoundedCornerShape(12.dp))
                                    .clickable { memberDropdownOpen = true }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = selectedMember?.let { "${it.name} (${it.memberCode})" }
                                        ?: L("Select Member", "உறுப்பினரைத் தேர்ந்தெடு"),
                                    style = DfText.BodyMd,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = DfOnSurfaceVariant,
                                )
                            }
                            DropdownMenu(
                                expanded = memberDropdownOpen,
                                onDismissRequest = { memberDropdownOpen = false },
                                modifier = Modifier.background(DfSurfaceLowest),
                            ) {
                                consumers.forEach { member ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${member.name} (${member.memberCode})",
                                                style = DfText.BodyMd,
                                            )
                                        },
                                        onClick = {
                                            selectedMemberId = member.id
                                            noMemberWarning = false
                                            memberDropdownOpen = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (noMemberWarning) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = L(
                                "Please add and select a member first.",
                                "முதலில் உறுப்பினரைச் சேர்த்துத் தேர்ந்தெடுக்கவும்.",
                            ),
                            style = DfText.LabelSm.copy(color = DfError),
                        )
                    }
                }
            }

            // Document Templates
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = L("Document Templates", "ஆவண வார்ப்புருக்கள்"),
                        style = DfText.TitleMd,
                    )
                    TemplateCard(
                        icon = Icons.Outlined.Description,
                        title = L("Monthly Milk Statement", "மாதாந்திர பால் அறிக்கை"),
                        subtitle = L("Daily morning & evening summary", "தினசரி காலை & மாலை சுருக்கம்"),
                        onUse = {
                            if (selectedMember == null) noMemberWarning = true
                            else activeTemplateDialog = DocTemplate.MonthlyStatement
                        },
                    )
                    TemplateCard(
                        icon = Icons.Outlined.ReceiptLong,
                        title = L("Member Payout Slip", "உறுப்பினர் ஊதிய ரசீது"),
                        subtitle = L("Bank transfer & quantity receipt", "வங்கி பரிமாற்றம் & அளவு ரசீது"),
                        onUse = {
                            if (selectedMember == null) noMemberWarning = true
                            else activeTemplateDialog = DocTemplate.PayoutSlip
                        },
                    )
                }
            }

            // Saved Documents (Real generated files only — NO fake sample docs!)
            item {
                Text(
                    text = L("Saved Documents", "சேமித்த ஆவணங்கள்"),
                    style = DfText.TitleMd,
                )
            }

            if (savedDocs.isEmpty()) {
                item {
                    DairyEmptyState(
                        icon = Icons.Outlined.FolderOpen,
                        title = L("No saved documents yet", "சேமித்த ஆவணங்கள் இல்லை"),
                        subtitle = L(
                            "Select a member and use a template above to generate real PDF, Word, or Excel documents.",
                            "உறுப்பினரைத் தேர்ந்தெடுத்து PDF, Word அல்லது Excel ஆவணங்களை உருவாக்கவும்.",
                        ),
                    )
                }
            } else {
                items(savedDocs, key = { it.id }) { doc ->
                    val docIcon = when (doc.format) {
                        "DOCX" -> Icons.Outlined.Description
                        "XLSX" -> Icons.Outlined.TableChart
                        else -> Icons.Outlined.PictureAsPdf
                    }
                    DairyCard(
                        onClick = { viewingDoc = doc },
                        contentPadding = 14.dp,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            IconSquare(
                                icon = docIcon,
                                size = 40.dp,
                                iconSize = 20.dp,
                                bgColor = DfSurfaceLow,
                                iconColor = DfPrimary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.title,
                                    style = DfText.TitleMd,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${DfDate.formatTimestamp(doc.createdAt)} • ${doc.format}",
                                    style = DfText.LabelSm.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                            IconButton(onClick = { viewingDoc = doc }) {
                                Icon(
                                    imageVector = Icons.Outlined.Visibility,
                                    contentDescription = L("Open document", "ஆவணத்தைத் திற"),
                                    tint = DfOnSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Format Picker Dialog for Generating a Template
    activeTemplateDialog?.let { template ->
        val member = selectedMember
        val heading = if (template == DocTemplate.MonthlyStatement) {
            L("Monthly Milk Statement", "மாதாந்திர பால் அறிக்கை")
        } else {
            L("Member Payout Slip", "உறுப்பினர் ஊதிய ரசீது")
        }
        AlertDialog(
            onDismissRequest = { activeTemplateDialog = null },
            containerColor = DfSurfaceLowest,
            shape = RoundedCornerShape(16.dp),
            title = { Text(heading, style = DfText.HeadlineMd) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (member != null) {
                        Text(
                            text = "${member.name} (${member.memberCode}) · ${DfDate.monthYearFull(currentMonthKey)}",
                            style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    DocActionOption(Icons.Outlined.PictureAsPdf, L("Generate PDF", "PDF உருவாக்கு")) {
                        generateDocument(template, "PDF")
                    }
                    DocActionOption(Icons.Outlined.Description, L("Generate Word (.docx)", "Word (.docx) உருவாக்கு")) {
                        generateDocument(template, "DOCX")
                    }
                    DocActionOption(Icons.Outlined.TableChart, L("Generate Excel (.xlsx)", "Excel (.xlsx) உருவாக்கு")) {
                        generateDocument(template, "XLSX")
                    }
                    DocActionOption(Icons.Outlined.Print, L("Generate & Print PDF", "PDF உருவாக்கி அச்சிடு")) {
                        generateDocument(template, "PDF", printNow = true)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeTemplateDialog = null }) {
                    Text(L("Cancel", "ரத்து"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
                }
            },
        )
    }

    // View / Share / Print / Delete Saved Document Dialog
    viewingDoc?.let { doc ->
        val file = File(doc.filePath)
        AlertDialog(
            onDismissRequest = { viewingDoc = null },
            containerColor = DfSurfaceLowest,
            shape = RoundedCornerShape(16.dp),
            title = { Text(doc.title, style = DfText.TitleMd) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${DfDate.formatTimestamp(doc.createdAt)} • ${doc.format}",
                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    )
                    DocActionOption(Icons.Outlined.Share, L("Open / Share", "திற / பகிர்")) {
                        viewingDoc = null
                        if (file.exists()) {
                            DocumentGenerator.shareFile(context, file, doc.mimeType)
                        }
                    }
                    if (doc.format == "PDF") {
                        DocActionOption(Icons.Outlined.Print, L("Print PDF", "PDF அச்சிடு")) {
                            viewingDoc = null
                            if (file.exists()) {
                                DocumentGenerator.printPdf(context, file, doc.title)
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            SavedDocsStore.remove(context, doc)
                            savedDocs = SavedDocsStore.list(context)
                            if (lastGeneratedDoc?.id == doc.id) {
                                lastGeneratedDoc = null
                                generatedBannerText = null
                            }
                            viewingDoc = null
                        },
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
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = DfError,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = L("Delete File", "கோப்பை நீக்கு"),
                                style = DfText.LabelLg.copy(color = DfError),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingDoc = null }) {
                    Text(L("Close", "மூடு"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
                }
            },
        )
    }
}

@Composable
private fun TemplateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onUse: () -> Unit,
) {
    DairyCard(contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconSquare(icon = icon, size = 40.dp, iconSize = 20.dp)
            Column(modifier = Modifier.weight(1f)) {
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
            Surface(
                onClick = onUse,
                modifier = Modifier.heightIn(min = 40.dp),
                shape = RoundedCornerShape(12.dp),
                color = DfSecondary,
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = L("Use", "பயன்படுத்து"),
                        style = DfText.LabelLg.copy(color = DfOnSecondary),
                    )
                }
            }
        }
    }
}

@Composable
private fun DocActionOption(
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
