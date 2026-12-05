package com.personal.todonote.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

private val Context.dataStore by preferencesDataStore(name = "todo_note_settings")

data class ScheduleSettings(
    val semesterStartEpochDay: Long,
    val oddWeekImagePath: String?,
    val evenWeekImagePath: String?,
    val scheduleMode: Int // 0 = Image Mode (课表图模式), 1 = Grid Mode (结构化课表模式)
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val SEMESTER_START_EPOCH_DAY = longPreferencesKey("semester_start_epoch_day")
        val ODD_WEEK_IMAGE_PATH = stringPreferencesKey("odd_week_image_path")
        val EVEN_WEEK_IMAGE_PATH = stringPreferencesKey("even_week_image_path")
        val SCHEDULE_MODE = intPreferencesKey("schedule_mode")
    }

    private fun defaultMondayEpochDay(): Long {
        return LocalDate.now()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .toEpochDay()
    }

    val scheduleSettingsFlow: Flow<ScheduleSettings> = context.dataStore.data.map { prefs ->
        ScheduleSettings(
            semesterStartEpochDay = prefs[Keys.SEMESTER_START_EPOCH_DAY] ?: defaultMondayEpochDay(),
            oddWeekImagePath = prefs[Keys.ODD_WEEK_IMAGE_PATH],
            evenWeekImagePath = prefs[Keys.EVEN_WEEK_IMAGE_PATH],
            scheduleMode = prefs[Keys.SCHEDULE_MODE] ?: 0
        )
    }

    suspend fun getScheduleSettingsSync(): ScheduleSettings = scheduleSettingsFlow.first()

    suspend fun setSemesterStartEpochDay(epochDay: Long) {
        context.dataStore.edit { it[Keys.SEMESTER_START_EPOCH_DAY] = epochDay }
    }

    suspend fun setOddWeekImagePath(path: String?) {
        context.dataStore.edit {
            if (path == null) it.remove(Keys.ODD_WEEK_IMAGE_PATH)
            else it[Keys.ODD_WEEK_IMAGE_PATH] = path
        }
    }

    suspend fun setEvenWeekImagePath(path: String?) {
        context.dataStore.edit {
            if (path == null) it.remove(Keys.EVEN_WEEK_IMAGE_PATH)
            else it[Keys.EVEN_WEEK_IMAGE_PATH] = path
        }
    }

    suspend fun setScheduleMode(mode: Int) {
        context.dataStore.edit { it[Keys.SCHEDULE_MODE] = mode }
    }
}
