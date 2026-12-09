package com.example.sqltrainer.data

import android.content.Context

class ProgressStore(context: Context, namespace: String = "sql_progress") {
    private val real = context.getSharedPreferences(namespace, Context.MODE_PRIVATE)
    private val demo = context.getSharedPreferences("${namespace}_demo", Context.MODE_PRIVATE)
    private val settings = context.getSharedPreferences("${namespace}_settings", Context.MODE_PRIVATE)
    val demoMode get() = settings.getBoolean("demo_mode", false)
    private val prefs get() = if (demoMode) demo else real
    fun setDemoMode(enabled: Boolean) { settings.edit().putBoolean("demo_mode", enabled).apply() }
    fun clearDemo() { demo.edit().clear().apply() }
    fun seedDemo(topics: List<Topic>) {
        setDemoMode(true)
        clearDemo()
        val counts = listOf(8, 8, 6, 4, 2, 0, 0, 0, 0)
        topics.forEachIndexed { index, topic ->
            topic.tasks.take(counts.getOrElse(index) { 0 }).forEachIndexed { i, task ->
                if (i % 3 == 2) { record(task, false); markHelp(task) }
                record(task, true)
            }
        }
    }
    fun solved(task: Task) = prefs.getBoolean("solved_${task.id}", false)
    fun attempts(task: Task) = prefs.getInt("attempts_${task.id}", 0)
    fun markHelp(task: Task) { prefs.edit().putBoolean("help_${task.id}", true).apply() }
    fun record(task: Task, success: Boolean) {
        val n = attempts(task) + 1
        val edit = prefs.edit().putInt("attempts_${task.id}", n)
        if (!success) edit.putInt("streak", 0)
        if (success && !solved(task)) {
            val streak = prefs.getInt("streak", 0) + 1
            edit.putInt("streak", streak).putInt("best_streak", maxOf(bestStreak, streak))
            edit.putBoolean("solved_${task.id}", true)
            if (n == 1) edit.putInt("first", firstTry + 1)
            edit.putInt("points", points + ProgressRules.reward(n, prefs.getBoolean("help_${task.id}", false)))
        }
        edit.apply()
    }
    fun count(topic: Topic) = topic.tasks.count { solved(it) }
    fun percent(topic: Topic) = ProgressRules.percent(count(topic),topic.tasks.size)
    fun passed(topic: Topic) = ProgressRules.passed(count(topic),topic.tasks.size)
    fun unlocked(topics: List<Topic>, index: Int) = demoMode || topics.take(index).all { passed(it) }
    val bestStreak get() = prefs.getInt("best_streak", 0)
    val points get() = prefs.getInt("points",0)
    val firstTry get() = prefs.getInt("first",0)
    fun reset() { prefs.edit().clear().apply() }
}
