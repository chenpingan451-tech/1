package com.personal.todonote.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.personal.todonote.data.db.AppDatabase
import com.personal.todonote.data.model.TodoItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object ReminderScheduler {
    const val EXTRA_TODO_ID = "extra_todo_id"
    const val EXTRA_TODO_TITLE = "extra_todo_title"
    const val EXTRA_TODO_CONTENT = "extra_todo_content"

    fun schedule(context: Context, item: TodoItem) {
        val triggerAt = item.reminderTimeMillis ?: return
        if (triggerAt <= System.currentTimeMillis() || item.isCompleted) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TODO_ID, item.id)
            putExtra(EXTRA_TODO_TITLE, item.title)
            putExtra(EXTRA_TODO_CONTENT, item.content)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            item.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(context: Context, todoId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            todoId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val todoId = intent.getLongExtra(ReminderScheduler.EXTRA_TODO_ID, 0L)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TODO_TITLE) ?: "待办提醒"
        val content = intent.getStringExtra(ReminderScheduler.EXTRA_TODO_CONTENT) ?: ""
        NotificationHelper.createChannels(context)
        NotificationHelper.showReminderNotification(context, todoId, title, content)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationHelper.createChannels(context)
                val dao = AppDatabase.getInstance(context).todoDao()
                dao.getPinnedSync().forEach { NotificationHelper.showPinnedTodo(context, it) }
                dao.getWithRemindersSync().forEach { ReminderScheduler.schedule(context, it) }
                com.personal.todonote.widget.TodoWidgetProvider.refreshAll(context)
                com.personal.todonote.widget.ScheduleWidgetProvider.scheduleMidnightRefresh(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
