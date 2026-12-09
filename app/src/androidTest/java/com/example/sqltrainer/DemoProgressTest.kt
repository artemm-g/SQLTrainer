package com.example.sqltrainer

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.sqltrainer.data.ProgressStore
import com.example.sqltrainer.data.TopicRepository
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DemoProgressTest {
    @Test fun demoDoesNotChangeRealProgress() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val namespace = "test_demo_${System.nanoTime()}"
        val store = ProgressStore(context, namespace)
        val topics = TopicRepository(context).topics
        try {
            store.record(topics[0].tasks[0], true)
            assertEquals(10, store.points)
            assertFalse(store.unlocked(topics, 8))
            store.seedDemo(topics)
            assertTrue(store.demoMode)
            assertTrue(topics.indices.all { store.unlocked(topics, it) })
            assertEquals(28, topics.sumOf { store.count(it) })
            assertEquals(245, store.points)
            assertEquals(21, store.firstTry)
            store.clearDemo()
            assertEquals(0, store.points)
            assertTrue(store.unlocked(topics, 8))
            store.setDemoMode(false)
            assertEquals(10, store.points)
            assertEquals(1, store.count(topics[0]))
            assertFalse(store.unlocked(topics, 8))
        } finally {
            listOf(namespace, "${namespace}_demo", "${namespace}_settings").forEach { context.deleteSharedPreferences(it) }
        }
    }
}
