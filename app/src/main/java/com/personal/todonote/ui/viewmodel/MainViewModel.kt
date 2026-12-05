package com.personal.todonote.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.personal.todonote.TodoNoteApp
import com.personal.todonote.data.model.CourseItem
import com.personal.todonote.data.model.TodoItem
import com.personal.todonote.data.model.WalletCard
import com.personal.todonote.data.prefs.ScheduleSettings
import com.personal.todonote.util.NotificationHelper
import com.personal.todonote.util.OcrCourseCandidate
import com.personal.todonote.util.ReminderScheduler
import com.personal.todonote.util.ScheduleOcrParser
import com.personal.todonote.util.WeekCalculator
import com.personal.todonote.util.WeekInfo
import com.personal.todonote.widget.TodoWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as TodoNoteApp
    private val todoDao = app.database.todoDao()
    private val walletDao = app.database.walletCardDao()
    private val courseDao = app.database.courseDao()
    private val prefs = app.preferences
    private val backupManager = app.backupManager

    val todos: StateFlow<List<TodoItem>> = todoDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val walletCards: StateFlow<List<WalletCard>> = walletDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val courses: StateFlow<List<CourseItem>> = courseDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val defaultMonday = LocalDate.now()
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .toEpochDay()

    val scheduleSettings: StateFlow<ScheduleSettings> = prefs.scheduleSettingsFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            ScheduleSettings(defaultMonday, null, null, 0)
        )

    val weekInfo: StateFlow<WeekInfo> = scheduleSettings
        .map { WeekCalculator.calculate(it.semesterStartEpochDay) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            WeekCalculator.calculate(defaultMonday)
        )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _ocrCandidates = MutableStateFlow<List<OcrCourseCandidate>?>(null)
    val ocrCandidates: StateFlow<List<OcrCourseCandidate>?> = _ocrCandidates.asStateFlow()

    private val _ocrTargetWeekType = MutableStateFlow(1)
    val ocrTargetWeekType: StateFlow<Int> = _ocrTargetWeekType.asStateFlow()

    private val _isOcrLoading = MutableStateFlow(false)
    val isOcrLoading: StateFlow<Boolean> = _isOcrLoading.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    private fun postMessage(text: String) {
        _message.value = text
    }

    // --- Todos ---

    fun saveTodo(item: TodoItem) {
        viewModelScope.launch {
            val savedId = if (item.id == 0L) {
                todoDao.insert(item)
            } else {
                todoDao.update(item)
                item.id
            }
            val finalItem = item.copy(id = savedId)
            syncTodoNotifications(finalItem)
            TodoWidgetProvider.refreshAll(app)
        }
    }

    fun toggleTodoCompleted(item: TodoItem) {
        viewModelScope.launch {
            val updated = item.copy(
                isCompleted = !item.isCompleted,
                isPinnedToNotification = if (!item.isCompleted) false else item.isPinnedToNotification
            )
            todoDao.update(updated)
            syncTodoNotifications(updated)
            TodoWidgetProvider.refreshAll(app)
        }
    }

    fun togglePinToNotification(item: TodoItem) {
        viewModelScope.launch {
            val wantPin = !item.isPinnedToNotification
            if (wantPin && !NotificationHelper.canPostNotifications(app)) {
                postMessage("请先授予通知权限才能置顶到通知栏")
                return@launch
            }
            val updated = item.copy(isPinnedToNotification = wantPin)
            todoDao.update(updated)
            syncTodoNotifications(updated)
            TodoWidgetProvider.refreshAll(app)
            postMessage(if (wantPin) "已置顶到通知栏" else "已取消通知栏置顶")
        }
    }

    fun deleteTodo(item: TodoItem) {
        viewModelScope.launch {
            NotificationHelper.cancelPinnedTodo(app, item.id)
            ReminderScheduler.cancel(app, item.id)
            todoDao.delete(item)
            TodoWidgetProvider.refreshAll(app)
        }
    }

    private fun syncTodoNotifications(item: TodoItem) {
        if (item.isCompleted) {
            NotificationHelper.cancelPinnedTodo(app, item.id)
            ReminderScheduler.cancel(app, item.id)
            return
        }
        if (item.isPinnedToNotification) {
            NotificationHelper.showPinnedTodo(app, item)
        } else {
            NotificationHelper.cancelPinnedTodo(app, item.id)
        }
        if (item.reminderTimeMillis != null && item.reminderTimeMillis > System.currentTimeMillis()) {
            ReminderScheduler.schedule(app, item)
        } else {
            ReminderScheduler.cancel(app, item.id)
        }
    }

    // --- Wallet Cards ---

    fun saveWalletCard(card: WalletCard) {
        viewModelScope.launch {
            if (card.id == 0L) walletDao.insert(card) else walletDao.update(card)
        }
    }

    fun saveWalletImageCard(title: String, subtitle: String, colorHex: Long, imageUri: Uri) {
        viewModelScope.launch {
            backupManager.copyImageToInternalStorage(imageUri, "wallet")
                .onSuccess { path ->
                    walletDao.insert(
                        WalletCard(
                            title = title.ifBlank { "图片卡片" },
                            subtitle = subtitle,
                            codeType = "IMAGE",
                            codeValue = path,
                            colorHex = colorHex
                        )
                    )
                    postMessage("已添加到卡包")
                }
                .onFailure { postMessage("导入卡片图片失败：${it.message}") }
        }
    }

    fun deleteWalletCard(card: WalletCard) {
        viewModelScope.launch {
            walletDao.delete(card)
        }
    }

    // --- Biweekly Schedule ---

    fun setScheduleMode(mode: Int) {
        viewModelScope.launch {
            prefs.setScheduleMode(mode)
        }
    }

    fun setSemesterStartEpochDay(epochDay: Long) {
        viewModelScope.launch {
            prefs.setSemesterStartEpochDay(epochDay)
            TodoWidgetProvider.refreshAll(app)
            postMessage("已更新学期第一周起始日期")
        }
    }

    fun importScheduleImage(isOddWeek: Boolean, uri: Uri) {
        viewModelScope.launch {
            val prefix = if (isOddWeek) "schedule_odd" else "schedule_even"
            backupManager.copyImageToInternalStorage(uri, prefix)
                .onSuccess { path ->
                    if (isOddWeek) {
                        prefs.setOddWeekImagePath(path)
                        postMessage("已导入单周（奇数周）课表图")
                    } else {
                        prefs.setEvenWeekImagePath(path)
                        postMessage("已导入双周（偶数周）课表图")
                    }
                }
                .onFailure { postMessage("导入课表图片失败：${it.message}") }
        }
    }

    fun runOfflineOcrOnScheduleImage(isOddWeek: Boolean) {
        val settings = scheduleSettings.value
        val path = if (isOddWeek) settings.oddWeekImagePath else settings.evenWeekImagePath
        if (path.isNullOrBlank()) {
            postMessage(if (isOddWeek) "请先导入单周课表图片" else "请先导入双周课表图片")
            return
        }
        viewModelScope.launch {
            _isOcrLoading.value = true
            _ocrTargetWeekType.value = if (isOddWeek) 1 else 2
            ScheduleOcrParser.recognizeFromFile(app, path)
                .onSuccess { list ->
                    if (list.isEmpty()) {
                        postMessage("未识别到课程文字，建议直接使用课表图模式或手动添加")
                    } else {
                        _ocrCandidates.value = list
                    }
                }
                .onFailure {
                    postMessage("离线识别失败：${it.message}")
                }
            _isOcrLoading.value = false
        }
    }

    fun dismissOcrDialog() {
        _ocrCandidates.value = null
    }

    fun confirmImportOcrCandidates(
        candidates: List<OcrCourseCandidate>,
        weekType: Int,
        replaceCurrentWeek: Boolean = true
    ) {
        viewModelScope.launch {
            val items = ScheduleOcrParser.toCourseItems(candidates, weekType)
            if (items.isNotEmpty()) {
                if (replaceCurrentWeek) {
                    courseDao.clearByWeekType(weekType)
                }
                courseDao.insertAll(items)
                prefs.setScheduleMode(1)
                TodoWidgetProvider.refreshAll(app)
                postMessage("已导入 ${items.size} 节课程到${if (weekType == 1) "单周" else "双周"}课表")
            }
            _ocrCandidates.value = null
        }
    }

    fun saveCourse(course: CourseItem) {
        viewModelScope.launch {
            if (course.id == 0L) courseDao.insert(course) else courseDao.update(course)
            TodoWidgetProvider.refreshAll(app)
        }
    }

    fun deleteCourse(course: CourseItem) {
        viewModelScope.launch {
            courseDao.delete(course)
            TodoWidgetProvider.refreshAll(app)
        }
    }

    // --- Backup ---

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportToUri(uri)
                .onSuccess { postMessage(it) }
                .onFailure { postMessage("导出失败：${it.message}") }
        }
    }

    fun importBackup(uri: Uri, replaceExisting: Boolean) {
        viewModelScope.launch {
            backupManager.importFromUri(uri, replaceExisting)
                .onSuccess {
                    TodoWidgetProvider.refreshAll(app)
                    postMessage(it)
                }
                .onFailure { postMessage("导入失败：${it.message}") }
        }
    }
}
