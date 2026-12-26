package com.milkmanagement.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.FileProvider
import com.milkmanagement.app.data.CustomFormat
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.data.DocumentMeta
import com.milkmanagement.app.data.GeneratedDocument
import com.milkmanagement.app.data.meta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.milkmanagement.app.docs.DocumentGenerator
import com.milkmanagement.app.docs.DocumentLayout
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DairyDatePickerField
import com.milkmanagement.app.ui.components.DairyEmptyState
import com.milkmanagement.app.ui.components.DairyHeader
import com.milkmanagement.app.ui.components.DfDate
import com.milkmanagement.app.ui.components.IconSquare
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.theme.DfError
import com.milkmanagement.app.ui.theme.DfOnPrimary
import com.milkmanagement.app.ui.theme.DfOnSuccessContainer
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOutlineVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfSurfaceLow
import com.milkmanagement.app.ui.theme.DfSurfaceLowest
import com.milkmanagement.app.ui.theme.DfSuccessContainer
import com.milkmanagement.app.ui.theme.DfText
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale
import java.util.UUID



private val format1Headers = listOf(
    "Sl.No.",
    "Member No.",
    "Member Name",
    "Bank Name",
    "Branch Name",
    "IFSC Code",
    "SB Account Number",
    "Qty of Milk Procured",
    "Eligible Incentive in Rs.",
)

private enum class BuiltInFormat { IncentiveSheet, MonthlyStatement }

private fun formatIncentive(value: Double): String {
    val text = String.format(Locale.US, "%.2f", value)
    return when {
        text.endsWith(".00") -> text.dropLast(1)
        text.endsWith("0") -> text.dropLast(1)
        else -> text
    }
}

private fun extFor(format: String): String = when (format) {
    "DOCX" -> "docx"
    "XLSX" -> "xlsx"
    else -> "pdf"
}

private fun mimeFor(format: String): String = when (format) {
    "DOCX" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    "XLSX" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    else -> "application/pdf"
}

/** A generated file waiting on the preview dialog before it is stored. */
private data class PendingDocSave(
    val file: File,
    val fileName: String,
    val title: String,
    val formatKey: String,
    val formatLabel: String,
    val fileFormat: String,
    val mime: String,
    val banner: String,
    val printNow: Boolean,
)

