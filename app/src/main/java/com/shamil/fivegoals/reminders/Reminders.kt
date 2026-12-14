package com.shamil.fivegoals.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.shamil.fivegoals.MainActivity
import com.shamil.fivegoals.R
import com.shamil.fivegoals.data.Goal
import com.shamil.fivegoals.data.Store
import com.shamil.fivegoals.logic.DailyTasks
import com.shamil.fivegoals.logic.Dates
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** Напоминание для каждой цели в выбранное время. Переживает перезагрузку (BootReceiver). */
object ReminderScheduler {
    const val CHANNEL = "goal_reminders"
    const val EXTRA_GOAL = "goal"
    private const val ACTION = "com.shamil.fivegoals.REMIND"

    fun nextTrigger(nowMillis: Long, hour: Int, minute: Int, zone: ZoneId = ZoneId.systemDefault()): Long {
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        var t: ZonedDateTime = now.toLocalDate().atTime(hour, minute).atZone(zone)
        if (!t.isAfter(now)) t = now.toLocalDate().plusDays(1).atTime(hour, minute).atZone(zone)
        return t.toInstant().toEpochMilli()
    }

    fun canExact(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
    }

    private fun pending(context: Context, goal: Goal): PendingIntent =
        PendingIntent.getBroadcast(context, 1000 + goal.ordinal,
            Intent(context, ReminderReceiver::class.java).setAction(ACTION).putExtra(EXTRA_GOAL, goal.key),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun rescheduleAll(context: Context) = Goal.entries.forEach { reschedule(context, it) }

    fun reschedule(context: Context, goal: Goal): Long? {
        val r = Store.get(context).data.value.settings.reminders[goal] ?: return null
        val am = context.getSystemService(AlarmManager::class.java) ?: return null
        val pi = pending(context, goal)
        am.cancel(pi)
        if (!r.enabled) return null
        val at = nextTrigger(System.currentTimeMillis(), r.hour, r.minute)
        if (canExact(context)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setWindow(AlarmManager.RTC_WAKEUP, at, 10 * 60 * 1000L, pi)
        return at
    }

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Напоминания по целям", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Ежедневные напоминания в выбранное время"
            })
        }
    }

    fun text(goal: Goal, done: Int, total: Int): String = when {
        done == 0 -> "Сегодня по цели «${goal.title}» ещё ничего не отмечено. Начни с одной задачи из $total."
        done >= total -> "Все задачи цели «${goal.title}» выполнены. Машаллах, отличный день!"
        else -> "«${goal.title}»: отмечено $done из $total. Что ещё успеешь сегодня?"
    }

    fun show(context: Context, goal: Goal, done: Int, total: Int) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val open = PendingIntent.getActivity(context, 3000 + goal.ordinal,
            Intent(context, MainActivity::class.java).putExtra(EXTRA_GOAL, goal.key).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val body = text(goal, done, total)
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("5 целей · ${goal.title}")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(2000 + goal.ordinal, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val goal = Goal.of(intent.getStringExtra(ReminderScheduler.EXTRA_GOAL).orEmpty()) ?: return
        try {
            val checked = Store.get(app).data.value.checkedOn(Dates.today())
            val tasks = DailyTasks.of(goal)
            ReminderScheduler.show(app, goal, tasks.count { it.id in checked }, tasks.size)
        } finally {
            ReminderScheduler.reschedule(app, goal)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = ReminderScheduler.rescheduleAll(context.applicationContext)
}
