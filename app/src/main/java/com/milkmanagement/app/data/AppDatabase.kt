package com.milkmanagement.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Consumer::class,
        MilkEntry::class,
        Payment::class,
        CustomFormat::class,
        GeneratedDocument::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun consumerDao(): ConsumerDao
    abstract fun milkDao(): MilkDao
    abstract fun paymentDao(): PaymentDao
    abstract fun customFormatDao(): CustomFormatDao
    abstract fun generatedDocumentDao(): GeneratedDocumentDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE milk_entries ADD COLUMN billImagePath TEXT")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE consumers ADD COLUMN accountHolder TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE consumers ADD COLUMN branchName TEXT NOT NULL DEFAULT 'KACHIRAPALAYAM'")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS custom_formats (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        photoPaths TEXT NOT NULL,
                        headersCsv TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS generated_documents (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        fileName TEXT NOT NULL,
                        formatKey TEXT NOT NULL,
                        formatLabel TEXT NOT NULL,
                        fileFormat TEXT NOT NULL,
                        mimeType TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        fileBytes BLOB NOT NULL
                    )""".trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_generated_documents_createdAt ON generated_documents(createdAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_generated_documents_formatKey ON generated_documents(formatKey)")
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "milk_manager.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build().also { instance = it }
            }

        /** Flushes WAL frames into the main database file before copying it for a backup. */
        fun checkpoint() {
            synchronized(this) {
                instance?.openHelper?.writableDatabase?.execSQL("PRAGMA wal_checkpoint(TRUNCATE)")
            }
        }

        /** Closes the open database (used before restoring a backup file). */
        fun closeDatabase() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }
    }
}
