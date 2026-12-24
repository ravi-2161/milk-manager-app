package com.milkmanagement.app.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.ui.MainViewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** Shared OCR extraction result from a milk receipt photo. */
data class ParsedBill(
    val memberCode: String? = null,
    val dateKey: Long? = null,
    val session: String? = null,
    val litres: Double? = null,
    val rate: Double? = null,
    val amount: Double? = null,
)

/** Draft passed from Milk Entry (Step 1 of 2) to Verify Milk Details (Step 2 of 2). */
data class MilkEntryDraft(
    val dateKey: Long = DateUtils.todayKey(),
    val session: String = "M",
    val photoPath: String? = null,
    val photoName: String? = null,
    val ocrText: String = "",
    val parsed: ParsedBill = ParsedBill(),
)

object BillOcrHelper {

    fun parseBill(text: String): ParsedBill {
        var memberCode: String? = null
        var dateKey: Long? = null
        var session: String? = null
        var litres: Double? = null
        var rate: Double? = null
        var amount: Double? = null

        // Match member IDs like DF-1042, M001, M 012, ID: 1042
        Regex("(?i)(?:DF-?\\d{2,6}|M\\s?\\d{2,5})").find(text)?.let { match ->
            memberCode = match.value.replace(" ", "").uppercase()
        }

        // Match dd-mm-yyyy, dd/mm/yyyy, dd.mm.yy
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
        if (lower.contains("evening") || lower.contains("மாலை")) {
            session = "E"
        } else if (lower.contains("morning") || lower.contains("காலை")) {
            session = "M"
        }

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

    fun saveBillImage(context: Context, bitmap: Bitmap): String {
        val dir = File(context.filesDir, "bills").apply { mkdirs() }
        val file = File(dir, "bill-${System.currentTimeMillis()}.jpg")
        file.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        return file.absolutePath
    }

    suspend fun decodeAndSave(context: Context, uri: Uri): Pair<Bitmap, String> =
        withContext(Dispatchers.IO) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read this image.")
            // Decode bounds first to prevent OOM on high-resolution camera photos.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            val maxDim = 1600
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                ?: error("Could not decode this image.")
            val path = saveBillImage(context, bmp)
            bmp to path
        }

    suspend fun recognize(bitmap: Bitmap): Pair<String, ParsedBill> {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val result = try {
            recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
        } finally {
            recognizer.close()
        }
        return result.text to parseBill(result.text)
    }

    fun loadBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
    }
}

/** Kept as a thin wrapper so any existing reference to BillCaptureScreen delegates cleanly. */
@Composable
fun BillCaptureScreen(viewModel: MainViewModel, onSaved: () -> Unit) {
    MilkEntryScreen(
        viewModel = viewModel,
        initialDraft = MilkEntryDraft(),
        onBack = onSaved,
        onVerify = {},
    )
}
