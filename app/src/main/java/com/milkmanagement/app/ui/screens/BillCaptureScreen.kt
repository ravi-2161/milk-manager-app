package com.milkmanagement.app.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.ui.MainViewModel
import com.milkmanagement.app.ui.components.EmptyState
import com.milkmanagement.app.ui.components.L
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private data class ParsedBill(
    val memberCode: String? = null,
    val dateKey: Long? = null,
    val session: String? = null,
    val litres: Double? = null,
    val rate: Double? = null,
    val amount: Double? = null,
)

private fun parseBill(text: String): ParsedBill {
    var memberCode: String? = null
    var dateKey: Long? = null
    var session: String? = null
    var litres: Double? = null
    var rate: Double? = null
    var amount: Double? = null

    Regex("(?i)M\\s?\\d{2,4}").find(text)?.let { match ->
        memberCode = match.value.replace(" ", "").uppercase()
    }

    Regex("(\\d{1,2})[-/.](\\d{1,2})[-/.](\\d{2,4})").find(text)?.let { match ->
        val day = match.groupValues[1].toIntOrNull()
        val month = match.groupValues[2].toIntOrNull()
        var year = match.groupValues[3].toIntOrNull()
        if (day != null && month != null && year != null) {
            if (year < 100) year += 2000
            var d = day
            var m = month
            if (m > 12 && d <= 12) {
                val tmp = d
                d = m
                m = tmp
            }
            if (m in 1..12 && d in 1..31) {
                dateKey = year * 10000L + m * 100L + d
            }
        }
    }

    val lower = text.lowercase()
    if (lower.contains("evening") || lower.contains("மாலை")) session = "E"
    else if (lower.contains("morning") || lower.contains("காலை")) session = "M"

    Regex("(?i)(\\d+(?:\\.\\d+)?)\\s*(?:l|lt|ltr|litre|liter)\\b").find(text)?.let {
        litres = it.groupValues[1].toDoubleOrNull()
    }

    Regex("(?i)(?:rate|price|விலை)[^0-9]{0,10}(\\d+(?:\\.\\d+)?)").find(text)?.let {
        rate = it.groupValues[1].toDoubleOrNull()
    }

    Regex("(?i)(?:amount|total|amt|தொகை)[^0-9]{0,10}(\\d+(?:\\.\\d+)?)").find(text)?.let {
        amount = it.groupValues[1].toDoubleOrNull()
    }

    if (rate == null && amount != null && litres != null && litres!! > 0) {
        rate = amount!! / litres!!
    }
    return ParsedBill(memberCode, dateKey, session, litres, rate, amount)
}

private fun saveBillImage(context: Context, bitmap: Bitmap): String {
    val dir = File(context.filesDir, "bills").apply { mkdirs() }
    val file = File(dir, "bill-${System.currentTimeMillis()}.jpg")
    file.outputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
    }
    return file.absolutePath
}

