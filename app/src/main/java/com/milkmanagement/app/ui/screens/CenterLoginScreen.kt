package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.milkmanagement.app.data.CenterManager
import com.milkmanagement.app.ui.components.DairyCard
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.PrimaryDairyButton
import com.milkmanagement.app.ui.components.SectionTitle
import com.milkmanagement.app.ui.theme.DfError
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfText
import kotlinx.coroutines.launch

/** First-run owner setup (no accounts yet) + center login (center name + password). */
@Composable
fun CenterLoginScreen(ownerSetup: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var centerName by remember(ownerSetup) {
        mutableStateOf(if (ownerSetup) "VRPD 119 KALPADAI" else "")
    }
    var ownerName by remember(ownerSetup) {
        mutableStateOf(if (ownerSetup) "N.MUTHUSAMY&8300128067" else "")
    }
    var password by remember(ownerSetup) { mutableStateOf("") }
    var confirm by remember(ownerSetup) { mutableStateOf("") }
    var error by remember(ownerSetup) { mutableStateOf<String?>(null) }
    var busy by remember(ownerSetup) { mutableStateOf(false) }

    val wrongLogin = L("Wrong center name or password.", "மையப் பெயர் அல்லது கடவுச்சொல் தவறு.")
    val shortPass = L("Password must be at least 4 characters.", "கடவுச்சொல் குறைந்தது 4 எழுத்துகள் வேண்டும்.")
    val mismatch = L("Passwords do not match.", "கடவுச்சொல்கள் பொருந்தவில்லை.")
    val enterCenter = L("Enter center name", "மையப் பெயரை உள்ளிடவும்")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            text = L("DairyFlow · Milk Manager", "DairyFlow · பால் மேலாளர்"),
            style = DfText.HeadlineLg,
        )
        Text(
            text = if (ownerSetup) {
                L("Owner setup: create your center login", "உரிமையாளர் அமைப்பு: மைய உள்நுழைவை உருவாக்கவும்")
            } else {
                L("Sign in with your center name and password", "மையப் பெயர் மற்றும் கடவுச்சொல்லில் உள்நுழைக")
            },
            style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
        )

        DairyCard(contentPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle(
                    if (ownerSetup) L("Owner Center", "உரிமையாளர் மையம்")
                    else L("Center Login", "மைய உள்நுழைவு"),
                )
                OutlinedTextField(
                    value = centerName,
                    onValueChange = { centerName = it },
                    label = { Text(L("Center Name", "மையப் பெயர்")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (ownerSetup) {
                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        label = { Text(L("Secretary / Owner Name & Mobile", "செயலாளர் / உரிமையாளர் பெயர் & கைபேசி")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(L("Password", "கடவுச்சொல்")) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (ownerSetup) {
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it },
                        label = { Text(L("Confirm Password", "கடவுச்சொல்லை உறுதிப்படுத்து")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                error?.let { Text(it, style = DfText.LabelSm.copy(color = DfError)) }
                PrimaryDairyButton(
                    text = if (ownerSetup) L("Create Owner Account", "உரிமையாளர் கணக்கை உருவாக்கு")
                    else L("Sign In", "உள்நுழை"),
                    leadingIcon = if (ownerSetup) Icons.Outlined.Storefront else Icons.Outlined.Login,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            busy = true
                            error = null
                            try {
                                if (centerName.isBlank()) {
                                    error = enterCenter
                                    return@launch
                                }
                                if (password.length < 4) {
                                    error = shortPass
                                    return@launch
                                }
                                if (ownerSetup) {
                                    if (password != confirm) {
                                        error = mismatch
                                        return@launch
                                    }
                                    CenterManager.createOwner(context, centerName, password, ownerName)
                                } else {
                                    val signedIn = CenterManager.signIn(context, centerName, password)
                                    if (signedIn == null) error = wrongLogin
                                }
                            } catch (e: Exception) {
                                error = e.message
                            } finally {
                                busy = false
                            }
                        }
                    },
                )
                if (ownerSetup) {
                    Text(
                        text = L(
                            "Only you (the owner) can create other center logins later in Settings › Center Accounts.",
                            "மற்ற மைய உள்நுழைவுகளை உரிமையாளர் மட்டுமே அமைப்புகள் › மைய கணக்குகளில் உருவாக்க முடியும்.",
                        ),
                        style = DfText.LabelSm.copy(color = DfPrimary),
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = L("Each center's data is stored separately.", "ஒவ்வொரு மையத்தின் தரவும் தனித்தனியாகச் சேமிக்கப்படும்."),
            style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
        )
    }
}
