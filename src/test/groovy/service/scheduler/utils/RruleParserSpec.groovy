package service.scheduler.utils

import spock.lang.Specification
import spock.lang.Unroll

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class RruleParserSpec extends Specification {

    @Unroll
    def "should calculate next run for #description"() {
        given: "a current time"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of(timezone))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run"
        def nextRun = RruleParser.getNextRun(rrule, timezone, dtStart, dtEnd, epochNow)

        then: "next run should be calculated correctly"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of(timezone))
        nextRunTime.year == expectedYear
        nextRunTime.monthValue == expectedMonth
        nextRunTime.dayOfMonth == expectedDay

        where:
        description          | rrule                       | timezone | dtStart          | dtEnd            | expectedYear | expectedMonth | expectedDay
        "daily recurrence"   | "FREQ=DAILY"                | "UTC"    | "20250101T090000"| "20251231T235959"| 2025         | 1             | 16
        "weekly on Monday"   | "FREQ=WEEKLY;BYDAY=MO"      | "UTC"    | "20250101T090000"| "20251231T235959"| 2025         | 1             | 20
        "monthly on 1st"     | "FREQ=MONTHLY;BYMONTHDAY=1" | "UTC"    | "20250101T090000"| "20251231T235959"| 2025         | 2             | 1
    }

    def "should return null when current time is after end date"() {
        given: "current time is after the end date"
        def now = ZonedDateTime.of(2025, 12, 31, 23, 59, 59, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run"
        def nextRun = RruleParser.getNextRun(
                "FREQ=DAILY",
                "UTC",
                "20250101T090000",
                "20251231T180000",
                epochNow
        )

        then: "should return null"
        nextRun == null
    }

    def "should return null when no more occurrences"() {
        given: "a RRULE with limited count"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run with COUNT=1"
        def nextRun = RruleParser.getNextRun(
                "FREQ=DAILY;COUNT=1",
                "UTC",
                "20250101T090000",
                "20251231T235959",
                epochNow
        )

        then: "should return null"
        nextRun == null
    }

    def "should handle weekday recurrence correctly"() {
        given: "a Friday"
        def now = ZonedDateTime.of(2025, 1, 17, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for weekdays"
        def nextRun = RruleParser.getNextRun(
                "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR",
                "UTC",
                "20250101T090000",
                "20251231T235959",
                epochNow
        )

        then: "next run should be Monday (skipping weekend)"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.dayOfMonth == 20
        nextRunTime.dayOfWeek.value == 1 // Monday
    }

    @Unroll
    def "should handle different timezones: #timezone"() {
        given: "an event in specific timezone"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of(timezone))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run"
        def nextRun = RruleParser.getNextRun(
                "FREQ=DAILY",
                timezone,
                "20250101T090000",
                "20251231T235959",
                epochNow
        )

        then: "should return valid next run"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of(timezone))
        nextRunTime.hour == 9

        where:
        timezone << ["UTC", "America/New_York", "Europe/London", "Asia/Tokyo"]
    }

    def "should handle hourly recurrence with interval"() {
        given: "an hourly event with 4-hour interval"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run"
        def nextRun = RruleParser.getNextRun(
                "FREQ=HOURLY;INTERVAL=4",
                "UTC",
                "20250115T080000",
                "20250116T235959",
                epochNow
        )

        then: "next run should be at 12:00"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.hour == 12
    }

    def "should return null for invalid RRULE"() {
        given: "an invalid RRULE"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run with invalid RRULE"
        def nextRun = RruleParser.getNextRun(
                "INVALID_RRULE",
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

        when: "getting next run with end date on Jan 31"
        def nextRun = RruleParser.getNextRun(
                "FREQ=DAILY",
                "UTC",
                "20250101T090000",
                "20250131T120000",
                epochNow
        )

        then: "next run should be before end time"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.dayOfMonth == 31
        nextRunTime < ZonedDateTime.of(2025, 1, 31, 12, 0, 0, 0, ZoneId.of("UTC"))
    }

    def "should use default epochNow when not provided"() {
        when: "calling getNextRun without epochNow"
        def nextRun = RruleParser.getNextRun(
                "FREQ=DAILY",
                "UTC",
                "20250101T090000",
                "20271231T235959"
        )

        then: "should use current time and return valid next run"
        nextRun != null
    }

    def "should calculate next occurrence after multiple days"() {
        given: "current time is well into the future from start"
        def now = ZonedDateTime.of(2025, 6, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for daily event"
        def nextRun = RruleParser.getNextRun(
                "FREQ=DAILY",
                "UTC",
                "20250101T090000",
                "20251231T235959",
                epochNow
        )

        then: "next run should be tomorrow"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.dayOfMonth == 16
        nextRunTime.monthValue == 6
        nextRunTime.hour == 9
    }

    // ========== Daylight Saving Time Tests ==========

    def "should handle America/New_York DST spring forward transition"() {
        given: "time just before DST starts in New York (March 9, 2025 at 2 AM clocks spring forward)"
        // Current time: March 8, 2025 at 10 AM EST
        def now = ZonedDateTime.of(2025, 3, 8, 10, 0, 0, 0, ZoneId.of("America/New_York"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for daily 9 AM event"
        def nextRun = RruleParser.getNextRun(
                "FREQ=DAILY",
                "America/New_York",
                "20250301T090000",
                "20250331T235959",
                epochNow
        )

        then: "next run should be March 9 at 9 AM EDT (after DST transition)"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("America/New_York"))
        nextRunTime.year == 2025
        nextRunTime.monthValue == 3
        nextRunTime.dayOfMonth == 9
        nextRunTime.hour == 9
        // Verify it's in EDT (UTC-4) after the transition
        nextRunTime.offset.totalSeconds == -4 * 3600
    }

    def "should handle America/New_York DST fall back transition"() {
        given: "time just before DST ends in New York (November 2, 2025 at 2 AM clocks fall back)"
        // Current time: November 1, 2025 at 10 AM EDT
        def now = ZonedDateTime.of(2025, 11, 1, 10, 0, 0, 0, ZoneId.of("America/New_York"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for daily 9 AM event"
        def nextRun = RruleParser.getNextRun(
                "FREQ=DAILY",
                "America/New_York",
                "20251101T090000",
                "20251130T235959",
                epochNow
        )

        then: "next run should be November 2 at 9 AM EST (after DST ends)"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("America/New_York"))
        nextRunTime.year == 2025
        nextRunTime.monthValue == 11
        nextRunTime.dayOfMonth == 2
        nextRunTime.hour == 9
        // Verify it's in EST (UTC-5) after the transition
        nextRunTime.offset.totalSeconds == -5 * 3600
    }

    def "should handle Europe/London BST spring forward transition"() {
        given: "time just before BST starts in London (March 30, 2025 at 1 AM clocks spring forward)"
        // Current time: March 29, 2025 at 10 AM GMT
        def now = ZonedDateTime.of(2025, 3, 29, 10, 0, 0, 0, ZoneId.of("Europe/London"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for daily 9 AM event"
        def nextRun = RruleParser.getNextRun(
                "FREQ=DAILY",
                "Europe/London",
                "20250301T090000",
                "20250331T235959",
                epochNow
        )

        then: "next run should be March 30 at 9 AM BST (after transition)"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("Europe/London"))
        nextRunTime.year == 2025
        nextRunTime.monthValue == 3
        nextRunTime.dayOfMonth == 30
        nextRunTime.hour == 9
        // Verify it's in BST (UTC+1) after the transition
        nextRunTime.offset.totalSeconds == 3600
    }

    def "should handle Europe/London BST fall back transition"() {
        given: "time just before BST ends in London (October 26, 2025 at 2 AM clocks fall back)"
        // Current time: October 25, 2025 at 10 AM BST
        def now = ZonedDateTime.of(2025, 10, 25, 10, 0, 0, 0, ZoneId.of("Europe/London"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for daily 9 AM event"
        def nextRun = RruleParser.getNextRun(
                "FREQ=DAILY",
                "Europe/London",
                "20251001T090000",
                "20251031T235959",
                epochNow
        )

        then: "next run should be October 26 at 9 AM GMT (after BST ends)"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("Europe/London"))
        nextRunTime.year == 2025
        nextRunTime.monthValue == 10
        nextRunTime.dayOfMonth == 26
        nextRunTime.hour == 9
        // Verify it's in GMT (UTC+0) after the transition
        nextRunTime.offset.totalSeconds == 0
    }

    def "should handle weekly recurrence across New York DST spring transition"() {
        given: "a weekly event scheduled before DST transition"
        // Current time: March 5, 2025 (Wednesday before DST)
        def now = ZonedDateTime.of(2025, 3, 5, 10, 0, 0, 0, ZoneId.of("America/New_York"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for weekly Monday event"
        def nextRun = RruleParser.getNextRun(
                "FREQ=WEEKLY;BYDAY=MO",
                "America/New_York",
                "20250301T090000",
                "20250331T235959",
                epochNow
        )

        then: "next run should be March 10 (Monday after DST) at 9 AM EDT"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("America/New_York"))
        nextRunTime.dayOfMonth == 10
        nextRunTime.hour == 9
        nextRunTime.offset.totalSeconds == -4 * 3600 // EDT
    }

    def "should handle hourly recurrence during London DST transition"() {
        given: "hourly event during BST spring forward"
        // Current time: March 30, 2025 at 12:30 AM (30 minutes before transition at 1 AM)
        def now = ZonedDateTime.of(2025, 3, 30, 0, 30, 0, 0, ZoneId.of("Europe/London"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for hourly event starting at midnight"
        def nextRun = RruleParser.getNextRun(
                "FREQ=HOURLY",
                "Europe/London",
                "20250330T000000",
                "20250330T120000",
                epochNow
        )

        then: "next run should be calculated correctly after DST gap"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("Europe/London"))
        // Should skip the non-existent hour (1 AM doesn't exist due to spring forward)
        nextRunTime.isAfter(now)
    }

    @Unroll
    def "should maintain consistent local time across DST for #timezone"() {
        given: "a daily 9 AM event across DST transition"
        def now = ZonedDateTime.of(year, month, day, 10, 0, 0, 0, ZoneId.of(timezone))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run"
        def nextRun = RruleParser.getNextRun(
                "FREQ=DAILY",
                timezone,
                dtStart,
                dtEnd,
                epochNow
        )

        then: "next run should always be at 9 AM local time despite DST"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of(timezone))
        nextRunTime.hour == 9 // Should maintain 9 AM local time

        where:
        timezone           | year | month | day | dtStart          | dtEnd
        "America/New_York" | 2025 | 3     | 8   | "20250301T090000"| "20250331T235959" // Before spring forward
        "America/New_York" | 2025 | 11    | 1   | "20251101T090000"| "20251130T235959" // Before fall back
        "Europe/London"    | 2025 | 3     | 29  | "20250301T090000"| "20250331T235959" // Before spring forward
        "Europe/London"    | 2025 | 10    | 25  | "20251001T090000"| "20251031T235959" // Before fall back
    }
}
