package com.milkmanagement.app.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.milkmanagement.app.data.AppDatabase
import com.milkmanagement.app.data.CenterAccount
import com.milkmanagement.app.data.Consumer
import com.milkmanagement.app.data.CustomFormat
import com.milkmanagement.app.data.DocumentMeta
import com.milkmanagement.app.data.GeneratedDocument
import com.milkmanagement.app.data.CsvImport
import com.milkmanagement.app.data.DateUtils
import com.milkmanagement.app.data.MilkEntry
import com.milkmanagement.app.data.MilkRepository
import com.milkmanagement.app.data.MonthlyReport
import com.milkmanagement.app.data.Payment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: MilkRepository,
    private val prefs: SharedPreferences,
    val centerAccount: CenterAccount,
) : ViewModel() {

    val centerId: Long get() = centerAccount.id
    val isOwner: Boolean get() = centerAccount.isOwner
    val databaseName: String get() = AppDatabase.dbNameFor(centerId)

    private val _language = MutableStateFlow(prefs.getString(KEY_LANGUAGE, null))
    val language: StateFlow<String?> = _language.asStateFlow()

    private val _ownerName = MutableStateFlow(
        centerAccount.ownerName.ifBlank {
            prefs.getString(KEY_OWNER_NAME, "N.MUTHUSAMY&8300128067") ?: "N.MUTHUSAMY&8300128067"
        }
    )
    val ownerName: StateFlow<String> = _ownerName.asStateFlow()

    private val _centerName = MutableStateFlow(
        centerAccount.centerName.ifBlank {
            prefs.getString(KEY_CENTER_NAME, "VRPD 119 KALPADAI") ?: "VRPD 119 KALPADAI"
        }
    )
    val centerName: StateFlow<String> = _centerName.asStateFlow()

    val consumers: StateFlow<List<Consumer>> = repository.consumers.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val entries: StateFlow<List<MilkEntry>> = repository.entries.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val payments: StateFlow<List<Payment>> = repository.payments.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val customFormats: StateFlow<List<CustomFormat>> = repository.customFormats.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val generatedDocuments: StateFlow<List<DocumentMeta>> = repository.generatedDocumentMeta.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val monthlyReports: StateFlow<List<MonthlyReport>> = repository.monthlyReports.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    // ---------------------------------------------------------- undo / redo
    /** One reversible save: undo reverses it, redo applies it again. */
    private class HistoryAction(
        val labelEn: String,
        val labelTa: String,
        val undo: suspend () -> Unit,
        val redo: suspend () -> Unit,
    )

    private val undoStack = ArrayDeque<HistoryAction>()
    private val redoStack = ArrayDeque<HistoryAction>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private fun pushHistory(action: HistoryAction) {
        undoStack.addLast(action)
        if (undoStack.size > 50) undoStack.removeFirst()
        redoStack.clear()
        _canUndo.value = true
        _canRedo.value = false
    }

    /** Reverses the most recent saved change (wrong entry, edit or delete). */
    fun undoLast() {
        val action = undoStack.removeLastOrNull() ?: return
        _canUndo.value = undoStack.isNotEmpty()
        viewModelScope.launch {
            runCatching { action.undo() }
            redoStack.addLast(action)
            _canRedo.value = true
            say("Undone: ${action.labelEn}.", "செயல்தவிர்க்கப்பட்டது: ${action.labelTa}.")
        }
    }

    /** Re-applies what undo reversed. */
    fun redoLast() {
        val action = redoStack.removeLastOrNull() ?: return
        _canRedo.value = redoStack.isNotEmpty()
        viewModelScope.launch {
            runCatching { action.redo() }
            undoStack.addLast(action)
            _canUndo.value = true
            say("Redone: ${action.labelEn}.", "மீண்டும் செயல்படுத்தப்பட்டது: ${action.labelTa}.")
        }
    }

    private fun say(english: String, tamil: String) {
        _message.value = if (_language.value == "ta") tamil else english
    }

    fun clearMessage() {
        _message.value = null
    }

    fun setLanguage(language: String) {
        prefs.edit().putString(KEY_LANGUAGE, language).apply()
        _language.value = language
    }

    fun setOwnerName(name: String) {
        val trimmed = name.trim()
        prefs.edit().putString(KEY_OWNER_NAME, trimmed).apply()
        _ownerName.value = trimmed
    }

    fun setCenterName(name: String) {
        val trimmed = name.trim()
        prefs.edit().putString(KEY_CENTER_NAME, trimmed).apply()
        _centerName.value = trimmed
    }

    fun addConsumer(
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
    ) = viewModelScope.launch {
        try {
            val saved = repository.addConsumer(
                name, phone, address, bankName, branchName,
                accountHolder, accountNo, ifsc, rate, memberCode, nameTa,
            )
            pushHistory(
                HistoryAction(
                    labelEn = "member add (${saved.memberCode})",
                    labelTa = "உறுப்பினர் சேர்ப்பு (${saved.memberCode})",
                    undo = { repository.deleteConsumer(saved) },
                    redo = { repository.insertConsumer(saved) },
                )
            )
            say("Member added.", "உறுப்பினர் சேர்க்கப்பட்டார்.")
        } catch (e: Exception) {
            if (e is IllegalStateException && e.message == "duplicate_code") {
                say(
                    "That member number already exists.",
                    "அந்த உறுப்பினர் எண் ஏற்கனவே உள்ளது.",
                )
            } else {
                say("Could not add member.", "உறுப்பினரைச் சேர்க்க முடியவில்லை.")
            }
        }
    }

    fun updateConsumer(consumer: Consumer) = viewModelScope.launch {
        try {
            val previous = consumers.value.firstOrNull { it.id == consumer.id }
            repository.updateConsumer(consumer)
            if (previous != null && previous != consumer) {
                pushHistory(
                    HistoryAction(
                        labelEn = "member edit (${consumer.memberCode})",
                        labelTa = "உறுப்பினர் திருத்தம் (${consumer.memberCode})",
                        undo = { repository.updateConsumer(previous) },
                        redo = { repository.updateConsumer(consumer) },
                    )
                )
            }
            say("Member updated.", "உறுப்பினர் திருத்தப்பட்டார்.")
        } catch (e: Exception) {
            say("Could not update member.", "உறுப்பினரைத் திருத்த முடியவில்லை.")
        }
    }

    fun deleteConsumer(consumer: Consumer) = viewModelScope.launch {
        val removedEntries = entries.value.filter { it.consumerId == consumer.id }
        val removedPayments = payments.value.filter { it.consumerId == consumer.id }
        val removedReports = monthlyReports.value.filter { it.consumerId == consumer.id }
        repository.deleteConsumer(consumer)
        pushHistory(
            HistoryAction(
                labelEn = "member delete (${consumer.memberCode})",
                labelTa = "உறுப்பினர் நீக்கம் (${consumer.memberCode})",
                undo = {
                    repository.insertConsumer(consumer)
                    removedEntries.forEach { repository.insertEntry(it) }
                    removedPayments.forEach { repository.insertPayment(it) }
                    removedReports.forEach { repository.saveMonthlyReport(it) }
                },
                redo = { repository.deleteConsumer(consumer) },
            )
        )
        say("Member deleted.", "உறுப்பினர் நீக்கப்பட்டார்.")
    }

    fun addEntry(
        consumerId: Long,
        session: String,
        litres: Double,
        rate: Double,
        dateKey: Long = DateUtils.todayKey(),
        billImagePath: String? = null,
        onDone: () -> Unit,
    ) = viewModelScope.launch {
        val saved = repository.addEntry(
            consumerId = consumerId,
            dateKey = dateKey,
            session = session,
            litres = litres,
            rate = rate,
            billImagePath = billImagePath,
        )
        if (saved != null) {
            pushHistory(
                HistoryAction(
                    labelEn = "milk entry",
                    labelTa = "பால் பதிவு",
                    undo = { repository.deleteEntry(saved) },
                    redo = { repository.insertEntry(saved) },
                )
            )
            say("Milk entry saved.", "பால் விவரம் சேமிக்கப்பட்டது.")
            onDone()
        } else {
            say(
                "This member already has an entry for this session today.",
                "இந்த உறுப்பினருக்கு இன்று இந்த நேரத்தில் ஏற்கனவே பதிவு உள்ளது."
            )
        }
    }

    fun deleteEntry(entry: MilkEntry) = viewModelScope.launch {
        repository.deleteEntry(entry)
        pushHistory(
            HistoryAction(
                labelEn = "entry delete",
                labelTa = "பதிவு நீக்கம்",
                undo = { repository.insertEntry(entry) },
                redo = { repository.deleteEntry(entry) },
            )
        )
        say("Entry deleted.", "பதிவு நீக்கப்பட்டது.")
    }

    /** Saves a member's monthly totals (litres + amount) for one month. */
    fun saveMonthlyReport(consumerId: Long, monthKey: Long, litres: Double, amount: Double) =
        viewModelScope.launch {
            try {
                val previous = monthlyReports.value.find {
                    it.consumerId == consumerId && it.monthKey == monthKey
                }
                val next = MonthlyReport(
                    consumerId = consumerId,
                    monthKey = monthKey,
                    litres = litres,
                    amount = amount,
                )
                repository.saveMonthlyReport(next)
                pushHistory(
                    HistoryAction(
                        labelEn = "monthly report",
                        labelTa = "மாதாந்திர அறிக்கை",
                        undo = {
                            if (previous != null) repository.saveMonthlyReport(previous)
                            else repository.deleteMonthlyReport(consumerId, monthKey)
                        },
                        redo = { repository.saveMonthlyReport(next) },
                    )
                )
                say("Monthly report saved.", "மாதாந்திர அறிக்கை சேமிக்கப்பட்டது.")
            } catch (e: Exception) {
                say("Could not save monthly report.", "மாதாந்திர அறிக்கையைச் சேமிக்க முடியவில்லை.")
            }
        }

    /** Saves several members' monthly totals in one undoable step (photo scan flow). */
    fun saveMonthlyReports(reports: List<MonthlyReport>) = viewModelScope.launch {
        if (reports.isEmpty()) return@launch
        try {
            val previous = reports.map { next ->
                monthlyReports.value.find {
                    it.consumerId == next.consumerId && it.monthKey == next.monthKey
                }
            }
            reports.forEach { repository.saveMonthlyReport(it) }
            pushHistory(
                HistoryAction(
                    labelEn = "monthly reports (${reports.size} members)",
                    labelTa = "மாதாந்திர அறிக்கைகள் (${reports.size} உறுப்பினர்)",
                    undo = {
                        previous.forEachIndexed { index, old ->
                            val next = reports[index]
                            if (old != null) repository.saveMonthlyReport(old)
                            else repository.deleteMonthlyReport(next.consumerId, next.monthKey)
                        }
                    },
                    redo = { reports.forEach { repository.saveMonthlyReport(it) } },
                )
            )
            say(
                "Monthly report saved for ${reports.size} member(s).",
                "${reports.size} உறுப்பினருக்கு மாதாந்திர அறிக்கை சேமிக்கப்பட்டது.",
            )
        } catch (e: Exception) {
            say("Could not save monthly report.", "மாதாந்திர அறிக்கையைச் சேமிக்க முடியவில்லை.")
        }
    }

    fun deleteMonthlyReport(consumerId: Long, monthKey: Long) = viewModelScope.launch {
        val previous = monthlyReports.value.find {
            it.consumerId == consumerId && it.monthKey == monthKey
        }
        repository.deleteMonthlyReport(consumerId, monthKey)
        if (previous != null) {
            pushHistory(
                HistoryAction(
                    labelEn = "monthly report clear",
                    labelTa = "மாதாந்திர அறிக்கை நீக்கம்",
                    undo = { repository.saveMonthlyReport(previous) },
                    redo = { repository.deleteMonthlyReport(consumerId, monthKey) },
                )
            )
        }
    }

    fun addPayment(consumerId: Long, amount: Double, note: String) = viewModelScope.launch {
        val saved = repository.addPayment(consumerId, amount, DateUtils.todayKey(), note)
        pushHistory(
            HistoryAction(
                labelEn = "payment",
                labelTa = "பணம் சேமிப்பு",
                undo = { repository.deletePayment(saved) },
                redo = { repository.insertPayment(saved) },
            )
        )
        say("Payment saved.", "பணம் சேமிக்கப்பட்டது.")
    }

    fun deletePayment(payment: Payment) = viewModelScope.launch {
        repository.deletePayment(payment)
        pushHistory(
            HistoryAction(
                labelEn = "payment delete",
                labelTa = "பணம் நீக்கம்",
                undo = { repository.insertPayment(payment) },
                redo = { repository.deletePayment(payment) },
            )
        )
        say("Payment deleted.", "பணம் நீக்கப்பட்டது.")
    }

    fun importMembers(csvText: String) = viewModelScope.launch {
        val rows = CsvImport.parse(csvText)
        if (rows.isEmpty()) {
            say(
                "No member rows found in the file.",
                "கோப்பில் உறுப்பினர் விவரங்கள் இல்லை."
            )
            return@launch
        }
        val (imported, skipped) = repository.importConsumers(rows)
        say(
            "Imported $imported members, skipped $skipped.",
            "$imported உறுப்பினர்கள் சேர்க்கப்பட்டனர், $skipped தவிர்க்கப்பட்டனர்."
        )
    }

    fun saveCustomFormat(format: CustomFormat) = viewModelScope.launch {
        try {
            repository.saveCustomFormat(format)
            say("New format saved.", "புதிய வடிவம் சேமிக்கப்பட்டது.")
        } catch (e: Exception) {
            say("Could not save format.", "வடிவத்தைச் சேமிக்க முடியவில்லை.")
        }
    }

    fun deleteCustomFormat(format: CustomFormat) = viewModelScope.launch {
        repository.deleteCustomFormat(format)
        say("Format deleted.", "வடிவம் நீக்கப்பட்டது.")
    }

    suspend fun saveGeneratedDocument(document: GeneratedDocument) {
        try {
            repository.saveGeneratedDocument(document)
        } catch (e: Exception) {
            say("Could not save document.", "ஆவணத்தைச் சேமிக்க முடியவில்லை.")
        }
    }

    suspend fun loadGeneratedDocument(id: String): GeneratedDocument? =
        repository.getGeneratedDocument(id)

    fun deleteGeneratedDocument(document: DocumentMeta) = viewModelScope.launch {
        try {
            repository.deleteGeneratedDocumentById(document.id)
            say("Document deleted.", "ஆவணம் நீக்கப்பட்டது.")
        } catch (e: Exception) {
            say("Could not delete document.", "ஆவணத்தை நீக்க முடியவில்லை.")
        }
    }

    companion object {
        private const val KEY_LANGUAGE = "language"
        private const val KEY_OWNER_NAME = "owner_name"
        private const val KEY_CENTER_NAME = "center_name"

        fun factory(context: Context, center: CenterAccount): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MainViewModel(
                    MilkRepository(AppDatabase.get(context, center.id)),
                    context.getSharedPreferences("milk_prefs", Context.MODE_PRIVATE),
                    center,
                )
            }
        }
    }
}
