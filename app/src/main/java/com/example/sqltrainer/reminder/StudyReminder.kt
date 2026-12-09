package com.example.sqltrainer.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.sqltrainer.R
import com.example.sqltrainer.ui.MainActivity
import java.util.Calendar

object StudyReminder {
    private const val CHANNEL = "study_reminders"
    private const val ACTION = "com.example.sqltrainer.STUDY_REMINDER"
    private fun prefs(context: Context) = context.getSharedPreferences("study_reminder", Context.MODE_PRIVATE)
    fun enabled(context: Context) = prefs(context).getBoolean("enabled",false)
    fun hour(context: Context) = prefs(context).getInt("hour",18)
    fun minute(context: Context) = prefs(context).getInt("minute",0)
    fun saveTime(context: Context,hour: Int,minute: Int) { prefs(context).edit().putInt("hour",hour).putInt("minute",minute).apply() }
    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        val manager = (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        return manager.areNotificationsEnabled() && (Build.VERSION.SDK_INT < 26 || manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE)
    }
    private fun alarm(context: Context) = PendingIntent.getBroadcast(context,41,Intent(context,ReminderReceiver::class.java).setAction(ACTION),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun enable(context: Context): Boolean {
        if (!canNotify(context)) return false
        prefs(context).edit().putBoolean("enabled",true).apply()
        schedule(context)
        return true
    }
    fun disable(context: Context) {
        prefs(context).edit().putBoolean("enabled",false).apply()
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(alarm(context))
    }
    fun nextTime(now: Calendar,hour: Int,minute: Int): Long = ReminderSchedule.nextTime(now,hour,minute)
    fun schedule(context: Context) {
        if (!enabled(context)) return
        val manager = (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,nextTime(Calendar.getInstance(),hour(context),minute(context)),alarm(context))
    }
    fun showNotification(context: Context,test: Boolean = false): Boolean {
        if (!canNotify(context)) return false
        val manager = (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(CHANNEL,context.getString(R.string.reminders),NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context,42,Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context,CHANNEL) else Notification.Builder(context)
        val notification = builder.setSmallIcon(R.drawable.ic_notification).setContentTitle(context.getString(R.string.app_name)).setContentText(if(test) context.getString(R.string.notif_test_text) else context.getString(R.string.notif_study_text)).setContentIntent(open).setAutoCancel(true).build()
        return try { manager.notify(if(test) 43 else 42,notification); true } catch (_: SecurityException) { false }
    }
    fun onReceive(context: Context,intent: Intent) {
        if (!enabled(context)) return
        if (intent.action == ACTION) showNotification(context)
        schedule(context)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context,intent: Intent) { StudyReminder.onReceive(context,intent) }
}
