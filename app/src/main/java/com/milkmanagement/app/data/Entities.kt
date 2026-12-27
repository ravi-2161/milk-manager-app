package com.milkmanagement.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "consumers",
    indices = [Index(value = ["memberCode"], unique = true)]
)
data class Consumer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberCode: String,
    val name: String,
    /** Tamil spelling of the member's name; shown when the app language is Tamil. */
    val nameTa: String = "",
    val phone: String = "",
    val address: String = "",
    val bankName: String = "THE VILLUPURAM DIST.,CENTRAL CO-OP.BANK LTD.,",
    val branchName: String = "KACHIRAPALAYAM",
    val accountHolder: String = "",
    val accountNo: String = "",
    val ifsc: String = "",
    val rate: Double = 40.0,
    val active: Boolean = true,
    val joinedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "milk_entries",
    foreignKeys = [
        ForeignKey(
            entity = Consumer::class,
            parentColumns = ["id"],
            childColumns = ["consumerId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["consumerId"]),
        Index(value = ["consumerId", "dateKey", "session"], unique = true),
    ]
)
data class MilkEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val consumerId: Long,
    val dateKey: Long,
    val session: String,
    val litres: Double,
    val rate: Double,
    val amount: Double,
    val billImagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = Consumer::class,
            parentColumns = ["id"],
            childColumns = ["consumerId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["consumerId"])]
)
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val consumerId: Long,
    val amount: Double,
    val dateKey: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Member monthly totals entered on the Milk Entry "Monthly Report" tab.
 * Used by reports when a member has no daily entries for that month;
 * daily entries always win when both exist. No morning/evening session.
 */
@Entity(
    tableName = "monthly_reports",
    foreignKeys = [
        ForeignKey(
            entity = Consumer::class,
            parentColumns = ["id"],
            childColumns = ["consumerId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["consumerId"]),
        Index(value = ["consumerId", "monthKey"], unique = true),
    ]
)
data class MonthlyReport(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val consumerId: Long,
    val monthKey: Long,
    val litres: Double,
    val amount: Double,
    val updatedAt: Long = System.currentTimeMillis(),
)

/** User-defined format created from a photo — no automatic calculation is performed. */
@Entity(tableName = "custom_formats")
data class CustomFormat(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val photoPaths: String = "",
    val headersCsv: String = "",
    val notes: String = "",
    /** Built-in source when this record is a saved template, e.g. "MonthlyStatement". */
    val sourceFormat: String = "",
    /** Column layout of a saved template: "Heading~weight~shown" joined by ";". */
    val columnsCsv: String = "",
    val paperSize: String = "A4",
    val orientation: String = "auto",
    val headerText: String = "",
    val footerText: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

/** Every generated format document is stored in the local Room database. */
@Entity(
    tableName = "generated_documents",
    indices = [Index(value = ["createdAt"]), Index(value = ["formatKey"])]
)
data class GeneratedDocument(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val fileName: String,
    val formatKey: String,
    val formatLabel: String,
    val fileFormat: String,
    val mimeType: String,
    val createdAt: Long = System.currentTimeMillis(),
    val fileBytes: ByteArray = ByteArray(0),
)

/** Lightweight projection for the document list — avoids loading every BLOB into memory. */
data class DocumentMeta(
    val id: String,
    val title: String,
    val fileName: String,
    val formatKey: String,
    val formatLabel: String,
    val fileFormat: String,
    val mimeType: String,
    val createdAt: Long,
)

fun GeneratedDocument.meta(): DocumentMeta = DocumentMeta(
    id = id,
    title = title,
    fileName = fileName,
    formatKey = formatKey,
    formatLabel = formatLabel,
    fileFormat = fileFormat,
    mimeType = mimeType,
    createdAt = createdAt,
)

/** Splits a member code into digit / non-digit runs for natural ordering. */
private fun codeRuns(code: String): List<String> =
    Regex("\\d+|\\D+").findAll(code.trim().uppercase(java.util.Locale.US)).map { it.value }.toList()

/** Natural member-number comparison: M2 < M10, numbered codes before plain text codes. */
fun compareMemberCodes(a: String, b: String): Int {
    val ra = codeRuns(a)
    val rb = codeRuns(b)
    for (i in 0 until minOf(ra.size, rb.size)) {
        val x = ra[i]
        val y = rb[i]
        val xNum = x.first().isDigit()
        val yNum = y.first().isDigit()
        if (xNum && yNum) {
            val cmp = x.toLongOrNull()?.compareTo(y.toLongOrNull() ?: Long.MAX_VALUE)
                ?: x.compareTo(y)
            if (cmp != 0) return cmp
        } else if (xNum != yNum) {
            return if (xNum) -1 else 1
        } else {
            val cmp = x.compareTo(y)
            if (cmp != 0) return cmp
        }
    }
    return ra.size.compareTo(rb.size)
}

/** Members ordered by their member number (M1, M2 … M10, not M1, M10, M2). */
fun List<Consumer>.sortedByMemberNo(): List<Consumer> =
    sortedWith { a, b -> compareMemberCodes(a.memberCode, b.memberCode) }

/** Display name in the current app language, falling back to the saved name. */
fun memberDisplayName(language: String, name: String, nameTa: String): String =
    if (language == "ta" && nameTa.isNotBlank()) nameTa else name.ifBlank { nameTa }

/** Suggested next member number for the add form: M001, M002… (M + highest + 1). */
fun nextMemberCode(existing: List<Consumer>): String {
    val maxCode = existing
        .mapNotNull { it.memberCode.removePrefix("M").trim().toIntOrNull() }
        .maxOrNull() ?: 0
    return String.format(java.util.Locale.US, "M%03d", maxCode + 1)
}
