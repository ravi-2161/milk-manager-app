package com.milkmanagement.app.docs

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Generates real PDF, Word (.docx) and Excel (.xlsx) files and prints/shares them. */
object DocumentGenerator {

    private fun documentsDir(context: Context): File =
        File(context.filesDir, "documents").apply { mkdirs() }

    private fun stamp(): String =
        java.text.SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(java.util.Date())

    private fun safeName(value: String): String =
        value.replace(Regex("[^A-Za-z0-9]+"), "-").trim('-').ifEmpty { "report" }

    // ---------------------------------------------------------------- PDF
    fun writePdf(
        context: Context,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
    ): File {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 32f
        val titlePaint = Paint().apply {
            textSize = 16f
            isFakeBoldText = true
            color = android.graphics.Color.BLACK
        }
        val textPaint = Paint().apply {
            textSize = 10f
            color = android.graphics.Color.BLACK
        }
        val headerPaint = Paint().apply {
            textSize = 10f
            isFakeBoldText = true
            color = android.graphics.Color.BLACK
        }

        val columns = headers.size.coerceAtLeast(1)
        val columnWidth = (pageWidth - margin * 2) / columns

        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        var canvas = page.canvas
        var y = margin + 20f

        canvas.drawText(title, margin, y, titlePaint)
        y += 20f
        canvas.drawText(subtitle, margin, y, textPaint)
        y += 24f
        headers.forEachIndexed { index, header ->
            canvas.drawText(header, margin + index * columnWidth, y, headerPaint)
        }
        y += 6f
        canvas.drawLine(margin, y, pageWidth - margin, y, textPaint)
        y += 16f

        for (row in rows) {
            if (y > pageHeight - margin - 16f) {
                document.finishPage(page)
                pageNumber += 1
                page = document.startPage(
                    PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                )
                canvas = page.canvas
                y = margin + 20f
                headers.forEachIndexed { index, header ->
                    canvas.drawText(header, margin + index * columnWidth, y, headerPaint)
                }
                y += 6f
                canvas.drawLine(margin, y, pageWidth - margin, y, textPaint)
                y += 16f
            }
            row.forEachIndexed { index, cell ->
                canvas.drawText(cell, margin + index * columnWidth, y, textPaint)
            }
            y += 16f
        }

        document.finishPage(page)
        val file = File(documentsDir(context), "${safeName(title)}-${stamp()}.pdf")
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    // --------------------------------------------------------------- DOCX
    fun writeDocx(
        context: Context,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
    ): File {
        val body = StringBuilder()
        body.append(paragraph(title, bold = true, size = 32))
        body.append(paragraph(subtitle, bold = false, size = 20))
        body.append("<w:p/>")
        body.append("<w:tbl><w:tblPr><w:tblBorders>")
        for (edge in listOf("top", "left", "bottom", "right", "insideH", "insideV")) {
            body.append("<w:$edge w:val=\"single\" w:sz=\"4\" w:color=\"999999\"/>")
        }
        body.append("</w:tblBorders></w:tblPr>")
        body.append(tableRow(headers, bold = true))
        rows.forEach { body.append(tableRow(it, bold = false)) }
        body.append("</w:tbl>")

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$body<w:sectPr/></w:body></w:document>"""

        val entries = linkedMapOf(
            "[Content_Types].xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>""",
            "_rels/.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>""",
            "word/document.xml" to documentXml,
        )
        val file = File(documentsDir(context), "${safeName(title)}-${stamp()}.docx")
        zipTo(file, entries)
        return file
    }

    private fun paragraph(text: String, bold: Boolean, size: Int): String {
        val boldTag = if (bold) "<w:b/>" else ""
        return "<w:p><w:r><w:rPr>$boldTag<w:sz w:val=\"$size\"/></w:rPr><w:t xml:space=\"preserve\">${escapeXml(text)}</w:t></w:r></w:p>"
    }

    private fun tableRow(cells: List<String>, bold: Boolean): String {
        val boldTag = if (bold) "<w:b/>" else ""
        val cellXml = cells.joinToString("") { cell ->
            "<w:tc><w:p><w:r><w:rPr>$boldTag</w:rPr><w:t xml:space=\"preserve\">${escapeXml(cell)}</w:t></w:r></w:p></w:tc>"
        }
        return "<w:tr>$cellXml</w:tr>"
    }

    // --------------------------------------------------------------- XLSX
    fun writeXlsx(
        context: Context,
        title: String,
        headers: List<String>,
        rows: List<List<String>>,
        subtitle: String = "",
    ): File {
        val sheet = StringBuilder()
        sheet.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        var nextRow = 1
        sheet.append(sheetRow(nextRow++, listOf(title)))
        if (subtitle.isNotBlank()) sheet.append(sheetRow(nextRow++, listOf(subtitle)))
        sheet.append(sheetRow(nextRow++, headers))
        rows.forEach { row -> sheet.append(sheetRow(nextRow++, row)) }
        sheet.append("</sheetData></worksheet>")

        val entries = linkedMapOf(
            "[Content_Types].xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""",
            "_rels/.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
            "xl/workbook.xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="${escapeXml(title.take(28))}" sheetId="1" r:id="rId1"/></sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""",
            "xl/worksheets/sheet1.xml" to sheet.toString(),
        )
        val file = File(documentsDir(context), "${safeName(title)}-${stamp()}.xlsx")
        zipTo(file, entries)
        return file
    }

