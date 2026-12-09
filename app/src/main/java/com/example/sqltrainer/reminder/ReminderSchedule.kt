package com.example.sqltrainer.reminder

import java.util.Calendar

object ReminderSchedule {
    fun nextTime(now: Calendar,hour: Int,minute: Int): Long {
        require(hour in 0..23 && minute in 0..59)
        val next = now.clone() as Calendar
        next.set(Calendar.HOUR_OF_DAY,hour); next.set(Calendar.MINUTE,minute)
        next.set(Calendar.SECOND,0); next.set(Calendar.MILLISECOND,0)
        if (next.timeInMillis <= now.timeInMillis) next.add(Calendar.DAY_OF_YEAR,1)
        // Reapply local clock time in case of a daylight-saving transition.
        next.set(Calendar.HOUR_OF_DAY,hour); next.set(Calendar.MINUTE,minute)
        return next.timeInMillis
    }
}
