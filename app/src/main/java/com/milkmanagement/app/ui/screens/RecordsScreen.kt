package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.Consumer
import com.milkmanagement.app.data.MilkEntry
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.ConfirmDialog
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DairyEmptyState
import com.milkmanagement.app.ui.components.DairyHeader
import com.milkmanagement.app.ui.components.DfDate
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.memberName
import com.milkmanagement.app.ui.components.PillStyle
import com.milkmanagement.app.ui.components.SectionTitle
import com.milkmanagement.app.ui.components.StatusPill
import com.milkmanagement.app.ui.theme.DfError
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfSurfaceLow
import com.milkmanagement.app.ui.theme.DfSurfaceLowest
import com.milkmanagement.app.ui.theme.DfText
import java.io.File
import java.util.Locale

@Composable
fun RecordsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    var deleteTarget by remember { mutableStateOf<MilkEntry?>(null) }
    var billPreviewPath by remember { mutableStateOf<String?>(null) }
    val byId = consumers.associateBy { it.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface),
    ) {
        DairyHeader(
            title = L("Milk Records", "பால் பதிவுகள்"),
            subtitle = String.format(Locale.US, "%d ", entries.size) +
                L("saved entries", "சேமித்த பதிவுகள்"),
            onBack = onBack,
        )

        if (entries.isEmpty()) {
            Box(Modifier.padding(16.dp)) {
                DairyEmptyState(
                    icon = Icons.Outlined.ListAlt,
                    title = L("No milk records yet", "இன்னும் பால் பதிவுகள் இல்லை"),
                    subtitle = L(
                        "Record morning or evening milk entries to view and manage them here.",
                        "காலை அல்லது மாலை பால் பதிவுகளைச் சேர்த்தால் இங்கே காணலாம்.",
                    ),
                )
            }
        } else {
            val grouped = entries.groupBy { it.dateKey }.toSortedMap(compareByDescending { it })
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                grouped.forEach { (dateKey, dayEntries) ->
                    item(key = "header-$dateKey") {
                        SectionTitle(DfDate.headerDate(dateKey))
                    }
                    items(dayEntries, key = { it.id }) { entry ->
                        EntryRow(
                            entry = entry,
                            consumer = byId[entry.consumerId],
                            onViewReceipt = if (!entry.billImagePath.isNullOrBlank() && File(entry.billImagePath).exists()) {
                                { billPreviewPath = entry.billImagePath }
                            } else null,
                            onDelete = { deleteTarget = entry },
                        )
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        ConfirmDialog(
            title = L("Delete entry?", "பதிவை நீக்கவா?"),
            text = L(
                "This milk entry will be removed permanently.",
                "இந்தப் பால் பதிவு நிரந்தரமாக நீக்கப்படும்.",
            ),
            confirmLabel = L("Delete", "நீக்கு"),
            onConfirm = { viewModel.deleteEntry(target) },
            onDismiss = { deleteTarget = null },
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

@Composable
fun EntryRow(
    entry: MilkEntry,
    consumer: Consumer?,
    onViewReceipt: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    DairyCard(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = consumer?.let { "${memberName(it.name, it.nameTa)} (${it.memberCode})" } ?: "—",
                    style = DfText.TitleMd,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(
                        text = if (entry.session == "M") L("Morning", "காலை") else L("Evening", "மாலை"),
                        style = if (entry.session == "M") PillStyle.Warning else PillStyle.Neutral,
                        icon = if (entry.session == "M") Icons.Outlined.WbSunny else Icons.Outlined.NightsStay,
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f L · ₹%.0f", entry.litres, entry.amount),
                        style = DfText.LabelLg.copy(
                            color = DfPrimary,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }
            if (onViewReceipt != null) {
                IconButton(onClick = onViewReceipt) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = L("View receipt", "ரசீது பார்"),
                        tint = DfPrimary,
                    )
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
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
