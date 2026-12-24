package com.milkmanagement.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.milkmanagement.app.ui.theme.DfOnPrimary
import com.milkmanagement.app.ui.theme.DfOnSurface
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOutlineVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSecondary
import com.milkmanagement.app.ui.theme.DfSurface
import com.milkmanagement.app.ui.theme.DfSurfaceLowest
import com.milkmanagement.app.ui.theme.DfText

@Composable
fun LanguageScreen(onPick: (String) -> Unit) {
    var selected by remember { mutableStateOf("ta") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DfSurface)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(DfPrimary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.WaterDrop,
                contentDescription = null,
                tint = DfOnPrimary,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "DairyFlow",
            style = DfText.TitleMd.copy(color = DfPrimary),
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Select Language",
            style = DfText.HeadlineLg.copy(fontSize = 26.sp, lineHeight = 32.sp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "மொழியைத் தேர்ந்தெடுக்கவும்",
            style = DfText.BodyLg.copy(color = DfOnSurfaceVariant),
        )
        Spacer(Modifier.height(28.dp))

        LanguageOptionCard(
            title = "தமிழ்",
            subtitle = "Tamil",
            selected = selected == "ta",
            onClick = { selected = "ta" },
        )
        Spacer(Modifier.height(12.dp))
        LanguageOptionCard(
            title = "English",
            subtitle = "ஆங்கிலம்",
            selected = selected == "en",
            onClick = { selected = "en" },
        )

        Spacer(Modifier.height(32.dp))
        Button(
            onClick = { onPick(selected) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = DfPrimary,
                contentColor = DfOnPrimary,
            ),
        ) {
            Text(
                text = "Continue  ·  தொடரவும்",
                style = DfText.LabelLg.copy(color = DfOnPrimary, fontSize = 16.sp),
            )
        }
    }
}

@Composable
private fun LanguageOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) DfSecondary else DfSurfaceLowest,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) DfPrimary else DfOutlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = DfText.HeadlineMd.copy(
                        color = if (selected) DfPrimary else DfOnSurface,
                    ),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = DfText.LabelSm.copy(color = DfOnSurfaceVariant),
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = DfPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
