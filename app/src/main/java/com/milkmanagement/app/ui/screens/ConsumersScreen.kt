package com.milkmanagement.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.Consumer
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DairyEmptyState
import com.milkmanagement.app.ui.components.DairyHeader
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.OutlinedDairyButton
import com.milkmanagement.app.ui.components.PrimaryDairyButton
import com.milkmanagement.app.ui.theme.DfError
import com.milkmanagement.app.ui.theme.DfOnPrimary
import com.milkmanagement.app.ui.theme.DfOnSurface
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOutline
import com.milkmanagement.app.ui.theme.DfOutlineVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSecondary
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfSurfaceLowest
import com.milkmanagement.app.ui.theme.DfText
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ConsumersScreen(viewModel: MainViewModel, onOpenProfile: (Long) -> Unit) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var formOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() } ?: ""
                }
                viewModel.importMembers(text)
            }
        }
    }

    val filtered = consumers.filter {
        query.isBlank() ||
            it.name.contains(query, ignoreCase = true) ||
            it.memberCode.contains(query, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface),
    ) {
        DairyHeader(
            title = L("Members", "உறுப்பினர்கள்"),
            subtitle = String.format(Locale.US, "%d ", consumers.size) +
                L("registered dairy members", "பதிவு செய்யப்பட்ட உறுப்பினர்கள்"),
            trailing = {
                Surface(
                    onClick = { formOpen = true },
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = DfPrimary,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = L("Add member", "உறுப்பினரைச் சேர்"),
                            tint = DfOnPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = L("More options", "மேலும் விருப்பங்கள்"),
                            tint = DfOnSurfaceVariant,
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        modifier = Modifier.background(DfSurfaceLowest),
                    ) {
                        DropdownMenuItem(
                            text = { Text(L("Add New Member", "புதிய உறுப்பினரைச் சேர்"), style = DfText.BodyMd) },
                            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, tint = DfPrimary) },
                            onClick = {
                                menuOpen = false
                                formOpen = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(L("Import CSV List", "CSV பட்டியல் இறக்கு"), style = DfText.BodyMd) },
                            leadingIcon = { Icon(Icons.Outlined.UploadFile, contentDescription = null, tint = DfPrimary) },
                            onClick = {
                                menuOpen = false
                                importLauncher.launch("*/*")
                            },
                        )
                    }
                }
            },
            extraContent = {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = L(
                                "Search by member name or ID...",
                                "உறுப்பினர் பெயர் அல்லது எண் தேடு...",
                            ),
                            style = DfText.BodyMd.copy(color = DfOutline),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = DfOnSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DfPrimary,
                        unfocusedBorderColor = DfOutlineVariant,
                        focusedContainerColor = DfSurface,
                        unfocusedContainerColor = DfSurface,
                        focusedTextColor = DfOnSurface,
                        unfocusedTextColor = DfOnSurface,
                    ),
                )
            },
        )

        when {
            consumers.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    DairyEmptyState(
                        icon = Icons.Outlined.GroupAdd,
                        title = L("No members yet", "இன்னும் உறுப்பினர்கள் இல்லை"),
                        subtitle = L(
                            "Add your first dairy member manually or import your existing member list from a CSV file.",
                            "முதல் பால் உறுப்பினரைச் சேர்க்கவும் அல்லது CSV கோப்பிலிருந்து உறுப்பினர் பட்டியலை இறக்கவும்.",
                        ),
                        action = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PrimaryDairyButton(
                                    text = L("Add New Member", "புதிய உறுப்பினரைச் சேர்"),
                                    leadingIcon = Icons.Filled.Add,
                                    onClick = { formOpen = true },
                                    minHeight = 48.dp,
                                )
                                OutlinedDairyButton(
                                    text = L("Import CSV List", "CSV பட்டியல் இறக்கு"),
                                    leadingIcon = Icons.Outlined.UploadFile,
                                    onClick = { importLauncher.launch("*/*") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        },
                    )
                }
            }

            filtered.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    DairyEmptyState(
                        icon = Icons.Outlined.PersonSearch,
                        title = L("No members found", "உறுப்பினர்கள் இல்லை"),
                        subtitle = L(
                            "Try another name or Member ID, or add a new member.",
                            "வேறு பெயர் அல்லது உறுப்பினர் எண்ணைத் தேடவும், அல்லது புதிய உறுப்பினரைச் சேர்க்கவும்.",
                        ),
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filtered, key = { it.id }) { consumer ->
                        DairyCard(
                            onClick = { onOpenProfile(consumer.id) },
                            contentPadding = 16.dp,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(DfSecondary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = DfPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = consumer.name,
                                        style = DfText.TitleMd,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = consumer.memberCode,
                                        style = DfText.MonoMd.copy(color = DfOnSurfaceVariant),
                                        maxLines = 1,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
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

    if (formOpen) {
        ConsumerFormDialog(
            initial = null,
            onDismiss = { formOpen = false },
            onSave = { name, phone, address, bank, account, ifsc, rate ->
                viewModel.addConsumer(name, phone, address, bank, account, ifsc, rate)
                formOpen = false
            },
        )
    }
}

@Composable
fun ConsumerFormDialog(
    initial: Consumer?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Double) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var bank by remember { mutableStateOf(initial?.bankName ?: "") }
    var account by remember { mutableStateOf(initial?.accountNo ?: "") }
    var ifsc by remember { mutableStateOf(initial?.ifsc ?: "") }
    var rate by remember { mutableStateOf(initial?.rate?.toString() ?: "40") }
    var error by remember { mutableStateOf<String?>(null) }
    val nameError = L("Please enter the name.", "பெயரை உள்ளிடவும்.")
    val rateError = L("Please enter a valid rate.", "சரியான விலையை உள்ளிடவும்.")

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = DfPrimary,
        unfocusedBorderColor = DfOutlineVariant,
        focusedContainerColor = DfSurfaceLowest,
        unfocusedContainerColor = DfSurfaceLowest,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DfSurfaceLowest,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                if (initial == null) L("Add New Member", "புதிய உறுப்பினரைச் சேர்")
                else L("Edit Member", "உறுப்பினரைத் திருத்து"),
                style = DfText.HeadlineMd,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(L("Name *", "பெயர் *")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(L("Phone number", "தொலைபேசி எண்")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(L("Address", "முகவரி")) },
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bank,
                    onValueChange = { bank = it },
                    label = { Text(L("Bank name", "வங்கி பெயர்")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = account,
                    onValueChange = { account = it },
                    label = { Text(L("Account number", "கணக்கு எண்")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = ifsc,
                    onValueChange = { ifsc = it },
                    label = { Text("IFSC Code") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = rate,
                    onValueChange = { rate = it },
                    label = { Text(L("Milk rate (₹ per litre)", "பால் விலை (₹ ஒரு லிட்டர்)")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Text(it, style = DfText.LabelSm.copy(color = DfError))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedRate = rate.toDoubleOrNull()
                    if (name.isBlank()) {
                        error = nameError
                    } else if (parsedRate == null || parsedRate <= 0) {
                        error = rateError
                    } else {
                        onSave(
                            name.trim(),
                            phone.trim(),
                            address.trim(),
                            bank.trim(),
                            account.trim(),
                            ifsc.trim().uppercase(),
                            parsedRate,
                        )
                    }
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
            TextButton(onClick = onDismiss) {
                Text(L("Cancel", "ரத்து"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
            }
        },
    )
}
