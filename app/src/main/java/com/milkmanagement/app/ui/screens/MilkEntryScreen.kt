package com.milkmanagement.app.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.Consumer
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.data.MonthlyReport
import com.milkmanagement.app.data.memberDisplayName
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DairyDatePickerField
import com.milkmanagement.app.ui.components.DairyHeader
import com.milkmanagement.app.ui.components.DfDate
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.LocalLanguage
import com.milkmanagement.app.ui.components.OutlinedDairyButton
import com.milkmanagement.app.ui.components.PillStyle
import com.milkmanagement.app.ui.components.PrimaryDairyButton
import com.milkmanagement.app.ui.components.StatusPill
import com.milkmanagement.app.ui.theme.DfError
import com.milkmanagement.app.ui.theme.DfOnPrimary
import com.milkmanagement.app.ui.theme.DfOnSecondary
import com.milkmanagement.app.ui.theme.DfOnSurface
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOutline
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
fun MilkEntryScreen(
    viewModel: MainViewModel,
    initialDraft: MilkEntryDraft = MilkEntryDraft(),
    onBack: () -> Unit = {},
    onVerify: (MilkEntryDraft) -> Unit = {},
) {
    val context = LocalContext.current

    var dateKey by remember(initialDraft) { mutableLongStateOf(initialDraft.dateKey) }
    var session by remember(initialDraft) { mutableStateOf(initialDraft.session) }
    var photoPath by remember(initialDraft) { mutableStateOf(initialDraft.photoPath) }
    var photoName by remember(initialDraft) { mutableStateOf(initialDraft.photoName) }
    var ocrText by remember(initialDraft) { mutableStateOf(initialDraft.ocrText) }
    var parsed by remember(initialDraft) { mutableStateOf(initialDraft.parsed) }
    var bitmap by remember(initialDraft) {
        mutableStateOf<Bitmap?>(BillOcrHelper.loadBitmap(initialDraft.photoPath))
    }

    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var ocrRunning by remember { mutableStateOf(false) }
    var ocrError by remember { mutableStateOf<String?>(null) }
    // 0 = Daily Entry (photo → verify → save), 1 = Monthly Report (no session choice).
    var entryTab by remember { mutableStateOf(0) }

    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) pendingUri = cameraUri
    }
    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) pendingUri = uri
    }

    val readErrorMsg = L(
        "Could not read the receipt. You can still verify and enter details manually.",
        "ரசீதைப் படிக்க முடியவில்லை. நீங்களே விவரங்களைச் சரிபார்த்து உள்ளிடலாம்.",
    )

    LaunchedEffect(pendingUri) {
        val uri = pendingUri ?: return@LaunchedEffect
        ocrError = null
        ocrRunning = true
        try {
            val (bmp, savedPath) = BillOcrHelper.decodeAndSave(context, uri)
            bitmap = bmp
            photoPath = savedPath
            photoName = File(savedPath).name
            val (text, extracted) = BillOcrHelper.recognize(bmp)
            ocrText = text
            parsed = extracted
            extracted.dateKey?.let { dateKey = it }
            extracted.session?.let { session = it }
        } catch (_: Exception) {
            ocrError = readErrorMsg
        } finally {
            ocrRunning = false
            pendingUri = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface),
    ) {
        DairyHeader(
            title = L("Milk Entry", "பால் பதிவு"),
            onBack = onBack,
            trailing = {
                if (entryTab == 0) {
                    StatusPill(
                        text = L("Step 1 of 2", "படி 1 / 2"),
                        style = PillStyle.Mint,
                    )
                }
            },
        )

        // Daily Entry / Monthly Report section switch.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SessionToggleButton(
                label = L("Daily Entry", "தினசரி பதிவு"),
                icon = Icons.Outlined.ReceiptLong,
                selected = entryTab == 0,
                onClick = { entryTab = 0 },
                modifier = Modifier.weight(1f),
            )
            SessionToggleButton(
                label = L("Monthly Report", "மாதாந்திர அறிக்கை"),
                icon = Icons.Outlined.CalendarMonth,
                selected = entryTab == 1,
                onClick = { entryTab = 1 },
                modifier = Modifier.weight(1f),
            )
        }

        if (entryTab == 1) {
            MonthlyReportSection(viewModel = viewModel)
        } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Card 1: Collection Date & Session
            DairyCard(contentPadding = 16.dp) {
                Text(
                    text = L("Collection Date", "சேகரிப்பு தேதி"),
                    style = DfText.LabelLg,
                )
                Spacer(Modifier.height(6.dp))
                DairyDatePickerField(
                    dateKey = dateKey,
                    onDateChange = { dateKey = it },
                )

                Spacer(Modifier.height(14.dp))
                Text(
                    text = L("Session", "நேரம்"),
                    style = DfText.LabelLg,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SessionToggleButton(
                        label = L("Morning", "காலை"),
                        icon = Icons.Outlined.WbSunny,
                        selected = session == "M",
                        onClick = { session = "M" },
                        modifier = Modifier.weight(1f),
                    )
                    SessionToggleButton(
                        label = L("Evening", "மாலை"),
                        icon = Icons.Outlined.NightsStay,
                        selected = session == "E",
                        onClick = { session = "E" },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Card 2: Milk Receipt Photo
            DairyCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = L("Milk Receipt Photo", "பால் ரசீது படம்"),
                        style = DfText.TitleMd,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    if (photoPath != null && !ocrRunning) {
                        StatusPill(
                            text = L("Receipt Uploaded", "ரசீது சேர்க்கப்பட்டது"),
                            style = PillStyle.Success,
                            icon = Icons.Outlined.CheckCircle,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                when {
                    ocrRunning -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = DfSecondary.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, DfOutlineVariant),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = DfPrimary,
                                    strokeWidth = 2.dp,
                                )
                                Text(
                                    text = L("Reading receipt details...", "ரசீது விவரங்களைப் படிக்கிறது..."),
                                    style = DfText.BodyMd.copy(color = DfOnSecondary),
                                )
                            }
                        }
                    }

                    bitmap != null && photoPath != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, DfOutlineVariant, RoundedCornerShape(12.dp))
                                .background(DfSurfaceLow),
                        ) {
                            Image(
                                bitmap = bitmap!!.asImageBitmap(),
                                contentDescription = L("Uploaded milk receipt", "பதிவேற்றிய பால் ரசீது"),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(192.dp),
                            )
                            HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DfSurfaceLowest)
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = photoName ?: "receipt.jpg",
                                    style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = {
                                        photoPath?.let { path -> runCatching { File(path).delete() } }
                                        photoPath = null
                                        photoName = null
                                        bitmap = null
                                        ocrText = ""
                                        parsed = ParsedBill()
                                        ocrError = null
                                    },
                                ) {
                                    Text(
                                        text = L("Remove", "நீக்கு"),
                                        style = DfText.LabelSm.copy(color = DfError),
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(DfSurface)
                                .drawBehind {
                                    drawRoundRect(
                                        color = DfOutline,
                                        style = Stroke(
                                            width = 2.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(
                                                floatArrayOf(12f, 10f), 0f
                                            ),
                                        ),
                                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                    )
                                }
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(DfSecondary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ReceiptLong,
                                        contentDescription = null,
                                        tint = DfPrimary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                                Text(
                                    text = L("Upload Milk Receipt", "பால் ரசீதைப் பதிவேற்று"),
                                    style = DfText.TitleMd,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = L(
                                        "Take a clear photo of the slip to auto-fill member details.",
                                        "உறுப்பினர் விவரங்களை தானாக நிரப்ப ரசீதின் தெளிவான படத்தை எடுக்கவும்.",
                                    ),
                                    style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                if (ocrError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = ocrError!!,
                        style = DfText.LabelSm.copy(color = DfError),
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedDairyButton(
                        text = L("Take Photo", "படம் எடு"),
                        leadingIcon = Icons.Outlined.PhotoCamera,
                        onClick = {
                            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                            val file = File(dir, "bill-${System.currentTimeMillis()}.jpg")
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file,
                            )
                            cameraUri = uri
                            takePicture.launch(uri)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedDairyButton(
                        text = L("Select from Gallery", "கேலரி தேர்வு"),
                        leadingIcon = Icons.Outlined.PhotoLibrary,
                        onClick = { pickImage.launch("image/*") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Primary Action
            PrimaryDairyButton(
                text = L("Verify Bill Details", "பில் விவரங்களைச் சரிபார்"),
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                enabled = !ocrRunning,
                onClick = {
                    onVerify(
                        MilkEntryDraft(
                            dateKey = dateKey,
                            session = session,
                            photoPath = photoPath,
                            photoName = photoName,
                            ocrText = ocrText,
                            parsed = parsed,
                        )
                    )
                },
            )

            Spacer(Modifier.height(8.dp))
        }
        }
    }
}

/** Formats a double for the monthly inputs: "12.5", "500", "0". */
private fun numText(value: Double): String {
    val text = String.format(Locale.US, "%.2f", value)
    return text.trimEnd('0').trimEnd('.').ifBlank { "0" }
}

/** One member row parsed from a monthly sheet photo (editable in the verify step). */
data class MonthlyScanRow(
    val consumerId: Long,
    val label: String,
    val litres: String,
    val amount: String,
)

/**
 * Pulls member rows (member no / name + litres + amount) out of OCR text.
 * Matches only real members — never invents data from numbers alone.
 */
object MonthlyScanParser {
    fun parse(text: String, members: List<Consumer>): List<MonthlyScanRow> {
        val rows = mutableListOf<MonthlyScanRow>()
        val used = mutableSetOf<Long>()
        for (raw in text.lines()) {
            val line = raw.trim().replace(",", "")
            if (line.isEmpty()) continue
            val member = members.firstOrNull { m ->
                m.memberCode.isNotBlank() && line.contains(m.memberCode, ignoreCase = true)
            } ?: members.firstOrNull { m ->
                m.name.length >= 3 && line.contains(m.name, ignoreCase = true)
            } ?: continue
            if (member.id in used) continue
            val numbers = Regex("\\d+(?:\\.\\d+)?")
                .findAll(line.replace(member.memberCode, " ", ignoreCase = true))
                .map { it.value }
                .toList()
            if (numbers.isEmpty()) continue
            rows += MonthlyScanRow(
                consumerId = member.id,
                label = "${member.memberCode} · ${member.name}",
                litres = numbers[0],
                amount = numbers.getOrElse(1) { "" },
            )
            used += member.id
        }
        return rows
    }
}

/**
 * Monthly Report section — rebuilt to match the daily entry layout exactly:
 * month card (no session ask), receipt photo card, then Verify Bill Details.
 * The verify step lists every member with photo-parsed or saved totals filled in.
 */
@Composable
private fun MonthlyReportSection(viewModel: MainViewModel) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val monthlyReports by viewModel.monthlyReports.collectAsStateWithLifecycle()

    val currentMonthKey = DateUtils.monthOf(DateUtils.todayKey())
    val availableMonths = remember(entries, monthlyReports, currentMonthKey) {
        (entries.map { DateUtils.monthOf(it.dateKey) } +
            monthlyReports.map { it.monthKey } +
            currentMonthKey)
            .distinct()
            .sortedDescending()
    }
    var monthKey by remember { mutableLongStateOf(currentMonthKey) }
    var monthDropdownOpen by remember { mutableStateOf(false) }

    val activeMembers = remember(consumers) { consumers.filter { it.active } }

    // Month → photo → verify → save flow (same as daily, without session).
    val context = LocalContext.current
    val language = LocalLanguage.current
    val scanErrorNoMembers = if (language == "ta") {
        "படத்தில் உறுப்பினர்கள் கிடைக்கவில்லை. தெளிவான படம் எடுக்கவும்."
    } else {
        "No members found in the photo. Try a clearer photo."
    }
    val scanErrorUnreadable = if (language == "ta") {
        "படத்தைப் படிக்க முடியவில்லை. மீண்டும் முயற்சிக்கவும்."
    } else {
        "Could not read the photo. Try again."
    }
    var scanUri by remember { mutableStateOf<Uri?>(null) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var scanBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var scanPhotoName by remember { mutableStateOf<String?>(null) }
    var scanRunning by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var scanRows by remember { mutableStateOf<List<MonthlyScanRow>>(emptyList()) }
    var verifying by remember { mutableStateOf(false) }

    val takeScanPicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            scanPhotoName = cameraUri?.lastPathSegment
            scanUri = cameraUri
        }
    }
    val pickScanImage = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scanPhotoName = uri.lastPathSegment ?: "report.jpg"
            scanUri = uri
        }
    }

    LaunchedEffect(scanUri) {
        val uri = scanUri ?: return@LaunchedEffect
        scanError = null
        scanRunning = true
        try {
            val (bmp, _) = BillOcrHelper.decodeAndSave(context, uri)
            scanBitmap = bmp
            val (text, _) = BillOcrHelper.recognize(bmp)
            scanRows = MonthlyScanParser.parse(text, activeMembers)
            if (scanRows.isEmpty()) {
                scanError = scanErrorNoMembers
            }
        } catch (_: Exception) {
            scanError = scanErrorUnreadable
        } finally {
            scanRunning = false
            scanUri = null
        }
    }

    val reportsForMonth = remember(monthlyReports, monthKey) {
        monthlyReports.filter { it.monthKey == monthKey }.associateBy { it.consumerId }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Card 1: Report Month — same shape as the daily Collection Date card,
        // with the session ask removed.
        DairyCard(contentPadding = 16.dp) {
            Text(text = L("Report Month", "அறிக்கை மாதம்"), style = DfText.LabelLg)
            Spacer(Modifier.height(6.dp))
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DfSurfaceLowest)
                        .border(1.dp, DfOutlineVariant, RoundedCornerShape(12.dp))
                        .clickable { monthDropdownOpen = true }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = DfDate.monthYearFull(monthKey),
                        style = DfText.BodyLg.copy(fontFeatureSettings = "tnum"),
                        color = DfOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = L("Pick month", "மாதத்தைத் தேர்ந்தெடு"),
                        tint = DfOnSurfaceVariant,
                        modifier = Modifier.size(18.dp),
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
                                monthKey = key
                                monthDropdownOpen = false
                            },
                        )
                    }
                }
            }
        }

        // Card 2: Milk Receipt Photo — same card as the daily entry.
        DairyCard(contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = L("Milk Receipt Photo", "பால் ரசீது படம்"),
                    style = DfText.TitleMd,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                if (scanBitmap != null && !scanRunning) {
                    StatusPill(
                        text = L("Receipt Uploaded", "ரசீது சேர்க்கப்பட்டது"),
                        style = PillStyle.Success,
                        icon = Icons.Outlined.CheckCircle,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            when {
                scanRunning -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = DfSecondary.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, DfOutlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = DfPrimary,
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = L(
                                    "Reading receipt details...",
                                    "ரசீது விவரங்களைப் படிக்கிறது...",
                                ),
                                style = DfText.BodyMd.copy(color = DfOnSecondary),
                            )
                        }
                    }
                }

                scanBitmap != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, DfOutlineVariant, RoundedCornerShape(12.dp))
                            .background(DfSurfaceLow),
                    ) {
                        Image(
                            bitmap = scanBitmap!!.asImageBitmap(),
                            contentDescription = L(
                                "Uploaded milk receipt",
                                "பதிவேற்றிய பால் ரசீது",
                            ),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(192.dp),
                        )
                        HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DfSurfaceLowest)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = scanPhotoName ?: "report.jpg",
                                style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    scanBitmap = null
                                    scanPhotoName = null
                                    scanRows = emptyList()
                                    scanError = null
                                },
                            ) {
                                Text(
                                    text = L("Remove", "நீக்கு"),
                                    style = DfText.LabelSm.copy(color = DfError),
                                )
                            }
                        }
                    }
                }

                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DfSurface)
                            .drawBehind {
                                drawRoundRect(
                                    color = DfOutline,
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(
                                            floatArrayOf(12f, 10f), 0f
                                        ),
                                    ),
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                )
                            }
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(DfSecondary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ReceiptLong,
                                    contentDescription = null,
                                    tint = DfPrimary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Text(
                                text = L("Upload Milk Receipt", "பால் ரசீதைப் பதிவேற்று"),
                                style = DfText.TitleMd,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = L(
                                    "Take a clear photo of the slip to auto-fill member details.",
                                    "உறுப்பினர் விவரங்களை தானாக நிரப்ப ரசீதின் தெளிவான படத்தை எடுக்கவும்.",
                                ),
                                style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            scanError?.let { message ->
                Spacer(Modifier.height(8.dp))
                Text(message, style = DfText.LabelSm.copy(color = DfError))
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedDairyButton(
                    text = L("Take Photo", "படம் எடு"),
                    leadingIcon = Icons.Outlined.PhotoCamera,
                    enabled = !scanRunning,
                    onClick = {
                        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                        val file = File(dir, "report-${System.currentTimeMillis()}.jpg")
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                        )
                        cameraUri = uri
                        takeScanPicture.launch(uri)
                    },
                    modifier = Modifier.weight(1f),
                )
                OutlinedDairyButton(
                    text = L("Select from Gallery", "கேலரி தேர்வு"),
                    leadingIcon = Icons.Outlined.PhotoLibrary,
                    enabled = !scanRunning,
                    onClick = { pickScanImage.launch("image/*") },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Primary action — same Verify Bill Details step as the daily entry.
        PrimaryDairyButton(
            text = L("Verify Bill Details", "பில் விவரங்களைச் சரிபார்"),
            trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
            enabled = !scanRunning,
            onClick = {
                // Every member appears in the verify step: photo-parsed values
                // first, then saved totals, then blank rows for manual entry.
                scanError = null
                val parsedById = scanRows.associateBy { it.consumerId }
                scanRows = activeMembers.map { member ->
                    parsedById[member.id]
                        ?: reportsForMonth[member.id]?.let { existing ->
                            MonthlyScanRow(
                                consumerId = member.id,
                                label = "${member.memberCode} · ${memberDisplayName(language, member.name, member.nameTa)}",
                                litres = numText(existing.litres),
                                amount = numText(existing.amount),
                            )
                        }
                        ?: MonthlyScanRow(
                            consumerId = member.id,
                            label = "${member.memberCode} · ${memberDisplayName(language, member.name, member.nameTa)}",
                            litres = "",
                            amount = "",
                        )
                }
                verifying = true
            },
        )

        if (activeMembers.isEmpty()) {
            Text(
                text = L(
                    "No members yet — add them in Settings.",
                    "உறுப்பினர்கள் இல்லை — Settings-ல் சேர்க்கவும்.",
                ),
                style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
        }

        Spacer(Modifier.height(8.dp))
    }

    // Verify step: photo on top when there is one, editable rows, then save.
    if (verifying) {
        MonthlyScanVerifyDialog(
            bitmap = scanBitmap,
            rows = scanRows,
            monthKey = monthKey,
            onRowsChange = { scanRows = it },
            onDismiss = { verifying = false },
            onConfirm = { reports ->
                // Save the rows with values; blanked rows clear their old totals.
                val rowIds = scanRows.map { it.consumerId }.toSet()
                val savedIds = reports.map { it.consumerId }.toSet()
                viewModel.saveMonthlyReports(reports)
                (rowIds - savedIds).forEach { id ->
                    viewModel.deleteMonthlyReport(id, monthKey)
                }
                verifying = false
                scanRows = emptyList()
                scanBitmap = null
                scanPhotoName = null
                scanError = null
            },
        )
    }
}

/**
 * Verify dialog of the monthly scan flow: shows the captured photo (when there
 * is one) and the editable member rows, then saves them for the chosen month.
 */
@Composable
private fun MonthlyScanVerifyDialog(
    bitmap: Bitmap?,
    rows: List<MonthlyScanRow>,
    monthKey: Long,
    onRowsChange: (List<MonthlyScanRow>) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (List<MonthlyReport>) -> Unit,
) {
    var error by remember { mutableStateOf<String?>(null) }
    val errorNumbers = L(
        "Enter numbers only (e.g. 12.5).",
        "எண்கள் மட்டும் உள்ளிடவும் (எ.கா. 12.5).",
    )
    val errorNothing = L(
        "Nothing to save — enter at least one total.",
        "சேமிக்க எதுவும் இல்லை — குறைந்தது ஒரு மொத்தத்தையாவது உள்ளிடவும்.",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DfSurfaceLowest,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = L("Verify Details", "விவரங்களைச் சரிபார்") +
                    " · " + DfDate.monthYearFull(monthKey),
                style = DfText.HeadlineMd,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = L("Scanned photo", "ஸ்கேன் செய்த படம்"),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Text(
                        text = L(
                            "Check each row against the photo and correct anything wrong before saving.",
                            "படத்துடன் ஒவ்வொரு வரியையும் சரிபார்த்து, தவறு இருந்தால் சரிசெய்து சேமிக்கவும்.",
                        ),
                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    )
                }
                rows.forEachIndexed { index, row ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = row.label,
                            style = DfText.LabelLg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = row.litres,
                                onValueChange = { value ->
                                    onRowsChange(
                                        rows.toMutableList().also { it[index] = row.copy(litres = value) }
                                    )
                                },
                                label = { Text(L("Litres", "லிட்டர்")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = row.amount,
                                onValueChange = { value ->
                                    onRowsChange(
                                        rows.toMutableList().also { it[index] = row.copy(amount = value) }
                                    )
                                },
                                label = { Text(L("Amount ₹", "தொகை ₹")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                error?.let {
                    Text(it, style = DfText.LabelSm.copy(color = DfError))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bad = rows.any {
                        it.litres.isNotBlank() && it.litres.toDoubleOrNull() == null ||
                            it.amount.isNotBlank() && it.amount.toDoubleOrNull() == null
                    }
                    if (bad) {
                        error = errorNumbers
                        return@Button
                    }
                    val reports = rows.mapNotNull { row ->
                        val litres = row.litres.toDoubleOrNull() ?: 0.0
                        val amount = row.amount.toDoubleOrNull() ?: 0.0
                        if (litres == 0.0 && amount == 0.0) null
                        else MonthlyReport(
                            consumerId = row.consumerId,
                            monthKey = monthKey,
                            litres = litres,
                            amount = amount,
                        )
                    }
                    if (reports.isEmpty()) {
                        error = errorNothing
                        return@Button
                    }
                    onConfirm(reports)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DfPrimary,
                    contentColor = DfOnPrimary,
                ),
            ) {
                Text(L("Save Report", "அறிக்கையைச் சேமி"), style = DfText.LabelLg.copy(color = DfOnPrimary))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L("Cancel", "ரத்து"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
            }
        },
    )
}

@Composable
fun SessionToggleButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) DfPrimary else DfSurfaceLow,
        border = if (selected) null else BorderStroke(1.dp, DfOutlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) DfOnPrimary else DfOnSurface,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = DfText.LabelLg.copy(
                    color = if (selected) DfOnPrimary else DfOnSurface
                ),
                maxLines = 1,
            )
        }
    }
}
