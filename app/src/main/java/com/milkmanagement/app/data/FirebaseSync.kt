package com.milkmanagement.app.data

import android.util.Base64
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class BackupResult(
    val consumers: Int = 0,
    val entries: Int = 0,
    val payments: Int = 0,
    val customFormats: Int = 0,
    val documents: Int = 0,
    val monthlyReports: Int = 0,
)

/**
 * Firebase Authentication + Firestore cloud backup.
 *
 * Room stays the source of truth offline; this uploads a copy of every table
 * and can restore it on another device. Not a live two-way sync (that needs
 * conflict rules across devices).
 *
 * Cloud document IDs are derived from stable natural keys (member code,
 * consumer + date + session, payment signature, UUID) instead of local numeric
 * primary keys, so two devices never overwrite each other's records and a
 * repeated upload/restore is idempotent.
 */
class FirebaseSync(
    private val db: AppDatabase,
    private val centerId: Long = 1L,
) {

    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    val email: String? get() = auth.currentUser?.email
    val signedIn: Boolean get() = auth.currentUser != null

    suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun signUp(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password).await()
    }

    fun signOut() = auth.signOut()

    private fun root(): CollectionReference {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        return firestore.collection("users").document(uid)
            .collection("centers").document("c$centerId").collection("milk_manager")
    }

    private fun safeKey(value: String): String =
        value.replace(Regex("[^A-Za-z0-9_-]"), "_").take(120)

    private fun num(doc: DocumentSnapshot, field: String, default: Double = 0.0): Double {
        val v = doc.get(field) ?: return default
        return when (v) {
            is Number -> v.toDouble()
            is String -> v.toDoubleOrNull() ?: default
            else -> default
        }
    }

    private fun longNum(doc: DocumentSnapshot, field: String, default: Long = 0L): Long {
        val v = doc.get(field) ?: return default
        return when (v) {
            is Number -> v.toLong()
            is String -> v.toLongOrNull() ?: default
            else -> default
        }
    }

    /** Uploads one collection and deletes cloud items that no longer exist locally. */
    private suspend fun writeItems(path: String, items: List<Pair<String, Map<String, Any?>>>) {
        val collection = root().document(path).collection("items")
        val keep = items.mapTo(HashSet()) { it.first }
        val existing = collection.get().await().documents.map { it.id }
        val stale = existing.filter { it !in keep }

        var index = 0
        while (index < items.size) {
            val batch = firestore.batch()
            for ((id, data) in items.subList(index, minOf(index + 400, items.size))) {
                batch.set(collection.document(id), data)
            }
            batch.commit().await()
            index += 400
        }
        index = 0
        while (index < stale.size) {
            val batch = firestore.batch()
            for (id in stale.subList(index, minOf(index + 400, stale.size))) {
                batch.delete(collection.document(id))
            }
            batch.commit().await()
            index += 400
        }
    }

    suspend fun uploadAll(): BackupResult {
        val consumerDao = db.consumerDao()
        val entryDao = db.milkDao()
        val paymentDao = db.paymentDao()
        val formatDao = db.customFormatDao()
        val documentDao = db.generatedDocumentDao()
        val monthlyReportDao = db.monthlyReportDao()

        val consumers = consumerDao.getAll()
        val entries = entryDao.getAll()
        val payments = paymentDao.getAll()
        val customFormats = formatDao.getAll()
        val documents = documentDao.getAll()
        val monthlyReports = monthlyReportDao.getAll()
        val codes = consumers.associateBy { it.id }

        writeItems(
            "consumers",
            consumers.map { c ->
                safeKey(c.memberCode) to mapOf(
                    "cloudId" to safeKey(c.memberCode),
                    "localId" to c.id,
                    "memberCode" to c.memberCode,
                    "name" to c.name,
                    "phone" to c.phone,
                    "address" to c.address,
                    "bankName" to c.bankName,
                    "branchName" to c.branchName,
                    "accountHolder" to c.accountHolder,
                    "accountNo" to c.accountNo,
                    "ifsc" to c.ifsc,
                    "rate" to c.rate,
                    "active" to c.active,
                    "joinedAt" to c.joinedAt,
                )
            },
        )
        writeItems(
            "milk_entries",
            entries.mapNotNull { e ->
                val code = codes[e.consumerId]?.memberCode ?: return@mapNotNull null
                val key = safeKey("${code}_${e.dateKey}_${e.session}")
                key to mapOf(
                    "cloudId" to key,
                    "consumerCode" to code,
                    "localConsumerId" to e.consumerId,
                    "dateKey" to e.dateKey,
                    "session" to e.session,
                    "litres" to e.litres,
                    "rate" to e.rate,
                    "amount" to e.amount,
                    "billImagePath" to e.billImagePath,
                    "createdAt" to e.createdAt,
                )
            },
        )
        writeItems(
            "payments",
            payments.mapNotNull { p ->
                val code = codes[p.consumerId]?.memberCode ?: return@mapNotNull null
                val key = safeKey("${code}_${p.dateKey}_${p.amount}_${p.createdAt}_${p.note}")
                key to mapOf(
                    "cloudId" to key,
                    "consumerCode" to code,
                    "localConsumerId" to p.consumerId,
                    "amount" to p.amount,
                    "dateKey" to p.dateKey,
                    "note" to p.note,
                    "createdAt" to p.createdAt,
                )
            },
        )
        writeItems(
            "custom_formats",
            customFormats.map { f ->
                safeKey(f.id) to mapOf(
                    "cloudId" to safeKey(f.id),
                    "id" to f.id,
                    "name" to f.name,
                    "photoPaths" to f.photoPaths,
                    "headersCsv" to f.headersCsv,
                    "notes" to f.notes,
                    "createdAt" to f.createdAt,
                )
            },
        )
        // Firestore caps a document at 1 MiB; skip oversized generated files so the
        // rest of the backup still succeeds (they remain safely in local Room).
        val uploadableDocs = documents.filter {
            it.fileBytes.size <= 700_000
        }
        writeItems(
            "generated_documents",
            uploadableDocs.map { d ->
                safeKey(d.id) to mapOf(
                    "cloudId" to safeKey(d.id),
                    "id" to d.id,
                    "title" to d.title,
                    "fileName" to d.fileName,
                    "formatKey" to d.formatKey,
                    "formatLabel" to d.formatLabel,
                    "fileFormat" to d.fileFormat,
                    "mimeType" to d.mimeType,
                    "createdAt" to d.createdAt,
                    "fileBytesBase64" to Base64.encodeToString(d.fileBytes, Base64.NO_WRAP),
                )
            },
        )
        writeItems(
            "monthly_reports",
            monthlyReports.mapNotNull { r ->
                val code = codes[r.consumerId]?.memberCode ?: return@mapNotNull null
                val key = safeKey("${code}_${r.monthKey}")
                key to mapOf(
                    "cloudId" to key,
                    "consumerCode" to code,
                    "localConsumerId" to r.consumerId,
                    "monthKey" to r.monthKey,
                    "litres" to r.litres,
                    "amount" to r.amount,
                    "updatedAt" to r.updatedAt,
                )
            },
        )
        return BackupResult(
            consumers = consumers.size,
            entries = entries.size,
            payments = payments.size,
            customFormats = customFormats.size,
            documents = uploadableDocs.size,
            monthlyReports = monthlyReports.size,
        )
    }

    private suspend fun readItems(path: String): List<DocumentSnapshot> =
        runCatching { root().document(path).collection("items").get().await().documents }
            .getOrDefault(emptyList())

    suspend fun downloadAll(): BackupResult {
        val consumerDao = db.consumerDao()
        val entryDao = db.milkDao()
        val paymentDao = db.paymentDao()
        val formatDao = db.customFormatDao()
        val documentDao = db.generatedDocumentDao()
        val monthlyReportDao = db.monthlyReportDao()

        var consumers = 0
        var entries = 0
        var payments = 0
        var customFormats = 0
        var documents = 0
        var monthlyReports = 0

        val localIdsByCode = HashMap<String, Long>()
        val codeByLegacyId = HashMap<Long, String>()
        for (c in consumerDao.getAll()) {
            localIdsByCode[c.memberCode] = c.id
            codeByLegacyId[c.id] = c.memberCode
        }

        // 1. Consumers first — entries and payments have foreign keys to them.
        for (doc in readItems("consumers")) {
            val code = doc.getString("memberCode") ?: continue
            val existing = consumerDao.findByCode(code)
            val rate = num(doc, "rate", 40.0)
            val joinedAt = longNum(doc, "joinedAt", System.currentTimeMillis())
            val restored = if (existing != null) {
                Consumer(
                    id = existing.id,
                    memberCode = code,
                    name = doc.getString("name") ?: existing.name,
                    phone = doc.getString("phone") ?: "",
                    address = doc.getString("address") ?: "",
                    bankName = doc.getString("bankName")?.takeIf { it.isNotBlank() }
                        ?: "THE VILLUPURAM DIST.,CENTRAL CO-OP.BANK LTD.,",
                    branchName = doc.getString("branchName")?.takeIf { it.isNotBlank() }
                        ?: "KACHIRAPALAYAM",
                    accountHolder = doc.getString("accountHolder") ?: "",
                    accountNo = doc.getString("accountNo") ?: "",
                    ifsc = doc.getString("ifsc") ?: "",
                    rate = rate,
                    active = doc.getBoolean("active") ?: true,
                    joinedAt = joinedAt,
                ).also { consumerDao.update(it) }
            } else {
                val created = Consumer(
                    id = 0,
                    memberCode = code,
                    name = doc.getString("name") ?: code,
                    phone = doc.getString("phone") ?: "",
                    address = doc.getString("address") ?: "",
                    bankName = doc.getString("bankName")?.takeIf { it.isNotBlank() }
                        ?: "THE VILLUPURAM DIST.,CENTRAL CO-OP.BANK LTD.,",
                    branchName = doc.getString("branchName")?.takeIf { it.isNotBlank() }
                        ?: "KACHIRAPALAYAM",
                    accountHolder = doc.getString("accountHolder") ?: "",
                    accountNo = doc.getString("accountNo") ?: "",
                    ifsc = doc.getString("ifsc") ?: "",
                    rate = rate,
                    active = doc.getBoolean("active") ?: true,
                    joinedAt = joinedAt,
                )
                created.copy(id = consumerDao.insert(created))
            }
            localIdsByCode[code] = restored.id
            consumers++
        }

        // 2. Custom formats and generated documents (no foreign keys).
        for (doc in readItems("custom_formats")) {
            val id = doc.getString("id")?.takeIf { it.isNotBlank() } ?: continue
            formatDao.upsert(
                CustomFormat(
                    id = id,
                    name = doc.getString("name") ?: continue,
                    photoPaths = doc.getString("photoPaths") ?: "",
                    headersCsv = doc.getString("headersCsv") ?: "",
                    notes = doc.getString("notes") ?: "",
                    createdAt = longNum(doc, "createdAt", System.currentTimeMillis()),
                )
            )
            customFormats++
        }
        for (doc in readItems("generated_documents")) {
            val id = doc.getString("id")?.takeIf { it.isNotBlank() } ?: continue
            val encoded = doc.getString("fileBytesBase64") ?: continue
            val bytes = runCatching { Base64.decode(encoded, Base64.NO_WRAP) }.getOrNull() ?: continue
            documentDao.upsert(
                GeneratedDocument(
                    id = id,
                    title = doc.getString("title") ?: continue,
                    fileName = doc.getString("fileName") ?: continue,
                    formatKey = doc.getString("formatKey") ?: "",
                    formatLabel = doc.getString("formatLabel") ?: "",
                    fileFormat = doc.getString("fileFormat") ?: "PDF",
                    mimeType = doc.getString("mimeType") ?: "application/pdf",
                    createdAt = longNum(doc, "createdAt", System.currentTimeMillis()),
                    fileBytes = bytes,
                )
            )
            documents++
        }

        // 3. Milk entries (unique on consumerId + dateKey + session makes retries idempotent).
        for (doc in readItems("milk_entries")) {
            val code = doc.getString("consumerCode")
                ?: doc.getLong("localConsumerId")?.let { codeByLegacyId[it] }
                ?: continue
            val consumerId = localIdsByCode[code] ?: continue
            val session = doc.getString("session") ?: continue
            val dateKey = longNum(doc, "dateKey", 0L)
            if (dateKey <= 0L) continue
            val litres = num(doc, "litres")
            val rate = num(doc, "rate")
            entryDao.upsert(
                MilkEntry(
                    id = 0,
                    consumerId = consumerId,
                    dateKey = dateKey,
                    session = session,
                    litres = litres,
                    rate = rate,
                    amount = num(doc, "amount", litres * rate),
                    billImagePath = doc.getString("billImagePath"),
                    createdAt = longNum(doc, "createdAt", System.currentTimeMillis()),
                )
            )
            entries++
        }

        // 3b. Monthly reports — unique on consumerId + monthKey makes retries idempotent.
        for (doc in readItems("monthly_reports")) {
            val code = doc.getString("consumerCode")
                ?: doc.getLong("localConsumerId")?.let { codeByLegacyId[it] }
                ?: continue
            val consumerId = localIdsByCode[code] ?: continue
            val monthKey = longNum(doc, "monthKey", 0L)
            if (monthKey <= 0L) continue
            monthlyReportDao.upsert(
                MonthlyReport(
                    id = 0,
                    consumerId = consumerId,
                    monthKey = monthKey,
                    litres = num(doc, "litres"),
                    amount = num(doc, "amount"),
                    updatedAt = longNum(doc, "updatedAt", System.currentTimeMillis()),
                )
            )
            monthlyReports++
        }

        // 4. Payments — skip exact duplicates so repeated retrieval never doubles entries.
        val existingPayments = paymentDao.getAll()
        for (doc in readItems("payments")) {
            val code = doc.getString("consumerCode")
                ?: doc.getLong("localConsumerId")?.let { codeByLegacyId[it] }
                ?: continue
            val consumerId = localIdsByCode[code] ?: continue
            val amount = num(doc, "amount")
            val dateKey = longNum(doc, "dateKey", 0L)
            val note = doc.getString("note") ?: ""
            val createdAt = longNum(doc, "createdAt", System.currentTimeMillis())
            if (existingPayments.any {
                it.consumerId == consumerId && it.amount == amount &&
                    it.dateKey == dateKey && it.note == note && it.createdAt == createdAt
            }) continue
            paymentDao.insert(
                Payment(
                    id = 0,
                    consumerId = consumerId,
                    amount = amount,
                    dateKey = dateKey,
                    note = note,
                    createdAt = createdAt,
                )
            )
            payments++
        }

        return BackupResult(consumers, entries, payments, customFormats, documents, monthlyReports)
    }
}
