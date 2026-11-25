package com.oryn.app.core.util

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

/**
 * Date, age-gating, and quiet-hours utilities.
 */
object DateTimeExt {
    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun calculateAge(birthDateIso: String, today: LocalDate = LocalDate.now()): Int? {
        return runCatching {
            val dob = LocalDate.parse(birthDateIso.trim(), isoDateFormatter)
            val years = Period.between(dob, today).years
            years.takeIf { it in 0..120 }
        }.getOrNull()
    }

    fun formatMessageTimestamp(epochMillis: Long): String {
        if (epochMillis <= 0L) return ""
        val now = System.currentTimeMillis()
        val diff = (now - epochMillis).coerceAtLeast(0L)
        return when {
            diff < 60_000L -> "Just now"
            diff < 3_600_000L -> "${diff / 60_000L}m"
            diff < 86_400_000L -> SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(epochMillis))
            else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(epochMillis))
        }
    }

    /**
     * Checks whether [now] falls inside a nightly quiet-hours window such as 22:00..07:00.
     */
    fun isWithinQuietHours(
        startHour: Int,
        endHour: Int,
        now: LocalTime = LocalTime.now()
    ): Boolean {
        val currentHour = now.hour
        return if (startHour == endHour) {
            false
        } else if (startHour < endHour) {
            currentHour in startHour until endHour
        } else {
            currentHour >= startHour || currentHour < endHour
        }
    }
}
