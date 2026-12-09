package com.example.sqltrainer.data

object ProgressRules {
    fun percent(solved: Int, total: Int): Int = if (total == 0) 0 else solved * 100 / total
    fun passed(solved: Int, total: Int): Boolean = total > 0 && solved * 100 >= total * 70
    fun reward(attempt: Int, helped: Boolean): Int = if (attempt == 1 && !helped) 10 else 5
    fun rank(points: Int): String = when { points >= 500 -> "Мастер"; points >= 300 -> "Знаток SQL"; points >= 100 -> "Ученик"; else -> "Новичок" }
}
