package com.example.sqltrainer

import com.example.sqltrainer.data.Achievements
import com.example.sqltrainer.reminder.ReminderSchedule
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FinalRulesTest {
    @Test fun achievementsFromExistingProgress() {
        val items=Achievements.calculate(8,8,1,72,80,0)
        assertEquals(1,items.count { it.earned })
        assertTrue(items.first().earned)
        assertFalse(items[3].earned)
        assertTrue(Achievements.calculate(72,72,8,72,720,10).all { it.earned })
    }
    @Test fun reminderTodayOrTomorrow() {
        val now=Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(2026,Calendar.DECEMBER,9,17,30) }
        val next=now.clone() as Calendar
        next.timeInMillis=ReminderSchedule.nextTime(now,18,0)
        assertEquals(9,next.get(Calendar.DAY_OF_MONTH)); assertEquals(18,next.get(Calendar.HOUR_OF_DAY))
        next.timeInMillis=ReminderSchedule.nextTime(now,17,30)
        assertEquals(10,next.get(Calendar.DAY_OF_MONTH)); assertEquals(17,next.get(Calendar.HOUR_OF_DAY)); assertEquals(30,next.get(Calendar.MINUTE))
    }
}
