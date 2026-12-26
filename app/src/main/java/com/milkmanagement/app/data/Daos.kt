package com.milkmanagement.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ConsumerDao {
    @Query("SELECT * FROM consumers ORDER BY memberCode")
    fun observeAll(): Flow<List<Consumer>>

    @Query("SELECT * FROM consumers ORDER BY memberCode")
    suspend fun getAll(): List<Consumer>

    @Query("SELECT * FROM consumers WHERE memberCode = :code LIMIT 1")
    suspend fun findByCode(code: String): Consumer?

    @Query("SELECT memberCode FROM consumers")
    suspend fun allCodes(): List<String>

    @Insert
    suspend fun insert(consumer: Consumer): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(consumer: Consumer): Long

    @Update
    suspend fun update(consumer: Consumer)

    @Delete
    suspend fun delete(consumer: Consumer)
}

@Dao
interface MilkDao {
    @Query("SELECT * FROM milk_entries ORDER BY dateKey DESC, createdAt DESC")
    fun observeAll(): Flow<List<MilkEntry>>

    @Query("SELECT * FROM milk_entries")
    suspend fun getAll(): List<MilkEntry>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: MilkEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MilkEntry): Long

    @Delete
    suspend fun delete(entry: MilkEntry)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY dateKey DESC, createdAt DESC")
    fun observeAll(): Flow<List<Payment>>

    @Query("SELECT * FROM payments")
    suspend fun getAll(): List<Payment>

    @Insert
    suspend fun insert(payment: Payment): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(payment: Payment): Long

    @Delete
    suspend fun delete(payment: Payment)
}

@Dao
interface CustomFormatDao {
    @Query("SELECT * FROM custom_formats ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomFormat>>

    @Query("SELECT * FROM custom_formats ORDER BY createdAt DESC")
    suspend fun getAll(): List<CustomFormat>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(format: CustomFormat)

    @Delete
    suspend fun delete(format: CustomFormat)
}

@Dao
interface MonthlyReportDao {
    @Query("SELECT * FROM monthly_reports ORDER BY monthKey DESC, consumerId")
    fun observeAll(): Flow<List<MonthlyReport>>

    @Query("SELECT * FROM monthly_reports")
    suspend fun getAll(): List<MonthlyReport>

    @Query("SELECT * FROM monthly_reports WHERE monthKey = :monthKey")
    suspend fun getForMonth(monthKey: Long): List<MonthlyReport>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(report: MonthlyReport): Long

    @Query("DELETE FROM monthly_reports WHERE consumerId = :consumerId AND monthKey = :monthKey")
    suspend fun deleteFor(consumerId: Long, monthKey: Long)

    @Delete
    suspend fun delete(report: MonthlyReport)
}

@Dao
interface GeneratedDocumentDao {
    @Query("SELECT * FROM generated_documents ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<GeneratedDocument>>

    @Query(
        """SELECT id, title, fileName, formatKey, formatLabel, fileFormat, mimeType, createdAt
           FROM generated_documents ORDER BY createdAt DESC"""
    )
    fun observeMeta(): Flow<List<DocumentMeta>>

    @Query("SELECT * FROM generated_documents WHERE id = :id")
    suspend fun getById(id: String): GeneratedDocument?

    @Query("SELECT * FROM generated_documents ORDER BY createdAt DESC")
    suspend fun getAll(): List<GeneratedDocument>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(document: GeneratedDocument)

    @Delete
    suspend fun delete(document: GeneratedDocument)
}
