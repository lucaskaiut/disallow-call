package expo.modules.callblocker

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import android.provider.ContactsContract

data class BlockedCall(
  val id: Long,
  val number: String?,
  val name: String?,
  val timestamp: Long,
  val source: String
) {
  fun toMap(): Map<String, Any?> = mapOf(
    "id" to id.toDouble(),
    "number" to number,
    "name" to name,
    "timestamp" to timestamp.toDouble(),
    "source" to source
  )
}

/** Registro local (SQLite) das chamadas bloqueadas. */
class BlockedCallStore private constructor(context: Context) :
  SQLiteOpenHelper(context, "blocked_calls.db", null, 1) {

  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL(
      """
      CREATE TABLE blocked_calls (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        number TEXT,
        name TEXT,
        timestamp INTEGER NOT NULL,
        source TEXT NOT NULL
      )
      """.trimIndent()
    )
    db.execSQL("CREATE INDEX idx_blocked_calls_ts ON blocked_calls(timestamp DESC)")
  }

  override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

  fun insert(number: String?, name: String?, source: String): BlockedCall {
    val now = System.currentTimeMillis()
    val values = ContentValues().apply {
      put("number", number)
      put("name", name)
      put("timestamp", now)
      put("source", source)
    }
    val id = writableDatabase.insert("blocked_calls", null, values)
    return BlockedCall(id, number, name, now, source)
  }

  fun list(limit: Int): List<BlockedCall> {
    val result = mutableListOf<BlockedCall>()
    readableDatabase.query(
      "blocked_calls", arrayOf("id", "number", "name", "timestamp", "source"),
      null, null, null, null, "timestamp DESC", limit.toString()
    ).use { c ->
      while (c.moveToNext()) {
        result += BlockedCall(
          c.getLong(0),
          if (c.isNull(1)) null else c.getString(1),
          if (c.isNull(2)) null else c.getString(2),
          c.getLong(3),
          c.getString(4)
        )
      }
    }
    return result
  }

  fun delete(id: Long) {
    writableDatabase.delete("blocked_calls", "id = ?", arrayOf(id.toString()))
  }

  fun clear() {
    writableDatabase.delete("blocked_calls", null, null)
  }

  companion object {
    @Volatile private var instance: BlockedCallStore? = null

    fun get(context: Context): BlockedCallStore =
      instance ?: synchronized(this) {
        instance ?: BlockedCallStore(context.applicationContext).also { instance = it }
      }
  }
}

object ContactLookup {
  /** Nome do contato para o número, se houver permissão READ_CONTACTS. */
  fun nameFor(context: Context, number: String?): String? {
    if (number.isNullOrBlank()) return null
    if (context.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
      return null
    }
    return try {
      val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
      context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)
        ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (_: Exception) {
      null
    }
  }
}

/** Repassa ao módulo JS (se estiver vivo) cada chamada bloqueada. */
object BlockedCallEvents {
  @Volatile var listener: ((BlockedCall) -> Unit)? = null

  fun record(context: Context, number: String?, source: String) {
    Thread {
      val name = ContactLookup.nameFor(context, number)
      val call = BlockedCallStore.get(context).insert(number, name, source)
      listener?.invoke(call)
    }.start()
  }
}
