package com.personal.todonote.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.personal.todonote.MainActivity
import com.personal.todonote.R
import com.personal.todonote.data.model.TodoItem

object NotificationHelper {
    const val CHANNEL_PINNED = "todo_pinned_channel"
    const val CHANNEL_REMINDER = "todo_reminder_channel"

    private const val PINNED_ID_OFFSET = 10000
    private const val REMINDER_ID_OFFSET = 20000

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val pinnedChannel = NotificationChannel(
            CHANNEL_PINNED,
            "通知栏置顶便签",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "将重要待办或取件码常驻显示在通知栏"
            setShowBadge(false)
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDER,
            "定时提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "待办事项定时到达提醒"
            enableVibration(true)
        }

        manager.createNotificationChannel(pinnedChannel)
        manager.createNotificationChannel(reminderChannel)
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showPinnedTodo(context: Context, item: TodoItem) {
        if (!canPostNotifications(context)) return
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            item.id.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (item.tag.isNotBlank()) "[${item.tag}] ${item.title}" else item.title
        val text = item.content.ifBlank { "置顶便签 · 点击打开查看" }

        val notification = NotificationCompat.Builder(context, CHANNEL_PINNED)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        NotificationManagerCompat.from(context)
            .notify(PINNED_ID_OFFSET + item.id.toInt(), notification)
    }

    fun cancelPinnedTodo(context: Context, todoId: Long) {
        NotificationManagerCompat.from(context).cancel(PINNED_ID_OFFSET + todoId.toInt())
    }

    fun showReminderNotification(context: Context, todoId: Long, title: String, content: String) {
        if (!canPostNotifications(context)) return
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            REMINDER_ID_OFFSET + todoId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("待办提醒：$title")
            .setContentText(content.ifBlank { "您设置的定时提醒时间已到" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.ifBlank { "您设置的定时提醒时间已到" }))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context)
            .notify(REMINDER_ID_OFFSET + todoId.toInt(), notification)
    }
}
