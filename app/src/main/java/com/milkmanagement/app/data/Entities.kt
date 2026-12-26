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
