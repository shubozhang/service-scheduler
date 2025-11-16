package service.scheduler.utils

import org.dmfs.rfc5545.DateTime
import org.dmfs.rfc5545.recur.RecurrenceRule
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object RruleParser {
    private val DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    /**
     * Calculate the next run time for an RRULE event
     *
     * @param rrule The RRULE string (e.g., "FREQ=DAILY;INTERVAL=2")
     * @param timezone The timezone for the event (e.g., "America/New_York")
     * @param dtStart Start date in format yyyyMMddTHHmmss
     * @param dtEnd End date in format yyyyMMddTHHmmss
     * @param epochNow Current time in epoch milliseconds (defaults to now)
     * @return Next trigger time in epoch milliseconds, or null if no more occurrences
     */
    @JvmStatic
    @JvmOverloads
    fun getNextRun(
        rrule: String,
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

            // Parse the RRULE
            val recurrenceRule = RecurrenceRule(rrule)

            // Convert start date to dmfs DateTime
            val start = zonedDateTimeToDateTime(startDateTime)

            // Create iterator for recurrence rule
            val iterator = recurrenceRule.iterator(start)

            // Find the next occurrence after epochNow
            while (iterator.hasNext()) {
                val nextOccurrence = iterator.nextDateTime()
                val nextZonedDateTime = dateTimeToZonedDateTime(nextOccurrence, zoneId)

                // Check if the occurrence is after current time and before end time
                if (nextZonedDateTime.isAfter(now) && !nextZonedDateTime.isAfter(endDateTime)) {
                    return nextZonedDateTime.toInstant().toEpochMilli()
                }

                // If we've passed the end time, no more occurrences
                if (nextZonedDateTime.isAfter(endDateTime)) {
                    return null
                }
            }

            return null
        } catch (e: Exception) {
            // Log error and return null
            println("Error calculating next run: ${e.message}")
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

    /**
     * Convert ZonedDateTime to dmfs DateTime
     */
    private fun zonedDateTimeToDateTime(zonedDateTime: ZonedDateTime): DateTime {
        return DateTime(
            zonedDateTime.year,
            zonedDateTime.monthValue - 1,
            zonedDateTime.dayOfMonth,
            zonedDateTime.hour,
            zonedDateTime.minute,
            zonedDateTime.second,
        )
    }

    /**
     * Convert dmfs DateTime to ZonedDateTime
     */
    private fun dateTimeToZonedDateTime(
        dateTime: DateTime,
        zoneId: ZoneId,
    ): ZonedDateTime {
        return ZonedDateTime.of(
            dateTime.year,
            dateTime.month + 1,
            dateTime.dayOfMonth,
            dateTime.hours,
            dateTime.minutes,
            dateTime.seconds,
            0,
            zoneId,
        )
    }
}
