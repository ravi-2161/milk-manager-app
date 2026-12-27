package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DairyDatePickerField
import com.milkmanagement.app.ui.components.DairyHeader
import com.milkmanagement.app.ui.components.DfDate
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.LocalLanguage
import com.milkmanagement.app.ui.components.memberName
import com.milkmanagement.app.ui.components.OutlinedDairyButton
import com.milkmanagement.app.ui.components.PillStyle
import com.milkmanagement.app.ui.components.PrimaryDairyButton
import com.milkmanagement.app.ui.components.SecondaryMintButton
import com.milkmanagement.app.ui.components.StatusPill
import com.milkmanagement.app.ui.theme.DfError
import com.milkmanagement.app.ui.theme.DfOnPrimary
import com.milkmanagement.app.ui.theme.DfOnSuccessContainer
import com.milkmanagement.app.ui.theme.DfOnSurface
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOutlineVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSuccessContainer
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfSurfaceLow
import com.milkmanagement.app.ui.theme.DfSurfaceLowest
import com.milkmanagement.app.ui.theme.DfText
import java.util.Locale

@Composable
fun VerifyMilkDetailsScreen(
    viewModel: MainViewModel,
    draft: MilkEntryDraft,
    onBack: () -> Unit,
    onRetake: () -> Unit,
    onAddAnother: () -> Unit,
    onGoHome: () -> Unit,
) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val bitmap = remember(draft.photoPath) { BillOcrHelper.loadBitmap(draft.photoPath) }

    val matchedConsumer = remember(draft.parsed.memberCode, consumers) {
        val code = draft.parsed.memberCode?.replace("-", "")?.replace(" ", "")
        if (code.isNullOrBlank()) null
        else consumers.firstOrNull {
            it.memberCode.replace("-", "").replace(" ", "").equals(code, ignoreCase = true)
        }
    }

    var selectedId by remember(matchedConsumer) { mutableLongStateOf(matchedConsumer?.id ?: -1L) }
    var dateKey by remember(draft.dateKey) { mutableLongStateOf(draft.dateKey) }
    var session by remember(draft.session) { mutableStateOf(draft.session) }
    var litresText by remember(draft.parsed.litres) {
        mutableStateOf(
            draft.parsed.litres?.let { String.format(Locale.US, "%.1f", it) } ?: ""
        )
    }
    var rateText by remember(draft.parsed.rate, matchedConsumer) {
        mutableStateOf(
            when {
                draft.parsed.rate != null -> String.format(Locale.US, "%.1f", draft.parsed.rate)
                matchedConsumer != null -> matchedConsumer.rate.toString()
                else -> ""
            }
        )
    }

    var editMode by remember(draft.photoPath) { mutableStateOf(draft.photoPath == null) }
    var memberMenuOpen by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var savedSuccess by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val selected = consumers.firstOrNull { it.id == selectedId }
    val parsedLitres = litresText.toDoubleOrNull() ?: 0.0
    val parsedRate = rateText.toDoubleOrNull() ?: (selected?.rate ?: 0.0)
    val amount = parsedLitres * parsedRate
    val isMatched = selected != null && parsedLitres > 0 && parsedRate > 0

    val selectMemberErr = L("Please select a member before saving.", "சேமிப்பதற்கு முன் உறுப்பினரைத் தேர்ந்தெடுக்கவும்.")
    val litresErr = L("Please enter a valid milk quantity (L).", "சரியான பால் அளவை (L) உள்ளிடவும்.")
    val rateErr = L("Please enter a valid rate per litre.", "சரியான ஒரு லிட்டர் விலையை உள்ளிடவும்.")
    val sessionLabel = if (session == "M") L("Morning", "காலை") else L("Evening", "மாலை")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface),
    ) {
        DairyHeader(
            title = L("Verify Milk Details", "பால் விவரங்களைச் சரிபார்"),
            onBack = onBack,
            trailing = {
                StatusPill(
                    text = L("Step 2 of 2", "படி 2 / 2"),
                    style = PillStyle.Mint,
                )
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Section: Uploaded Milk Receipt Image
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
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = L("Uploaded Milk Receipt", "பதிவேற்றிய பால் ரசீது"),
                            style = DfText.TitleMd,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        StatusPill(
                            text = if (isMatched) {
                                L("Matched", "பொருந்தியது")
                            } else {
                                L("Review Needed", "சரிபார்ப்பு தேவை")
                            },
                            style = if (isMatched) PillStyle.Success else PillStyle.Warning,
                            icon = if (isMatched) Icons.Outlined.Verified else Icons.Outlined.WarningAmber,
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = L("Milk receipt slip", "பால் ரசீது படம்"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(224.dp)
                                .background(DfSurfaceLow),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                                .background(DfSurfaceLow),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ReceiptLong,
                                    contentDescription = null,
                                    tint = DfOnSurfaceVariant,
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = L("No receipt photo — manual entry", "ரசீது படம் இல்லை — கைமுறை பதிவு"),
                                    style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                                )
                            }
                        }
                    }
                }
            }

            // Information / Edit Section
            DairyCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = L("Extracted Member & Milk Details", "பிரித்தெடுத்த உறுப்பினர் & பால் விவரம்"),
                        style = DfText.TitleMd,
                        modifier = Modifier.weight(1f),
                    )
                    if (editMode) {
                        StatusPill(
                            text = L("Editing", "திருத்துகிறது"),
                            style = PillStyle.Mint,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (consumers.isEmpty()) {
                    Text(
                        text = L(
                            "No members found yet. Please add a member in the Members tab first.",
                            "இன்னும் உறுப்பினர்கள் இல்லை. முதலில் உறுப்பினர்கள் பிரிவில் உறுப்பினரைச் சேர்க்கவும்.",
                        ),
                        style = DfText.BodyMd.copy(color = DfError),
                    )
                } else if (!editMode) {
                    VerifyDetailRow(
                        label = L("Member ID", "உறுப்பினர் எண்"),
                        value = selected?.memberCode ?: draft.parsed.memberCode ?: "—",
                        mono = true,
                    )
                    HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                    VerifyDetailRow(
                        label = L("Member Name", "உறுப்பினர் பெயர்"),
                        value = selected?.name ?: L("Not matched — tap Edit", "பொருந்தவில்லை — திருத்து"),
                        highlightTitle = selected != null,
                    )
                    HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                    VerifyDetailRow(
                        label = L("Collection Date", "சேகரிப்பு தேதி"),
                        value = DfDate.fullDate(dateKey),
                    )
                    HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = L("Session", "நேரம்"),
                            style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                        )
                        StatusPill(
                            text = sessionLabel,
                            style = if (session == "M") PillStyle.Warning else PillStyle.Neutral,
                            icon = if (session == "M") Icons.Outlined.WbSunny else Icons.Outlined.NightsStay,
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = L("Milk Quantity", "பால் அளவு"),
                            style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                        )
                        Text(
                            text = if (parsedLitres > 0) {
                                String.format(Locale.US, "%.1f L", parsedLitres)
                            } else "—",
                            style = DfText.HeadlineLg.copy(color = DfPrimary),
                        )
                    }
                    if (parsedRate > 0) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = L("Rate & Estimated Amount", "விலை & மொத்த தொகை"),
                                style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                            )
                            Text(
                                text = String.format(Locale.US, "₹%.1f/L · ₹%.2f", parsedRate, amount),
                                style = DfText.LabelSm.copy(
                                    color = DfOnSurface,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }
                } else {
                    // Inline Edit Mode
                    Text(
                        text = L("Member", "உறுப்பினர்"),
                        style = DfText.LabelLg,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box {
                        Surface(
                            onClick = { memberMenuOpen = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = DfSurfaceLowest,
                            border = BorderStroke(1.dp, DfOutlineVariant),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = selected?.let { "${memberName(it.name, it.nameTa)} (${it.memberCode})" }
                                        ?: L("Select Member", "உறுப்பினரைத் தேர்ந்தெடு"),
                                    style = DfText.BodyLg.copy(
                                        color = if (selected != null) DfOnSurface else DfOnSurfaceVariant
                                    ),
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
                        }
                        DropdownMenu(
                            expanded = memberMenuOpen,
                            onDismissRequest = { memberMenuOpen = false },
                            modifier = Modifier.background(DfSurfaceLowest),
                        ) {
                            consumers.forEach { consumer ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "${memberName(consumer.name, consumer.nameTa)} (${consumer.memberCode})",
                                            style = DfText.BodyMd,
                                        )
                                    },
                                    onClick = {
                                        selectedId = consumer.id
                                        if (rateText.isBlank()) {
                                            rateText = consumer.rate.toString()
                                        }
                                        memberMenuOpen = false
                                    },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = L("Collection Date", "சேகரிப்பு தேதி"),
                        style = DfText.LabelLg,
                    )
                    Spacer(Modifier.height(6.dp))
                    DairyDatePickerField(
                        dateKey = dateKey,
                        onDateChange = { dateKey = it },
                    )

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = L("Session", "நேரம்"),
                        style = DfText.LabelLg,
                    )
                    Spacer(Modifier.height(6.dp))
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

                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = litresText,
                        onValueChange = { litresText = it },
                        label = { Text(L("Milk Quantity (L)", "பால் அளவு (லிட்டர்)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DfPrimary,
                            unfocusedBorderColor = DfOutlineVariant,
                            focusedContainerColor = DfSurfaceLowest,
                            unfocusedContainerColor = DfSurfaceLowest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text(L("Rate (₹ per litre)", "விலை (₹ ஒரு லிட்டர்)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DfPrimary,
                            unfocusedBorderColor = DfOutlineVariant,
                            focusedContainerColor = DfSurfaceLowest,
                            unfocusedContainerColor = DfSurfaceLowest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = DfSurfaceLow,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = L("Total Amount", "மொத்த தொகை"),
                                style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                            )
                            Text(
                                text = String.format(Locale.US, "₹ %.2f", amount),
                                style = DfText.TitleMd.copy(
                                    color = DfPrimary,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    SecondaryMintButton(
                        text = L("Preview Summary", "சுருக்கத்தைப் பார்"),
                        onClick = { editMode = false },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = DfText.BodyMd.copy(color = DfError),
                )
            }

            // Success Message Card (shown after Confirm & Save)
            if (savedSuccess && selected != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = DfSuccessContainer,
                    border = BorderStroke(1.dp, DfPrimary),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = DfPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                            Column {
                                Text(
                                    text = L("Milk Entry Saved!", "பால் பதிவு சேமிக்கப்பட்டது!"),
                                    style = DfText.TitleMd.copy(color = DfOnSuccessContainer),
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%.1f L (%s) ",
                                        parsedLitres,
                                        sessionLabel,
                                    ) + L(
                                        "has been added to ${selected.name}'s account for ${DfDate.fullDate(dateKey)}.",
                                        "${DfDate.fullDate(dateKey)} அன்று ${selected.name} கணக்கில் சேர்க்கப்பட்டது.",
                                    ),
                                    style = DfText.BodyMd.copy(color = DfOnSuccessContainer),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedDairyButton(
                                text = L("Add Another", "மற்றொன்றைச் சேர்"),
                                onClick = onAddAnother,
                                modifier = Modifier.weight(1f),
                                minHeight = 44.dp,
                            )
                            PrimaryDairyButton(
                                text = L("Go to Home", "முகப்புக்குச் செல்"),
                                onClick = onGoHome,
                                modifier = Modifier.weight(1f),
                                minHeight = 44.dp,
                            )
                        }
                    }
                }
            } else {
                // Action Buttons
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryDairyButton(
                        text = L("Confirm & Save", "உறுதிசெய்து சேமி"),
                        leadingIcon = Icons.Outlined.Check,
                        enabled = consumers.isNotEmpty(),
                        onClick = {
                            when {
                                selected == null -> {
                                    validationError = selectMemberErr
                                    editMode = true
                                }
                                parsedLitres <= 0 -> {
                                    validationError = litresErr
                                    editMode = true
                                }
                                parsedRate <= 0 -> {
                                    validationError = rateErr
                                    editMode = true
                                }
                                else -> {
                                    validationError = null
                                    showConfirmDialog = true
                                }
                            }
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SecondaryMintButton(
                            text = L("Edit Details", "விவரம் திருத்து"),
                            leadingIcon = Icons.Outlined.Edit,
                            onClick = { editMode = !editMode },
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedDairyButton(
                            text = L("Retake Photo", "மீண்டும் படம் எடு"),
                            leadingIcon = Icons.Outlined.PhotoCamera,
                            onClick = onRetake,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (draft.ocrText.isNotBlank()) {
                DairyCard(contentPadding = 12.dp, containerColor = DfSurfaceLow) {
                    Text(
                        text = L("Text read from receipt", "ரசீதில் இருந்து படித்த உரை"),
                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = draft.ocrText,
                        style = DfText.MonoMd.copy(color = DfOnSurfaceVariant),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }

    if (showConfirmDialog && selected != null) {
        val qtyStr = String.format(Locale.US, "%.1f L", parsedLitres)
        val memberStr = "${selected.name} (${selected.memberCode})"
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = DfSurfaceLowest,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = L("Save Milk Entry?", "பால் பதிவைச் சேமிக்கவா?"),
                    style = DfText.HeadlineMd,
                )
            },
            text = {
                Text(
                    text = buildAnnotatedString {
                        if (LocalLanguage.current == "ta") {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = DfOnSurface)) {
                                append(memberStr)
                            }
                            append(" அவர்களின் $sessionLabel நேரத்திற்கு ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = DfOnSurface)) {
                                append(qtyStr)
                            }
                            append(" பதிவு செய்ய உறுதிப்படுத்தவும்.")
                        } else {
                            append("Confirm recording ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = DfOnSurface)) {
                                append(qtyStr)
                            }
                            append(" for ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = DfOnSurface)) {
                                append(memberStr)
                            }
                            append(" in the $sessionLabel session.")
                        }
                    },
                    style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                )
            },
            dismissButton = {
                Surface(
                    onClick = { showConfirmDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = DfSurfaceLow,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = L("Cancel", "ரத்து"),
                            style = DfText.LabelLg.copy(color = DfOnSurface),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        viewModel.addEntry(
                            consumerId = selected.id,
                            session = session,
                            litres = parsedLitres,
                            rate = parsedRate,
                            dateKey = dateKey,
                            billImagePath = draft.photoPath,
                            onDone = { savedSuccess = true },
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DfPrimary,
                        contentColor = DfOnPrimary,
                    ),
                ) {
                    Text(
                        text = L("Yes, Save", "ஆம், சேமி"),
                        style = DfText.LabelLg.copy(color = DfOnPrimary),
                    )
                }
            },
        )
    }
}

@Composable
private fun VerifyDetailRow(
    label: String,
    value: String,
    mono: Boolean = false,
    highlightTitle: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = value,
            style = when {
                mono -> DfText.MonoMd
                highlightTitle -> DfText.TitleMd
                else -> DfText.LabelLg.copy(fontFeatureSettings = "tnum")
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
