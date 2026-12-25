package com.milkmanagement.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.AppDatabase
import com.milkmanagement.app.data.FirebaseSync
import com.milkmanagement.app.docs.DocumentGenerator
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DairyHeader
import com.milkmanagement.app.ui.components.IconSquare
import com.milkmanagement.app.ui.components.InfoRow
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.OutlinedDairyButton
import com.milkmanagement.app.ui.components.PrimaryDairyButton
import com.milkmanagement.app.ui.components.SectionTitle
import com.milkmanagement.app.ui.theme.DfError
import com.milkmanagement.app.ui.theme.DfOnPrimary
import com.milkmanagement.app.ui.theme.DfOnSurface
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOutlineVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfSurfaceLowest
import com.milkmanagement.app.ui.theme.DfText
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
    onOpen: (String) -> Unit = {},
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val savedOwner by viewModel.ownerName.collectAsStateWithLifecycle()
    val savedCenter by viewModel.centerName.collectAsStateWithLifecycle()
    val tamil = language == "ta"
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var ownerInput by remember(savedOwner) { mutableStateOf(savedOwner) }
    var centerInput by remember(savedCenter) { mutableStateOf(savedCenter) }
    var centerSavedMsg by remember { mutableStateOf<String?>(null) }
    var memberFormOpen by remember { mutableStateOf(false) }

    val versionName = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "-"
        } catch (_: Exception) {
            "-"
        }
    }

    val sync = remember { FirebaseSync(AppDatabase.get(context)) }
    var cloudEmail by remember { mutableStateOf("") }
    var cloudPassword by remember { mutableStateOf("") }
    var signedInEmail by remember { mutableStateOf(sync.email) }
    var cloudStatus by remember { mutableStateOf<String?>(null) }

    val signedInMsg = L("Signed in.", "உள்நுழைந்தது.")
    val accountCreatedMsg = L("Account created.", "கணக்கு உருவாக்கப்பட்டது.")
    val uploadDoneTemplate = L(
        "Uploaded %d members, %d entries, %d payments.",
        "%d உறுப்பினர், %d பதிவு, %d பணம் பதிவேற்றப்பட்டது.",
    )
    val downloadDoneTemplate = L(
        "Downloaded %d members, %d entries, %d payments.",
        "%d உறுப்பினர், %d பதிவு, %d பணம் பதிவிறக்கப்பட்டது.",
    )

    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    val backupCreatedMsg = L(
        "Backup file created. Choose where to send it.",
        "பேக்கப் கோப்பு உருவாக்கப்பட்டது. எங்கு அனுப்புவது என்று தேர்ந்தெடுக்கவும்.",
    )
    val invalidBackupMsg = L(
        "That file is not a DairyFlow backup.",
        "அது சரியான பேக்கப் கோப்பு இல்லை.",
    )
    val savedNotice = L("Dairy details updated.", "மைய விவரங்கள் சேமிக்கப்பட்டன.")

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) pendingRestore = uri
    }

    val csvLauncher = rememberLauncherForActivityResult(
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

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = DfPrimary,
        unfocusedBorderColor = DfOutlineVariant,
        focusedContainerColor = DfSurfaceLowest,
        unfocusedContainerColor = DfSurfaceLowest,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface),
    ) {
        DairyHeader(
            title = L("Settings", "அமைப்புகள்"),
            subtitle = L("Dairy center & preferences", "மையம் & விருப்பங்கள்"),
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Members: add & import live only in Settings
            SectionTitle(L("Members", "உறுப்பினர்கள்"))
            DairyCard(contentPadding = 6.dp) {
                SettingsNavRow(
                    icon = Icons.Outlined.GroupAdd,
                    title = L("Add New Member", "புதிய உறுப்பினரைச் சேர்"),
                    subtitle = L("Create a member profile", "உறுப்பினர் விவரத்தை உருவாக்கு"),
                    onClick = { memberFormOpen = true },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = DfOutlineVariant,
                )
                SettingsNavRow(
                    icon = Icons.Outlined.UploadFile,
                    title = L("Import Members (CSV)", "உறுப்பினர்களை இறக்கு (CSV)"),
                    subtitle = L("Add members from Excel CSV", "Excel CSV கோப்பிலிருந்து சேர்"),
                    onClick = { csvLauncher.launch("*/*") },
                )
            }

            // Dairy Profile / Center Name
            SectionTitle(L("Dairy Center", "பால் சேகரிப்பு மையம்"))
            DairyCard(contentPadding = 16.dp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IconSquare(icon = Icons.Outlined.Storefront, size = 36.dp, iconSize = 20.dp)
                    Text(
                        text = L("Displayed on Dashboard header", "முகப்பு தலையில் காட்டப்படும்"),
                        style = DfText.LabelSm,
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = ownerInput,
                    onValueChange = { ownerInput = it },
                    label = { Text(L("Owner Name", "உரிமையாளர் பெயர்")) },
                    placeholder = { Text(L("Enter owner name", "உரிமையாளர் பெயர் உள்ளிடவும்")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = centerInput,
                    onValueChange = { centerInput = it },
                    label = { Text(L("Collection Center Name", "சேகரிப்பு மையம் பெயர்")) },
                    placeholder = { Text(L("My Collection Center", "என் பால் சேகரிப்பு மையம்")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                PrimaryDairyButton(
                    text = L("Save Center Details", "விவரங்களைச் சேமி"),
                    leadingIcon = Icons.Outlined.Save,
                    minHeight = 48.dp,
                    onClick = {
                        viewModel.setOwnerName(ownerInput)
                        viewModel.setCenterName(centerInput)
                        centerSavedMsg = savedNotice
                    },
                )
                centerSavedMsg?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = DfText.LabelSm.copy(color = DfPrimary))
                }
            }

            // Language
            SectionTitle(L("Language", "மொழி"))
            DairyCard(contentPadding = 4.dp) {
                LanguageSettingRow(
                    label = "English",
                    selected = !tamil,
                    onClick = { viewModel.setLanguage("en") },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = DfOutlineVariant,
                )
                LanguageSettingRow(
                    label = "தமிழ்",
                    selected = tamil,
                    onClick = { viewModel.setLanguage("ta") },
                )
            }

            // Management Shortcuts (keeps Payments, Milk Records, CSV import easily reachable)
            SectionTitle(L("Records & Payments", "பதிவுகள் & பணம்"))
            DairyCard(contentPadding = 6.dp) {
                SettingsNavRow(
                    icon = Icons.Outlined.ListAlt,
                    title = L("Milk Records", "பால் பதிவுகள்"),
                    subtitle = L("View & delete saved entries", "சேமித்த பதிவுகளைப் பார் & நீக்கு"),
                    onClick = { onOpen("records") },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = DfOutlineVariant,
                )
                SettingsNavRow(
                    icon = Icons.Outlined.Payments,
                    title = L("Payments", "பணம் செலுத்துதல்"),
                    subtitle = L("Member balances & payouts", "உறுப்பினர் நிலுவை & பணம்"),
                    onClick = { onOpen("payments") },
                )
            }

            // Local Data & Backup
            SectionTitle(L("Local Data & Backup", "உள்ளூர் தரவு & பேக்கப்"))
            DairyCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedDairyButton(
                        text = L("Backup now (share file)", "இப்போது பேக்கப் (கோப்பைப் பகிர்)"),
                        leadingIcon = Icons.Outlined.Save,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            try {
                                val dbFile = context.getDatabasePath("milk_manager.db")
                                val dir = File(context.filesDir, "backups").apply { mkdirs() }
                                val target = File(dir, "milk-backup-${System.currentTimeMillis()}.db")
                                dbFile.copyTo(target, overwrite = true)
                                DocumentGenerator.shareFile(
                                    context, target, "application/octet-stream"
                                )
                                status = backupCreatedMsg
                            } catch (e: Exception) {
                                status = e.message
                            }
                        },
                    )
                    OutlinedDairyButton(
                        text = L("Restore from file", "கோப்பிலிருந்து மீட்டெடு"),
                        leadingIcon = Icons.Outlined.Restore,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { restoreLauncher.launch("*/*") },
                    )
                    Text(
                        text = L(
                            "Backup saves every member, milk entry, payment and bill photo link. Restore replaces current data and closes the app.",
                            "பேக்கப் அனைத்து உறுப்பினர், பால் பதிவு, பணம் மற்றும் பில் பட இணைப்புகளைச் சேமிக்கும். மீட்டெடுத்தால் தற்போதைய தரவு மாற்றப்பட்டு செயலி மூடப்படும்.",
                        ),
                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    )
                    status?.let {
                        Text(it, style = DfText.LabelSm.copy(color = DfPrimary))
                    }
                }
            }

            // Cloud Backup (Firebase)
            SectionTitle(L("Cloud backup (Firebase)", "கிளவுட் பேக்கப் (Firebase)"))
            DairyCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        IconSquare(icon = Icons.Outlined.CloudUpload, size = 36.dp, iconSize = 20.dp)
                        Text(
                            text = if (signedInEmail != null) {
                                signedInEmail!!
                            } else {
                                L("Sign in to back up to cloud", "கிளவுட் பேக்கப்பிற்கு உள்நுழையவும்")
                            },
                            style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                        )
                    }

                    if (signedInEmail == null) {
                        OutlinedTextField(
                            value = cloudEmail,
                            onValueChange = { cloudEmail = it },
                            label = { Text(L("Email", "மின்னஞ்சல்")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = cloudPassword,
                            onValueChange = { cloudPassword = it },
                            label = { Text(L("Password", "கடவுச்சொல்")) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PrimaryDairyButton(
                                text = L("Sign in", "உள்நுழை"),
                                minHeight = 48.dp,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    scope.launch {
                                        try {
                                            sync.signIn(cloudEmail.trim(), cloudPassword)
                                            signedInEmail = sync.email
                                            cloudStatus = signedInMsg
                                        } catch (e: Exception) {
                                            cloudStatus = e.message
                                        }
                                    }
                                },
                            )
                            OutlinedDairyButton(
                                text = L("Create account", "கணக்கு உருவாக்கு"),
                                minHeight = 48.dp,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    scope.launch {
                                        try {
                                            sync.signUp(cloudEmail.trim(), cloudPassword)
                                            signedInEmail = sync.email
                                            cloudStatus = accountCreatedMsg
                                        } catch (e: Exception) {
                                            cloudStatus = e.message
                                        }
                                    }
                                },
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PrimaryDairyButton(
                                text = L("Upload", "பதிவேற்று"),
                                minHeight = 48.dp,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    scope.launch {
                                        try {
                                            val (c, e, pay) = sync.uploadAll()
                                            cloudStatus = String.format(
                                                Locale.US, uploadDoneTemplate, c, e, pay
                                            )
                                        } catch (err: Exception) {
                                            cloudStatus = err.message
                                        }
                                    }
                                },
                            )
                            OutlinedDairyButton(
                                text = L("Download", "பதிவிறக்கு"),
                                minHeight = 48.dp,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    scope.launch {
                                        try {
                                            val (c, e, pay) = sync.downloadAll()
                                            cloudStatus = String.format(
                                                Locale.US, downloadDoneTemplate, c, e, pay
                                            )
                                        } catch (err: Exception) {
                                            cloudStatus = err.message
                                        }
                                    }
                                },
                            )
                        }
                        TextButton(onClick = {
                            sync.signOut()
                            signedInEmail = null
                            cloudStatus = null
                        }) {
                            Text(
                                L("Sign out", "வெளியேறு"),
                                style = DfText.LabelLg.copy(color = DfError),
                            )
                        }
                    }

                    Text(
                        text = L(
                            "Create an account once, Upload after adding records, Download on a new phone. Internet is required.",
                            "ஒருமுறை கணக்கை உருவாக்கி, பதிவுகளுக்குப் பிறகு பதிவேற்று, புதிய மொபைலில் பதிவிறக்கு. இணையம் தேவை.",
                        ),
                        style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                    )
                    cloudStatus?.let {
                        Text(it, style = DfText.LabelSm.copy(color = DfPrimary))
                    }
                }
            }

            // About
            SectionTitle(L("About", "பற்றி"))
            DairyCard(contentPadding = 16.dp) {
                InfoRow(L("App", "செயலி"), "DairyFlow")
                HorizontalDivider(color = DfOutlineVariant)
                InfoRow(L("Version", "பதிப்பு"), versionName)
                HorizontalDivider(color = DfOutlineVariant)
                InfoRow(L("Package", "தொகுப்பு"), "com.milkmanagement.app", monoValue = true)
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    if (memberFormOpen) {
        ConsumerFormDialog(
            initial = null,
            onDismiss = { memberFormOpen = false },
            onSave = { name, phone, address, bank, branch, accountHolder, account, ifsc, rate ->
                viewModel.addConsumer(name, phone, address, bank, branch, accountHolder, account, ifsc, rate)
                memberFormOpen = false
            },
        )
    }

    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            containerColor = DfSurfaceLowest,
            shape = RoundedCornerShape(16.dp),
            title = { Text(L("Restore backup?", "பேக்கப்பை மீட்டெடுக்கவா?"), style = DfText.HeadlineMd) },
            text = {
                Text(
                    L(
                        "All current data will be replaced by the selected backup, and the app will close. Open it again after that.",
                        "தற்போதைய தரவு முழுவதும் தேர்ந்தெடுத்த பேக்கப்பால் மாற்றப்படும், செயலி மூடப்படும். பிறகு மீண்டும் திறக்கவும்.",
                    ),
                    style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val header = try {
                            context.contentResolver.openInputStream(uri)?.use { stream ->
                                val bytes = ByteArray(16)
                                val read = stream.read(bytes)
                                if (read > 0) bytes.copyOf(read) else null
                            }
                        } catch (_: Exception) {
                            null
                        }
                        if (header == null || String(header, Charsets.ISO_8859_1) != "SQLite format 3\u0000") {
                            status = invalidBackupMsg
                            pendingRestore = null
                            return@Button
                        }
                        try {
                            val dbFile = context.getDatabasePath("milk_manager.db")
                            AppDatabase.closeDatabase()
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                dbFile.parentFile?.mkdirs()
                                dbFile.outputStream().use { output -> input.copyTo(output) }
                            }
                            File(dbFile.path + "-wal").delete()
                            File(dbFile.path + "-shm").delete()
                            (context as? android.app.Activity)?.finishAffinity()
                            kotlin.system.exitProcess(0)
                        } catch (e: Exception) {
                            status = e.message
                        }
                        pendingRestore = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DfPrimary),
                ) {
                    Text(L("Restore", "மீட்டெடு"), style = DfText.LabelLg.copy(color = DfOnPrimary))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) {
                    Text(L("Cancel", "ரத்து"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
                }
            },
        )
    }
}

@Composable
private fun LanguageSettingRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), style = DfText.TitleMd)
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = DfPrimary,
                unselectedColor = DfOnSurfaceVariant,
            ),
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconSquare(icon = icon, size = 38.dp, iconSize = 20.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = DfText.TitleMd)
            Text(subtitle, style = DfText.LabelSm)
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = DfOnSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
