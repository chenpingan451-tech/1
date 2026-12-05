package com.personal.todonote.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "todos")
data class TodoItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String = "",
    val tag: String = "便签",
    val isCompleted: Boolean = false,
    val isPinnedToNotification: Boolean = false,
    val reminderTimeMillis: Long? = null,
    val qrContent: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet_cards")
data class WalletCard(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String = "",
    val codeType: String = "QR", // "QR", "BARCODE", "IMAGE"
    val codeValue: String = "",
    val colorHex: Long = 0xFF2B4C7E,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "courses")
data class CourseItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val location: String = "",
    val teacher: String = "",
    val dayOfWeek: Int = 1, // 1 = Monday .. 7 = Sunday
    val startSection: Int = 1, // 1..12
    val endSection: Int = 2, // 1..12
    val weekType: Int = 0, // 0 = Every week, 1 = Odd week (单周), 2 = Even week (双周)
    val colorHex: Long = 0xFF3B82F6
)

data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val semesterStartEpochDay: Long? = null,
    val todos: List<TodoItem> = emptyList(),
    val walletCards: List<WalletCard> = emptyList(),
    val courses: List<CourseItem> = emptyList()
)
