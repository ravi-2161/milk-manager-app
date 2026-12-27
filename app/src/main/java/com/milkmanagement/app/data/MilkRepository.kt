package com.milkmanagement.app.data

import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MilkRepository(private val db: AppDatabase) {
    private val consumerDao = db.consumerDao()
    private val milkDao = db.milkDao()
    private val paymentDao = db.paymentDao()
    private val customFormatDao = db.customFormatDao()
    private val generatedDocumentDao = db.generatedDocumentDao()
    private val monthlyReportDao = db.monthlyReportDao()

    /** Members always come back ordered by member number (M1, M2 … M10). */
    val consumers: Flow<List<Consumer>> = consumerDao.observeAll().map { it.sortedByMemberNo() }
    val entries: Flow<List<MilkEntry>> = milkDao.observeAll()
    val payments: Flow<List<Payment>> = paymentDao.observeAll()
    val customFormats: Flow<List<CustomFormat>> = customFormatDao.observeAll()
    val generatedDocuments: Flow<List<GeneratedDocument>> = generatedDocumentDao.observeAll()
    val generatedDocumentMeta: Flow<List<DocumentMeta>> = generatedDocumentDao.observeMeta()
    val monthlyReports: Flow<List<MonthlyReport>> = monthlyReportDao.observeAll()

    /** Saves (or replaces) a member's monthly totals for one month. */
    suspend fun saveMonthlyReport(report: MonthlyReport) = monthlyReportDao.upsert(report)

    suspend fun deleteMonthlyReport(consumerId: Long, monthKey: Long) =
        monthlyReportDao.deleteFor(consumerId, monthKey)

    suspend fun getAllMonthlyReports(): List<MonthlyReport> = monthlyReportDao.getAll()

    suspend fun saveCustomFormat(format: CustomFormat) = customFormatDao.upsert(format)

    suspend fun deleteCustomFormat(format: CustomFormat) = customFormatDao.delete(format)

    suspend fun saveGeneratedDocument(document: GeneratedDocument) =
        generatedDocumentDao.upsert(document)

    suspend fun getGeneratedDocument(id: String): GeneratedDocument? =
        generatedDocumentDao.getById(id)

    suspend fun deleteGeneratedDocument(document: GeneratedDocument) =
        generatedDocumentDao.delete(document)

    suspend fun deleteGeneratedDocumentById(id: String) =
        generatedDocumentDao.getById(id)?.let { generatedDocumentDao.delete(it) }

    suspend fun addConsumer(
        name: String,
        phone: String,
        address: String,
        bankName: String,
        branchName: String,
        accountHolder: String,
        accountNo: String,
        ifsc: String,
        rate: Double,
        memberCode: String? = null,
        nameTa: String = "",
    ): Consumer {
        val existingCodes = consumerDao.allCodes()
        val supplied = memberCode?.trim()?.takeIf { it.isNotBlank() }
        if (supplied != null && existingCodes.any { it.equals(supplied, ignoreCase = true) }) {
            throw IllegalStateException("duplicate_code")
        }
        val code = supplied ?: run {
            val maxCode = existingCodes
                .mapNotNull { it.removePrefix("M").toIntOrNull() }
                .maxOrNull() ?: 0
            String.format(Locale.US, "M%03d", maxCode + 1)
        }
        val consumer = Consumer(
            memberCode = code,
            name = name,
            nameTa = nameTa,
            phone = phone,
            address = address,
            bankName = bankName,
            branchName = branchName,
            accountHolder = accountHolder,
            accountNo = accountNo,
            ifsc = ifsc,
            rate = rate,
        )
        val id = consumerDao.insert(consumer)
        return consumer.copy(id = id)
    }

    /** Re-inserts a previously deleted member with its original id (undo support). */
    suspend fun insertConsumer(consumer: Consumer): Long = consumerDao.insert(consumer)

    suspend fun updateConsumer(consumer: Consumer) = consumerDao.update(consumer)

    suspend fun deleteConsumer(consumer: Consumer) = consumerDao.delete(consumer)

    /** Returns the saved entry, or null when the same member/date/session already exists. */
    suspend fun addEntry(
        consumerId: Long,
        dateKey: Long,
        session: String,
        litres: Double,
        rate: Double,
        billImagePath: String? = null,
    ): MilkEntry? =
        try {
            val entry = MilkEntry(
                consumerId = consumerId,
                dateKey = dateKey,
                session = session,
                litres = litres,
                rate = rate,
                amount = litres * rate,
                billImagePath = billImagePath,
            )
            val id = milkDao.insert(entry)
            entry.copy(id = id)
        } catch (_: Exception) {
            null
        }

    /** Re-inserts a previously deleted entry with its original id (undo support). */
    suspend fun insertEntry(entry: MilkEntry): Long = milkDao.insert(entry)

    suspend fun deleteEntry(entry: MilkEntry) = milkDao.delete(entry)

    suspend fun addPayment(consumerId: Long, amount: Double, dateKey: Long, note: String): Payment {
        val payment = Payment(consumerId = consumerId, amount = amount, dateKey = dateKey, note = note)
        val id = paymentDao.insert(payment)
        return payment.copy(id = id)
    }

    /** Re-inserts a previously deleted payment with its original id (undo support). */
    suspend fun insertPayment(payment: Payment): Long = paymentDao.insert(payment)

    suspend fun deletePayment(payment: Payment) = paymentDao.delete(payment)

    /** Imports member rows, keeping given Member IDs and skipping duplicates. */
    suspend fun importConsumers(rows: List<CsvImport.MemberRow>): Pair<Int, Int> {
        var imported = 0
        var skipped = 0
        val existing = consumerDao.allCodes().toMutableSet()
        var nextNumber =
            (existing.mapNotNull { it.removePrefix("M").toIntOrNull() }.maxOrNull() ?: 0) + 1
        for (row in rows) {
            if (row.name.isBlank()) {
                skipped++
                continue
            }
            var code = row.memberCode?.trim()?.takeIf { it.isNotBlank() }
            if (code != null && code in existing) {
                skipped++
                continue
            }
            if (code == null) {
                code = String.format(java.util.Locale.US, "M%03d", nextNumber)
                nextNumber++
            }
            consumerDao.insert(
                Consumer(
                    memberCode = code,
                    name = row.name,
                    phone = row.phone,
                    address = row.address,
                    bankName = row.bankName,
                    branchName = row.branchName,
                    accountHolder = row.accountHolder,
                    accountNo = row.accountNo,
                    ifsc = row.ifsc,
                    rate = row.rate ?: 40.0,
                )
            )
            existing.add(code)
            imported++
        }
        return imported to skipped
    }
}
