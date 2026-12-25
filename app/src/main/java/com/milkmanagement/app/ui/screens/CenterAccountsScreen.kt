package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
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
import com.milkmanagement.app.data.CenterAccount
import com.milkmanagement.app.data.CenterManager
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.DairyHeader
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.OutlinedDairyButton
import com.milkmanagement.app.ui.components.PrimaryDairyButton
import com.milkmanagement.app.ui.theme.DfError
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOutlineVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfText
import kotlinx.coroutines.launch

/** Owner-only screen: create/manage center logins. Each center gets its own isolated database. */
@Composable
fun CenterAccountsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accounts by CenterManager.accounts.collectAsStateWithLifecycle()
    val active by CenterManager.active.collectAsStateWithLifecycle()

    var centerName by remember { mutableStateOf("") }
    var centerPassword by remember { mutableStateOf("") }
    var centerOwner by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var changingFor by remember { mutableStateOf<CenterAccount?>(null) }
    var newPassword by remember { mutableStateOf("") }
    var deletingFor by remember { mutableStateOf<CenterAccount?>(null) }

    val createdMsg = L("Center account created.", "மைய கணக்கு உருவாக்கப்பட்டது.")
    val updatedMsg = L("Password updated.", "கடவுச்சொல் புதுப்பிக்கப்பட்டது.")
    val deletedMsg = L("Center account and its data deleted.", "மைய கணக்கும் அதன் தரவும் நீக்கப்பட்டது.")

    Column(modifier = Modifier.fillMaxSize().background(DfSurface)) {
        DairyHeader(
            title = L("Center Accounts", "மைய கணக்குகள்"),
            subtitle = L("Only the owner can create center logins", "மைய உள்நுழைவுகளை உரிமையாளர் மட்டுமே உருவாக்க முடியும்"),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DairyCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = L("Add a New Center Login", "புதிய மைய உள்நுழைவு"),
                        style = DfText.TitleSm,
                    )
                    OutlinedTextField(
                        value = centerName,
                        onValueChange = { centerName = it },
                        label = { Text(L("Center Name (login)", "மையப் பெயர் (உள்நுழைவு)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = centerOwner,
                        onValueChange = { centerOwner = it },
                        label = { Text(L("Center Owner / Secretary", "மைய உரிமையாளர் / செயலாளர்")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = centerPassword,
                        onValueChange = { centerPassword = it },
                        label = { Text(L("Password", "கடவுச்சொல்")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PrimaryDairyButton(
                        text = L("Create Center Account", "மைய கணக்கை உருவாக்கு"),
                        leadingIcon = Icons.Outlined.GroupAdd,
                        minHeight = 48.dp,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                try {
                                    require(centerName.isNotBlank()) { L("Enter center name", "மையப் பெயரை உள்ளிடவும்") }
                                    require(centerPassword.length >= 4) { L("Password must be at least 4 characters", "கடவுச்சொல் குறைந்தது 4 எழுத்துகள் வேண்டும்") }
                                    CenterManager.createCenter(
                                        context,
                                        centerName.trim(),
                                        centerPassword,
                                        centerOwner.trim(),
                                    )
                                    centerName = ""
                                    centerPassword = ""
                                    centerOwner = ""
                                    status = createdMsg
                                } catch (e: Exception) {
                                    status = e.message
                                }
                            }
                        },
                    )
                }
            }

            status?.let { Text(it, style = DfText.LabelSm.copy(color = DfPrimary)) }

            Text(L("Created Centers", "உருவாக்கப்பட்ட மையங்கள்"), style = DfText.TitleSm)
            for (account in accounts) {
                DairyCard(contentPadding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = account.centerName,
                                style = DfText.LabelLg,
                                modifier = Modifier.weight(1f),
                            )
                            if (account.isOwner) {
                                Text(
                                    text = L("OWNER", "உரிமையாளர்"),
                                    style = DfText.LabelSm.copy(color = DfPrimary),
                                )
                            }
                        }
                        if (account.ownerName.isNotBlank()) {
                            Text(
                                text = account.ownerName,
                                style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                            )
                        }
                        Text(
                            text = if (account.active) L("Active", "செயலில்") else L("Disabled", "முடக்கப்பட்டது"),
                            style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                        )
                        HorizontalDivider(color = DfOutlineVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedDairyButton(
                                text = L("Set Password", "கடவுச்சொல் மாற்று"),
                                leadingIcon = Icons.Outlined.Lock,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    changingFor = account
                                    newPassword = ""
                                },
                            )
                            if (!account.isOwner) {
                                OutlinedDairyButton(
                                    text = if (account.active) L("Disable", "முடக்கு") else L("Enable", "இயக்கு"),
                                    leadingIcon = Icons.Outlined.Person,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        scope.launch { CenterManager.setActive(context, account, !account.active) }
                                    },
                                )
                                OutlinedDairyButton(
                                    text = L("Delete", "நீக்கு"),
                                    leadingIcon = Icons.Outlined.Delete,
                                    onClick = { deletingFor = account },
                                )
                            }
                        }
                        if (active?.id == account.id) {
                            Text(
                                text = L("Currently signed in", "இப்போது உள்நுழைந்துள்ளது"),
                                style = DfText.LabelSm.copy(color = DfPrimary),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    changingFor?.let { target ->
        AlertDialog(
            onDismissRequest = { changingFor = null },
            containerColor = DfSurface,
            title = { Text(L("New password for ${target.centerName}", "${target.centerName} கடவுச்சொல் மாற்று")) },
            text = {
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text(L("New Password", "புதிய கடவுச்சொல்")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            require(newPassword.length >= 4) { L("Password must be at least 4 characters", "கடவுச்சொல் குறைந்தது 4 எழுத்துகள் வேண்டும்") }
                            CenterManager.changePassword(context, target, newPassword)
                            status = updatedMsg
                            changingFor = null
                        } catch (e: Exception) {
                            status = e.message
                        }
                    }
                }) { Text(L("Save", "சேமி")) }
            },
            dismissButton = {
                TextButton(onClick = { changingFor = null }) { Text(L("Cancel", "ரத்து")) }
            },
        )
    }

    deletingFor?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingFor = null },
            containerColor = DfSurface,
            title = { Text(L("Delete ${target.centerName}?", "${target.centerName} நீக்கவா?")) },
            text = {
                Text(
                    L(
                        "This permanently deletes this center's login and ALL of its members, entries, payments and documents. This cannot be undone.",
                        "இந்த மைய உள்நுழைவு மற்றும் அதன் அனைத்து உறுப்பினர்கள், பதிவுகள், பணம், ஆவணங்கள் நிரந்தரமாக நீக்கப்படும். மீட்க முடியாது.",
                    ),
                    style = DfText.BodyMd,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        CenterManager.deleteCenter(context, target)
                        status = deletedMsg
                        deletingFor = null
                    }
                }) { Text(L("Delete", "நீக்கு"), color = DfError) }
            },
            dismissButton = {
                TextButton(onClick = { deletingFor = null }) { Text(L("Cancel", "ரத்து")) }
            },
        )
    }
}
