package com.personal.todonote.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.personal.todonote.R
import com.personal.todonote.data.db.AppDatabase
import com.personal.todonote.data.model.CourseItem
import com.personal.todonote.data.prefs.AppPreferences
import com.personal.todonote.util.WeekCalculator
import kotlinx.coroutines.runBlocking

class ScheduleWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return ScheduleWidgetFactory(applicationContext)
    }
}

private class ScheduleWidgetFactory(private val context: Context) :
    RemoteViewsService.RemoteViewsFactory {

    private var courses: List<CourseItem> = emptyList()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        courses = runBlocking {
            val db = AppDatabase.getInstance(context)
            val settings = AppPreferences(context).getScheduleSettingsSync()
            val weekInfo = WeekCalculator.calculate(settings.semesterStartEpochDay)
            if (weekInfo.todayDayOfWeek == 6 || weekInfo.todayDayOfWeek == 7) {
                emptyList()
            } else {
                db.courseDao().getCoursesForDaySync(weekInfo.todayDayOfWeek, weekInfo.parityCode)
            }
        }
    }

    override fun onDestroy() {
        courses = emptyList()
    }

    override fun getCount(): Int = courses.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_schedule_item)
        val course = courses.getOrNull(position) ?: return views

        views.setTextViewText(R.id.schedule_item_name, course.name)
        views.setTextViewText(
            R.id.schedule_item_location,
            course.location.ifBlank { "未填写教室" }
        )
        views.setTextViewText(
            R.id.schedule_item_section,
            "${course.startSection}-${course.endSection}节"
        )
        views.setInt(R.id.schedule_item_bar, "setBackgroundColor", course.colorHex.toInt())
        views.setOnClickFillInIntent(R.id.schedule_item_root, Intent())
        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = courses.getOrNull(position)?.id ?: position.toLong()
    override fun hasStableIds(): Boolean = true
}
