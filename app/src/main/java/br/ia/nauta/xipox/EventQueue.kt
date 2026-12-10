package br.ia.nauta.xipox

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal data class QueuedEvent(val id: String, val payload: String, val attempts: Int)

internal class EventQueue(context: Context, private val crypto: CryptoBox = CryptoBox()) :
    SQLiteOpenHelper(context, "xipox-events.db", null, 1) {
    override fun onCreate(database: SQLiteDatabase) {
        database.execSQL(
            """
            CREATE TABLE events (
                id TEXT PRIMARY KEY,
                payload_cipher TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                attempts INTEGER NOT NULL DEFAULT 0,
                last_error TEXT
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(database: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun enqueue(event: CollectorEvent): Boolean {
        val values =
            ContentValues().apply {
                put("id", event.eventId)
                put("payload_cipher", crypto.encrypt(event.toJson()))
                put("created_at", System.currentTimeMillis())
            }
        val inserted =
            writableDatabase.insertWithOnConflict(
                "events",
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE,
            )
        writableDatabase.execSQL(
            "DELETE FROM events WHERE id IN (SELECT id FROM events ORDER BY created_at DESC LIMIT -1 OFFSET 500)",
        )
        return inserted != -1L
    }

    fun next(limit: Int = 20): List<QueuedEvent> {
        val result = mutableListOf<QueuedEvent>()
        val corrupt = mutableListOf<String>()
        readableDatabase
            .query(
                "events",
                arrayOf("id", "payload_cipher", "attempts"),
                null,
                null,
                null,
                null,
                "created_at ASC",
                limit.coerceIn(1, 20).toString(),
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0)
                    try {
                        result += QueuedEvent(id, crypto.decrypt(cursor.getString(1)), cursor.getInt(2))
                    } catch (_: Exception) {
                        corrupt += id
                    }
                }
            }
        corrupt.forEach(::remove)
        return result
    }

    fun remove(id: String) {
        writableDatabase.delete("events", "id = ?", arrayOf(id))
    }

    fun markFailure(id: String, code: String) {
        writableDatabase.execSQL(
            "UPDATE events SET attempts = attempts + 1, last_error = ? WHERE id = ?",
            arrayOf(code.take(40), id),
        )
    }

    // Hora (do aparelho) em que o aviso mais antigo entrou na fila: o
    // servidor usa para ver aviso parado.
    fun oldestCreatedAt(): Long? {
        readableDatabase.rawQuery("SELECT MIN(created_at) FROM events", null).use { cursor ->
            return if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
        }
    }

    fun count(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM events", null).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }
}
