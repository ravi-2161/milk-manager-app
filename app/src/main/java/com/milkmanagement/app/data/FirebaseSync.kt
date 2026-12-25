package com.milkmanagement.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Firebase Authentication + Firestore cloud backup.
 *
 * Room stays the source of truth offline; this uploads a copy of every table
 * and can restore it on another device. Not a live two-way sync (that needs
 * stable UUIDs and conflict rules).
 */
class FirebaseSync(private val db: AppDatabase) {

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
        return firestore.collection("users").document(uid).collection("milk_manager")
    }

    private suspend fun writeItems(path: String, items: List<Pair<String, Map<String, Any?>>>) {
        val collection = root().document(path).collection("items")
        var index = 0
        while (index < items.size) {
            val batch = firestore.batch()
            val chunk = items.subList(index, minOf(index + 400, items.size))
            for ((id, data) in chunk) {
                batch.set(collection.document(id), data)
            }
            batch.commit().await()
            index += 400
        }
    }

    suspend fun uploadAll(): Triple<Int, Int, Int> {
        val consumers = db.consumerDao().getAll()
        val entries = db.milkDao().getAll()
        val payments = db.paymentDao().getAll()

        writeItems(
            "consumers",
            consumers.map { c ->
                c.id.toString() to mapOf(
                    "id" to c.id,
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
            entries.map { e ->
                e.id.toString() to mapOf(
                    "id" to e.id,
                    "consumerId" to e.consumerId,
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
            payments.map { p ->
                p.id.toString() to mapOf(
                    "id" to p.id,
                    "consumerId" to p.consumerId,
                    "amount" to p.amount,
                    "dateKey" to p.dateKey,
                    "note" to p.note,
                    "createdAt" to p.createdAt,
                )
            },
        )
        return Triple(consumers.size, entries.size, payments.size)
    }

    private suspend fun readItems(path: String): List<DocumentSnapshot> =
        root().document(path).collection("items").get().await().documents

    suspend fun downloadAll(): Triple<Int, Int, Int> {
        var consumers = 0
        var entries = 0
        var payments = 0

        for (doc in readItems("consumers")) {
            val id = doc.getLong("id") ?: continue
            db.consumerDao().upsert(
                Consumer(
                    id = id,
                    memberCode = doc.getString("memberCode") ?: continue,
                    name = doc.getString("name") ?: continue,
                    phone = doc.getString("phone") ?: "",
                    address = doc.getString("address") ?: "",
                    bankName = doc.getString("bankName")?.takeIf { it.isNotBlank() }
                        ?: "THE VILLUPURAM DIST.,CENTRAL CO-OP.BANK LTD.,",
                    branchName = doc.getString("branchName")?.takeIf { it.isNotBlank() }
                        ?: "KACHIRAPALAYAM",
                    accountHolder = doc.getString("accountHolder") ?: "",
                    accountNo = doc.getString("accountNo") ?: "",
                    ifsc = doc.getString("ifsc") ?: "",
                    rate = doc.getDouble("rate") ?: 40.0,
                    active = doc.getBoolean("active") ?: true,
                    joinedAt = doc.getLong("joinedAt") ?: System.currentTimeMillis(),
                )
            )
            consumers++
        }

        for (doc in readItems("milk_entries")) {
            val id = doc.getLong("id") ?: continue
            db.milkDao().upsert(
                MilkEntry(
                    id = id,
                    consumerId = doc.getLong("consumerId") ?: continue,
                    dateKey = doc.getLong("dateKey") ?: continue,
                    session = doc.getString("session") ?: continue,
                    litres = doc.getDouble("litres") ?: 0.0,
                    rate = doc.getDouble("rate") ?: 0.0,
                    amount = doc.getDouble("amount") ?: 0.0,
                    billImagePath = doc.getString("billImagePath"),
                    createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                )
            )
            entries++
        }

        for (doc in readItems("payments")) {
            val id = doc.getLong("id") ?: continue
            db.paymentDao().upsert(
                Payment(
                    id = id,
                    consumerId = doc.getLong("consumerId") ?: continue,
                    amount = doc.getDouble("amount") ?: 0.0,
                    dateKey = doc.getLong("dateKey") ?: continue,
                    note = doc.getString("note") ?: "",
                    createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                )
            )
            payments++
        }

        return Triple(consumers, entries, payments)
    }
}