/** Checkbox member filter shared by every format dialog; nothing ticked = all members. */
@Composable
private fun MemberMultiSelector(
    consumers: List<com.milkmanagement.app.data.Consumer>,
    selectedIds: Set<Long>,
    onChange: (Set<Long>) -> Unit,
) {
    val allChecked = selectedIds.isEmpty()
    Column {
        Text(
            text = L("Select Members (tick to include)", "உறுப்பினர்களைத் தேர்ந்தெடு (சேர்க்க டிக் செய்)"),
            style = DfText.LabelSm,
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { onChange(emptySet()) }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = allChecked,
                onCheckedChange = { onChange(emptySet()) },
            )
            Text(
                text = L("All Members", "அனைத்து உறுப்பினர்கள்"),
                style = DfText.BodyMd,
            )
        }
        Column(
            modifier = Modifier
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            consumers.forEach { member ->
                val checked = member.id in selectedIds
                val toggle = {
                    onChange(if (checked) selectedIds - member.id else selectedIds + member.id)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { toggle() }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { toggle() },
                    )
                    Text(
                        text = "${member.name} (${member.memberCode})",
                        style = DfText.BodyMd,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (consumers.isEmpty()) {
                Text(
                    text = L(
                        "No members yet — add them in Settings.",
                        "உறுப்பினர்கள் இல்லை — Settings-ல் சேர்க்கவும்.",
                    ),
                    style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                )
            }
        }
        Text(
            text = L("Nothing ticked = every member.", "ஒன்றும் டிக் இல்லை = அனைத்து உறுப்பினர்கள்."),
            style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
        )
    }
}

@Composable
fun DocumentsScreen(
    viewModel: MainViewModel,
    initialMemberId: Long = -1L,
) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val customFormats by viewModel.customFormats.collectAsStateWithLifecycle()
    val savedDocs by viewModel.generatedDocuments.collectAsStateWithLifecycle()
    val CENTER_NAME by viewModel.centerName.collectAsStateWithLifecycle()
    val SECRETARY by viewModel.ownerName.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val savedFormatBanner = L(
        "New format saved to database. Tap Generate to create a document.",
        "புதிய வடிவம் database-ல் சேமிக்கப்பட்டது. ஆவணம் உருவாக்க Generate அழுத்தவும்.",
    )
    var tabIndex by remember { mutableIntStateOf(0) }
    var generatedBannerText by remember { mutableStateOf<String?>(null) }
    var lastGeneratedDoc by remember { mutableStateOf<DocumentMeta?>(null) }
    var viewingDoc by remember { mutableStateOf<DocumentMeta?>(null) }
    // Preview gate: generated files are shown here (title editable) before any save.
    var pendingDoc by remember { mutableStateOf<PendingDocSave?>(null) }

    /** Loads one document's bytes on a background thread only when an action needs the file. */
    fun useDocument(meta: DocumentMeta, action: (File, GeneratedDocument) -> Unit) {
        scope.launch {
            val full = withContext(Dispatchers.IO) { viewModel.loadGeneratedDocument(meta.id) }
                ?: return@launch
            val file = withContext(Dispatchers.IO) { DocumentLayout.materialize(context, full) }
            withContext(Dispatchers.Main) { action(file, full) }
        }
    }
    var activeBuiltIn by remember { mutableStateOf<BuiltInFormat?>(null) }
    var activeCustom by remember { mutableStateOf<CustomFormat?>(null) }
    var confirmDeleteCustom by remember { mutableStateOf<CustomFormat?>(null) }
    var noMemberWarning by remember { mutableStateOf(false) }
    // Ticked member ids; empty set = every member (checkbox selector below).
    var selectedDialogMemberIds by remember(initialMemberId) {
        mutableStateOf(if (initialMemberId > 0L) setOf(initialMemberId) else emptySet<Long>())
    }

    val currentMonthKey = DateUtils.monthOf(DateUtils.todayKey())
    val availableMonths = remember(entries, currentMonthKey) {
        (entries.map { DateUtils.monthOf(it.dateKey) } + currentMonthKey)
            .distinct()
            .sortedDescending()
    }
    var selectedIncentiveMonth by remember { mutableLongStateOf(currentMonthKey) }
    var monthDropdownOpen by remember { mutableStateOf(false) }

    fun firstDayOf(monthKey: Long): Long = monthKey * 100L + 1L
    fun lastDayOf(monthKey: Long): Long {
        val y = (monthKey / 100).toInt()
        val m = (monthKey % 100).toInt()
        val c = Calendar.getInstance().apply { clear(); set(y, m - 1, 1) }
        return monthKey * 100L + c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    fun dotDate(dateKey: Long): String = String.format(
        Locale.US, "%02d.%02d.%d", dateKey % 100, (dateKey / 100) % 100, dateKey / 10000,
    )

    var fromDateKey by remember { mutableLongStateOf(firstDayOf(currentMonthKey)) }
    var toDateKey by remember { mutableLongStateOf(lastDayOf(currentMonthKey)) }
    var dateRangeCustom by remember { mutableStateOf(false) }
    val effectiveFrom = minOf(fromDateKey, toDateKey)
    val effectiveTo = maxOf(fromDateKey, toDateKey)
    val rangeLabel = if (dateRangeCustom || DateUtils.monthOf(effectiveFrom) != DateUtils.monthOf(effectiveTo)) {
        "${DfDate.fullDate(effectiveFrom)} - ${DfDate.fullDate(effectiveTo)}"
    } else {
        DfDate.monthYearFull(DateUtils.monthOf(effectiveFrom))
    }
    val rangeFileTag = if (dateRangeCustom || DateUtils.monthOf(effectiveFrom) != DateUtils.monthOf(effectiveTo)) {
        "${dotDate(effectiveFrom)} to ${dotDate(effectiveTo)}"
    } else {
        DfDate.monthYearFull(DateUtils.monthOf(effectiveFrom))
    }

    var incentiveRateInput by remember { mutableStateOf("") }

    // Photo-based new format creation state (no automatic calculation)
    var newFormatName by remember { mutableStateOf("") }
    var newFormatHeaders by remember { mutableStateOf("") }
    var newFormatNotes by remember { mutableStateOf("") }
    val newFormatPhotos = remember { mutableStateListOf<String>() }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        scope.launch(Dispatchers.IO) {
            val dir = File(context.filesDir, "custom_format_photos").apply { mkdirs() }
            val saved = ArrayList<String>()
            for (uri in uris) {
                runCatching {
                    val bitmap = BitmapFactory.decodeStream(context.contentResolver.openInputStream(uri))
                        ?: return@runCatching
                    val maxSide = 1800
                    val scaled = if (maxOf(bitmap.width, bitmap.height) > maxSide) {
                        val ratio = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height)
                        Bitmap.createScaledBitmap(
                            bitmap,
                            (bitmap.width * ratio).toInt().coerceAtLeast(1),
                            (bitmap.height * ratio).toInt().coerceAtLeast(1),
                            true,
                        )
                    } else bitmap
                    val out = File(dir, "${UUID.randomUUID()}.jpg")
                    FileOutputStream(out).use { scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it) }
                    saved.add(out.absolutePath)
                }
            }
            withContext(Dispatchers.Main) { newFormatPhotos.addAll(saved) }
        }
    }

    /** Preview step: nothing is stored yet — the user confirms (and may edit the title) first. */
    fun saveGeneratedDoc(
        file: File,
        fileName: String,
        title: String,
        formatKey: String,
        formatLabel: String,
        fileFormat: String,
        mime: String,
        banner: String,
        printNow: Boolean = false,
    ) {
        // Close any open generate sheet so only the preview dialog is shown.
        activeBuiltIn = null
        activeCustom = null
        pendingDoc = PendingDocSave(
            file = file,
            fileName = fileName,
            title = title,
            formatKey = formatKey,
            formatLabel = formatLabel,
            fileFormat = fileFormat,
            mime = mime,
            banner = banner,
            printNow = printNow,
        )
    }

    /** Stores the confirmed document, prints it when asked, then auto-opens the Drive share sheet. */
    fun commitPendingDoc(pending: PendingDocSave, editedTitle: String) {
        val title = editedTitle.trim().ifBlank { pending.title }
        val file = pending.file
        scope.launch {
            val record = withContext(Dispatchers.IO) {
                val saved = GeneratedDocument(
                    title = title,
                    fileName = file.name.ifBlank { pending.fileName },
                    formatKey = pending.formatKey,
                    formatLabel = pending.formatLabel,
                    fileFormat = pending.fileFormat,
                    mimeType = pending.mime,
                    fileBytes = file.readBytes(),
                )
                viewModel.saveGeneratedDocument(saved)
                saved
            }
            withContext(Dispatchers.Main) {
                lastGeneratedDoc = record.meta()
                generatedBannerText = pending.banner
                activeBuiltIn = null
                activeCustom = null
                if (pending.printNow && pending.fileFormat == "PDF") {
                    DocumentGenerator.printPdf(context, file, title)
                } else {
                    // Auto Drive save: hand the fresh file straight to the share sheet.
                    DocumentLayout.saveToDrive(
                        context, file, file.name.ifBlank { pending.fileName }, pending.mime,
                    )
                }
            }
        }
    }

    fun generateIncentiveSheet(fileFormat: String, printNow: Boolean = false) {
        if (consumers.isEmpty()) {
            noMemberWarning = true
            return
        }
        noMemberWarning = false
        val rate = incentiveRateInput.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
        val monthLabel = rangeFileTag
        val periodLine = "Incentive for the period from ${dotDate(effectiveFrom)} to ${dotDate(effectiveTo)}"
        val headerLines = listOf(
            "Member Bank Account Details",
            "Name of the MPCS:$CENTER_NAME",
            "Secretary Name & Mobile No. $SECRETARY",
            periodLine,
        )
        val scopedConsumers = if (selectedDialogMemberIds.isNotEmpty()) {
            consumers.filter { it.id in selectedDialogMemberIds }
        } else consumers
        val scopedIds = scopedConsumers.map { it.id }.toSet()
        val byConsumer = entries
            .filter { it.dateKey in effectiveFrom..effectiveTo && it.consumerId in scopedIds }
            .groupBy { it.consumerId }
        val sortedMembers = scopedConsumers.sortedBy {
            it.memberCode.removePrefix("M").toIntOrNull() ?: Int.MAX_VALUE
        }
        var totalQty = 0.0
        var totalIncentive = 0.0
        val tableRows = sortedMembers.mapIndexed { index, member ->
            val qty = byConsumer[member.id].orEmpty().sumOf { it.litres }
            val incentive = qty * rate
            totalQty += qty
            totalIncentive += incentive
            listOf(
                (index + 1).toString(),
                member.memberCode.removePrefix("M")
                    .takeIf { it.toIntOrNull() != null } ?: member.memberCode,
                member.accountHolder.ifBlank { member.name },
                "THE VILLUPURAM DIST.,CENTRAL CO-OP.BANK LTD.,",
                "KACHIRAPALAYAM",
                member.ifsc,
                member.accountNo,
                String.format(Locale.US, "%.1f", qty),
                formatIncentive(incentive),
            )
        }
        val totalRow = listOf(
            "", "", "", "", "", "", "TOTAL",
            String.format(Locale.US, "%.1f", totalQty),
            formatIncentive(totalIncentive),
        )
        val formatLabel = "Format 1 - Incentive Amount Sheet"
        val fileStem = "$CENTER_NAME - $formatLabel - $monthLabel"
        val fileName = DocumentLayout.identifiableFileName(
            CENTER_NAME, formatLabel, monthLabel, extFor(fileFormat),
        )
        val file = when (fileFormat) {
            "DOCX" -> DocumentGenerator.writeFormat1Docx(
                context, headerLines, format1Headers, tableRows, totalRow, fileStem,
            )
            "XLSX" -> DocumentGenerator.writeFormat1Xlsx(
                context, headerLines, format1Headers, tableRows, totalRow, fileStem,
            )
            else -> DocumentGenerator.writeFormat1Pdf(
                context, headerLines, format1Headers, tableRows, totalRow, fileStem,
            )
        }
        saveGeneratedDoc(
            file = file,
            fileName = fileName,
            title = "Format 1 - $monthLabel Incentive Sheet",
            formatKey = "format_1_incentive",
            formatLabel = formatLabel,
            fileFormat = fileFormat,
            mime = mimeFor(fileFormat),
            banner = "Format 1 Incentive Sheet ($monthLabel) saved to database and ready for Google Drive.",
            printNow = printNow,
        )
    }

    fun generateBuiltIn(template: BuiltInFormat, fileFormat: String, printNow: Boolean = false) {
        if (template == BuiltInFormat.IncentiveSheet) {
            generateIncentiveSheet(fileFormat, printNow)
            return
        }
        // Checkbox selection: ticked members only, nothing ticked = every member.
        val members = if (selectedDialogMemberIds.isNotEmpty()) {
            consumers.filter { it.id in selectedDialogMemberIds }
        } else consumers
        if (members.isEmpty()) {
            noMemberWarning = true
            return
        }
        noMemberWarning = false
        val monthLabel = rangeLabel

        val formatLabel: String
        val title: String
        val headers: List<String>
        val rows: List<List<String>>
        val detail: String

        when (template) {
            BuiltInFormat.IncentiveSheet -> return
            BuiltInFormat.MonthlyStatement -> {
                formatLabel = "Monthly Milk Statement"
                title = formatLabel
                detail = if (members.size == 1) {
                    "$rangeFileTag - ${members[0].memberCode} ${members[0].name}"
                } else {
                    "$rangeFileTag - ${members.size} Members"
                }
                headers = listOf("Date", "Morning L", "Evening L", "Total L", "Amount")
                val builder = mutableListOf<List<String>>()
                members.forEach { member ->
                    if (members.size > 1) {
                        builder.add(listOf("${member.memberCode} ${member.name}", "", "", "", ""))
                    }
                    val memberMonthEntries = entries
                        .filter { it.consumerId == member.id && it.dateKey in effectiveFrom..effectiveTo }
                        .sortedByDescending { it.dateKey }
                    val grouped = memberMonthEntries.groupBy { it.dateKey }
                        .toSortedMap(compareByDescending { it })
                    if (grouped.isEmpty()) {
                        builder.add(listOf(monthLabel, "0.0", "0.0", "0.0", "0"))
                    } else {
                        grouped.forEach { (dk, list) ->
                            val m = list.filter { it.session == "M" }.sumOf { it.litres }
                            val e = list.filter { it.session == "E" }.sumOf { it.litres }
                            val amt = list.sumOf { it.amount }
                            builder.add(
                                listOf(
                                    DfDate.shortDayMonth(dk),
                                    String.format(Locale.US, "%.1f", m),
                                    String.format(Locale.US, "%.1f", e),
                                    String.format(Locale.US, "%.1f", m + e),
                                    String.format(Locale.US, "%.0f", amt),
                                )
                            )
                        }
                    }
                }
                rows = builder.ifEmpty { listOf(listOf(monthLabel, "0.0", "0.0", "0.0", "0")) }
            }
        }

        val who = if (members.size == 1) {
            "${members[0].name} (${members[0].memberCode})"
        } else {
            "${members.size} members"
        }
        val subtitle = "$CENTER_NAME · $who · $monthLabel"
        val fileStem = "$CENTER_NAME - $formatLabel - $detail"
        val fileName = DocumentLayout.identifiableFileName(
            CENTER_NAME, formatLabel, detail, extFor(fileFormat),
        )
        val file = DocumentLayout.write(
            context = context,
            fileFormat = fileFormat,
            title = title,
            subtitle = subtitle,
            headerLines = emptyList(),
            headers = headers,
            rows = rows,
            fileStem = fileStem,
        )
        saveGeneratedDoc(
            file = file,
            fileName = fileName,
            title = "$formatLabel - $who",
            formatKey = template.name,
            formatLabel = formatLabel,
            fileFormat = fileFormat,
            mime = mimeFor(fileFormat),
            banner = "$formatLabel for $who saved to database and ready for Google Drive.",
            printNow = printNow,
        )
    }

    fun generateCustom(custom: CustomFormat, fileFormat: String, titleInput: String, rowsInput: String) {
        val formatLabel = "Custom - ${custom.name.trim().ifBlank { "Format" }}"
        val parsedHeaders = custom.headersCsv.split(",", "|", "\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val parsedRows = rowsInput.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { line -> line.split("|", ",").map { cell -> cell.trim() } }
        val displayTitle = titleInput.trim().ifBlank { custom.name }
        val chosenMembers = if (selectedDialogMemberIds.isNotEmpty()) {
            consumers.filter { it.id in selectedDialogMemberIds }
        } else emptyList()
        val detail = when {
            chosenMembers.isEmpty() -> displayTitle
            chosenMembers.size == 1 ->
                "$displayTitle - ${chosenMembers[0].memberCode} ${chosenMembers[0].name}"
            else -> "$displayTitle - ${chosenMembers.size} Members"
        }
        val fileStem = "$CENTER_NAME - $formatLabel - $detail"
        val fileName = DocumentLayout.identifiableFileName(
            CENTER_NAME, formatLabel, detail, extFor(fileFormat),
        )
        val effectiveHeaders = parsedHeaders.ifEmpty {
            (1..(parsedRows.maxOfOrNull { it.size } ?: 1)).map { "Column $it" }
        }
        val file = DocumentLayout.write(
            context = context,
            fileFormat = fileFormat,
            title = displayTitle,
            subtitle = "$CENTER_NAME · User-defined format (no automatic calculation)",
            headerLines = listOfNotNull(
                custom.notes.trim().takeIf { it.isNotBlank() },
                chosenMembers.takeIf { it.isNotEmpty() }
                    ?.joinToString(", ") { "${it.name} (${it.memberCode})" }
                    ?.let { "Members: $it" },
            ),
            headers = effectiveHeaders,
            rows = parsedRows,
            fileStem = fileStem,
            photoPaths = custom.photoPaths.split("|").filter { it.isNotBlank() && File(it).exists() },
        )
        saveGeneratedDoc(
            file = file,
            fileName = fileName,
            title = displayTitle,
            formatKey = "custom:${custom.id}",
            formatLabel = formatLabel,
            fileFormat = fileFormat,
            mime = mimeFor(fileFormat),
            banner = "$displayTitle saved to database and ready for Google Drive.",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface),
    ) {
        DairyHeader(
            title = L("Documents", "ஆவணங்கள்"),
            subtitle = L("All formats & saved documents", "அனைத்து வடிவங்கள் & சேமித்த ஆவணங்கள்"),
        )

        // Dock-style two-option bar — tap only, no swipe/slide between Documents tabs.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .height(48.dp)
                .background(DfSurfaceLow, RoundedCornerShape(16.dp))
                .border(1.dp, DfOutlineVariant, RoundedCornerShape(16.dp))
                .padding(4.dp),
        ) {
            DockOption(
                label = L("All Formats", "அனைத்து வடிவங்கள்"),
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                modifier = Modifier.weight(1f),
            )
            DockOption(
                label = L("New Format", "புதிய வடிவம்"),
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                modifier = Modifier.weight(1f),
            )
        }

        if (generatedBannerText != null) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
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
                                    text = L("Save to Google Drive", "Google Drive-ல் சேமி"),
                                    style = DfText.LabelLg.copy(color = DfPrimary),
                                    modifier = Modifier.clickable {
                                        useDocument(doc) { file, full ->
                                            DocumentLayout.saveToDrive(context, file, full.fileName, full.mimeType)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
        val page = tabIndex
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (page == 0) {
                item {
                    Text(
                        text = L("All Generated Formats", "அனைத்து வடிவங்கள்"),
                        style = DfText.TitleMd,
                    )
                }
                item {
                    FormatRow(
                        icon = Icons.Outlined.TableChart,
                        title = L("Format 1 — Incentive Amount Sheet", "வடிவம் 1 — ஊக்கத்தொகைப் பட்டியல்"),
                        subtitle = L(
                            "$CENTER_NAME · 9 columns · Account Owner as payee",
                            "$CENTER_NAME · 9 நிரல்கள் · கணக்கு உரிமையாளர் பெயர்",
                        ),
                        onGenerate = {
                            selectedDialogMemberIds = emptySet()
                            activeBuiltIn = BuiltInFormat.IncentiveSheet
                        },
                    )
                }
                item {
                    FormatRow(
                        icon = Icons.Outlined.ReceiptLong,
                        title = L("Monthly Milk Statement", "மாதாந்திர பால் அறிக்கை"),
                        subtitle = L("Member-wise daily morning / evening totals", "உறுப்பினர் வாரியாக தினசரி காலை / மாலை மொத்தம்"),
                        onGenerate = {
                            if (consumers.isEmpty()) noMemberWarning = true
                            else {
                                selectedDialogMemberIds = setOf(consumers.first().id)
                                activeBuiltIn = BuiltInFormat.MonthlyStatement
                            }
                        },
                    )
                }
                items(customFormats, key = { it.id }) { custom ->
                    FormatRow(
                        icon = Icons.Outlined.NoteAdd,
                        title = custom.name,
                        subtitle = buildString {
                            append(L("Photo format", "புகைப்பட வடிவம்"))
                            if (custom.photoPaths.split("|").filter { it.isNotBlank() }.isNotEmpty()) {
                                append(" · ")
                                append(custom.photoPaths.split("|").filter { it.isNotBlank() }.size)
                                append(L(" photo(s)", " புகைப்படம்(கள்)"))
                            }
                            if (custom.headersCsv.isNotBlank()) append(" · ${custom.headersCsv}")
                        },
                        onGenerate = { activeCustom = custom },
                        onDelete = { confirmDeleteCustom = custom },
                    )
                }
                if (noMemberWarning) {
                    item {
                        Text(
                            text = L(
                                "Please add members in Settings before generating this format.",
                                "இந்த வடிவத்தை உருவாக்க Settings-ல் உறுப்பினர்களைச் சேர்க்கவும்.",
                            ),
                            style = DfText.LabelSm.copy(color = DfError),
                        )
                    }
                }

                item { Spacer(Modifier.height(4.dp)) }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = L("Saved Documents (Database)", "சேமித்த ஆவணங்கள் (Database)"),
                            style = DfText.TitleMd,
                        )
                        if (savedDocs.isNotEmpty()) {
                            Text(
                                text = L("Save All to Drive", "அனைத்தும் Drive-ல் சேமி"),
                                style = DfText.LabelLg.copy(color = DfPrimary),
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        val fullDocs = withContext(Dispatchers.IO) {
                                            savedDocs.mapNotNull { viewModel.loadGeneratedDocument(it.id) }
                                        }
                                        withContext(Dispatchers.Main) {
                                            DocumentLayout.saveAllToDrive(context, fullDocs)
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
                if (savedDocs.isEmpty()) {
                    item {
                        DairyEmptyState(
                            icon = Icons.Outlined.FolderOpen,
                            title = L("No saved documents yet", "சேமித்த ஆவணங்கள் இல்லை"),
                            subtitle = L(
                                "Generate any format above; every document is stored in the database with an easy-to-identify name for Google Drive.",
                                "மேலே உள்ள வடிவத்தை உருவாக்கவும்; ஒவ்வொரு ஆவணமும் Google Drive-ல் எளிதில் அடையாளம் காணும் பெயருடன் database-ல் சேமிக்கப்படும்.",
                            ),
                        )
                    }
                } else {
                    items(savedDocs, key = { it.id }) { doc ->
                        val docIcon = when (doc.fileFormat) {
                            "DOCX" -> Icons.Outlined.Description
                            "XLSX" -> Icons.Outlined.TableChart
                            else -> Icons.Outlined.PictureAsPdf
                        }
                        DairyCard(onClick = { viewingDoc = doc }, contentPadding = 14.dp) {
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
                                        text = doc.fileName,
                                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${DfDate.formatTimestamp(doc.createdAt)} • ${doc.fileFormat}",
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
            } else {
                // -------------------------------------------- Create New Format tab
                item {
                    Text(
                        text = L("Create New Format from Photo", "புகைப்படத்திலிருந்து புதிய வடிவம்"),
                        style = DfText.TitleMd,
                    )
                }
                item {
                    Text(
                        text = L(
                            "Add a photo of your format. Enter the format name and column names. Calculations are done by you — the app will not guess or auto-calculate any values.",
                            "உங்கள் வடிவத்தின் புகைப்படத்தைச் சேர்க்கவும். வடிவப் பெயரையும் நிரல் பெயர்களையும் நீங்களே உள்ளிடவும். கணக்கீடுகளை நீங்களே செய்வீர்கள் — பயன்பாடு தானாக யூகிக்காது.",
                        ),
                        style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                    )
                }
                item {
                    Button(
                        onClick = { photoPicker.launch("image/*") },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DfSurfaceLow,
                            contentColor = DfPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = L("Add Format Photo", "வடிவப் புகைப்படம் சேர்"),
                            style = DfText.LabelLg.copy(color = DfPrimary),
                        )
                    }
                }
                if (newFormatPhotos.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            newFormatPhotos.forEach { path ->
                                Box(
                                    modifier = Modifier
                                        .size(92.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, DfOutlineVariant, RoundedCornerShape(12.dp)),
                                ) {
                                    val bitmap = remember(path) {
                                        runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
                                    }
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    IconButton(
                                        onClick = { newFormatPhotos.remove(path) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(28.dp)
                                            .background(DfSurfaceLowest.copy(alpha = 0.85f)),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = null,
                                            tint = DfError,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = newFormatName,
                        onValueChange = { newFormatName = it },
                        label = { Text(L("Format Name", "வடிவப் பெயர்")) },
                        placeholder = { Text(L("e.g. Cooperative Entry Register", "எ.கா. கூட்டுறவு பதிவுப் பதிவேடு")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DfPrimary,
                            unfocusedBorderColor = DfOutlineVariant,
                            focusedContainerColor = DfSurfaceLow,
                            unfocusedContainerColor = DfSurfaceLow,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = newFormatHeaders,
                        onValueChange = { newFormatHeaders = it },
                        label = { Text(L("Column Names (comma separated, optional)", "நிரல் பெயர்கள் (கொமாவால் பிரி, விருப்பம்)")) },
                        placeholder = { Text("Sl.No, Member No, Name, Qty, Amount") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DfPrimary,
                            unfocusedBorderColor = DfOutlineVariant,
                            focusedContainerColor = DfSurfaceLow,
                            unfocusedContainerColor = DfSurfaceLow,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = newFormatNotes,
                        onValueChange = { newFormatNotes = it },
                        label = { Text(L("Header / Notes (optional)", "தலைப்பு / குறிப்பு (விருப்பம்)")) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DfPrimary,
                            unfocusedBorderColor = DfOutlineVariant,
                            focusedContainerColor = DfSurfaceLow,
                            unfocusedContainerColor = DfSurfaceLow,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (newFormatName.isBlank()) {
                    item {
                        Text(
                            text = L("Enter a format name to save.", "சேமிக்க வடிவப் பெயரை உள்ளிடவும்."),
                            style = DfText.LabelSm.copy(color = DfError),
                        )
                    }
                }
                item {
                    Button(
                        onClick = {
                            val custom = CustomFormat(
                                name = newFormatName.trim(),
                                photoPaths = newFormatPhotos.joinToString("|"),
                                headersCsv = newFormatHeaders.trim(),
                                notes = newFormatNotes.trim(),
                            )
                            viewModel.saveCustomFormat(custom)
                            newFormatName = ""
                            newFormatHeaders = ""
                            newFormatNotes = ""
                            newFormatPhotos.clear()
                            tabIndex = 0
                            generatedBannerText = savedFormatBanner
                        },
                        enabled = newFormatName.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DfPrimary,
                            contentColor = DfOnPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = L("Save New Format", "புதிய வடிவத்தைச் சேமி"),
                            style = DfText.LabelLg.copy(color = DfOnPrimary),
                        )
                    }
                }
            }
        }
        }
    }

    // -------------------------------------------------- Built-in format generation
    activeBuiltIn?.let { template ->
        val heading = when (template) {
            BuiltInFormat.IncentiveSheet -> L("Format 1 — Incentive Amount Sheet", "வடிவம் 1 — ஊக்கத்தொகைப் பட்டியல்")
            BuiltInFormat.MonthlyStatement -> L("Monthly Milk Statement", "மாதாந்திர பால் அறிக்கை")
        }
        AlertDialog(
            onDismissRequest = { activeBuiltIn = null },
            containerColor = DfSurfaceLowest,
            shape = RoundedCornerShape(16.dp),
            title = { Text(heading, style = DfText.HeadlineMd) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = L("Select Month (full month)", "மாதத்தைத் தேர்ந்தெடு (முழு மாதம்)"),
                        style = DfText.LabelSm,
                    )
                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(DfSurfaceLow)
                                .border(1.dp, DfOutlineVariant, RoundedCornerShape(12.dp))
                                .clickable { monthDropdownOpen = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(DfDate.monthYearFull(selectedIncentiveMonth), style = DfText.BodyMd)
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = DfOnSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = monthDropdownOpen,
                            onDismissRequest = { monthDropdownOpen = false },
                            modifier = Modifier.background(DfSurfaceLowest),
                        ) {
                            availableMonths.forEach { key ->
                                DropdownMenuItem(
                                    text = { Text(DfDate.monthYearFull(key), style = DfText.BodyMd) },
                                    onClick = {
                                        selectedIncentiveMonth = key
                                        fromDateKey = firstDayOf(key)
                                        toDateKey = lastDayOf(key)
                                        dateRangeCustom = false
                                        monthDropdownOpen = false
                                    },
                                )
                            }
                        }
                    }
                    Text(
                        text = L("Date Range (From / To, across months)", "தேதி வரம்பு (இருந்து / வரை, மாதங்கள் கடந்தும்)"),
                        style = DfText.LabelSm,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(L("From", "இருந்து"), style = DfText.LabelSm)
                            DairyDatePickerField(
                                dateKey = effectiveFrom,
                                onDateChange = { picked ->
                                    fromDateKey = picked
                                    if (toDateKey < picked) toDateKey = picked
                                    dateRangeCustom = true
                                },
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(L("To", "வரை"), style = DfText.LabelSm)
                            DairyDatePickerField(
                                dateKey = effectiveTo,
                                onDateChange = { picked ->
                                    toDateKey = picked
                                    if (fromDateKey > picked) fromDateKey = picked
                                    dateRangeCustom = true
                                },
                            )
                        }
                    }
                    Text(
                        text = L(
                            "Selected period: $rangeLabel",
                            "தேர்ந்தெடுத்த காலம்: $rangeLabel",
                        ),
                        style = DfText.LabelSm.copy(color = DfPrimary),
                    )
                    if (template == BuiltInFormat.IncentiveSheet) {
                        OutlinedTextField(
                            value = incentiveRateInput,
                            onValueChange = { incentiveRateInput = it },
                            label = { Text(L("Incentive rate (₹ per litre)", "ஊக்கத்தொகை விகிதம் (₹ ஒரு லிட்டர்)")) },
                            placeholder = { Text("3") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DfPrimary,
                                unfocusedBorderColor = DfOutlineVariant,
                                focusedContainerColor = DfSurfaceLow,
                                unfocusedContainerColor = DfSurfaceLow,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = L(
                                "Member Name uses the Bank Account Owner. Leave rate blank until rules are set.",
                                "உறுப்பினர் பெயரில் வங்கி கணக்கு உரிமையாளர் பெயர் பயன்படும். விகிதம் நிர்ணயம் ஆகும் வரை காலியாக விடவும்.",
                            ),
                            style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                        )
                    }
                    MemberMultiSelector(
                        consumers = consumers,
                        selectedIds = selectedDialogMemberIds,
                        onChange = { selectedDialogMemberIds = it },
                    )
                    if (noMemberWarning) {
                        Text(
                            text = L("Please add a member in Settings first.", "முதலில் Settings-ல் உறுப்பினரைச் சேர்க்கவும்."),
                            style = DfText.LabelSm.copy(color = DfError),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    DocActionOption(Icons.Outlined.PictureAsPdf, L("Generate PDF", "PDF உருவாக்கு")) {
                        generateBuiltIn(template, "PDF")
                    }
                    DocActionOption(Icons.Outlined.Description, L("Generate Word (.docx)", "Word (.docx) உருவாக்கு")) {
                        generateBuiltIn(template, "DOCX")
                    }
                    DocActionOption(Icons.Outlined.TableChart, L("Generate Excel (.xlsx)", "Excel (.xlsx) உருவாக்கு")) {
                        generateBuiltIn(template, "XLSX")
                    }
                    DocActionOption(Icons.Outlined.Print, L("Generate & Print PDF", "PDF உருவாக்கி அச்சிடு")) {
                        generateBuiltIn(template, "PDF", printNow = true)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeBuiltIn = null }) {
                    Text(L("Cancel", "ரத்து"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
                }
            },
        )
    }

    // -------------------------------------------------- Custom photo format generation
    activeCustom?.let { custom ->
        var customTitle by remember(custom.id) { mutableStateOf(custom.name) }
        var customRows by remember(custom.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { activeCustom = null },
            containerColor = DfSurfaceLowest,
            shape = RoundedCornerShape(16.dp),
            title = { Text(custom.name, style = DfText.HeadlineMd) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = L(
                            "Enter values and calculations yourself. One row per line, cells separated by | or comma.",
                            "மதிப்புகளையும் கணக்கீடுகளையும் நீங்களே உள்ளிடவும். ஒரு வரிக்கு ஒரு பதிவு, நிரல்களை | அல்லது கொமாவால் பிரிக்கவும்.",
                        ),
                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    )
                    MemberMultiSelector(
                        consumers = consumers,
                        selectedIds = selectedDialogMemberIds,
                        onChange = { selectedDialogMemberIds = it },
                    )
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text(L("Document Title", "ஆவணத் தலைப்பு")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DfPrimary,
                            unfocusedBorderColor = DfOutlineVariant,
                            focusedContainerColor = DfSurfaceLow,
                            unfocusedContainerColor = DfSurfaceLow,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = customRows,
                        onValueChange = { customRows = it },
                        label = { Text(L("Rows (user-entered)", "வரிசைகள் (நீங்களே உள்ளிடவும்)")) },
                        placeholder = { Text("1 | M001 | Ramesh | 12.5 | 500") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DfPrimary,
                            unfocusedBorderColor = DfOutlineVariant,
                            focusedContainerColor = DfSurfaceLow,
                            unfocusedContainerColor = DfSurfaceLow,
                        ),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                    )
                    DocActionOption(Icons.Outlined.PictureAsPdf, L("Generate PDF", "PDF உருவாக்கு")) {
                        generateCustom(custom, "PDF", customTitle, customRows)
                    }
                    DocActionOption(Icons.Outlined.Description, L("Generate Word (.docx)", "Word (.docx) உருவாக்கு")) {
                        generateCustom(custom, "DOCX", customTitle, customRows)
                    }
                    DocActionOption(Icons.Outlined.TableChart, L("Generate Excel (.xlsx)", "Excel (.xlsx) உருவாக்கு")) {
                        generateCustom(custom, "XLSX", customTitle, customRows)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeCustom = null }) {
                    Text(L("Cancel", "ரத்து"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
                }
            },
        )
    }

    confirmDeleteCustom?.let { custom ->
        AlertDialog(
            onDismissRequest = { confirmDeleteCustom = null },
            containerColor = DfSurfaceLowest,
            shape = RoundedCornerShape(16.dp),
            title = { Text(L("Delete Format", "வடிவத்தை நீக்கு"), style = DfText.HeadlineMd) },
            text = { Text(L("Delete \"${custom.name}\"? Saved documents will remain.", "\"${custom.name}\" நீக்கவா? சேமித்த ஆவணங்கள் இருக்கும்.")) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCustomFormat(custom)
                    confirmDeleteCustom = null
                }) {
                    Text(L("Delete", "நீக்கு"), style = DfText.LabelLg.copy(color = DfError))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteCustom = null }) {
                    Text(L("Cancel", "ரத்து"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
                }
            },
        )
    }

    // -------------------------------------------------- Preview before save
    pendingDoc?.let { pending ->
        var titleInput by remember(pending) { mutableStateOf(pending.title) }
        AlertDialog(
            onDismissRequest = { pendingDoc = null },
            containerColor = DfSurfaceLowest,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    L("Preview & save", "முன்னோட்டம் & சேமி"),
                    style = DfText.HeadlineMd,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text(L("Document title", "ஆவணத் தலைப்பு")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DfPrimary,
                            unfocusedBorderColor = DfOutlineVariant,
                            focusedContainerColor = DfSurfaceLowest,
                            unfocusedContainerColor = DfSurfaceLowest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = pending.fileName,
                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    )
                    Text(
                        text = "${pending.formatLabel} · ${pending.fileFormat}",
                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    )
                    Surface(
                        onClick = {
                            runCatching {
                                val uri = FileProvider.getUriForFile(
                                    context, "${context.packageName}.fileprovider", pending.file,
                                )
                                val view = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, pending.mime)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(view, null))
                            }.onFailure {
                                DocumentGenerator.shareFile(context, pending.file, pending.mime)
                            }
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
                                imageVector = Icons.Outlined.Visibility,
                                contentDescription = null,
                                tint = DfPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = L("Open & view", "திற & பார்"),
                                style = DfText.LabelLg.copy(color = DfPrimary),
                            )
                        }
                    }
                    Text(
                        text = L(
                            "Saving stores it in the database and opens the Google Drive share sheet.",
                            "சேமித்தால் database-ல் சேமிக்கப்பட்டு Google Drive share sheet திறக்கும்.",
                        ),
                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val confirmed = pending
                        pendingDoc = null
                        commitPendingDoc(confirmed, titleInput)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DfPrimary,
                        contentColor = DfOnPrimary,
                    ),
                ) {
                    Text(L("Save", "சேமி"), style = DfText.LabelLg.copy(color = DfOnPrimary))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDoc = null }) {
                    Text(L("Cancel", "ரத்து"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
                }
            },
        )
    }

    // -------------------------------------------------- View / Drive / Share / Delete
    viewingDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { viewingDoc = null },
            containerColor = DfSurfaceLowest,
            shape = RoundedCornerShape(16.dp),
            title = { Text(doc.title, style = DfText.TitleMd) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = doc.fileName,
                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    )
                    Text(
                        text = "${DfDate.formatTimestamp(doc.createdAt)} • ${doc.fileFormat}",
                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    )
                    DocActionOption(
                        Icons.Outlined.CloudUpload,
                        L("Save to Google Drive", "Google Drive-ல் சேமி"),
                    ) {
                        viewingDoc = null
                        useDocument(doc) { file, full ->
                            DocumentLayout.saveToDrive(context, file, full.fileName, full.mimeType)
                        }
                    }
                    DocActionOption(Icons.Outlined.Share, L("Open / Share", "திற / பகிர்")) {
                        viewingDoc = null
                        useDocument(doc) { file, full ->
                            DocumentGenerator.shareFile(context, file, full.mimeType)
                        }
                    }
                    if (doc.fileFormat == "PDF") {
                        DocActionOption(Icons.Outlined.Print, L("Print PDF", "PDF அச்சிடு")) {
                            viewingDoc = null
                            useDocument(doc) { file, full ->
                                DocumentGenerator.printPdf(context, file, full.title)
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            viewModel.deleteGeneratedDocument(doc)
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
private fun DockOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) DfPrimary else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = DfText.LabelLg.copy(
                color = if (selected) DfOnPrimary else DfOnSurfaceVariant,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FormatRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onGenerate: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    DairyCard(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconSquare(
                icon = icon,
                size = 40.dp,
                iconSize = 20.dp,
                bgColor = DfSurfaceLow,
                iconColor = DfPrimary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = DfText.TitleMd,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = L("Delete format", "வடிவத்தை நீக்கு"),
                        tint = DfError,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onGenerate,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = DfSurfaceLow,
                contentColor = DfPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp),
        ) {
            Icon(Icons.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(text = L("Generate", "உருவாக்கு"), style = DfText.LabelLg.copy(color = DfPrimary))
        }
    }
}

@Composable
private fun DocActionOption(
    icon: ImageVector,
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
