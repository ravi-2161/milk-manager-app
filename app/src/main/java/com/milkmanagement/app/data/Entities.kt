package com.milkmanagement.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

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
