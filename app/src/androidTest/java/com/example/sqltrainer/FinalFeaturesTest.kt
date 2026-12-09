package com.example.sqltrainer

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.sqltrainer.data.*
import com.example.sqltrainer.sql.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FinalFeaturesTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun sandboxPersistsChangesAndResetsIndependently() {
        val engine=SqlEngine(context)
        SandboxSession(engine).use { sandbox ->
            assertTrue(sandbox.execute("SELECT * FROM employees").success)
            assertTrue(sandbox.execute("UPDATE employees SET salary = 123 WHERE id=1").success)
            assertEquals("123",sandbox.execute("SELECT salary FROM employees WHERE id=1").table!!.rows.single().single())
            assertEquals("90000",engine.preview("employees").rows.first()[4])
            assertTrue(sandbox.execute("CREATE TABLE notes (id INTEGER PRIMARY KEY, title TEXT)").success)
            assertTrue(sandbox.execute("INSERT INTO notes VALUES (1,'Hello; SQL')").success)
            assertEquals("Hello; SQL",sandbox.execute("SELECT title FROM notes").table!!.rows.single().single())
            assertFalse(sandbox.execute("SELECT 1; DELETE FROM employees").success)
            assertFalse(sandbox.execute("ATTACH DATABASE 'file' AS other").success)
            assertTrue(sandbox.execute("DELETE FROM notes").success)
            sandbox.reset()
            assertFalse(sandbox.execute("SELECT * FROM notes").success)
            assertEquals("90000",sandbox.execute("SELECT salary FROM employees WHERE id=1").table!!.rows.single().single())
        }
    }
    @Test fun historyLimitedAndIsolated() {
        val name="test_history_${System.nanoTime()}"; val history=QueryHistory(context,name)
        try {
            repeat(55) { history.record(false,"SELECT $it",true,"Test") }
            history.record(true,"SELECT 999",false,"Demo")
            assertEquals(50,history.entries(false).size)
            assertEquals("SELECT 54",history.entries(false).first().sql)
            assertEquals(1,history.entries(true).size)
            history.clear(true); assertEquals(50,history.entries(false).size); assertTrue(history.entries(true).isEmpty())
        } finally { context.deleteSharedPreferences(name); context.deleteSharedPreferences("${name}_demo") }
    }
    @Test fun streakCountsOnlyNewSolutionsAndResetsOnError() {
        val name="test_streak_${System.nanoTime()}"; val store=ProgressStore(context,name)
        val tasks=TopicRepository(context).topics.first().tasks
        try {
            store.record(tasks[0],true); store.record(tasks[0],true); assertEquals(1,store.bestStreak)
            store.record(tasks[1],true); assertEquals(2,store.bestStreak)
            store.record(tasks[2],false); store.record(tasks[2],true); assertEquals(2,store.bestStreak)
            store.setDemoMode(true); assertEquals(0,store.bestStreak); store.setDemoMode(false); assertEquals(2,store.bestStreak)
        } finally { listOf(name,"${name}_demo","${name}_settings").forEach { context.deleteSharedPreferences(it) } }
    }
}
