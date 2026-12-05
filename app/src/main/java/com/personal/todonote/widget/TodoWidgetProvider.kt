package com.personal.todonote.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.personal.todonote.MainActivity
import com.personal.todonote.R
import com.personal.todonote.data.db.AppDatabase
import com.personal.todonote.util.NotificationHelper
import com.personal.todonote.util.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class TodoWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingCount = runBlocking {
            AppDatabase.getInstance(context).todoDao().getPendingSync().size
        }

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_todo)
            views.setTextViewText(R.id.widget_pending_count, "$pendingCount 待办")

            val serviceIntent = Intent(context, TodoWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.widget_list, serviceIntent)
            views.setEmptyView(R.id.widget_list, R.id.widget_empty)

            // Tapping header or empty state opens the app
            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_header, openPending)
            views.setOnClickPendingIntent(R.id.widget_empty, openPending)

            // Tapping any todo row toggles completed right on the home screen
            val toggleTemplate = Intent(context, TodoWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_TODO
            }
            val togglePending = PendingIntent.getBroadcast(
                context,
                appWidgetId + 5000,
                toggleTemplate,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_list, togglePending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_list)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_TODO) {
            val todoId = intent.getLongExtra(EXTRA_TODO_ID, -1L)
            if (todoId > 0L) {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = AppDatabase.getInstance(context).todoDao()
                        val item = dao.getById(todoId)
                        if (item != null) {
                            val nowCompleted = !item.isCompleted
                            val updated = item.copy(
                                isCompleted = nowCompleted,
                                isPinnedToNotification = if (nowCompleted) false else item.isPinnedToNotification
                            )
                            dao.update(updated)
                            if (nowCompleted) {
                                NotificationHelper.cancelPinnedTodo(context, todoId)
                                ReminderScheduler.cancel(context, todoId)
                            }
                            refreshTodoWidgets(context)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_TODO = "com.personal.todonote.ACTION_TOGGLE_TODO"
        const val EXTRA_TODO_ID = "extra_todo_id"

        fun refreshTodoWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, TodoWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
                val updateIntent = Intent(context, TodoWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(updateIntent)
            }
        }

        fun refreshAll(context: Context) {
            refreshTodoWidgets(context)
            ScheduleWidgetProvider.refresh(context)
        }
    }
}
