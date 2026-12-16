package com.dynasmon.breath

import android.app.Application
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.Json
import java.security.KeyStore
import java.security.SecureRandom
import java.time.*
import javax.crypto.*
import javax.crypto.spec.*

@Entity
data class Snapshot(@PrimaryKey val slot: Int = 1, val payload: ByteArray)
@Dao
interface VaultDao {
    @Query("SELECT * FROM Snapshot WHERE slot=1") suspend fun read(): Snapshot?
    @Upsert suspend fun save(row: Snapshot)
}
@Database(entities = [Snapshot::class], version = 1)
abstract class Vault : RoomDatabase() { abstract fun dao(): VaultDao }

object Codec {
    private const val alias = "breath.v1"
    @Synchronized fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return (store.getKey(alias,null) as? SecretKey) ?: KeyGenerator.getInstance("AES","AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build())
            generateKey()
        }
    }
    fun forget() = KeyStore.getInstance("AndroidKeyStore").apply { load(null); deleteEntry(alias) }
    fun seal(j: Journey, key: SecretKey) = Cipher.getInstance("AES/GCM/NoPadding").run {
        init(Cipher.ENCRYPT_MODE,key)
        iv + doFinal(Json.encodeToString(Journey.serializer(),j).toByteArray())
    }
    fun open(bytes: ByteArray, key: SecretKey): Journey = Cipher.getInstance("AES/GCM/NoPadding").run {
        init(Cipher.DECRYPT_MODE,key,GCMParameterSpec(128,bytes,0,12))
        Json.decodeFromString(Journey.serializer(),doFinal(bytes,12,bytes.size-12).decodeToString())
    }
    private fun derive(password: String, salt: ByteArray): SecretKey {
        require(password.length >= 10)
        val spec = PBEKeySpec(password.toCharArray(),salt,600000,256)
        return try { SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,"AES") }
            finally { spec.clearPassword() }
    }
    private val header = "BREATH01".toByteArray()
    fun backup(j: Journey,password: String): ByteArray {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return header + salt + seal(j,derive(password,salt))
    }
    fun restore(bytes: ByteArray,password: String,today: Long): Journey {
        require(bytes.size in 53..16777216 && bytes.take(8) == header.toList())
        val j = open(bytes.copyOfRange(24,bytes.size),derive(password,bytes.copyOfRange(8,24)))
        require(j.version == 1 && j.start in 0..today && (j.plan == null || j.plan in j.start..today+36500))
        require(j.pets.size in 1..2 && j.pets.all { it in 0..6 } && j.names.size == 7)
        require(j.limit in 0..4 && j.targets.values.all { it in 0..4 })
        require(j.entries.distinctBy { it.id }.size == j.entries.size)
        require(j.entries.all { it.day in 0..today+2 && it.sessions in 0..2 && ZoneId.of(it.zone).id.isNotEmpty() })
        return j.evaluate(today)
    }
}

class BreathApp : Application() {
    val db by lazy { Room.databaseBuilder(this,Vault::class.java,"breath.db").build() }
    val writer = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    suspend fun read() = db.dao().read()?.let { Codec.open(it.payload,Codec.key()) }
}

class Model(val app: Application, val clock: Clock) : AndroidViewModel(app) {
    constructor(app: Application): this(app, Clock.systemUTC())
    private val store = app as BreathApp
    val data = MutableStateFlow<Journey?>(null)
    val error = MutableStateFlow(false)
    val now = MutableStateFlow(clock.instant().atZone(ZoneId.systemDefault()))
    val today get() = now.value.toLocalDate().toEpochDay()
    var undo: Journey? = null
    private val queue = kotlinx.coroutines.channels.Channel<Pair<Journey,Boolean>>(kotlinx.coroutines.channels.Channel.UNLIMITED)
    init {
        viewModelScope.launch {
            runCatching {
                val j = withContext(Dispatchers.IO) { store.read() } ?: Journey(start=today)
                data.value = j
                update { it }
            }.onFailure { error.value = true }
        }
        store.writer.launch {
            for ((j,erase) in queue) runCatching {
                if (erase) {
                    store.db.clearAllTables()
                    store.getSharedPreferences("delivery",0).edit().clear().apply()
                    store.getSystemService(android.app.NotificationManager::class.java).cancelAll()
                    Codec.forget()
                }
                store.db.dao().save(Snapshot(payload=Codec.seal(j,Codec.key())))
            }.onSuccess { runCatching { refresh(store,j) } }.onFailure { error.value = true }
        }
    }
    override fun onCleared() { queue.close() }
    fun tick() {
        val before = today
        now.value = clock.instant().atZone(ZoneId.systemDefault())
        if (before != today) update { it }
    }
    fun update(remember: Boolean = false, erase: Boolean = false, change: (Journey)->Journey) {
        val old = data.value ?: return
        val j = change(old).evaluate(today)
        if (remember) undo = old
        if (erase) undo = null
        data.value = j
        queue.trySend(j to erase)
    }
    fun revert() {
        val prev = undo ?: return
        if (prev.id == data.value?.id) update { it.copy(entries=prev.entries) }
        undo = null
    }
    fun record(e: Entry) = update(true) { it.put(e) }
    fun event(kind: Kind): Entry {
        tick()
        val time = now.value
        return Entry(today,kind,instant=time.toInstant().toEpochMilli(),zone=time.zone.id)
    }
}
