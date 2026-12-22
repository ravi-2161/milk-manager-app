package com.milkmanagement.app.data

import java.util.Locale
import kotlinx.coroutines.flow.Flow

class MilkRepository(private val db: AppDatabase) {
    private val consumerDao = db.consumerDao()
    private val milkDao = db.milkDao()
    private val paymentDao = db.paymentDao()

    val consumers: Flow<List<Consumer>> = consumerDao.observeAll()
    val entries: Flow<List<MilkEntry>> = milkDao.observeAll()
    val payments: Flow<List<Payment>> = paymentDao.observeAll()

    suspend fun addConsumer(
        name: String,
        phone: String,
        address: String,
        bankName: String,
        accountNo: String,
        ifsc: String,
        rate: Double,
    ): Long {
        val maxCode = consumerDao.allCodes()
            .mapNotNull { it.removePrefix("M").toIntOrNull() }
            .maxOrNull() ?: 0
        val memberCode = String.format(Locale.US, "M%03d", maxCode + 1)
        return consumerDao.insert(
            Consumer(
                memberCode = memberCode,
                name = name,
                phone = phone,
                address = address,
                bankName = bankName,
                accountNo = accountNo,
                ifsc = ifsc,
                rate = rate,
            )
        )
    }

    suspend fun updateConsumer(consumer: Consumer) = consumerDao.update(consumer)

    suspend fun deleteConsumer(consumer: Consumer) = consumerDao.delete(consumer)

    /** Returns true when saved, false when the same member/date/session already exists. */
    suspend fun addEntry(
        consumerId: Long,
        dateKey: Long,
        session: String,
        litres: Double,
        rate: Double,
        billImagePath: String? = null,
    ): Boolean =
        try {
            milkDao.insert(
                MilkEntry(
                    consumerId = consumerId,
                    dateKey = dateKey,
                    session = session,
                    litres = litres,
                    rate = rate,
                    amount = litres * rate,
                    billImagePath = billImagePath,
                )
            )
            true
        } catch (_: Exception) {
            false
        }

    suspend fun deleteEntry(entry: MilkEntry) = milkDao.delete(entry)

    suspend fun addPayment(consumerId: Long, amount: Double, dateKey: Long, note: String) =
        paymentDao.insert(
            Payment(
                consumerId = consumerId,
                amount = amount,
                dateKey = dateKey,
                note = note,
            )
        )

    suspend fun deletePayment(payment: Payment) = paymentDao.delete(payment)
}
