package com.milkmanagement.app.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DairyDatePickerField
import com.milkmanagement.app.ui.components.DairyHeader
import com.milkmanagement.app.ui.components.L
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
                StatusPill(
                    text = L("Step 1 of 2", "படி 1 / 2"),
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