    private fun sheetRow(rowNumber: Int, cells: List<String>): String {
        val cellXml = cells.mapIndexed { index, value ->
            val ref = "${columnLetter(index)}$rowNumber"
            "<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${escapeXml(value)}</t></is></c>"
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

    // -------------------------------- Format 1: VRPD 119 Kalpadai Incentive Sheet
    /** Exact 9-column incentive sheet layout used by the primary document format. */
    private val format1Widths = floatArrayOf(34f, 52f, 94f, 168f, 102f, 76f, 106f, 76f, 86f)

    fun writeFormat1Pdf(
        context: Context,
        headerLines: List<String>,
        headers: List<String>,
        rows: List<List<String>>,
        totalRow: List<String>,
        fileStem: String,
    ): File {
        val document = PdfDocument()
        val pageWidth = 842
        val pageHeight = 595
        val margin = 24f
        val tableWidth = format1Widths.sum()
        val titlePaint = Paint().apply {
            textSize = 12f
            isFakeBoldText = true
            color = android.graphics.Color.BLACK
        }
        val linePaint = Paint().apply {
            textSize = 8.5f
            color = android.graphics.Color.BLACK
        }
        val headPaint = Paint().apply {
            textSize = 7.3f
            isFakeBoldText = true
            color = android.graphics.Color.BLACK
        }
        val bodyPaint = Paint().apply {
            textSize = 7.3f
            color = android.graphics.Color.BLACK
        }
        val boldPaint = Paint().apply {
            textSize = 7.3f
            isFakeBoldText = true
            color = android.graphics.Color.BLACK
        }
        val gridPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
            color = android.graphics.Color.BLACK
        }

        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        var canvas = page.canvas
        var y = margin + 12f
        var firstPage = true

        fun drawHeader(canvas: android.graphics.Canvas, top: Float): Float {
            var cy = top
            if (firstPage) {
                firstPage = false
                headerLines.getOrNull(0)?.let {
                    canvas.drawText(it, margin + tableWidth / 2f - titlePaint.measureText(it) / 2f, cy, titlePaint)
                }
                cy += 18f
                headerLines.getOrNull(1)?.let { canvas.drawText(it, margin, cy, linePaint) }
                headerLines.getOrNull(2)?.let {
                    canvas.drawText(it, margin + tableWidth * 0.55f, cy, linePaint)
                }
                cy += 18f
                headerLines.getOrNull(3)?.let {
                    canvas.drawText(it, margin + tableWidth / 2f - linePaint.measureText(it) / 2f, cy, linePaint)
                }
                cy += 18f
            }
            val maxLines = headers.indices.maxOfOrNull { i ->
                wrapLines(headers[i], headPaint, format1Widths.getOrElse(i) { 80f } - 6f, 3).size
            } ?: 1
            val bottom = cy + 8f + maxLines * 9f + 3f
            canvas.drawRect(margin, cy, margin + tableWidth, bottom, gridPaint)
            var x = margin
            format1Widths.indices.forEach { i ->
                if (i > 0) {
                    canvas.drawLine(x, cy, x, bottom, gridPaint)
                }
                val lines = wrapLines(
                    headers.getOrElse(i) { "" },
                    headPaint,
                    format1Widths[i] - 6f,
                    3,
                )
                lines.forEachIndexed { li, line ->
                    canvas.drawText(line, x + 3f, cy + 10f + li * 9f, headPaint)
                }
                x += format1Widths[i]
            }
            return bottom
        }

        fun drawRow(canvas: android.graphics.Canvas, top: Float, cells: List<String>, bold: Boolean): Float {
            val paint = if (bold) boldPaint else bodyPaint
            val linesPerCell = format1Widths.indices.map { i ->
                wrapLines(cells.getOrElse(i) { "" }, paint, format1Widths[i] - 6f, 4)
            }
            val maxLines = linesPerCell.maxOfOrNull { it.size } ?: 1
            val bottom = top + 7f + maxLines * 9f + 3f
            canvas.drawRect(margin, top, margin + tableWidth, bottom, gridPaint)
            var x = margin
            format1Widths.indices.forEach { i ->
                if (i > 0) canvas.drawLine(x, top, x, bottom, gridPaint)
                linesPerCell[i].forEachIndexed { li, line ->
                    canvas.drawText(line, x + 3f, top + 10f + li * 9f, paint)
                }
                x += format1Widths[i]
            }
            return bottom
        }

        y = drawHeader(canvas, y)
        for (row in rows) {
            if (y + 24f > pageHeight - margin) {
                document.finishPage(page)
                pageNumber += 1
                page = document.startPage(
                    PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                )
                canvas = page.canvas
                y = drawHeader(canvas, margin + 12f)
            }
            y = drawRow(canvas, y, row, bold = false)
        }
        if (y + 24f > pageHeight - margin) {
            document.finishPage(page)
            pageNumber += 1
            page = document.startPage(
                PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            )
            canvas = page.canvas
            y = drawHeader(canvas, margin + 12f)
        }
        drawRow(canvas, y, totalRow, bold = true)

        document.finishPage(page)
        val file = File(documentsDir(context), "${safeName(fileStem)}-${stamp()}.pdf")
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    private fun wrapLines(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        if (text.isBlank()) return listOf("")
        val out = mutableListOf<String>()
        var remaining = text.trim()
        while (remaining.isNotEmpty() && out.size < maxLines) {
            if (paint.measureText(remaining) <= maxWidth) {
                out.add(remaining)
                break
            }
            var cut = remaining.indices.lastOrNull { idx ->
                remaining[idx] == ' ' && paint.measureText(remaining.substring(0, idx)) <= maxWidth
            } ?: -1
            if (cut <= 0) {
                cut = paint.breakText(remaining, true, maxWidth, null).coerceAtLeast(1)
                out.add(remaining.substring(0, cut))
                remaining = remaining.substring(cut)
            } else {
                out.add(remaining.substring(0, cut))
                remaining = remaining.substring(cut + 1).trimStart()
            }
        }
        return out.ifEmpty { listOf("") }
    }

    fun writeFormat1Docx(
        context: Context,
        headerLines: List<String>,
        headers: List<String>,
        rows: List<List<String>>,
        totalRow: List<String>,
        fileStem: String,
    ): File {
        val body = StringBuilder()
        headerLines.forEachIndexed { index, line ->
            if (line.isNotBlank()) body.append(paragraph(line, bold = index == 0 || index == 3, size = 22))
        }
        body.append("<w:p/>")
        body.append("<w:tbl><w:tblPr><w:tblBorders>")
        for (edge in listOf("top", "left", "bottom", "right", "insideH", "insideV")) {
            body.append("<w:$edge w:val=\"single\" w:sz=\"4\" w:color=\"999999\"/>")
        }
        body.append("</w:tblBorders></w:tblPr>")
        body.append(tableRow(headers, bold = true))
        rows.forEach { body.append(tableRow(it, bold = false)) }
        body.append(tableRow(totalRow, bold = true))
        body.append("</w:tbl>")

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$body<w:sectPr><w:pgSz w:w="16838" w:h="11906" w:orient="landscape"/><w:pgMar w:top="720" w:right="720" w:bottom="720" w:left="720"/></w:sectPr></w:body></w:document>"""

        val entries = linkedMapOf(
            "[Content_Types].xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>""",
            "_rels/.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>""",
            "word/document.xml" to documentXml,
        )
        val file = File(documentsDir(context), "${safeName(fileStem)}-${stamp()}.docx")
        zipTo(file, entries)
        return file
    }

    fun writeFormat1Xlsx(
        context: Context,
        headerLines: List<String>,
        headers: List<String>,
        rows: List<List<String>>,
        totalRow: List<String>,
        fileStem: String,
    ): File {
        val sheet = StringBuilder()
        sheet.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cols>""")
        val colWidths = listOf(8, 10, 20, 46, 20, 16, 22, 20, 22)
        colWidths.forEachIndexed { i, width ->
            sheet.append("<col min=\"${i + 1}\" max=\"${i + 1}\" width=\"$width\" customWidth=\"1\"/>")
        }
        sheet.append("</cols><sheetData>")
        sheet.append(sheetRow(1, listOf(headerLines.getOrElse(0) { "" })))
        sheet.append(
            sheetRow(
                2,
                listOf(headerLines.getOrElse(1) { "" }) + listOf("", "", "", "") +
                    listOf(headerLines.getOrElse(2) { "" }),
            )
        )
        sheet.append(sheetRow(3, listOf("", "", "", headerLines.getOrElse(3) { "" })))
        sheet.append(sheetRow(5, headers))
        var nextRow = 6
        rows.forEach { sheet.append(sheetRow(nextRow++, it)) }
        sheet.append(sheetRow(nextRow, totalRow))
        sheet.append("</sheetData><mergeCells count=\"4\">")
        sheet.append("<mergeCell ref=\"A1:I1\"/><mergeCell ref=\"A2:E2\"/>")
        sheet.append("<mergeCell ref=\"F2:I2\"/><mergeCell ref=\"D3:H3\"/>")
        sheet.append("</mergeCells></worksheet>")

        val entries = linkedMapOf(
            "[Content_Types].xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""",
            "_rels/.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
            "xl/workbook.xml" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Incentive Sheet" sheetId="1" r:id="rId1"/></sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""",
            "xl/worksheets/sheet1.xml" to sheet.toString(),
        )
        val file = File(documentsDir(context), "${safeName(fileStem)}-${stamp()}.xlsx")
        zipTo(file, entries)
        return file
    }

    // ------------------------------------------------------------- helpers
    private fun zipTo(file: File, entries: Map<String, String>) {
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

    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }

    fun printPdf(context: Context, file: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                try {
                    file.inputStream().use { input ->
                        ParcelFileDescriptor.AutoCloseOutputStream(destination).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
