package com.milkmanagement.app.docs

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.media.MediaScannerConnection
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import com.milkmanagement.app.data.GeneratedDocument
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * PDF page setup chosen by the user: paper size, orientation and the repeated
 * header/footer text drawn on every page. All values are optional defaults.
 */
data class PageSetup(
    val paperSize: String = "A4",
    val orientation: String = "auto",
    val headerText: String = "",
    val footerText: String = "",
)

/**
 * Common document preparation rules used by every generated format:
 * - Normalise headers and rows to the same column count
 * - Wrap text inside cells instead of clipping
 * - Right-align numeric columns, centre sequence columns, left-align text
 * - Compute column widths from content within page bounds
 * - Repeat the header row on every printed page and show a page number
 * - Build easy-to-identify filenames for Google Drive
 */
object DocumentLayout {

    private val NUMERIC = Regex("^-?[0-9][0-9,]*(?:\\.[0-9]+)?$")

    enum class Align { LEFT, CENTER, RIGHT }

    fun isNumeric(value: String): Boolean = NUMERIC.matches(value.trim())

    fun normalize(
        headers: List<String>,
        rows: List<List<String>>,
    ): Pair<List<String>, List<List<String>>> {
        val columns = headers.size.coerceAtLeast(1)
        val cleanHeaders = (0 until columns).map { i ->
            headers.getOrElse(i) { "" }.trim().ifBlank { "Column ${i + 1}" }
        }
        val cleanRows = rows.map { row ->
            (0 until columns).map { i -> row.getOrElse(i) { "" }.trim() }
        }
        return cleanHeaders to cleanRows
    }

    fun alignments(headers: List<String>, rows: List<List<String>>): List<Align> =
        headers.indices.map { index ->
            val header = headers[index].lowercase(Locale.US)
            when {
                index == 0 && (header.contains("sl") || header == "no" || header == "#") -> Align.CENTER
                rows.isNotEmpty() && rows.all { row ->
                    val cell = row.getOrElse(index) { "" }.trim()
                    cell.isEmpty() || isNumeric(cell)
                } -> Align.RIGHT
                else -> Align.LEFT
            }
        }

    fun columnWidths(
        headers: List<String>,
        rows: List<List<String>>,
        availableWidth: Float,
        minWidth: Float = 44f,
        maxWidth: Float = 220f,
    ): FloatArray {
        val count = headers.size.coerceAtLeast(1)
        val weights = FloatArray(count) { i ->
            val sample = (listOf(headers.getOrElse(i) { "" }) + rows.map { it.getOrElse(i) { "" } })
            val longest = sample.maxOfOrNull { it.length } ?: 1
            (longest.coerceIn(6, 34)).toFloat()
        }
        val sum = weights.sum().coerceAtLeast(1f)
        val scaled = weights.map { (it / sum * availableWidth).coerceIn(minWidth, maxWidth) }
        val total = scaled.sum()
        val factor = availableWidth / total
        return FloatArray(count) { i -> (scaled[i] * factor) }
    }

    /** Easy-to-identify Drive filename: Center · Format · Period/Member · Timestamp · Extension. */
    fun identifiableFileName(
        center: String,
        formatName: String,
        detail: String,
        extension: String,
        timestamp: Long = System.currentTimeMillis(),
    ): String {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(java.util.Date(timestamp))
        val parts = listOf(center, formatName, detail, stamp)
            .map { cleanFilePart(it) }
            .filter { it.isNotBlank() }
        return "${parts.joinToString(" - ")}.$extension"
    }

    private fun cleanFilePart(value: String): String =
        value.replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim(' ', '-', '.')

    /** Writes the stored database bytes back to a shareable/printable file. */
    fun materialize(context: Context, doc: GeneratedDocument): File {
        val dir = File(context.filesDir, "generated_exports").apply { mkdirs() }
        val file = File(dir, cleanFilePart(doc.fileName).ifBlank { "document.${doc.fileFormat.lowercase(Locale.US)}" })
        if (!file.exists() || file.length() != doc.fileBytes.size.toLong()) {
            FileOutputStream(file).use { it.write(doc.fileBytes) }
        }
        return file
    }

    // -------------------------------------------------------------- dispatcher
    fun write(
        context: Context,
        fileFormat: String,
        title: String,
        subtitle: String,
        headerLines: List<String>,
        headers: List<String>,
        rows: List<List<String>>,
        fileStem: String,
        photoPaths: List<String> = emptyList(),
        widths: List<Float>? = null,
        page: PageSetup? = null,
    ): File =
        when (fileFormat.uppercase(Locale.US)) {
            "DOCX" -> writeDocx(context, title, subtitle, headerLines, headers, rows, fileStem, photoPaths, widths)
            "XLSX" -> writeXlsx(context, title, subtitle, headerLines, headers, rows, fileStem, widths)
            "CSV" -> writeCsv(context, headers, rows, fileStem)
            "TXT" -> writeTxt(context, title, subtitle, headerLines, headers, rows, fileStem)
            "PPTX" -> writePptx(context, title, subtitle, headers, rows, fileStem)
            else -> writePdf(context, title, subtitle, headerLines, headers, rows, fileStem, photoPaths, widths, page)
        }

