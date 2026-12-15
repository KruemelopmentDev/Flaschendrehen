package org.kruemelopment.de.flaschendrehen.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * 100 % schema-kompatibel zur bestehenden Aufgaben.db (default_table: ID, Aufgabe, Art),
 * aber ohne Cursor-Leaks und mit repariertem onUpgrade.
 */
class TaskDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS $TABLE_NAME (" +
                "$COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "$COL_TASK TEXT, " +
                "$COL_TYPE TEXT)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    fun getTasks(type: TaskType): List<CustomTask> {
        val result = mutableListOf<CustomTask>()
        readableDatabase.query(
            TABLE_NAME,
            arrayOf(COL_ID, COL_TASK, COL_TYPE),
            "$COL_TYPE = ?",
            arrayOf(type.dbValue),
            null,
            null,
            "$COL_ID ASC"
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(COL_ID)
            val taskIdx = cursor.getColumnIndexOrThrow(COL_TASK)
            val typeIdx = cursor.getColumnIndexOrThrow(COL_TYPE)
            while (cursor.moveToNext()) {
                val text = cursor.getString(taskIdx)?.trim().orEmpty()
                if (text.isNotEmpty()) {
                    result.add(
                        CustomTask(
                            id = cursor.getLong(idIdx),
                            text = text,
                            type = TaskType.fromDbValue(cursor.getString(typeIdx))
                        )
                    )
                }
            }
        }
        return result
    }

    fun countByType(type: TaskType): Int {
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM $TABLE_NAME WHERE $COL_TYPE = ?",
            arrayOf(type.dbValue)
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    fun insertTask(text: String, type: TaskType): Long {
        val values = ContentValues().apply {
            put(COL_TASK, text.trim())
            put(COL_TYPE, type.dbValue)
        }
        return writableDatabase.insert(TABLE_NAME, null, values)
    }

    fun updateTask(id: Long, text: String, type: TaskType): Boolean {
        val values = ContentValues().apply {
            put(COL_TASK, text.trim())
            put(COL_TYPE, type.dbValue)
        }
        return writableDatabase.update(
            TABLE_NAME,
            values,
            "$COL_ID = ?",
            arrayOf(id.toString())
        ) > 0
    }

    fun deleteTask(id: Long): Boolean {
        return writableDatabase.delete(
            TABLE_NAME,
            "$COL_ID = ?",
            arrayOf(id.toString())
        ) > 0
    }

    fun deleteAllByType(type: TaskType): Int {
        return writableDatabase.delete(
            TABLE_NAME,
            "$COL_TYPE = ?",
            arrayOf(type.dbValue)
        )
    }

    companion object {
        private const val DATABASE_NAME = "Aufgaben.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_NAME = "default_table"
        private const val COL_ID = "ID"
        private const val COL_TASK = "Aufgabe"
        private const val COL_TYPE = "Art"
    }
}
