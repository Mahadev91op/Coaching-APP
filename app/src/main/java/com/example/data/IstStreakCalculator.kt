package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class IstStreakResolution(
    val streakDays: Long,
    val lastActiveDateIst: String,
    val didChange: Boolean,
)

/**
 * Pure IST (`Asia/Kolkata`) study streak calculator.
 * - Day boundary strictly follows 12:00 AM IST regardless of device timezone.
 * - Same IST day -> unchanged (idempotent across multiple opens/restarts).
 * - Next consecutive IST day -> increments by +1.
 * - Missed 1+ IST days -> resets cleanly to 1.
 * - Clock moved backwards (daysDiff < 0) -> leaves existing streak untouched.
 */
object IstStreakCalculator {
    private const val IST_ZONE_ID = "Asia/Kolkata"
    private const val DATE_PATTERN = "yyyy-MM-dd"
    private const val MAX_STREAK_DAYS = 36500L

    fun istTimeZone(): TimeZone = TimeZone.getTimeZone(IST_ZONE_ID)

    fun todayIstDateString(nowMillis: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat(DATE_PATTERN, Locale.US).apply {
            timeZone = istTimeZone()
        }
        return fmt.format(Date(nowMillis))
    }

    fun greetingForIst(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(istTimeZone()).apply {
            timeInMillis = nowMillis
        }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    fun formatReadableIstDate(dateString: String): String {
        if (dateString.isBlank()) return "Today (IST)"
        return try {
            val parseFmt = SimpleDateFormat(DATE_PATTERN, Locale.US).apply {
                timeZone = istTimeZone()
                isLenient = false
            }
            val parsed = parseFmt.parse(dateString) ?: return dateString
            val outFmt = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
                timeZone = istTimeZone()
            }
            "${outFmt.format(parsed)} (IST)"
        } catch (_: Exception) {
            dateString
        }
    }

    fun formatReadableIstDateTime(epochMillis: Long): String {
        if (epochMillis <= 0L) return ""
        val outFmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.US).apply {
            timeZone = istTimeZone()
        }
        return "${outFmt.format(Date(epochMillis))} IST"
    }

    fun formatRemainingCountdown(expiresAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (expiresAtMillis <= 0L) return ""
        val remainingMs = expiresAtMillis - nowMillis
        if (remainingMs <= 0L) return "Expired"

        val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(remainingMs)
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val minutes = totalMinutes % 60L
        val seconds = TimeUnit.MILLISECONDS.toSeconds(remainingMs) % 60L

        return when {
            days > 0L -> "Ends in ${days}d ${hours}h"
            hours > 0L -> "Ends in ${hours}h ${minutes}m"
            minutes > 0L -> "Ends in ${minutes}m ${seconds}s"
            else -> "Ends in ${seconds.coerceAtLeast(1L)}s"
        }
    }

    fun resolveDailyStreak(
        currentStreak: Long,
        lastActiveDateIst: String?,
        nowMillis: Long = System.currentTimeMillis(),
    ): IstStreakResolution {
        val today = todayIstDateString(nowMillis)
        val safeCurrent = currentStreak.coerceIn(0L, MAX_STREAK_DAYS)
        val cleanedLast = lastActiveDateIst?.trim().orEmpty()

        if (cleanedLast.isBlank()) {
            val initialized = if (safeCurrent > 0L) safeCurrent else 1L
            return IstStreakResolution(
                streakDays = initialized,
                lastActiveDateIst = today,
                didChange = true,
            )
        }

        if (cleanedLast == today) {
            val ensured = if (safeCurrent > 0L) safeCurrent else 1L
            return IstStreakResolution(
                streakDays = ensured,
                lastActiveDateIst = today,
                didChange = ensured != safeCurrent,
            )
        }

        val diffDays = calendarDaysBetween(cleanedLast, today)
        return when {
            diffDays == null -> IstStreakResolution(
                streakDays = if (safeCurrent > 0L) safeCurrent else 1L,
                lastActiveDateIst = today,
                didChange = true,
            )
            diffDays < 0L -> IstStreakResolution(
                // Guard against backwards device clock tampering
                streakDays = if (safeCurrent > 0L) safeCurrent else 1L,
                lastActiveDateIst = cleanedLast,
                didChange = false,
            )
            diffDays == 1L -> IstStreakResolution(
                streakDays = (safeCurrent.coerceAtLeast(0L) + 1L).coerceAtMost(MAX_STREAK_DAYS),
                lastActiveDateIst = today,
                didChange = true,
            )
            else -> IstStreakResolution(
                streakDays = 1L,
                lastActiveDateIst = today,
                didChange = true,
            )
        }
    }

    fun formatCompactStreakBadge(streakDays: Long): String {
        val safe = streakDays.coerceAtLeast(1L)
        return if (safe == 1L) "1 Day" else "$safe Days"
    }

    private fun calendarDaysBetween(startDate: String, endDate: String): Long? {
        return try {
            val fmt = SimpleDateFormat(DATE_PATTERN, Locale.US).apply {
                timeZone = istTimeZone()
                isLenient = false
            }
            val start = fmt.parse(startDate) ?: return null
            val end = fmt.parse(endDate) ?: return null
            val startCal = Calendar.getInstance(istTimeZone()).apply {
                time = start
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = Calendar.getInstance(istTimeZone()).apply {
                time = end
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val diffMs = endCal.timeInMillis - startCal.timeInMillis
            Math.round(diffMs.toDouble() / TimeUnit.DAYS.toMillis(1).toDouble())
        } catch (_: Exception) {
            null
        }
    }
}