    private fun outputFile(context: Context, stem: String, ext: String): File {
        val dir = File(context.filesDir, "documents").apply { mkdirs() }
        val safe = cleanFilePart(stem).ifBlank { "document" }
        var candidate = File(dir, "$safe.$ext")
        var suffix = 2
        while (candidate.exists()) {
            candidate = File(dir, "$safe ($suffix).$ext")
            suffix++
        }
        return candidate
    }

    // ------------------------------------------------------------------- PDF
    private fun writePdf(
        context: Context,
        title: String,
        subtitle: String,
        headerLines: List<String>,
        headers: List<String>,
        rows: List<List<String>>,
        fileStem: String,
        photoPaths: List<String>,
        customWidths: List<Float>? = null,
        setup: PageSetup? = null,
    ): File {
        val (cols, cleanRows) = normalize(headers, rows)
        val aligns = alignments(cols, cleanRows)
        val landscape = when (setup?.orientation) {
            "portrait" -> false
            "landscape" -> true
            else -> cols.size > 5
        }
        val (baseW, baseH) = when (setup?.paperSize) {
            "A5" -> 420 to 595
            "Letter" -> 612 to 792
            "Legal" -> 612 to 1008
            else -> 595 to 842
        }
        val pageWidth = if (landscape) maxOf(baseW, baseH) else minOf(baseW, baseH)
        val pageHeight = if (landscape) minOf(baseW, baseH) else maxOf(baseW, baseH)
        val margin = 24f
        val usable = pageWidth - margin * 2
        val widths: FloatArray = if (
            customWidths != null &&
            customWidths.size == cols.size &&
            customWidths.all { it > 0f }
        ) {
            val sum = customWidths.sum()
            FloatArray(cols.size) { i -> customWidths[i] / sum * usable }
        } else {
            columnWidths(cols, cleanRows, usable)
        }

        val titlePaint = Paint().apply { textSize = 14f; isFakeBoldText = true; color = Color.BLACK }
        val linePaint = Paint().apply { textSize = 9f; color = Color.BLACK }
        val headPaint = Paint().apply { textSize = 8.5f; isFakeBoldText = true; color = Color.BLACK }
        val bodyPaint = Paint().apply { textSize = 8.5f; color = Color.BLACK }
        val gridPaint = Paint().apply {
            style = Paint.Style.STROKE; strokeWidth = 0.7f; color = Color.rgb(120, 120, 120)
        }
        val headBgPaint = Paint().apply { style = Paint.Style.FILL; color = Color.rgb(232, 236, 240) }

        val pdf = PdfDocument()
        var pageNo = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create())
        var canvas = page.canvas
        var y = margin + 14f
        var firstPage = true

        fun drawHeaderBlock(c: Canvas, top: Float): Float {
            var cy = top
            if (firstPage) {
                firstPage = false
                val lines = buildList {
                    add(title)
                    add(subtitle)
                    val extra = setup?.headerText?.trim().orEmpty()
                    if (extra.isNotEmpty()) add(extra)
                    addAll(headerLines.filter { it.isNotBlank() })
                }
                lines.forEachIndexed { index, line ->
                    val paint = if (index == 0) titlePaint else linePaint
                    val maxW = usable - 8f
                    val wrapped = wrap(line, paint, maxW, 3)
                    wrapped.forEach { part ->
                        c.drawText(part, margin, cy, paint)
                        cy += if (paint == titlePaint) 19f else 13f
                    }
                }
                for (path in photoPaths) {
                    val bitmap = decodePhoto(path) ?: continue
                    val maxPhotoHeight = 170f
                    val scale = minOf(usable / bitmap.width, maxPhotoHeight / bitmap.height)
                    val w = bitmap.width * scale
                    val h = bitmap.height * scale
                    if (cy + h > pageHeight - margin - 40f) break
                    c.drawBitmap(bitmap, margin + (usable - w) / 2f, cy, null)
                    cy += h + 10f
                }
                cy += 6f
            } else {
                // Repeat the user's header text at the top of every later page.
                val repeatHeader = setup?.headerText?.trim().orEmpty()
                if (repeatHeader.isNotEmpty()) {
                    c.drawText(repeatHeader, margin, cy, linePaint)
                    cy += 13f
                }
            }
            val headerLinesPerCol = cols.indices.map { i ->
                wrap(cols[i], headPaint, widths[i] - 8f, 4)
            }
            val rowHeight = 8f + (headerLinesPerCol.maxOfOrNull { it.size } ?: 1) * 11f
            c.drawRect(margin, cy, margin + usable, cy + rowHeight, headBgPaint)
            c.drawRect(margin, cy, margin + usable, cy + rowHeight, gridPaint)
            var x = margin
            cols.indices.forEach { i ->
                if (i > 0) c.drawLine(x, cy, x, cy + rowHeight, gridPaint)
                headerLinesPerCol[i].forEachIndexed { li, text ->
                    val tx = alignedX(text, headPaint, x + 4f, widths[i] - 8f, aligns[i])
                    c.drawText(text, tx, cy + 12f + li * 11f, headPaint)
                }
                x += widths[i]
            }
            return cy + rowHeight
        }

