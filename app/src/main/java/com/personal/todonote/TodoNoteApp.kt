package com.personal.todonote

import android.app.Application
import com.personal.todonote.data.backup.BackupManager
import com.personal.todonote.data.db.AppDatabase
import com.personal.todonote.data.prefs.AppPreferences
import com.personal.todonote.util.NotificationHelper

class TodoNoteApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferences: AppPreferences by lazy { AppPreferences(this) }
    val backupManager: BackupManager by lazy { BackupManager(this, database, preferences) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }
}
