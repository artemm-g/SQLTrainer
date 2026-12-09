package com.example.sqltrainer.data

data class Achievement(val title: String, val description: String, val current: Int, val target: Int) {
    val earned get() = current >= target
}

object Achievements {
    fun calculate(solved: Int, firstTry: Int, passed: Int, total: Int, points: Int, bestStreak: Int): List<Achievement> = listOf(
        Achievement("Первый шаг", "Решить первое задание", solved, 1),
        Achievement("Уверенный старт", "Решить 10 заданий", solved, 10),
        Achievement("Без ошибок", "Решить 10 заданий с первой попытки", firstTry, 10),
        Achievement("На волне", "Решить 10 новых заданий подряд без неверного ответа", bestStreak, 10),
        Achievement("Половина пути", "Решить половину всех заданий", solved, (total + 1) / 2),
        Achievement("Все темы открыты", "Пройти первые восемь тем", passed, 8),
        Achievement("Мастер SQL", "Набрать 500 очков", points, 500),
        Achievement("SQL-профи", "Решить все задания", solved, total)
    )
}
