package com.personal.todonote.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class WeekInfo(
    val weekNumber: Int,
    val isOddWeek: Boolean,
    val todayDayOfWeek: Int // 1 = Monday .. 7 = Sunday
) {
    /** 1 = Odd week (单周/奇数周), 2 = Even week (双周/偶数周) */
    val parityCode: Int get() = if (isOddWeek) 1 else 2

    val parityLabel: String get() = if (isOddWeek) "单周（奇数周）" else "双周（偶数周）"
    val parityShort: String get() = if (isOddWeek) "单周" else "双周"
}

object WeekCalculator {
    private val dayNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    fun dayName(dayOfWeek: Int): String = dayNames.getOrElse(dayOfWeek - 1) { "周一" }

    fun calculate(semesterStartEpochDay: Long, today: LocalDate = LocalDate.now()): WeekInfo {
        val startMonday = LocalDate.ofEpochDay(semesterStartEpochDay)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val daysBetween = ChronoUnit.DAYS.between(startMonday, today)
        val rawWeek = if (daysBetween >= 0) (daysBetween / 7).toInt() + 1 else 1
        val isOdd = (rawWeek % 2) != 0
        return WeekInfo(
            weekNumber = rawWeek,
            isOddWeek = isOdd,
            todayDayOfWeek = today.dayOfWeek.value
        )
    }
}
