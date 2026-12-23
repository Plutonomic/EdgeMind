package com.edgemind.assist

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** On-device log of captured notifications (kept 3 days). Never leaves the phone unless the user allows cloud digests. */
class NotifStore private constructor(context: Context) :
    SQLiteOpenHelper(context, "notifications.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE n (key TEXT PRIMARY KEY, pkg TEXT, app TEXT, title TEXT, text TEXT,
            time INTEGER, category TEXT, importance TEXT, reason TEXT)""")
        db.execSQL("CREATE INDEX n_time ON n(time)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    /** Upsert by key: a chat notification that updates keeps one row with its latest text. */
    fun put(item: NotifItem) {
        writableDatabase.insertWithOnConflict("n", null, ContentValues().apply {
            put("key", item.key); put("pkg", item.pkg); put("app", item.app)
            put("title", item.title); put("text", item.text); put("time", item.time)
            put("category", item.category); put("importance", item.importance.name); put("reason", item.reason)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun since(time: Long, limit: Int = 500): List<NotifItem> =
        readableDatabase.rawQuery("SELECT * FROM n WHERE time >= ? ORDER BY time DESC LIMIT $limit", arrayOf(time.toString())).use { c ->
            buildList {
                while (c.moveToNext()) add(NotifItem(
                    key = c.getString(0), pkg = c.getString(1), app = c.getString(2), title = c.getString(3),
                    text = c.getString(4), time = c.getLong(5), category = c.getString(6),
                    importance = runCatching { Importance.valueOf(c.getString(7)) }.getOrDefault(Importance.NORMAL),
                    reason = c.getString(8).orEmpty(),
                ))
            }
        }

    fun prune(olderThan: Long) = writableDatabase.delete("n", "time < ?", arrayOf(olderThan.toString()))

    fun clear() = writableDatabase.delete("n", null, null)

    companion object {
        @Volatile private var instance: NotifStore? = null
        fun get(context: Context) = instance ?: synchronized(this) {
            instance ?: NotifStore(context.applicationContext).also { instance = it }
        }
    }
}
