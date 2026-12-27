package com.milkmanagement.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File

@Database(
    entities = [
        Consumer::class,
        MilkEntry::class,
        Payment::class,
        CustomFormat::class,
        GeneratedDocument::class,
        MonthlyReport::class,
    ],
    version = 7,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun consumerDao(): ConsumerDao
    abstract fun milkDao(): MilkDao
    abstract fun paymentDao(): PaymentDao
    abstract fun customFormatDao(): CustomFormatDao
    abstract fun generatedDocumentDao(): GeneratedDocumentDao
    abstract fun monthlyReportDao(): MonthlyReportDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null
        private val instances = HashMap<Long, AppDatabase>()

        /** Each center has its own isolated Room database file. */
        fun dbNameFor(centerId: Long): String = "milk_c$centerId.db"

        private fun legacyCopy(context: Context, centerId: Long) {
            val target = context.getDatabasePath(dbNameFor(centerId))
            if (target.exists()) return
            val legacy = context.getDatabasePath("milk_manager.db")
            if (!legacy.exists()) return
            // Preserve an existing single-center installation as the owner's center (id 1).
            if (centerId != 1L) return
            for (suffix in listOf("", "-wal", "-shm")) {
                val from = File(legacy.path + suffix)
                if (from.exists()) from.copyTo(File(target.path + suffix), overwrite = true)
            }
        }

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

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `monthly_reports` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `consumerId` INTEGER NOT NULL,
                        `monthKey` INTEGER NOT NULL,
                        `litres` REAL NOT NULL,
                        `amount` REAL NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`consumerId`) REFERENCES `consumers`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_monthly_reports_consumerId_monthKey` " +
                        "ON `monthly_reports` (`consumerId`, `monthKey`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_monthly_reports_consumerId` " +
                        "ON `monthly_reports` (`consumerId`)"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE consumers ADD COLUMN nameTa TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE custom_formats ADD COLUMN sourceFormat TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE custom_formats ADD COLUMN columnsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE custom_formats ADD COLUMN paperSize TEXT NOT NULL DEFAULT 'A4'")
                db.execSQL("ALTER TABLE custom_formats ADD COLUMN orientation TEXT NOT NULL DEFAULT 'auto'")
                db.execSQL("ALTER TABLE custom_formats ADD COLUMN headerText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE custom_formats ADD COLUMN footerText TEXT NOT NULL DEFAULT ''")
            }
        }

        @JvmStatic
        fun get(context: Context, centerId: Long = 1L): AppDatabase =
            synchronized(this) {
                instances[centerId] ?: run {
                    legacyCopy(context.applicationContext, centerId)
                    Room.databaseBuilder(
                        context.applicationContext,
                        AppDatabase::class.java,
                        dbNameFor(centerId),
                    ).addMigrations(
                        MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6,
                        MIGRATION_6_7,
                    )
                        .build().also {
                            instances[centerId] = it
                            instance = it
                        }
                }
            }

        /** Flushes WAL frames into the main database file before copying it for a backup. */
        fun checkpoint(centerId: Long) {
            synchronized(this) {
                instances[centerId]?.openHelper?.writableDatabase
                    ?.execSQL("PRAGMA wal_checkpoint(TRUNCATE)")
            }
        }

        /** Closes the open database (used before restoring a backup file). */
        fun closeDatabase(centerId: Long) {
            synchronized(this) {
                instances.remove(centerId)?.close()
                if (instance == null || instances.isEmpty()) instance = null
            }
        }

        /** Closes and removes a deleted center's database files. */
        fun closeAndDelete(context: Context, centerId: Long) {
            synchronized(this) {
                instances.remove(centerId)?.close()
                val file = context.getDatabasePath(dbNameFor(centerId))
                for (suffix in listOf("", "-wal", "-shm", "-journal")) {
                    File(file.path + suffix).delete()
                }
            }
        }
    }
}
