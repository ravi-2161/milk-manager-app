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
