package com.example.sqltrainer

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.sqltrainer.data.TopicRepository
import com.example.sqltrainer.sql.SqlEngine
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SqlEngineTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val topics = TopicRepository(context).topics
    private val engine = SqlEngine(context)
    @Test fun allReferenceQueriesAndDistractors() {
        assertEquals(72,topics.sumOf { it.tasks.size })
        topics.flatMap { it.tasks }.forEach { task ->
            val result = engine.check(task,task.correctSql)
            assertTrue("${task.id}: ${result.message}",result.success)
            task.options.filter { it != task.correctSql }.forEach { assertFalse("${task.id}: $it",engine.check(task,it).success) }
        }
    }
    @Test fun mutationsAreIsolated() {
        val task=topics[7].tasks[1]
        assertTrue(engine.check(task,task.correctSql).success)
        assertTrue(engine.check(task,task.correctSql).success)
        assertEquals("10",engine.preview("products").rows.first()[4])
    }
    @Test fun malformedQuery() { assertFalse(engine.check(topics.first().tasks.first(),"SELEC * FROM employees").success) }
}