        fun drawDataRow(c: Canvas, top: Float, cells: List<String>): Float {
            val linesPerCol = cols.indices.map { i ->
                wrap(cells.getOrElse(i) { "" }, bodyPaint, widths[i] - 8f, 5)
            }
            val rowHeight = 7f + (linesPerCol.maxOfOrNull { it.size } ?: 1) * 11f
            c.drawRect(margin, top, margin + usable, top + rowHeight, gridPaint)
            var x = margin
            cols.indices.forEach { i ->
                if (i > 0) c.drawLine(x, top, x, top + rowHeight, gridPaint)
                linesPerCol[i].forEachIndexed { li, text ->
                    val tx = alignedX(text, bodyPaint, x + 4f, widths[i] - 8f, aligns[i])
                    c.drawText(text, tx, top + 12f + li * 11f, bodyPaint)
                }
                x += widths[i]
            }
            return top + rowHeight
        }

        fun finishCurrentPage() {
            val text = "Page $pageNo"
            val footY = pageHeight - margin + 4f
            val footer = setup?.footerText?.trim().orEmpty()
            if (footer.isNotEmpty()) {
                canvas.drawText(footer, margin, footY, linePaint)
            }
            canvas.drawText(
                text,
                pageWidth - margin - linePaint.measureText(text),
                footY,
                linePaint,
            )
            pdf.finishPage(page)
        }

