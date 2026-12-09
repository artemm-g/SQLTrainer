package com.example.sqltrainer.sql

import android.database.sqlite.SQLiteDatabase
import com.example.sqltrainer.data.CheckResult
import com.example.sqltrainer.data.QueryType
import java.io.Closeable
import java.util.Locale

class SandboxSession(private val engine: SqlEngine) : Closeable {
    private var db: SQLiteDatabase? = null

    @Synchronized fun execute(input: String): CheckResult = try {
        require(input.length <= 10000) { "Слишком длинный запрос" }
        val parts = SqlText.statements(input)
        require(parts.size == 1) { "Введите один SQL-оператор (до 10000 символов)" }
        val first = Regex("^[A-Za-z]+").find(parts.single())?.value?.uppercase(Locale.ROOT)
        val type = QueryType.values().firstOrNull { it.name == first }
            ?: throw IllegalArgumentException("Разрешены SELECT, INSERT, UPDATE, DELETE и CREATE TABLE")
        val sql = SqlText.validate(input, type)
        val active = db ?: engine.database().also { fresh ->
            // Bound the size of the disposable database.
            try { fresh.rawQuery("PRAGMA max_page_count=2048", null).use { it.moveToFirst() }; db = fresh }
            catch (e: Exception) { fresh.close(); throw e }
        }
        if (type == QueryType.SELECT) {
            active.execSQL("PRAGMA query_only=ON")
            try { CheckResult(true,"Запрос выполнен",input,engine.read(active,sql)) }
            finally { active.execSQL("PRAGMA query_only=OFF") }
        } else {
            // Keep each change atomic, even for conflict clauses such as OR FAIL.
            active.beginTransaction()
            try {
                active.execSQL(sql)
                val message = if (type == QueryType.CREATE) "Таблица создана" else "Изменено строк: ${engine.read(active,"SELECT changes()").rows.first().first()}"
                active.setTransactionSuccessful()
                CheckResult(true,message,input)
            } finally { active.endTransaction() }
        }
    } catch (e: android.os.OperationCanceledException) {
        CheckResult(false,"Превышено время выполнения запроса",input)
    } catch (e: Exception) { CheckResult(false,e.message ?: "Ошибка выполнения SQL",input) }

    @Synchronized fun reset() { db?.close(); db = null }
    override fun close() = reset()
}
