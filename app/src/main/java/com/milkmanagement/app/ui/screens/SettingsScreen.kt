package com.milkmanagement.app.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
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
import androidx.compose.runtime.LaunchedEffect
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
import com.milkmanagement.app.data.nextMemberCode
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
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val tamil = language == "ta"
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var subPage by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = subPage != null) { subPage = null }

    var ownerInput by remember(savedOwner) { mutableStateOf(savedOwner) }
    var centerInput by remember(savedCenter) { mutableStateOf(savedCenter) }
    var centerSavedMsg by remember { mutableStateOf<String?>(null) }

    val versionName = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "-"
        } catch (_: Exception) {
            "-"
        }
    }

    val sync = remember(viewModel.centerId) {
        FirebaseSync(AppDatabase.get(context, viewModel.centerId), viewModel.centerId)
    }
    var cloudEmail by remember { mutableStateOf("") }
    var cloudPassword by remember { mutableStateOf("") }
    var signedInEmail by remember { mutableStateOf(sync.email) }
    LaunchedEffect(Unit) { signedInEmail = sync.email }
    var cloudStatus by remember { mutableStateOf<String?>(null) }

    val signedInMsg = L("Signed in.", "உள்நுழைந்தது.")
    val accountCreatedMsg = L("Account created.", "கணக்கு உருவாக்கப்பட்டது.")
    val uploadDoneTemplate = L(
        "Uploaded %d members, %d entries, %d payments, %d formats, %d documents.",
        "%d உறுப்பினர், %d பதிவு, %d பணம், %d வடிவம், %d ஆவணம் பதிவேற்றப்பட்டது.",
    )
    val retrieveDoneTemplate = L(
        "Retrieved %d members, %d entries, %d payments, %d formats, %d documents from the cloud.",
        "கிளவுடிலிருந்து %d உறுப்பினர், %d பதிவு, %d பணம், %d வடிவம், %d ஆவணம் மீட்டெடுக்கப்பட்டது.",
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

    @Composable
    fun SettingsSubPage(
        title: String,
        subtitle: String? = null,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        Column(modifier = Modifier.fillMaxSize().background(DfSurface)) {
            DairyHeader(
                title = title,
                subtitle = subtitle,
                onBack = { subPage = null },
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface),
    ) {
        if (subPage == null) {
            DairyHeader(
                title = L("Settings", "அமைப்புகள்"),
                subtitle = L("Open any option below", "கீழே உள்ள விருப்பத்தைத் திறக்கவும்"),
                onBack = onBack,
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SectionTitle(L("Members", "உறுப்பினர்கள்"))
                DairyCard(contentPadding = 6.dp) {
                    SettingsNavRow(
                        icon = Icons.Outlined.GroupAdd,
                        title = L("Add New Member", "புதிய உறுப்பினரைச் சேர்"),
                        subtitle = L("Create a member profile", "உறுப்பினர் விவரத்தை உருவாக்கு"),
                        onClick = { subPage = "add_member" },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        color = DfOutlineVariant,
                    )
                    SettingsNavRow(
                        icon = Icons.Outlined.UploadFile,
                        title = L("Import Members (CSV)", "உறுப்பினர்களை இறக்கு (CSV)"),
                        subtitle = L("Add members from Excel CSV", "Excel CSV கோப்பிலிருந்து சேர்"),
                        onClick = { subPage = "import_members" },
                    )
                }

                SectionTitle(L("Dairy Center", "பால் சேகரிப்பு மையம்"))
                DairyCard(contentPadding = 6.dp) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Storefront,
                        title = L("Dairy Center Details", "மைய விவரங்கள்"),
                        subtitle = L("Owner & collection center name", "உரிமையாளர் & மையப் பெயர்"),
                        onClick = { subPage = "dairy_center" },
                    )
                }

                if (viewModel.isOwner) {
                    SectionTitle(L("Center Accounts (Owner)", "மைய கணக்குகள் (உரிமையாளர்)"))
                    DairyCard(contentPadding = 6.dp) {
                        SettingsNavRow(
                            icon = Icons.Outlined.GroupAdd,
                            title = L("Center Accounts", "மைய கணக்குகள்"),
                            subtitle = L("Create and manage center logins", "மைய உள்நுழைவுகளை உருவாக்கு & நிர்வகி"),
                            onClick = { subPage = "center_accounts" },
                        )
                    }
                }

                SectionTitle(L("Language", "மொழி"))
                DairyCard(contentPadding = 6.dp) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Language,
                        title = L("Language", "மொழி"),
                        subtitle = if (tamil) "தமிழ் / English" else "English / தமிழ்",
                        onClick = { subPage = "language" },
                    )
                }

                SectionTitle(L("Records & Payments", "பதிவுகள் & பணம்"))
                DairyCard(contentPadding = 6.dp) {
                    SettingsNavRow(
                        icon = Icons.Outlined.ListAlt,
                        title = L("Milk Records", "பால் பதிவுகள்"),
                        subtitle = L("View & delete saved entries", "சேமித்த பதிவுகளைப் பார் & நீக்கு"),
                        onClick = { subPage = "records" },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        color = DfOutlineVariant,
                    )
                    SettingsNavRow(
                        icon = Icons.Outlined.Payments,
                        title = L("Payments", "பணம் செலுத்துதல்"),
                        subtitle = L("Member balances & payouts", "உறுப்பினர் நிலுவை & பணம்"),
                        onClick = { subPage = "payments" },
                    )
                }

                SectionTitle(L("Local Data & Backup", "உள்ளூர் தரவு & பேக்கப்"))
                DairyCard(contentPadding = 6.dp) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Save,
                        title = L("Local Data & Backup", "உள்ளூர் தரவு & பேக்கப்"),
                        subtitle = L("Backup file & restore", "பேக்கப் கோப்பு & மீட்டெடு"),
                        onClick = { subPage = "local_backup" },
                    )
                }

                SectionTitle(L("Cloud backup (Firebase)", "கிளவுட் பேக்கப் (Firebase)"))
                DairyCard(contentPadding = 6.dp) {
                    SettingsNavRow(
                        icon = Icons.Outlined.CloudUpload,
                        title = L("Cloud Backup", "கிளவுட் பேக்கப்"),
                        subtitle = signedInEmail ?: L("Sign in, upload & retrieve cloud data", "உள்நுழைந்து கிளவுட் தரவைப் பெறு"),
                        onClick = { subPage = "cloud_backup" },
                    )
                }

                SectionTitle(L("About", "பற்றி"))
                DairyCard(contentPadding = 6.dp) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Info,
                        title = L("About", "பற்றி"),
                        subtitle = L("App name & version", "செயலி பெயர் & பதிப்பு"),
                        onClick = { subPage = "about" },
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        } else {
            when (subPage) {
                "center_accounts" -> CenterAccountsPage(onBack = { subPage = null })
                "add_member" -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        DairyHeader(
                            title = L("Add New Member", "புதிய உறுப்பினரைச் சேர்"),
                            subtitle = L("Existing member numbers are kept", "ஏற்கனவே உள்ள உறுப்பினர் எண்கள் பாதுகாக்கப்படும்"),
                            onBack = { subPage = null },
                        )
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            ConsumerFormDialog(
                                initial = null,
                                asPage = true,
                                onDismiss = { subPage = null },
                                nextMemberCode = nextMemberCode(consumers),
                                onSave = { memberCode, name, nameTa, phone, address, bank, branch, accountHolder, account, ifsc, rate ->
                                    viewModel.addConsumer(
                                        name, phone, address, bank, branch,
                                        accountHolder, account, ifsc, rate,
                                        memberCode = memberCode,
                                        nameTa = nameTa,
                                    )
                                    subPage = null
                                },
                            )
                        }
                    }
                }
                "import_members" -> SettingsSubPage(
                    title = L("Import Members (CSV)", "உறுப்பினர்களை இறக்கு (CSV)"),
                    subtitle = L("Member numbers from the file are preserved", "கோப்பில் உள்ள உறுப்பினர் எண்கள் அப்படியே பாதுகாக்கப்படும்"),
                ) {
                    DairyCard(contentPadding = 16.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = L(
                                    "Choose an Excel CSV file with member number, name, phone, bank and account details. Existing member numbers are kept as-is.",
                                    "உறுப்பினர் எண், பெயர், தொலைபேசி, வங்கி மற்றும் கணக்கு விவரங்களுடன் Excel CSV கோப்பைத் தேர்ந்தெடுக்கவும். ஏற்கனவே உள்ள உறுப்பினர் எண்கள் அப்படியே இருக்கும்.",
                                ),
                                style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                            )
                            OutlinedDairyButton(
                                text = L("Choose CSV File", "CSV கோப்பைத் தேர்ந்தெடு"),
                                leadingIcon = Icons.Outlined.UploadFile,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { csvLauncher.launch("*/*") },
                            )
                        }
                    }
                }
                "dairy_center" -> SettingsSubPage(
                    title = L("Dairy Center Details", "மைய விவரங்கள்"),
                    subtitle = L("Displayed on Dashboard header", "முகப்பு தலையில் காட்டப்படும்"),
                ) {
                    DairyCard(contentPadding = 16.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                Text(it, style = DfText.LabelSm.copy(color = DfPrimary))
                            }
                        }
                    }
                }
                "language" -> SettingsSubPage(
                    title = L("Language", "மொழி"),
                ) {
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
                }
                "records" -> RecordsScreen(viewModel, onBack = { subPage = null })
                "payments" -> PaymentsScreen(viewModel, onBack = { subPage = null })
                "local_backup" -> SettingsSubPage(
                    title = L("Local Data & Backup", "உள்ளூர் தரவு & பேக்கப்"),
                ) {
                    DairyCard(contentPadding = 16.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedDairyButton(
                                text = L("Backup now (share file)", "இப்போது பேக்கப் (கோப்பைப் பகிர்)"),
                                leadingIcon = Icons.Outlined.Save,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        try {
                                            val target = withContext(Dispatchers.IO) {
                                                AppDatabase.checkpoint(viewModel.centerId)
                                                val dbFile = context.getDatabasePath(viewModel.databaseName)
                                                val dir = File(context.filesDir, "backups").apply { mkdirs() }
                                                val out = File(dir, "milk-backup-${System.currentTimeMillis()}.db")
                                                dbFile.copyTo(out, overwrite = true)
                                                out
                                            }
                                            DocumentGenerator.shareFile(
                                                context, target, "application/octet-stream"
                                            )
                                            status = backupCreatedMsg
                                        } catch (e: Exception) {
                                            status = e.message
                                        }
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
                }
                "cloud_backup" -> SettingsSubPage(
                    title = L("Cloud Backup", "கிளவுட் பேக்கப்"),
                    subtitle = L("Firebase backup & retrieval", "Firebase பேக்கப் & மீட்டெடுப்பு"),
                ) {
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
                                PrimaryDairyButton(
                                    text = L("Upload", "பதிவேற்று"),
                                    minHeight = 48.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        scope.launch {
                                            try {
                                                val result = sync.uploadAll()
                                                cloudStatus = String.format(
                                                    Locale.US, uploadDoneTemplate,
                                                    result.consumers, result.entries, result.payments,
                                                    result.customFormats, result.documents,
                                                )
                                            } catch (err: Exception) {
                                                cloudStatus = err.message
                                            }
                                        }
                                    },
                                )
                                OutlinedDairyButton(
                                    text = L("Retrieve the data from the cloud", "கிளவுடிலிருந்து தரவை மீட்டெடு"),
                                    leadingIcon = Icons.Outlined.Restore,
                                    minHeight = 48.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        scope.launch {
                                            try {
                                                val result = sync.downloadAll()
                                                cloudStatus = String.format(
                                                    Locale.US, retrieveDoneTemplate,
                                                    result.consumers, result.entries, result.payments,
                                                    result.customFormats, result.documents,
                                                )
                                            } catch (err: Exception) {
                                                cloudStatus = err.message
                                            }
                                        }
                                    },
                                )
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
                                    "Create an account once, Upload after adding records, Retrieve the data from the cloud on a new phone. Internet is required.",
                                    "ஒருமுறை கணக்கை உருவாக்கி, பதிவுகளுக்குப் பிறகு பதிவேற்று, புதிய மொபைலில் கிளவுடிலிருந்து தரவை மீட்டெடு. இணையம் தேவை.",
                                ),
                                style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                            )
                            cloudStatus?.let {
                                Text(it, style = DfText.LabelSm.copy(color = DfPrimary))
                            }
                        }
                    }
                }
                "about" -> SettingsSubPage(
                    title = L("About", "பற்றி"),
                ) {
                    DairyCard(contentPadding = 16.dp) {
                        InfoRow(L("App", "செயலி"), "DairyFlow")
                        HorizontalDivider(color = DfOutlineVariant)
                        InfoRow(L("Version", "பதிப்பு"), versionName)
                    }
                }
            }
        }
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
                        scope.launch(Dispatchers.IO) {
                            try {
                                val dbFile = context.getDatabasePath(viewModel.databaseName)
                                val temp = File(dbFile.parentFile, "milk_manager.restore.tmp")
                                context.contentResolver.openInputStream(uri)?.use { input ->
                                    temp.outputStream().use { output -> input.copyTo(output) }
                                } ?: error("Could not read backup file")
                                AppDatabase.closeDatabase(viewModel.centerId)
                                if (!temp.renameTo(dbFile)) {
                                    temp.copyTo(dbFile, overwrite = true)
                                    temp.delete()
                                }
                                File(dbFile.path + "-wal").delete()
                                File(dbFile.path + "-shm").delete()
                                withContext(Dispatchers.Main) {
                                    (context as? android.app.Activity)?.finishAffinity()
                                    kotlin.system.exitProcess(0)
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) { status = e.message }
                            }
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
