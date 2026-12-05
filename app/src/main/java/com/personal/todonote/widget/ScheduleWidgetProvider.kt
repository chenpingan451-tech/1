package com.personal.todonote.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import com.personal.todonote.MainActivity
import com.personal.todonote.R
import com.personal.todonote.data.prefs.AppPreferences
import com.personal.todonote.util.WeekCalculator
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ScheduleWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleMidnightRefresh(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelMidnightRefresh(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val weekInfo = runBlocking {
            val settings = AppPreferences(context).getScheduleSettingsSync()
            WeekCalculator.calculate(settings.semesterStartEpochDay)
        }
        val isWeekend = weekInfo.todayDayOfWeek == 6 || weekInfo.todayDayOfWeek == 7

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_schedule)
            views.setTextViewText(
                R.id.schedule_widget_title,
                "今日课表 · ${WeekCalculator.dayName(weekInfo.todayDayOfWeek)}"
            )
            views.setTextViewText(
                R.id.schedule_widget_week_badge,
                "第${weekInfo.weekNumber}周·${weekInfo.parityShort}"
            )
            views.setTextViewText(
                R.id.schedule_widget_empty,
                if (isWeekend) "祝周末愉快 ✨" else "今日无课，好好休息"
            )

            val serviceIntent = Intent(context, ScheduleWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                // Unique URI per widget prevents stale RemoteViewsFactory caching
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.schedule_widget_list, serviceIntent)
            views.setEmptyView(R.id.schedule_widget_list, R.id.schedule_widget_empty)

            // Tapping title/list opens the app
            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                appWidgetId + 9000,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.schedule_widget_root, openPending)
            views.setPendingIntentTemplate(R.id.schedule_widget_list, openPending)

            // Tapping the week badge manually refreshes today's schedule immediately
            val manualRefreshIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_MIDNIGHT_REFRESH
            }
            val manualRefreshPending = PendingIntent.getBroadcast(
                context,
                appWidgetId + 9500,
                manualRefreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.schedule_widget_week_badge, manualRefreshPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        // Critical: force ListView's RemoteViewsFactory.onDataSetChanged() to reload today's courses!
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.schedule_widget_list)
        scheduleMidnightRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_MIDNIGHT_REFRESH,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                refresh(context)
                scheduleMidnightRefresh(context)
            }
        }
    }

    companion object {
        const val ACTION_MIDNIGHT_REFRESH = "com.personal.todonote.ACTION_SCHEDULE_MIDNIGHT_REFRESH"
        private const val MIDNIGHT_REQUEST_CODE = 88001

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScheduleWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val updateIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(updateIntent)
                manager.notifyAppWidgetViewDataChanged(ids, R.id.schedule_widget_list)
            }
        }

        /**
         * Schedules an AlarmManager wakeup at 00:01 tomorrow so the widget automatically
         * flips to the next day's courses (or weekend greeting) every day.
         */
        fun scheduleMidnightRefresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidgetProvider::class.java))
            if (ids.isEmpty()) return

            val nextMidnightMillis = LocalDate.now()
                .plusDays(1)
                .atTime(LocalTime.of(0, 1, 5))
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_MIDNIGHT_REFRESH
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                MIDNIGHT_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, nextMidnightMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextMidnightMillis, pendingIntent)
            }
        }

        fun cancelMidnightRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_MIDNIGHT_REFRESH
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                MIDNIGHT_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        }
    }
}
