package service.scheduler.utils

import spock.lang.Specification
import spock.lang.Unroll

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class CronParserSpec extends Specification {

    @Unroll
    def "should calculate next run for #description"() {
        given: "a current time"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of(timezone))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run"
        def nextRun = CronParser.getNextRun(cron, timezone, dtStart, dtEnd, epochNow)

        then: "next run should be calculated correctly"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of(timezone))
        nextRunTime.year == expectedYear
        nextRunTime.monthValue == expectedMonth
        nextRunTime.dayOfMonth == expectedDay
        nextRunTime.hour == expectedHour

        where:
        description           | cron            | timezone | dtStart          | dtEnd            | expectedYear | expectedMonth | expectedDay | expectedHour
        "daily at 9 AM"       | "0 0 9 * * ?"   | "UTC"    | "20250101T090000"| "20251231T235959"| 2025         | 1             | 16          | 9
        "hourly"              | "0 0 * * * ?"   | "UTC"    | "20250115T100000"| "20250116T235959"| 2025         | 1             | 15          | 11
        "every 15 minutes"    | "0 */15 * * * ?"| "UTC"    | "20250115T100000"| "20250116T235959"| 2025         | 1             | 15          | 10
        "weekdays at 9 AM"    | "0 0 9 * * MON-FRI" | "UTC" | "20250115T090000"| "20250131T235959"| 2025         | 1             | 16          | 9
    }

    def "should return null when current time is after end date"() {
        given: "current time is after the end date"
        def now = ZonedDateTime.of(2025, 12, 31, 23, 59, 59, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run"
        def nextRun = CronParser.getNextRun(
                "0 0 9 * * ?",
                "UTC",
                "20250101T090000",
                "20251231T180000",
                epochNow
        )

        then: "should return null"
        nextRun == null
    }

    def "should handle daily cron at specific time"() {
        given: "time before 9 AM"
        def now = ZonedDateTime.of(2025, 1, 15, 8, 30, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for 9 AM daily"
        def nextRun = CronParser.getNextRun(
                "0 0 9 * * ?",
                "UTC",
                "20250101T090000",
                "20251231T235959",
                epochNow
        )

        then: "next run should be today at 9 AM"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.dayOfMonth == 15
        nextRunTime.hour == 9
        nextRunTime.minute == 0
    }

    def "should handle monthly cron on first day"() {
        given: "middle of the month"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for 1st of month at 9 AM"
        def nextRun = CronParser.getNextRun(
                "0 0 9 1 * ?",
                "UTC",
                "20250101T090000",
                "20251231T235959",
                epochNow
        )

        then: "next run should be February 1st"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.monthValue == 2
        nextRunTime.dayOfMonth == 1
        nextRunTime.hour == 9
    }

    @Unroll
    def "should handle different timezones: #timezone"() {
        given: "an event in specific timezone"
        def now = ZonedDateTime.of(2025, 1, 15, 8, 0, 0, 0, ZoneId.of(timezone))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for 9 AM daily"
        def nextRun = CronParser.getNextRun(
                "0 0 9 * * ?",
                timezone,
                "20250101T090000",
                "20251231T235959",
                epochNow
        )

        then: "should return valid next run at 9 AM local time"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of(timezone))
        nextRunTime.hour == 9

        where:
        timezone << ["UTC", "America/New_York", "Europe/London", "Asia/Tokyo"]
    }

    def "should handle weekly cron on specific day"() {
        given: "a Wednesday"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC")) // Wednesday
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for Mondays at 9 AM"
        def nextRun = CronParser.getNextRun(
                "0 0 9 * * MON",
                "UTC",
                "20250101T090000",
                "20251231T235959",
                epochNow
        )

        then: "next run should be next Monday (Jan 20)"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.dayOfMonth == 20
        nextRunTime.dayOfWeek.value == 1 // Monday
    }

    def "should handle America/New_York timezone during DST"() {
        given: "time before 9 AM EST"
        def now = ZonedDateTime.of(2025, 3, 10, 8, 0, 0, 0, ZoneId.of("America/New_York"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for 9 AM daily"
        def nextRun = CronParser.getNextRun(
                "0 0 9 * * ?",
                "America/New_York",
                "20250301T090000",
                "20250331T235959",
                epochNow
        )

        then: "next run should be today at 9 AM EDT"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("America/New_York"))
        nextRunTime.dayOfMonth == 10
        nextRunTime.hour == 9
    }

    def "should return null for invalid cron expression"() {
        given: "an invalid cron expression"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run with invalid cron"
        def nextRun = CronParser.getNextRun(
                "INVALID_CRON",
                "UTC",
                "20250101T090000",
                "20251231T235959",
                epochNow
        )

        then: "should return null"
        nextRun == null
    }

    def "should respect end date boundary"() {
        given: "end date is very close"
        def now = ZonedDateTime.of(2025, 1, 30, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run with end date on Jan 31 at 12 PM"
        def nextRun = CronParser.getNextRun(
                "0 0 9 * * ?",
                "UTC",
                "20250101T090000",
                "20250131T120000",
                epochNow
        )

        then: "next run should be Jan 31 at 9 AM (before end time)"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.dayOfMonth == 31
        nextRunTime.hour == 9
    }

    def "should use default epochNow when not provided"() {
        when: "calling getNextRun without epochNow"
        def nextRun = CronParser.getNextRun(
                "0 0 9 * * ?",
                "UTC",
                "20250101T090000",
                "20271231T235959"
        )

        then: "should use current time and return valid next run"
        nextRun != null
    }

    def "should handle every 30 minutes cron"() {
        given: "current time at 10:15"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 15, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for every 30 minutes"
        def nextRun = CronParser.getNextRun(
                "0 */30 * * * ?",
                "UTC",
                "20250115T100000",
                "20250116T235959",
                epochNow
        )

        then: "next run should be at 10:30"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.hour == 10
        nextRunTime.minute == 30
    }

    def "should handle noon daily cron"() {
        given: "morning time"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for noon (12 PM) daily"
        def nextRun = CronParser.getNextRun(
                "0 0 12 * * ?",
                "UTC",
                "20250101T120000",
                "20251231T235959",
                epochNow
        )

        then: "next run should be today at noon"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.dayOfMonth == 15
        nextRunTime.hour == 12
        nextRunTime.minute == 0
    }
}
