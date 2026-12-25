package com.milkmanagement.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import android.util.Base64

/**
 * One row per dairy center. Only the owner (first account created) can add,
 * change or remove center accounts; each center's business data lives in its
 * own Room database file so accounts are completely isolated.
 */
@Entity(
    tableName = "center_accounts",
    indices = [Index(value = ["centerName"], unique = true)],
)
data class CenterAccount(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val centerName: String,
    val passwordHash: String,
    val salt: String,
    val ownerName: String = "",
    val isOwner: Boolean = false,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface CenterAccountDao {
    @Query("SELECT * FROM center_accounts ORDER BY id")
    suspend fun getAll(): List<CenterAccount>

    @Query("SELECT * FROM center_accounts WHERE centerName = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): CenterAccount?

    @Query("SELECT * FROM center_accounts WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): CenterAccount?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(account: CenterAccount): Long

    @Update
    suspend fun update(account: CenterAccount)

    @Query("DELETE FROM center_accounts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(entities = [CenterAccount::class], version = 1, exportSchema = false)
abstract class CenterRegistryDatabase : RoomDatabase() {
    abstract fun accountDao(): CenterAccountDao

    companion object {
        @Volatile
        private var instance: CenterRegistryDatabase? = null

        fun get(context: Context): CenterRegistryDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CenterRegistryDatabase::class.java,
                    "center_accounts.db",
                ).addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("DROP INDEX IF EXISTS index_center_accounts_centerName")
                        db.execSQL(
                            "CREATE UNIQUE INDEX index_center_accounts_centerName " +
                                "ON center_accounts(centerName COLLATE NOCASE)"
                        )
                    }
                }).build().also { instance = it }
            }
    }
}

/** PBKDF2-HMAC-SHA256 password hashing (no third-party dependency, no plaintext passwords). */
object CenterAuth {
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH = 256

    fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hash(password: String, salt: String): String {
        val spec = PBEKeySpec(password.toCharArray(), Base64.decode(salt, Base64.NO_WRAP), ITERATIONS, KEY_LENGTH)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            Base64.encodeToString(factory.generateSecret(spec).encoded, Base64.NO_WRAP)
        } finally {
            spec.clearPassword()
        }
    }

    fun matches(password: String, account: CenterAccount): Boolean {
        val actual = Base64.decode(account.passwordHash, Base64.NO_WRAP)
        val candidate = Base64.decode(hash(password, account.salt), Base64.NO_WRAP)
        return actual.contentEquals(candidate)
    }
}

/** Owner-only center creation plus the active-center session. */
object CenterManager {
    private const val PREFS = "center_session"
    private const val KEY_ACTIVE_ID = "active_center_id"

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _accounts = MutableStateFlow<List<CenterAccount>>(emptyList())
    val accounts: StateFlow<List<CenterAccount>> = _accounts.asStateFlow()

    private val _activeId = MutableStateFlow<Long?>(null)
    private val _active = MutableStateFlow<CenterAccount?>(null)
    val active: StateFlow<CenterAccount?> = _active.asStateFlow()

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun publishActive() {
        _active.value = _activeId.value?.let { id -> _accounts.value.firstOrNull { it.id == id && it.active } }
    }

    suspend fun init(context: Context) {
        if (_ready.value) return
        refresh(context)
        val saved = prefs(context).getLong(KEY_ACTIVE_ID, -1L)
        if (saved > 0 && _accounts.value.any { it.id == saved && it.active }) {
            _activeId.value = saved
        }
        publishActive()
        _ready.value = true
    }

    suspend fun refresh(context: Context): List<CenterAccount> {
        val list = CenterRegistryDatabase.get(context).accountDao().getAll()
        _accounts.value = list
        publishActive()
        return list
    }

    suspend fun createOwner(context: Context, centerName: String, password: String, ownerName: String): CenterAccount {
        val dao = CenterRegistryDatabase.get(context).accountDao()
        require(dao.getAll().isEmpty()) { "Owner account already exists" }
        require(dao.findByName(centerName.trim()) == null) { "A center with this name already exists" }
        val salt = CenterAuth.newSalt()
        val id = dao.insert(
            CenterAccount(
                centerName = centerName.trim(),
                passwordHash = CenterAuth.hash(password, salt),
                salt = salt,
                ownerName = ownerName.trim(),
                isOwner = true,
            )
        )
        val account = dao.findById(id)!!
        refresh(context)
        signInAccount(context, account)
        return account
    }

    /** Owner only — creates a new center account and its isolated database record. */
    suspend fun createCenter(context: Context, centerName: String, password: String, ownerName: String): CenterAccount {
        val dao = CenterRegistryDatabase.get(context).accountDao()
        require(dao.getAll().any { it.isOwner }) { "Only the owner can create center accounts" }
        require(dao.findByName(centerName.trim()) == null) { "A center with this name already exists" }
        val salt = CenterAuth.newSalt()
        val id = dao.insert(
            CenterAccount(
                centerName = centerName.trim(),
                passwordHash = CenterAuth.hash(password, salt),
                salt = salt,
                ownerName = ownerName.trim(),
                isOwner = false,
            )
        )
        refresh(context)
        return dao.findById(id)!!
    }

    suspend fun signIn(context: Context, centerName: String, password: String): CenterAccount? {
        val account = CenterRegistryDatabase.get(context).accountDao().findByName(centerName.trim())
            ?: return null
        if (!account.active || !CenterAuth.matches(password, account)) return null
        signInAccount(context, account)
        return account
    }

    private fun signInAccount(context: Context, account: CenterAccount) {
        _activeId.value = account.id
        prefs(context).edit().putLong(KEY_ACTIVE_ID, account.id).apply()
        publishActive()
    }

    suspend fun changePassword(context: Context, account: CenterAccount, newPassword: String) {
        val salt = CenterAuth.newSalt()
        val updated = account.copy(passwordHash = CenterAuth.hash(newPassword, salt), salt = salt)
        CenterRegistryDatabase.get(context).accountDao().update(updated)
        refresh(context)
    }

    suspend fun setActive(context: Context, account: CenterAccount, enabled: Boolean) {
        CenterRegistryDatabase.get(context).accountDao().update(account.copy(active = enabled))
        refresh(context)
        if (!enabled && _activeId.value == account.id) signOut(context)
    }

    /** Deletes a non-owner center account and its isolated database files. */
    suspend fun deleteCenter(context: Context, account: CenterAccount) {
        require(!account.isOwner) { "Owner account cannot be deleted" }
        CenterRegistryDatabase.get(context).accountDao().deleteById(account.id)
        AppDatabase.closeAndDelete(context, account.id)
        if (_activeId.value == account.id) signOut(context)
        refresh(context)
    }

    fun signOut(context: Context) {
        prefs(context).edit().remove(KEY_ACTIVE_ID).apply()
        _activeId.value = null
        publishActive()
    }
}