@Composable
fun BillCaptureScreen(viewModel: MainViewModel, onSaved: () -> Unit) {
    val consumers by viewModel.consumers.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var ocrRunning by remember { mutableStateOf(false) }
    var ocrText by remember { mutableStateOf("") }
    var ocrError by remember { mutableStateOf<String?>(null) }

    var selectedId by remember { mutableLongStateOf(-1L) }
    var session by remember { mutableStateOf("M") }
    var dateKey by remember { mutableLongStateOf(DateUtils.todayKey()) }
    var litres by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val selectMemberMsg = L("Please select a member.", "உறுப்பினரைத் தேர்வுசெய்யவும்.")
    val litresMsg = L("Please enter litres.", "லிட்டரை உள்ளிடவும்.")
    val rateMsg = L("Please enter the rate.", "விலையை உள்ளிடவும்.")

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) imageUri = cameraUri
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) imageUri = uri
    }

    LaunchedEffect(imageUri) {
        val uri = imageUri ?: return@LaunchedEffect
        ocrError = null
        ocrText = ""
        try {
            val bmp = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            } ?: error("Could not read this image.")
            bitmap = bmp
            ocrRunning = true
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val result = try {
                recognizer.process(InputImage.fromBitmap(bmp, 0)).await()
            } finally {
                recognizer.close()
            }
            ocrText = result.text
            val parsed = parseBill(result.text)
            parsed.memberCode?.let { code ->
                consumers.firstOrNull { it.memberCode.equals(code, true) }?.let {
                    selectedId = it.id
                    if (rate.isBlank()) rate = it.rate.toString()
                }
            }
            parsed.dateKey?.let { dateKey = it }
            parsed.session?.let { session = it }
            parsed.litres?.let { litres = it.toString() }
            parsed.rate?.let { rate = it.toString() }
        } catch (e: Exception) {
            ocrError = e.message ?: "Could not read the bill."
        } finally {
            ocrRunning = false
        }
    }

    if (consumers.isEmpty()) {
        EmptyState(
            L(
                "Add a member first, then scan milk bills.",
                "முதலில் உறுப்பினரைச் சேர்க்கவும், பிறகு பால் பில்லை ஸ்கேன் செய்யவும்.",
            )
        )
        return
    }

    val selected = consumers.firstOrNull { it.id == selectedId }
    val amount = (litres.toDoubleOrNull() ?: 0.0) * (rate.toDoubleOrNull() ?: 0.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            L(
                "1. Take a photo of the milk bill or choose it from the gallery.",
                "1. பால் பில்லை படம் எடுக்கவும் அல்லது கேலரியில் இருந்து தேர்ந்தெடுக்கவும்.",
            ),
            fontSize = 13.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                    val file = File(dir, "bill-${System.currentTimeMillis()}.jpg")
                    val uri = FileProvider.getUriForFile(
                        context, "${context.packageName}.fileprovider", file
                    )
                    cameraUri = uri
                    takePicture.launch(uri)
                },
                modifier = Modifier.weight(1f),
            ) { Text(L("Camera", "கேமரா")) }
            OutlinedButton(
                onClick = { pickImage.launch("image/*") },
                modifier = Modifier.weight(1f),
            ) { Text(L("Gallery", "கேலரி")) }
        }

        bitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = L("Bill image", "பில் படம்"),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
            )
        }

        if (ocrRunning) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.height(18.dp))
                Text(
                    "  " + L("Reading the bill...", "பில்லைப் படிக்கிறது..."),
                    fontSize = 13.sp,
                )
            }
        }

        ocrError?.let {
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }

        Text(
            L(
                "2. Check the details below and correct anything that is wrong.",
                "2. கீழே உள்ள விவரங்களைச் சரிபார்த்து, தவறு இருந்தால் திருத்தவும்.",
            ),
            fontSize = 13.sp,
        )

        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    selected?.let { "${it.memberCode} - ${it.name}" }
                        ?: L("Select member", "உறுப்பினரைத் தேர்வுசெய்")
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                consumers.forEach { consumer ->
                    DropdownMenuItem(
                        text = { Text("${consumer.memberCode} - ${consumer.name}") },
                        onClick = {
                            selectedId = consumer.id
                            if (rate.isBlank()) rate = consumer.rate.toString()
                            expanded = false
                        },
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { session = "M" },
                modifier = Modifier.weight(1f),
            ) {
                Text(if (session == "M") "● " + L("Morning", "காலை") else L("Morning", "காலை"))
            }
            OutlinedButton(
                onClick = { session = "E" },
                modifier = Modifier.weight(1f),
            ) {
                Text(if (session == "E") "● " + L("Evening", "மாலை") else L("Evening", "மாலை"))
            }
        }

        Text(
            L("Date", "தேதி") + ": " + DateUtils.display(dateKey),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = litres,
            onValueChange = { litres = it },
            label = { Text(L("Litres", "லிட்டர்")) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = rate,
            onValueChange = { rate = it },
            label = { Text(L("Rate (₹ per litre)", "விலை (₹ ஒரு லிட்டர்)")) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp)) {
                Text(L("Amount", "தொகை"))
                Spacer(Modifier.weight(1f))
                Text(
                    String.format(java.util.Locale.US, "₹ %.2f", amount),
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (ocrText.isNotBlank()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        L("Text read from the bill", "பில்லில் இருந்து படித்த உரை"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(ocrText, fontSize = 11.sp)
                }
            }
        }

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }

        Button(
            onClick = {
                val parsedLitres = litres.toDoubleOrNull()
                val parsedRate = rate.toDoubleOrNull()
                if (selected == null) {
                    error = selectMemberMsg
                } else if (parsedLitres == null || parsedLitres <= 0) {
                    error = litresMsg
                } else if (parsedRate == null || parsedRate <= 0) {
                    error = rateMsg
                } else {
                    error = null
                    val path = bitmap?.let { saveBillImage(context, it) }
                    viewModel.addEntry(
                        selected.id,
                        session,
                        parsedLitres,
                        parsedRate,
                        onDone = {
                            imageUri = null
                            bitmap = null
                            ocrText = ""
                            litres = ""
                            onSaved()
                        },
                        dateKey = dateKey,
                        billImagePath = path,
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp),
        ) {
            Text(L("Confirm & Save", "உறுதிசெய்து சேமி"), fontSize = 16.sp)
        }

        Text(
            L(
                "Tip: the reader understands printed English and numbers best. Tamil handwriting may not be read - type it in that case.",
                "குறிப்பு: அச்சிடப்பட்ட ஆங்கிலம் மற்றும் எண்களை சிறப்பாக படிக்கும். தமிழ் கையெழுத்து படிக்கப்படாமல் போகலாம் - அப்போது கைமுறையாக உள்ளிடவும்.",
            ),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
