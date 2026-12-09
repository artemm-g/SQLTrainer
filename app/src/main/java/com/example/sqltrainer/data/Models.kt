package com.example.sqltrainer.data

enum class QueryType { SELECT, INSERT, UPDATE, DELETE, CREATE }
data class TheorySection(val title: String, val text: String, val code: String)
data class Task(val id: String, val question: String, val choice: Boolean, val queryType: QueryType, val options: List<String>, val correctSql: String, val hint: String, val explanation: String, val checkSql: String, val orderMatters: Boolean)
data class Topic(val id: Int, val title: String, val theory: List<TheorySection>, val tasks: List<Task>)
data class QueryTable(val columns: List<String>, val rows: List<List<String?>>)
data class CheckResult(val success: Boolean, val message: String, val userSql: String, val table: QueryTable? = null)
