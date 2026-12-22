package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.InfoRow
import com.milkmanagement.app.ui.components.L
import com.milkmanagement.app.ui.components.SectionTitle

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val tamil = language == "ta"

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

        SectionTitle(L("About", "பற்றி"))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                InfoRow(L("App", "செயலி"), "Milk Manager")
                InfoRow(L("Version", "பதிப்பு"), "2.0.0")
                InfoRow(L("Package", "தொகுப்பு"), "com.milkmanagement.app")
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                L(
                    "Your data is stored on this phone. Cloud backup and sync will be added in a later update.",
                    "உங்கள் தரவு இந்த மொபைலில் சேமிக்கப்படுகிறது. கிளவுட் பேக்கப் மற்றும் ஒத்திசைவு பின்னர் சேர்க்கப்படும்.",
                ),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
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