        fun newPage() {
            finishCurrentPage()
            pageNo++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create())
            canvas = page.canvas
            y = drawHeaderBlock(canvas, margin + 12f)
        }

        y = drawHeaderBlock(canvas, y)
        for (row in cleanRows) {
            if (y + 22f > pageHeight - margin - 18f) newPage()
            y = drawDataRow(canvas, y, row)
        }
        finishCurrentPage()
        val file = outputFile(context, fileStem, "pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    private fun decodePhoto(path: String): Bitmap? = runCatching {
        val bitmap = BitmapFactory.decodeFile(path) ?: return@runCatching null
        val maxSide = 1400
        if (maxOf(bitmap.width, bitmap.height) <= maxSide) bitmap
        else {
            val scale = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        }
    }.getOrNull()

    private fun alignedX(text: String, paint: Paint, left: Float, width: Float, align: Align): Float =
        when (align) {
            Align.LEFT -> left
            Align.CENTER -> left + (width - paint.measureText(text)) / 2f
            Align.RIGHT -> left + width - paint.measureText(text)
        }

    private fun wrap(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        if (text.isBlank()) return listOf("")
        val out = mutableListOf<String>()
        var remaining = text.trim()
        while (remaining.isNotEmpty() && out.size < maxLines) {
            if (paint.measureText(remaining) <= maxWidth) {
                out.add(remaining)
                break
            }
            val cutIndex = remaining.indices.lastOrNull { idx ->
                remaining[idx] == ' ' && paint.measureText(remaining.substring(0, idx)) <= maxWidth
            } ?: -1
            if (cutIndex <= 0) {
                val cut = paint.breakText(remaining, true, maxWidth, null).coerceAtLeast(1)
                out.add(remaining.substring(0, cut))
                remaining = remaining.substring(cut)
            } else {
                out.add(remaining.substring(0, cutIndex))
                remaining = remaining.substring(cutIndex + 1).trimStart()
            }
        }
        if (out.size == maxLines && remaining.isNotEmpty()) {
            val last = out.last()
            out[out.size - 1] = if (last.length > 2) last.dropLast(2) + ".." else last
        }
        return out.ifEmpty { listOf("") }
    }

    // ------------------------------------------------------------------ DOCX
    private fun writeDocx(
        context: Context,
        title: String,
        subtitle: String,
        headerLines: List<String>,
        headers: List<String>,
        rows: List<List<String>>,
        fileStem: String,
        photoPaths: List<String>,
        customWidths: List<Float>? = null,
    ): File {
        val (cols, cleanRows) = normalize(headers, rows)
        val aligns = alignments(cols, cleanRows)
        val landscape = cols.size > 5
        val totalTwips = if (landscape) 15000 else 9400
        val widths = if (
            customWidths != null && customWidths.size == cols.size && customWidths.all { it > 0f }
        ) {
            val sum = customWidths.sum()
            FloatArray(cols.size) { i -> customWidths[i] / sum * totalTwips }
        } else {
            columnWidths(cols, cleanRows, totalTwips.toFloat(), 900f, 4200f)
        }
        val twips = widths.map { it.toInt() }

        val body = StringBuilder()
        body.append(docxParagraph(title, bold = true, size = 28))
        if (subtitle.isNotBlank()) body.append(docxParagraph(subtitle, size = 20))
        headerLines.filter { it.isNotBlank() }.forEach { body.append(docxParagraph(it, size = 18)) }

        val hasPhoto = photoPaths.isNotEmpty()
        if (hasPhoto) {
            body.append(
                """<w:p><w:r><w:pict><v:shape id="formatPhoto" type="#_x0000_t75" style="width:460pt" o:relid="rId2"><v:imagedata r:id="rId2" o:title="Format photo"/></v:shape></w:pict></w:r></w:p>"""
            )
        }
        body.append("<w:p/>")
        body.append("<w:tbl><w:tblPr><w:tblW w:w=\"$totalTwips\" w:type=\"dxa\"/><w:tblBorders>")
        for (edge in listOf("top", "left", "bottom", "right", "insideH", "insideV")) {
            body.append("<w:$edge w:val=\"single\" w:sz=\"6\" w:color=\"888888\"/>")
        }
        body.append("</w:tblBorders></w:tblPr>")
        body.append("<w:tblGrid>${twips.joinToString("") { "<w:gridCol w:w=\"$it\"/>" }}</w:tblGrid>")
        body.append(docxRow(cols, twips, aligns, bold = true, header = true))
        cleanRows.forEach { body.append(docxRow(it, twips, aligns, bold = false, header = false)) }
        body.append("</w:tbl>")

        val sectPr = if (landscape) {
            """<w:sectPr><w:pgSz w:w="16838" w:h="11906" w:orient="landscape"/><w:pgMar w:top="720" w:right="720" w:bottom="720" w:left="720"/></w:sectPr>"""
        } else {
            """<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="720" w:right="720" w:bottom="720" w:left="720"/></w:sectPr>"""
        }
        val namespaces = """xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main""" +
            """ xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"""" +
            """ xmlns:v="urn:schemas-microsoft-com:vml" xmlns:o="urn:schemas-microsoft-com:office:office""""
        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document $namespaces><w:body>$body$sectPr</w:body></w:document>"""

        val entries = linkedMapOf<String, String>()
        entries["[Content_Types].xml"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Default Extension="jpg" ContentType="image/jpeg"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>"""
        entries["_rels/.rels"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>"""
        entries["word/document.xml"] = documentXml
        if (hasPhoto) {
            val photo = decodePhoto(photoPaths.first())
            if (photo != null) {
                val stream = ByteArrayOutputStream()
                photo.compress(Bitmap.CompressFormat.JPEG, 85, stream)
                entries["word/media/format_photo.jpg"] = ""
                entries["word/_rels/document.xml.rels"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/format_photo.jpg"/></Relationships>"""
                val file = outputFile(context, fileStem, "docx")
                ZipOutputStream(FileOutputStream(file).buffered()).use { zip ->
                    for ((name, content) in entries) {
                        zip.putNextEntry(ZipEntry(name))
                        if (name == "word/media/format_photo.jpg") zip.write(stream.toByteArray())
                        else zip.write(content.toByteArray(Charsets.UTF_8))
                        zip.closeEntry()
                    }
                }
                return file
            }
        }
        val file = outputFile(context, fileStem, "docx")
        zipStrings(file, entries)
        return file
    }

    private fun docxParagraph(text: String, bold: Boolean = false, size: Int = 20): String {
        val boldTag = if (bold) "<w:b/>" else ""
        return "<w:p><w:r><w:rPr>$boldTag<w:sz w:val=\"$size\"/></w:rPr><w:t xml:space=\"preserve\">${escapeXml(text)}</w:t></w:r></w:p>"
    }

    private fun docxRow(
        cells: List<String>,
        twips: List<Int>,
        aligns: List<Align>,
        bold: Boolean,
        header: Boolean,
    ): String {
        val boldTag = if (bold) "<w:b/>" else ""
        val shade = if (header) "<w:shd w:val=\"clear\" w:fill=\"E8ECF0\"/>" else ""
        val cellXml = cells.indices.joinToString("") { i ->
            val jc = when (aligns.getOrElse(i) { Align.LEFT }) {
                Align.LEFT -> "left"
                Align.CENTER -> "center"
                Align.RIGHT -> "right"
            }
            "<w:tc><w:tcPr><w:tcW w:w=\"${twips.getOrElse(i) { 1200 }}\" w:type=\"dxa\"/>$shade</w:tcPr>" +
                "<w:p><w:pPr><w:jc w:val=\"$jc\"/></w:pPr><w:r><w:rPr>$boldTag</w:rPr>" +
                "<w:t xml:space=\"preserve\">${escapeXml(cells.getOrElse(i) { "" })}</w:t></w:r></w:p></w:tc>"
        }
        return "<w:tr>${if (header) "<w:trPr><w:tblHeader/></w:trPr>" else ""}$cellXml</w:tr>"
    }

    // ------------------------------------------------------------------ XLSX
    private fun writeXlsx(
        context: Context,
        title: String,
        subtitle: String,
        headerLines: List<String>,
        headers: List<String>,
        rows: List<List<String>>,
        fileStem: String,
        customWidths: List<Float>? = null,
    ): File {
        val (cols, cleanRows) = normalize(headers, rows)
        val aligns = alignments(cols, cleanRows)
        val widths = if (
            customWidths != null && customWidths.size == cols.size && customWidths.all { it > 0f }
        ) {
            val sum = customWidths.sum()
            FloatArray(cols.size) { i -> (customWidths[i] / sum * 160f).coerceIn(6f, 60f) }
        } else {
            columnWidths(cols, cleanRows, 160f, 10f, 46f)
        }
        val colXml = widths.indices.joinToString("") { i ->
            "<col min=\"${i + 1}\" max=\"${i + 1}\" width=\"${"%.1f".format(Locale.US, widths[i])}\" customWidth=\"1\"/>"
        }
        val sheet = StringBuilder()
        sheet.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cols>$colXml</cols><sheetData>""")
        var rowIndex = 1
        sheet.append(xlsxRow(rowIndex++, listOf(title), style = 3))
        if (subtitle.isNotBlank()) sheet.append(xlsxRow(rowIndex++, listOf(subtitle), style = 0))
        headerLines.filter { it.isNotBlank() }.forEach { sheet.append(xlsxRow(rowIndex++, listOf(it), style = 0)) }
        rowIndex++ // blank separator
        val headerRow = rowIndex++
        sheet.append(xlsxRow(headerRow, cols, style = 1))
        cleanRows.forEach { row ->
            val cells = row.indices.map { i ->
                val value = row.getOrElse(i) { "" }
                val style = when (aligns.getOrElse(i) { Align.LEFT }) {
                    Align.RIGHT -> 2
                    Align.CENTER -> 4
                    else -> 0
                }
                value to style
            }
            sheet.append(xlsxRowStyled(rowIndex++, cells))
        }
        sheet.append("</sheetData>")
        val merges = mutableListOf<String>()
        if (rowIndex > 1) merges.add("A1:${columnLetter(cols.size.coerceAtLeast(1))}1")
        if (merges.isNotEmpty()) {
            sheet.append("<mergeCells count=\"${merges.size}\">${merges.joinToString("") { "<mergeCell ref=\"$it\"/>" }}</mergeCells>")
        }
        sheet.append("</worksheet>")

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>
<fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FFE8ECF0"/><bgColor indexed="64"/></patternFill></fill></fills>
<borders count="2"><border><left/><right/><top/><bottom/><diagonal/></border><border><left style="thin"><color rgb="FF888888"/></left><right style="thin"><color rgb="FF888888"/></right><top style="thin"><color rgb="FF888888"/></top><bottom style="thin"><color rgb="FF888888"/></bottom><diagonal/></border></borders>
<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
<cellXfs count="5">
<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
<xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
</cellXfs>
</styleSheet>"""

        val entries = linkedMapOf(
            "[Content_Types].xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>""",
            "_rels/.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
            "xl/workbook.xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="${escapeXml(title.take(28))}" sheetId="1" r:id="rId1"/></sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>""",
            "xl/styles.xml" to stylesXml,
            "xl/worksheets/sheet1.xml" to sheet.toString(),
        )
        val file = outputFile(context, fileStem, "xlsx")
        zipStrings(file, entries)
        return file
    }

    private fun xlsxRow(
        rowNumber: Int,
        cells: List<String>,
        style: Int? = null,
    ): String {
        val cellXml = cells.indices.joinToString("") { i ->
            val value = cells.getOrElse(i) { "" }
            val s = style ?: if (isNumeric(value)) 2 else 0
            "<c r=\"${columnLetter(i)}$rowNumber\" s=\"$s\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${escapeXml(value)}</t></is></c>"
        }
        return "<row r=\"$rowNumber\">$cellXml</row>"
    }

    private fun xlsxRowStyled(
        rowNumber: Int,
        cells: List<Pair<String, Int>>,
    ): String {
        val cellXml = cells.mapIndexed { i, (value, style) ->
            "<c r=\"${columnLetter(i)}$rowNumber\" s=\"$style\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${escapeXml(value)}</t></is></c>"
        }.joinToString("")
        return "<row r=\"$rowNumber\">$cellXml</row>"
    }

    private fun columnLetter(index: Int): String {
        var value = index
        val builder = StringBuilder()
        while (true) {
            builder.insert(0, ('A' + value % 26))
            value = value / 26 - 1
            if (value < 0) break
        }
        return builder.toString()
    }

    // ------------------------------------------------------------------- CSV
    /** UTF-8 CSV with a BOM (so Excel opens Tamil correctly) and RFC-style quoting. */
    private fun writeCsv(
        context: Context,
        headers: List<String>,
        rows: List<List<String>>,
        fileStem: String,
    ): File {
        val (cols, cleanRows) = normalize(headers, rows)
        fun esc(value: String): String =
            if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
                "\"" + value.replace("\"", "\"\"") + "\""
            } else value
        val sb = StringBuilder().append(0xFEFF.toChar())
        sb.append(cols.joinToString(",") { esc(it) }).append("\r\n")
        cleanRows.forEach { row ->
            sb.append(row.joinToString(",") { esc(it) }).append("\r\n")
        }
        val file = outputFile(context, fileStem, "csv")
        FileOutputStream(file).use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
        return file
    }

    // ------------------------------------------------------------------- TXT
    /** Plain text: fixed-width columns, clean lines, no markup. */
    private fun writeTxt(
        context: Context,
        title: String,
        subtitle: String,
        headerLines: List<String>,
        headers: List<String>,
        rows: List<List<String>>,
        fileStem: String,
    ): File {
        val (cols, cleanRows) = normalize(headers, rows)
        val widthsChars = cols.indices.map { i ->
            val longest = (listOf(cols[i]) + cleanRows.map { it.getOrElse(i) { "" } })
                .maxOfOrNull { it.length } ?: 1
            longest.coerceIn(4, 40)
        }
        fun line(cells: List<String>): String = cols.indices.joinToString("  ") { i ->
            (cells.getOrElse(i) { "" }).replace('\t', ' ').take(widthsChars[i])
                .padEnd(widthsChars[i])
        }.trimEnd()
        val sb = StringBuilder()
        sb.appendLine(title)
        if (subtitle.isNotBlank()) sb.appendLine(subtitle)
        headerLines.filter { it.isNotBlank() }.forEach { sb.appendLine(it) }
        val rule = "-".repeat((widthsChars.sum() + 2 * (cols.size - 1)).coerceAtLeast(8))
        sb.appendLine(rule)
        sb.appendLine(line(cols))
        sb.appendLine(rule)
        cleanRows.forEach { sb.appendLine(line(it)) }
        val file = outputFile(context, fileStem, "txt")
        FileOutputStream(file).use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
        return file
    }

    // ------------------------------------------------------------------ PPTX
    /** Hand-rolled PowerPoint (.pptx): title slide plus one table slide per 14 rows. */
    private fun writePptx(
        context: Context,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        fileStem: String,
    ): File {
        val (cols, cleanRows) = normalize(headers, rows)
        val chunks = cleanRows.chunked(14).ifEmpty { listOf(emptyList<List<String>>()) }
        val slideW = 12192000
        val slideH = 6858000
        val tableX = 457200
        val tableY = 1737338
        val tableW = slideW - tableX * 2
        val gridW = tableW / cols.size.coerceAtLeast(1)

        fun textBody(text: String, size: Int, bold: Boolean): String {
            val b = if (bold) " b=\"1\"" else ""
            return "<p:txBody><a:bodyPr/><a:lstStyle/><a:p><a:r><a:rPr lang=\"en-US\" sz=\"$size\"$b/>" +
                "<a:t>${escapeXml(text)}</a:t></a:r></a:p></p:txBody>"
        }

        fun tableXml(headerRow: List<String>, bodyRows: List<List<String>>): String {
            val grid = cols.indices.joinToString("") { "<a:gridCol w=\"$gridW\"/>" }
            fun tr(cells: List<String>, bold: Boolean): String {
                val b = if (bold) " b=\"1\"" else ""
                val tcs = cols.indices.joinToString("") { i ->
                    "<a:tc><a:txBody><a:bodyPr/><a:lstStyle/><a:p><a:r>" +
                        "<a:rPr lang=\"en-US\" sz=\"1000\"$b/><a:t>${escapeXml(cells.getOrElse(i) { "" })}</a:t>" +
                        "</a:r></a:p></a:txBody><a:tcPr/></a:tc>"
                }
                return "<a:tr h=\"374954\">$tcs</a:tr>"
            }
            val body = bodyRows.joinToString("") { tr(it, bold = false) }
            return "<p:graphicFrame><p:nvGraphicFramePr><p:cNvPr id=\"4\" name=\"Table\"/>" +
                "<p:cNvGraphicFramePr/><p:nvPr/></p:nvGraphicFramePr>" +
                "<p:xfrm><a:off x=\"$tableX\" y=\"$tableY\"/><a:ext cx=\"$tableW\" cy=\"4400000\"/></p:xfrm>" +
                "<a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/table\">" +
                "<a:tbl><a:tblPr firstRow=\"1\" bandRow=\"1\"/><a:tblGrid>$grid</a:tblGrid>" +
                tr(headerRow, bold = true) + body +
                "</a:tbl></a:graphicData></a:graphic></p:graphicFrame>"
        }

        fun slideXml(slideTitle: String, table: String?): String {
            val spTree = buildString {
                append("<p:nvGrpSpPr><p:cNvPr id=\"1\" name=\"\"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>")
                append("<p:grpSpPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"0\" cy=\"0\"/>" +
                    "<a:chOff x=\"0\" y=\"0\"/><a:chExt cx=\"0\" cy=\"0\"/></a:xfrm></p:grpSpPr>")
                append("<p:sp><p:nvSpPr><p:cNvPr id=\"2\" name=\"Title\"/><p:cNvSpPr txBox=\"1\"/><p:nvPr/></p:nvSpPr>")
                append("<p:spPr><a:xfrm><a:off x=\"457200\" y=\"274638\"/><a:ext cx=\"11277600\" cy=\"900000\"/></a:xfrm>")
                append("<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></p:spPr>")
                append(textBody(slideTitle, 2800, bold = true))
                append("</p:sp>")
                if (table != null) append(table)
            }
            return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:cSld><p:spTree>$spTree</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sld>"""
        }

        val entries = linkedMapOf<String, String>()
        val slideCount = chunks.size + 1 // + title slide
        val slideOverrides = (1..slideCount).joinToString("") {
            "<Override PartName=\"/ppt/slides/slide$it.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.slide+xml\"/>"
        }
        entries["[Content_Types].xml"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/><Override PartName="/ppt/slideMasters/slideMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml"/><Override PartName="/ppt/slideLayouts/slideLayout1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml"/><Override PartName="/ppt/theme/theme1.xml" ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>$slideOverrides</Types>"""
        entries["_rels/.rels"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/></Relationships>"""

        val slideRelIds = (1..slideCount).joinToString("") { "<p:sldId id=\"${255 + it}\" r:id=\"rId${it + 1}\"/>" }
        entries["ppt/presentation.xml"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:sldMasterIdLst><p:sldMasterId id="2147483648" r:id="rId1"/></p:sldMasterIdLst><p:sldIdLst>$slideRelIds</p:sldIdLst><p:sldSz cx="$slideW" cy="$slideH"/><p:notesSz cx="6858000" cy="9144000"/></p:presentation>"""
        val presentationRels = buildString {
            append("<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster\" Target=\"slideMasters/slideMaster1.xml\"/>")
            (1..slideCount).forEach { i ->
                append("<Relationship Id=\"rId${i + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide\" Target=\"slides/slide$i.xml\"/>")
            }
        }
        entries["ppt/_rels/presentation.xml.rels"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">$presentationRels</Relationships>"""

        val emptyTree = "<p:nvGrpSpPr><p:cNvPr id=\"1\" name=\"\"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>" +
            "<p:grpSpPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"0\" cy=\"0\"/>" +
            "<a:chOff x=\"0\" y=\"0\"/><a:chExt cx=\"0\" cy=\"0\"/></a:xfrm></p:grpSpPr>"
        entries["ppt/slideMasters/slideMaster1.xml"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:cSld><p:bg><p:bgPr><a:solidFill><a:srgbClr val="FFFFFF"/></a:solidFill><a:effectLst/></p:bgPr></p:bg><p:spTree>$emptyTree</p:spTree></p:cSld><p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/><p:sldLayoutIdLst><p:sldLayoutId id="2147483649" r:id="rId1"/></p:sldLayoutIdLst></p:sldMaster>"""
        entries["ppt/slideMasters/_rels/slideMaster1.xml.rels"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="../theme/theme1.xml"/></Relationships>"""
        entries["ppt/slideLayouts/slideLayout1.xml"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldLayout xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" type="blank"><p:cSld name="Blank"><p:spTree>$emptyTree</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sldLayout>"""
        entries["ppt/slideLayouts/_rels/slideLayout1.xml.rels"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="../slideMasters/slideMaster1.xml"/></Relationships>"""
        entries["ppt/theme/theme1.xml"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="Office"><a:themeElements><a:clrScheme name="Office"><a:dk1><a:sysClr val="windowText" lastClr="000000"/></a:dk1><a:lt1><a:sysClr val="window" lastClr="FFFFFF"/></a:lt1><a:dk2><a:srgbClr val="44546A"/></a:dk2><a:lt2><a:srgbClr val="E7E6E6"/></a:lt2><a:accent1><a:srgbClr val="4472C4"/></a:accent1><a:accent2><a:srgbClr val="ED7D31"/></a:accent2><a:accent3><a:srgbClr val="A5A5A5"/></a:accent3><a:accent4><a:srgbClr val="FFC000"/></a:accent4><a:accent5><a:srgbClr val="5B9BD5"/></a:accent5><a:accent6><a:srgbClr val="70AD47"/></a:accent6><a:hlink><a:srgbClr val="0563C1"/></a:hlink><a:folHlink><a:srgbClr val="954F72"/></a:folHlink></a:clrScheme><a:fontScheme name="Office"><a:majorFont><a:latin typeface="Calibri Light"/><a:ea typeface=""/><a:cs typeface=""/></a:majorFont><a:minorFont><a:latin typeface="Calibri"/><a:ea typeface=""/><a:cs typeface=""/></a:minorFont></a:fontScheme><a:fmtScheme name="Office"><a:fillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:fillStyleLst><a:lnStyleLst><a:ln w="6350"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln><a:ln w="12700"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln><a:ln w="19050"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln></a:lnStyleLst><a:effectStyleLst><a:effectStyle><a:effectLst/></a:effectStyle><a:effectStyle><a:effectLst/></a:effectStyle><a:effectStyle><a:effectLst/></a:effectStyle></a:effectStyleLst><a:bgFillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:bgFillStyleLst></a:fmtScheme></a:themeElements></a:theme>"""

        entries["ppt/slides/_rels/slide1.xml.rels"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/></Relationships>"""
        entries["ppt/slides/slide1.xml"] = slideXml(title, null)
        // Subtitle on the title slide as a second text box.
        entries["ppt/slides/slide1.xml"] = entries["ppt/slides/slide1.xml"]!!.replace(
            "</p:spTree>",
            "<p:sp><p:nvSpPr><p:cNvPr id=\"3\" name=\"Subtitle\"/><p:cNvSpPr txBox=\"1\"/><p:nvPr/></p:nvSpPr>" +
                "<p:spPr><a:xfrm><a:off x=\"457200\" y=\"1188725\"/><a:ext cx=\"11277600\" cy=\"700000\"/></a:xfrm>" +
                "<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></p:spPr>" +
                textBody(subtitle, 1400, bold = false) + "</p:sp></p:spTree>",
        )

        chunks.forEachIndexed { index, chunk ->
            val n = index + 2
            entries["ppt/slides/_rels/slide$n.xml.rels"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/></Relationships>"""
            val heading = if (chunks.size == 1) title else "$title (${index + 1}/${chunks.size})"
            entries["ppt/slides/slide$n.xml"] = slideXml(heading, tableXml(cols, chunk))
        }

        val file = outputFile(context, fileStem, "pptx")
        zipStrings(file, entries)
        return file
    }

    private fun zipStrings(file: File, entries: Map<String, String>) {
        ZipOutputStream(FileOutputStream(file).buffered()).use { zip ->
            for ((name, content) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
    }

    private fun escapeXml(value: String): String =
        value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&apos;")

    // ------------------------------------------------------------ Google Drive
    /** Opens the share sheet with Google Drive as the target and the exact identifiable filename. */
    fun saveToDrive(context: Context, file: File, fileName: String, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, fileName)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            putExtra("android.intent.extra.ALLOW_MULTIPLE", false)
            clipData = android.content.ClipData.newRawUri(fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Save to Google Drive"))
    }

    /** Opens the share sheet with all saved documents so they can be uploaded to one Drive folder. */
    fun saveAllToDrive(context: Context, docs: List<GeneratedDocument>) {
        if (docs.isEmpty()) return
        val appContext = context.applicationContext
        Thread {
            runCatching {
                val uris = ArrayList<android.net.Uri>()
                val names = ArrayList<String>()
                for (doc in docs) {
                    val file = materialize(appContext, doc)
                    uris.add(FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file))
                    names.add(doc.fileName)
                }
                val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putStringArrayListExtra(Intent.EXTRA_TEXT, names)
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                Handler(Looper.getMainLooper()).post {
                    runCatching {
                        appContext.startActivity(Intent.createChooser(intent, "Save all documents to Google Drive")
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
        }.start()
    }
}
