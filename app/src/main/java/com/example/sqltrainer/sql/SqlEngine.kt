package com.example.sqltrainer.sql

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.os.CancellationSignal
import com.example.sqltrainer.data.*
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class SqlEngine(context: Context) {
    private val seed = context.assets.open("seed.sql").bufferedReader().use { it.readText() }
    companion object { private val timer = Executors.newSingleThreadScheduledExecutor() }
    init { database().close() }
    internal fun database(): SQLiteDatabase {
        val db = SQLiteDatabase.create(null)
        try { db.setForeignKeyConstraintsEnabled(true); SqlText.statements(seed).forEach { db.execSQL(it) }; return db }
        catch(e: Exception) { db.close(); throw e }
    }
    fun preview(table: String): QueryTable {
        require(table in listOf("employees","departments","customers","products","orders"))
        return database().use { read(it,"SELECT * FROM $table") }
    }
    fun check(task: Task, userSql: String): CheckResult = try {
        val sql = SqlText.validate(userSql,task.queryType)
        val actual = database().use { execute(it,task,sql) }
        val expected = database().use { execute(it,task,task.correctSql) }
        val ok = equivalent(actual.first,expected.first,task.orderMatters) && actual.second == expected.second
        CheckResult(ok,if(ok) "Результат совпал с эталонным" else "Результат не совпал с эталонным",userSql,actual.first)
    } catch(e: android.os.OperationCanceledException) { CheckResult(false,"Превышено время выполнения запроса",userSql) }
      catch(e: Exception) { CheckResult(false,e.message ?: "Ошибка выполнения SQL",userSql) }
    private fun execute(db: SQLiteDatabase, t: Task, sql: String): Pair<QueryTable,List<String>> {
        if(t.queryType == QueryType.SELECT) {
            db.execSQL("PRAGMA query_only = ON")
            return read(db,sql) to emptyList()
        }
        db.execSQL(sql)
        val rawTable = read(db,t.checkSql)
        val table = if(t.queryType == QueryType.CREATE) rawTable.copy(rows=rawTable.rows.map { row -> row.mapIndexed { i,v -> if(i==1 || i==2) v?.lowercase(Locale.ROOT) else v } }) else rawTable
        val additional = if (t.queryType == QueryType.CREATE) {
            val name = Regex("(?i)PRAGMA table_info\\((\\w+)\\)").matchEntire(t.checkSql)?.groupValues?.get(1) ?: error("Неверная схема проверки")
            val fk = read(db,"PRAGMA foreign_key_list($name)").rows.map { row -> "fk:${row.mapIndexed { i,v -> if(i in 2..4) v?.lowercase(Locale.ROOT) else v }}" }
            val idx = read(db,"PRAGMA index_list($name)").rows.filter { it.getOrNull(2) == "1" }.map { row ->
                val index = row[1]!!.replace("'","''")
                "unique:${read(db,"PRAGMA index_info('$index')").rows.map { it.getOrNull(2)?.lowercase(Locale.ROOT) }}"
            }
            (fk + idx).sorted()
        } else {
            listOf("employees","departments","customers","products","orders").map { name ->
                val snapshot = read(db,"SELECT * FROM $name ORDER BY id")
                "$name:${snapshot.rows}"
            }
        }
        return table to additional
    }
    internal fun read(db: SQLiteDatabase, sql: String): QueryTable {
        val signal = CancellationSignal()
        val future = timer.schedule({ signal.cancel() },3,TimeUnit.SECONDS)
        try {
            db.rawQuery(sql,null,signal).use { c ->
                val columns = c.columnNames.toList(); val rows = mutableListOf<List<String?>>()
                while(c.moveToNext()) {
                    require(rows.size < 1000) { "Слишком много строк (максимум 1000)" }
                    rows.add(List(c.columnCount) { i -> when(c.getType(i)) {
                        Cursor.FIELD_TYPE_NULL -> null
                        Cursor.FIELD_TYPE_BLOB -> c.getBlob(i).joinToString("",prefix="0x") { "%02x".format(it.toInt() and 255) }
                        else -> c.getString(i)
                    } })
                }
                return QueryTable(columns,rows)
            }
        } finally { future.cancel(false) }
    }
    private fun equivalent(a: QueryTable,b: QueryTable,ordered: Boolean): Boolean {
        fun cols(t: QueryTable) = t.columns.map { it.replace(Regex("\\s+"),"").lowercase(Locale.ROOT) }
        return cols(a)==cols(b) && if(ordered) a.rows==b.rows else a.rows.groupingBy { it }.eachCount()==b.rows.groupingBy { it }.eachCount()
    }
}
