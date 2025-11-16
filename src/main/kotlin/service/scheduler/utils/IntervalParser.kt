package service.scheduler.utils

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object IntervalParser {
    private val DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    /**
     * Calculate the next run time for an INTERVAL (ISO 8601 duration)
     *
     * @param interval The ISO 8601 duration (e.g., "PT1H" for 1 hour, "P1D" for 1 day)
     * @param timezone The timezone for the event (e.g., "America/New_York")
     * @param dtStart Start date in format yyyyMMddTHHmmss
     * @param dtEnd End date in format yyyyMMddTHHmmss
     * @param epochNow Current time in epoch milliseconds (defaults to now)
     * @return Next trigger time in epoch milliseconds, or null if no more occurrences
     */
    @JvmStatic
    @JvmOverloads
    fun getNextRun(
        interval: String,
        timezone: String,
        dtStart: String,
        dtEnd: String,
        epochNow: Long = Instant.now().toEpochMilli(),
    ): Long? {
        try {
            // Parse timezone
            val zoneId = ZoneId.of(timezone)

            // Parse start and end dates
            val startDateTime = parseDateTime(dtStart, zoneId)
            val endDateTime = parseDateTime(dtEnd, zoneId)

            // Convert epochNow to ZonedDateTime
            val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(epochNow), zoneId)

            // If current time is after end time, no more runs
            if (now.isAfter(endDateTime)) {
                return null
            }

            // Parse the ISO 8601 duration
            // Handle week-based periods (P1W, P2W, etc.) by converting to days
            val normalizedInterval =
                interval.replace(Regex("P(\\d+)W")) { matchResult ->
                    val weeks = matchResult.groupValues[1].toInt()
                    "P${weeks * 7}D"
                }
            val duration = Duration.parse(normalizedInterval)

            // Calculate next run time
            var nextRun =
                if (now.isBefore(startDateTime)) {
                    // If we haven't started yet, use start time
                    startDateTime
                } else {
                    // Calculate next occurrence based on interval from start time
                    var candidate = startDateTime
                    while (candidate.isBefore(now) || candidate.isEqual(now)) {
                        candidate = candidate.plus(duration)
                    }
                    candidate
                }

            // Check if next run is after end time
            if (nextRun.isAfter(endDateTime)) {
                return null
            }

            return nextRun.toInstant().toEpochMilli()
        } catch (e: Exception) {
            println("Error calculating next run for interval: ${e.message}")
            return null
        }
    }

    /**
     * Parse a date string in format yyyyMMddTHHmmss to ZonedDateTime
     */
    private fun parseDateTime(
        dateStr: String,
        zoneId: ZoneId,
    ): ZonedDateTime {
        val localDateTime = java.time.LocalDateTime.parse(dateStr, DATE_TIME_FORMATTER)
        return ZonedDateTime.of(localDateTime, zoneId)
    }
}
