package com.personal.todonote.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.personal.todonote.data.model.CourseItem
import com.personal.todonote.data.model.TodoItem
import com.personal.todonote.data.model.WalletCard
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY isCompleted ASC, isPinnedToNotification DESC, createdAt DESC")
    fun observeAll(): Flow<List<TodoItem>>

    @Query("SELECT * FROM todos ORDER BY createdAt DESC")
    suspend fun getAllSync(): List<TodoItem>

    @Query("SELECT * FROM todos WHERE isCompleted = 0 ORDER BY isPinnedToNotification DESC, createdAt DESC")
    suspend fun getPendingSync(): List<TodoItem>

    @Query("SELECT * FROM todos WHERE isPinnedToNotification = 1 AND isCompleted = 0")
    suspend fun getPinnedSync(): List<TodoItem>

    @Query("SELECT * FROM todos WHERE reminderTimeMillis IS NOT NULL AND isCompleted = 0")
    suspend fun getWithRemindersSync(): List<TodoItem>

    @Query("SELECT * FROM todos WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TodoItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TodoItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TodoItem>)

    @Update
    suspend fun update(item: TodoItem)

    @Delete
    suspend fun delete(item: TodoItem)

    @Query("DELETE FROM todos")
    suspend fun clearAll()
}

@Dao
interface WalletCardDao {
    @Query("SELECT * FROM wallet_cards ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<WalletCard>>

    @Query("SELECT * FROM wallet_cards ORDER BY createdAt DESC")
    suspend fun getAllSync(): List<WalletCard>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: WalletCard): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cards: List<WalletCard>)

    @Update
    suspend fun update(card: WalletCard)

    @Delete
    suspend fun delete(card: WalletCard)

    @Query("DELETE FROM wallet_cards")
    suspend fun clearAll()
}

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses ORDER BY dayOfWeek ASC, startSection ASC")
    fun observeAll(): Flow<List<CourseItem>>

    @Query("SELECT * FROM courses ORDER BY dayOfWeek ASC, startSection ASC")
    suspend fun getAllSync(): List<CourseItem>

    @Query("SELECT * FROM courses WHERE dayOfWeek = :dayOfWeek AND (weekType = 0 OR weekType = :currentWeekParity) ORDER BY startSection ASC")
    suspend fun getCoursesForDaySync(dayOfWeek: Int, currentWeekParity: Int): List<CourseItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(course: CourseItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(courses: List<CourseItem>)

    @Update
    suspend fun update(course: CourseItem)

    @Delete
    suspend fun delete(course: CourseItem)

    @Query("DELETE FROM courses WHERE weekType = :weekType")
    suspend fun clearByWeekType(weekType: Int)

    @Query("DELETE FROM courses")
    suspend fun clearAll()
}
