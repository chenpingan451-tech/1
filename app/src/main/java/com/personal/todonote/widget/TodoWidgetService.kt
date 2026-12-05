package com.personal.todonote.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.personal.todonote.R
import com.personal.todonote.data.db.AppDatabase
import com.personal.todonote.data.model.TodoItem
import kotlinx.coroutines.runBlocking

class TodoWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return TodoWidgetFactory(applicationContext)
    }
}

private class TodoWidgetFactory(private val context: Context) :
    RemoteViewsService.RemoteViewsFactory {

    private var items: List<TodoItem> = emptyList()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        items = runBlocking {
            val all = AppDatabase.getInstance(context).todoDao().getAllSync()
            // Pending items first, then recent completed items (matching reference widget)
            val pending = all.filter { !it.isCompleted }
            val completed = all.filter { it.isCompleted }.take(6)
            (pending + completed).take(16)
        }
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_todo_item)
        val todo = items.getOrNull(position) ?: return views

        val displayTitle = if (todo.content.isNotBlank() && todo.content.length <= 16 && !todo.content.contains("\n")) {
            "${todo.title}  ${todo.content}"
        } else {
            todo.title
        }

        views.setTextViewText(R.id.widget_item_title, displayTitle)
        if (todo.isCompleted) {
            views.setTextColor(R.id.widget_item_title, Color.parseColor("#94A3B8"))
            views.setInt(
                R.id.widget_item_title,
                "setPaintFlags",
                Paint.ANTI_ALIAS_FLAG or Paint.STRIKE_THRU_TEXT_FLAG
            )
            views.setImageViewResource(R.id.widget_item_check, R.drawable.ic_widget_checked)
        } else {
            views.setTextColor(R.id.widget_item_title, Color.parseColor("#F1F5F9"))
            views.setInt(R.id.widget_item_title, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
            views.setImageViewResource(R.id.widget_item_check, R.drawable.ic_widget_unchecked)
        }

        val fillIn = Intent().apply {
            putExtra(TodoWidgetProvider.EXTRA_TODO_ID, todo.id)
        }
        views.setOnClickFillInIntent(R.id.widget_item_root, fillIn)
        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = items.getOrNull(position)?.id ?: position.toLong()
    override fun hasStableIds(): Boolean = true
}
