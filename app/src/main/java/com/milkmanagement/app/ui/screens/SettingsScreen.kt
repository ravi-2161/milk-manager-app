package com.milkmanagement.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import kotlinx.coroutines.launch
import com.milkmanagement.app.data.FirebaseSync
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.data.AppDatabase
import com.milkmanagement.app.docs.DocumentGenerator
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.InfoRow
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.SectionTitle
import java.io.File

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val tamil = language == "ta"
    val context = LocalContext.current
    val versionName = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "-"
        } catch (e: Exception) {
            "-"
        }
    }

    val sync = remember { FirebaseSync(AppDatabase.get(context)) }
    val scope = rememberCoroutineScope()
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
        "That file is not a Milk Manager backup.",
        "அது Milk Manager பேக்கப் கோப்பு இல்லை.",
    )

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) pendingRestore = uri
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionTitle(L("Language", "மொழி"))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column {
                LanguageRow(
                    label = "English",
                    selected = !tamil,
                    onClick = { viewModel.setLanguage("en") },
                )
                HorizontalDivider()
                LanguageRow(
                    label = "தமிழ்",
                    selected = tamil,
                    onClick = { viewModel.setLanguage("ta") },
                )
            }
        }

        SectionTitle(L("Data & Backup", "தரவு & பேக்கப்"))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        try {
                            val dbFile = context.getDatabasePath("milk_manager.db")
                            val dir = File(context.filesDir, "backups").apply { mkdirs() }
                            val target = File(
                                dir,
                                "milk-backup-${System.currentTimeMillis()}.db",
                            )
                            dbFile.copyTo(target, overwrite = true)
                            DocumentGenerator.shareFile(
                                context, target, "application/octet-stream"
                            )
                            status = backupCreatedMsg
                        } catch (e: Exception) {
                            status = e.message
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(L("Backup now (share file)", "இப்போது பேக்கப் (கோப்பைப் பகிர்)"))
                }
                OutlinedButton(
                    onClick = { restoreLauncher.launch("*/*") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(L("Restore from file", "கோப்பிலிருந்து மீட்டெடு"))
                }
                Text(
                    L(
                        "Backup saves every member, milk entry, payment and bill photo link. Restore replaces the current data and closes the app.",
                        "பேக்கப் அனைத்து உறுப்பினர், பால் பதிவு, பணம் மற்றும் பில் பட இணைப்புகளைச் சேமிக்கும். மீட்டெடுத்தால் தற்போதைய தரவு மாற்றப்பட்டு செயலி மூடப்படும்.",
                    ),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    L(
                        "Google Drive / Firebase cloud backup is not connected yet.",
                        "Google Drive / Firebase கிளவுட் பேக்கப் இன்னும் இணைக்கப்படவில்லை.",
                    ),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                status?.let {
                    Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        SectionTitle(L("Cloud backup (Firebase)", "கிளவுட் பேக்கப் (Firebase)"))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (signedInEmail == null) {
                    OutlinedTextField(
                        value = cloudEmail,
                        onValueChange = { cloudEmail = it },
                        label = { Text(L("Email", "மின்னஞ்சல்")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = cloudPassword,
                        onValueChange = { cloudPassword = it },
                        label = { Text(L("Password", "கடவுச்சொல்")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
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
                            modifier = Modifier.weight(1f),
                        ) { Text(L("Sign in", "உள்நுழை")) }
                        OutlinedButton(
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
                            modifier = Modifier.weight(1f),
                        ) { Text(L("Create account", "கணக்கு உருவாக்கு")) }
                    }
                } else {
                    Text(
                        signedInEmail ?: "",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    try {
                                        val (c, e, pay) = sync.uploadAll()
                                        cloudStatus = String.format(
                                            java.util.Locale.US, uploadDoneTemplate, c, e, pay
                                        )
                                    } catch (err: Exception) {
                                        cloudStatus = err.message
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(L("Upload", "பதிவேற்று")) }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    try {
                                        val (c, e, pay) = sync.downloadAll()
                                        cloudStatus = String.format(
                                            java.util.Locale.US, downloadDoneTemplate, c, e, pay
                                        )
                                    } catch (err: Exception) {
                                        cloudStatus = err.message
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(L("Download", "பதிவிறக்கு")) }
                    }
                    TextButton(onClick = {
                        sync.signOut()
                        signedInEmail = null
                        cloudStatus = null
                    }) { Text(L("Sign out", "வெளியேறு")) }
                }
                Text(
                    L(
                        "Create the account once, Upload after adding records, Download on a new phone. Internet is required.",
                        "ஒருமுறை கணக்கை உருவாக்கி, பதிவுகளுக்குப் பிறகு பதிவேற்று, புதிய மொபைலில் பதிவிறக்கு. இணையம் தேவை.",
                    ),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                cloudStatus?.let {
                    Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        SectionTitle(L("About", "பற்றி"))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                InfoRow(L("App", "செயலி"), "Milk Manager")
                InfoRow(L("Version", "பதிப்பு"), versionName)
                InfoRow(L("Package", "தொகுப்பு"), "com.milkmanagement.app")
            }
        }
    }

    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text(L("Restore backup?", "பேக்கப்பை மீட்டெடுக்கவா?")) },
            text = {
                Text(
                    L(
                        "All current data will be replaced by the selected backup, and the app will close. Open it again after that.",
                        "தற்போதைய தரவு முழுவதும் தேர்ந்தெடுத்த பேக்கப்பால் மாற்றப்படும், செயலி மூடப்படும். பிறகு மீண்டும் திறக்கவும்.",
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val header = try {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val bytes = ByteArray(16)
                            val read = stream.read(bytes)
                            if (read > 0) bytes.copyOf(read) else null
                        }
                    } catch (e: Exception) {
                        null
                    }
                    if (header == null || String(header, Charsets.ISO_8859_1) != "SQLite format 3\u0000") {
                        status = invalidBackupMsg
                        pendingRestore = null
                        return@TextButton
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
                }) { Text(L("Restore", "மீட்டெடு")) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) {
                    Text(L("Cancel", "ரத்து"))
                }
            },
        )
    }
}

@Composable
private fun LanguageRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), fontSize = 15.sp)
        RadioButton(selected = selected, onClick = onClick)
    }
}
