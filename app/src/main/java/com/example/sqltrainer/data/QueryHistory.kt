package com.example.sqltrainer.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class HistoryEntry(val sql: String, val success: Boolean, val source: String, val time: Long)

class QueryHistory(context: Context, namespace: String = "sql_history") {
    private val real = context.getSharedPreferences(namespace, Context.MODE_PRIVATE)
    private val demo = context.getSharedPreferences("${namespace}_demo", Context.MODE_PRIVATE)
    private fun prefs(demoMode: Boolean) = if (demoMode) demo else real
    fun entries(demoMode: Boolean): List<HistoryEntry> = try {
        val array = JSONArray(prefs(demoMode).getString("entries", "[]") ?: "[]")
        List(array.length()) { i ->
            val item = array.getJSONObject(i)
            HistoryEntry(item.getString("sql"), item.getBoolean("success"), item.getString("source"), item.getLong("time"))
        }
    } catch (e: Exception) { emptyList() }
    fun record(demoMode: Boolean, sql: String, success: Boolean, source: String) {
        if (sql.isBlank()) return
        val items = (listOf(HistoryEntry(sql.take(10000),success,source,System.currentTimeMillis())) + entries(demoMode)).take(50)
        val array = JSONArray()
        items.forEach { item -> array.put(JSONObject().put("sql",item.sql).put("success",item.success).put("source",item.source).put("time",item.time)) }
        prefs(demoMode).edit().putString("entries",array.toString()).apply()
    }
    fun clear(demoMode: Boolean) { prefs(demoMode).edit().clear().apply() }
}
