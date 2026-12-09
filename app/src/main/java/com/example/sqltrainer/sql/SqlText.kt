package com.example.sqltrainer.sql

import com.example.sqltrainer.data.QueryType
import java.util.Locale

object SqlText {
    fun statements(input: String): List<String> {
        require('\u0000' !in input) { "Недопустимый символ в запросе" }
        val out = mutableListOf<String>(); val b = StringBuilder()
        var i = 0; var quote: Char? = null
        fun emit() { b.toString().trim().takeIf { it.isNotEmpty() }?.let { out.add(it) }; b.clear() }
        while (i < input.length) {
            val c = input[i]; val n = input.getOrNull(i+1)
            if (quote != null) {
                b.append(c); i++
                if (c == quote) { if (n == quote && quote != ']') { b.append(n); i++ } else quote = null }
                continue
            }
            when {
                c == '-' && n == '-' -> { i += 2; while (i < input.length && input[i] != '\n' && input[i] != '\r') i++; b.append(' ') }
                c == '/' && n == '*' -> { val end = input.indexOf("*/", i+2); require(end >= 0) { "Не закрыт комментарий" }; i = end+2; b.append(' ') }
                c == '\'' || c == '"' || c == '`' || c == '[' -> { quote = if (c == '[') ']' else c; b.append(c); i++ }
                c == ';' -> { emit(); i++ }
                else -> { b.append(c); i++ }
            }
        }
        require(quote == null) { "Не закрыта кавычка" }; emit(); return out
    }
    fun validate(input: String, type: QueryType): String {
        require(input.isNotBlank()) { "Введите SQL-запрос" }
        require(input.length <= 10000) { "Слишком длинный запрос" }
        val parts = statements(input)
        require(parts.size == 1) { "Разрешён только один SQL-оператор" }
        val sql = parts.single()
        val first = Regex("^[a-zA-Z]+").find(sql)?.value?.uppercase(Locale.ROOT)
        // Let misspellings reach SQLite for a useful syntax error, but reject other operations.
        val known = setOf("SELECT","INSERT","UPDATE","DELETE","CREATE","DROP","ALTER","ATTACH","DETACH","PRAGMA","REPLACE","WITH","VACUUM","BEGIN","COMMIT","ROLLBACK","EXPLAIN","ANALYZE","REINDEX","SAVEPOINT","RELEASE","END","VALUES","GRANT")
        require(first !in known || first == type.name) { "В этом задании ожидается ${type.name}" }
        if (type == QueryType.CREATE && first == "CREATE") require(Regex("^CREATE\\s+TABLE\\b",RegexOption.IGNORE_CASE).containsMatchIn(sql)) { "Разрешено только CREATE TABLE" }
        val unsafe = Regex("\\b(randomblob|zeroblob|load_extension|recursive|printf|format|group_concat|hex|replace)\\b",RegexOption.IGNORE_CASE)
        require(!unsafe.containsMatchIn(sql)) { "Эта функция или конструкция не используется в учебном режиме" }
        return sql
    }
}
