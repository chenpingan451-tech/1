package com.personal.todonote.data.backup

import android.content.Context
import android.net.Uri
import com.google.gson.GsonBuilder
import com.personal.todonote.data.db.AppDatabase
import com.personal.todonote.data.model.BackupPayload
import com.personal.todonote.data.prefs.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

class BackupManager(
    private val context: Context,
    private val db: AppDatabase,
    private val prefs: AppPreferences
) {
    private val gson = GsonBuilder().setPrettyPrinting().create()

    suspend fun exportToUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val settings = prefs.getScheduleSettingsSync()
            val payload = BackupPayload(
                version = 1,
                exportedAt = System.currentTimeMillis(),
                semesterStartEpochDay = settings.semesterStartEpochDay,
                todos = db.todoDao().getAllSync(),
                walletCards = db.walletCardDao().getAllSync(),
                courses = db.courseDao().getAllSync()
            )
            val json = gson.toJson(payload)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                    writer.write(json)
                }
            } ?: error("无法写入目标文件")
            "已导出 ${payload.todos.size} 条待办、${payload.courses.size} 节课程、${payload.walletCards.size} 张卡片"
        }
    }

    suspend fun importFromUri(uri: Uri, replaceExisting: Boolean = false): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = context.contentResolver.openInputStream(uri)?.use { input ->
                    InputStreamReader(input, Charsets.UTF_8).use { it.readText() }
                } ?: error("无法读取备份文件")

                val payload = gson.fromJson(json, BackupPayload::class.java)
                    ?: error("备份文件格式不正确")

                if (replaceExisting) {
                    db.todoDao().clearAll()
                    db.walletCardDao().clearAll()
                    db.courseDao().clearAll()
                }

                if (payload.todos.isNotEmpty()) {
                    db.todoDao().insertAll(payload.todos.map { it.copy(id = 0) })
                }
                if (payload.walletCards.isNotEmpty()) {
                    db.walletCardDao().insertAll(payload.walletCards.map { it.copy(id = 0) })
                }
                if (payload.courses.isNotEmpty()) {
                    db.courseDao().insertAll(payload.courses.map { it.copy(id = 0) })
                }
                payload.semesterStartEpochDay?.let {
                    prefs.setSemesterStartEpochDay(it)
                }
                "已恢复 ${payload.todos.size} 条待办、${payload.courses.size} 节课程、${payload.walletCards.size} 张卡片"
            }
        }

    /**
     * Copies a user-picked image into internal app storage so it remains accessible
     * offline forever (even if the gallery file is moved or URI permissions expire).
     */
    suspend fun copyImageToInternalStorage(uri: Uri, fileNamePrefix: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "images").apply { mkdirs() }
                val targetFile = File(dir, "${fileNamePrefix}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: error("无法读取所选图片")
                targetFile.absolutePath
            }
        }
}
