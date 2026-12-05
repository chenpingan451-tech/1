package com.personal.todonote.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.personal.todonote.data.model.CourseItem
import com.personal.todonote.data.model.TodoItem
import com.personal.todonote.data.model.WalletCard

@Database(
    entities = [TodoItem::class, WalletCard::class, CourseItem::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
    abstract fun walletCardDao(): WalletCardDao
    abstract fun courseDao(): CourseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "todo_note_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
