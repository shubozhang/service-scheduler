package service.scheduler.utils

import org.springframework.scheduling.support.CronExpression
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object CronParser {
    private val DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    /**
     * Calculate the next run time for a CRON expression
     *
     * @param cron The cron expression (e.g., "0 0 9 * * ?")
     * @param timezone The timezone for the event (e.g., "America/New_York")
     * @param dtStart Start date in format yyyyMMddTHHmmss
     * @param dtEnd End date in format yyyyMMddTHHmmss
     * @param epochNow Current time in epoch milliseconds (defaults to now)
     * @return Next trigger time in epoch milliseconds, or null if no more occurrences
     */
    @JvmStatic
    @JvmOverloads
    fun getNextRun(
        cron: String,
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

            // Parse the cron expression
            val cronExpression = CronExpression.parse(cron)

            // Get next execution time after current time
            val nextExecution = cronExpression.next(now.toLocalDateTime())

            if (nextExecution == null) {
                return null
            }

            // Convert to ZonedDateTime
            val nextZonedDateTime = ZonedDateTime.of(nextExecution, zoneId)

            // Check if next execution is before end time
            if (nextZonedDateTime.isAfter(endDateTime)) {
                return null
            }

            // Check if next execution is after start time
            if (nextZonedDateTime.isBefore(startDateTime)) {
                // Find first execution after start time
                val firstExecution = cronExpression.next(startDateTime.toLocalDateTime())
                if (firstExecution == null) {
                    return null
                }
                val firstZonedDateTime = ZonedDateTime.of(firstExecution, zoneId)
                if (firstZonedDateTime.isAfter(endDateTime)) {
                    return null
                }
                return firstZonedDateTime.toInstant().toEpochMilli()
            }

            return nextZonedDateTime.toInstant().toEpochMilli()
        } catch (e: Exception) {
            println("Error calculating next run for cron: ${e.message}")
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
