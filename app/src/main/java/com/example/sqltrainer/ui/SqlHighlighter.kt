package com.example.sqltrainer.ui

import android.content.Context
import android.text.*
import android.text.style.ForegroundColorSpan
import android.widget.EditText
import com.example.sqltrainer.R

object SqlHighlighter {
    private val pattern = Regex("'(?:''|[^'])*'|\"(?:\"\"|[^\"])*\"|--[^\\n]*|/\\*[\\s\\S]*?\\*/|\\b(?:SELECT|FROM|WHERE|AND|OR|NOT|ORDER|BY|ASC|DESC|LIMIT|OFFSET|GROUP|HAVING|JOIN|INNER|LEFT|CROSS|ON|AS|DISTINCT|COUNT|SUM|AVG|MIN|MAX|INSERT|INTO|VALUES|UPDATE|SET|DELETE|CREATE|TABLE|PRIMARY|KEY|FOREIGN|REFERENCES|DEFAULT|UNIQUE|CHECK|INTEGER|TEXT|REAL|NULL|IS|IN|BETWEEN|LIKE|EXISTS|CASE|WHEN|THEN|ELSE|END)\\b|\\b\\d+(?:\\.\\d+)?\\b",RegexOption.IGNORE_CASE)
    private class SqlSpan(color: Int): ForegroundColorSpan(color)
    fun color(context: Context, sql: String): SpannableString = SpannableString(sql).also { apply(context,it) }
    private fun apply(context: Context,s: Spannable) {
        s.getSpans(0,s.length,SqlSpan::class.java).forEach { s.removeSpan(it) }
        pattern.findAll(s).forEach { m ->
            val r = when { m.value.startsWith("'") || m.value.startsWith("\"") -> R.color.sql_string; m.value.startsWith("--") || m.value.startsWith("/*") -> R.color.text_secondary; m.value.first().isDigit() -> R.color.sql_number; else -> R.color.sql_keyword }
            s.setSpan(SqlSpan(context.getColor(r)),m.range.first,m.range.last+1,Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
    fun attach(e: EditText) { e.addTextChangedListener(object: TextWatcher {
        override fun beforeTextChanged(s: CharSequence?,start: Int,count: Int,after: Int) = Unit
        override fun onTextChanged(s: CharSequence?,start: Int,before: Int,count: Int) = Unit
        override fun afterTextChanged(s: Editable?) { if(s != null) apply(e.context,s) }
    }) }
}
