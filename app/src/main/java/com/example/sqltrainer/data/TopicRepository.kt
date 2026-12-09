package com.example.sqltrainer.data

import android.content.Context
import org.json.JSONObject
import org.json.JSONArray

class TopicRepository(context: Context) {
    val topics: List<Topic> = (1..9).map { id ->
        val json = JSONObject(context.assets.open("topics/%02d.json".format(java.util.Locale.ROOT, id)).bufferedReader().use { it.readText() })
        Topic(id, json.getString("title"), json.getJSONArray("theory").mapObjects { s -> TheorySection(s.getString("title"),s.getString("text"),s.optString("code")) },
            json.getJSONArray("tasks").mapObjects { t ->
                val o = t.getJSONArray("options")
                Task(t.getString("id"), t.getString("question"), t.getString("type") == "CHOICE", QueryType.valueOf(t.getString("queryType")), List(o.length()) { o.getString(it) },t.getString("correctSql"),t.getString("hint"),t.getString("explanation"),t.optString("checkSql"),t.optBoolean("orderMatters"))
            })
    }
    private fun <T> JSONArray.mapObjects(f: (JSONObject) -> T): List<T> = List(length()) { f(getJSONObject(it)) }
}
