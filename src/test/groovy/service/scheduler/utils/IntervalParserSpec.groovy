package service.scheduler.utils

import spock.lang.Specification
import spock.lang.Unroll

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class IntervalParserSpec extends Specification {

    @Unroll
    def "should calculate next run for #description"() {
        given: "a current time"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of(timezone))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run"
        def nextRun = IntervalParser.getNextRun(interval, timezone, dtStart, dtEnd, epochNow)

        then: "next run should be calculated correctly"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of(timezone))
        nextRunTime.year == expectedYear
        nextRunTime.monthValue == expectedMonth
        nextRunTime.dayOfMonth == expectedDay
        nextRunTime.hour == expectedHour

        where:
        description        | interval | timezone | dtStart          | dtEnd            | expectedYear | expectedMonth | expectedDay | expectedHour
        "every 1 hour"     | "PT1H"   | "UTC"    | "20250115T090000"| "20251231T235959"| 2025         | 1             | 15          | 11
        "every 30 minutes" | "PT30M"  | "UTC"    | "20250115T090000"| "20251231T235959"| 2025         | 1             | 15          | 10
        "every 2 hours"    | "PT2H"   | "UTC"    | "20250115T090000"| "20251231T235959"| 2025         | 1             | 15          | 11
        "every 1 day"      | "P1D"    | "UTC"    | "20250115T090000"| "20251231T235959"| 2025         | 1             | 16          | 9
    }

    def "should return null when current time is after end date"() {
        given: "current time is after the end date"
        def now = ZonedDateTime.of(2025, 12, 31, 23, 59, 59, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run"
        def nextRun = IntervalParser.getNextRun(
                "PT1H",
                "UTC",
                "20250101T090000",
                "20251231T180000",
                epochNow
        )

        then: "should return null"
        nextRun == null
    }

    def "should handle hourly interval"() {
        given: "current time at 10:00"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for hourly interval starting at 9 AM"
        def nextRun = IntervalParser.getNextRun(
                "PT1H",
                "UTC",
                "20250115T090000",
                "20250116T235959",
                epochNow
        )

        then: "next run should be at 11:00"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.hour == 11
        nextRunTime.minute == 0
    }

    def "should handle daily interval"() {
        given: "current time on Jan 15"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for daily interval starting Jan 1 at 9 AM"
        def nextRun = IntervalParser.getNextRun(
                "P1D",
                "UTC",
                "20250101T090000",
                "20251231T235959",
                epochNow
        )

        then: "next run should be Jan 16 at 9 AM"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.dayOfMonth == 16
        nextRunTime.hour == 9
    }

    def "should handle 15 minute interval"() {
        given: "current time at 10:05"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 5, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for 15-minute interval"
        def nextRun = IntervalParser.getNextRun(
                "PT15M",
                "UTC",
                "20250115T100000",
                "20250116T235959",
                epochNow
        )

        then: "next run should be at 10:15"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.hour == 10
        nextRunTime.minute == 15
    }

    @Unroll
    def "should handle different timezones: #timezone"() {
        given: "an event in specific timezone"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of(timezone))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for hourly interval"
        def nextRun = IntervalParser.getNextRun(
                "PT1H",
                timezone,
                "20250115T090000",
                "20251231T235959",
                epochNow
        )

        then: "should return valid next run"
        nextRun != null

        where:
        timezone << ["UTC", "America/New_York", "Europe/London", "Asia/Tokyo"]
    }

    def "should start from dtStart when current time is before start"() {
        given: "current time before start time"
        def now = ZonedDateTime.of(2025, 1, 14, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for interval starting Jan 15"
        def nextRun = IntervalParser.getNextRun(
                "PT1H",
                "UTC",
                "20250115T090000",
                "20251231T235959",
                epochNow
        )

        then: "next run should be the start time (Jan 15 at 9 AM)"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.dayOfMonth == 15
        nextRunTime.hour == 9
    }

    def "should handle weekly interval"() {
        given: "current time on Jan 15"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for weekly interval"
        def nextRun = IntervalParser.getNextRun(
                "P1W",
                "UTC",
                "20250101T090000",
                "20251231T235959",
                epochNow
        )

        then: "next run should be Jan 22 at 9 AM (one week later)"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.dayOfMonth == 22
        nextRunTime.hour == 9
    }

    def "should return null for invalid interval"() {
        given: "an invalid interval"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run with invalid interval"
        def nextRun = IntervalParser.getNextRun(
                "INVALID",
                "UTC",
                "20250101T090000",
                "20251231T235959",
                epochNow
        )

        then: "should return null"
        nextRun == null
    }

    def "should respect end date boundary"() {
        given: "close to end date"
        def now = ZonedDateTime.of(2025, 1, 30, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run with end date on Jan 31 at noon"
        def nextRun = IntervalParser.getNextRun(
                "P1D",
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
        def nextRun = IntervalParser.getNextRun(
                "PT1H",
                "UTC",
                "20250101T090000",
                "20271231T235959"
        )

        then: "should use current time and return valid next run"
        nextRun != null
    }

    def "should handle 4 hour interval"() {
        given: "current time at 10:00"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for 4-hour interval starting at 8 AM"
        def nextRun = IntervalParser.getNextRun(
                "PT4H",
                "UTC",
                "20250115T080000",
                "20250116T235959",
                epochNow
        )

        then: "next run should be at 12:00 (8+4)"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.hour == 12
    }

    def "should handle 5 second interval"() {
        given: "current time at 10:00:03"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 3, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for 5-second interval"
        def nextRun = IntervalParser.getNextRun(
                "PT5S",
                "UTC",
                "20250115T100000",
                "20250115T101000",
                epochNow
        )

        then: "next run should be at 10:00:05"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("UTC"))
        nextRunTime.second == 5
    }

    def "should handle America/New_York timezone with interval"() {
        given: "time in New York"
        def now = ZonedDateTime.of(2025, 3, 10, 8, 0, 0, 0, ZoneId.of("America/New_York"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run for 1-hour interval"
        def nextRun = IntervalParser.getNextRun(
                "PT1H",
                "America/New_York",
                "20250310T070000",
                "20250310T180000",
                epochNow
        )

        then: "next run should be 1 hour from 7 AM after current time"
        nextRun != null
        def nextRunTime = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nextRun), ZoneId.of("America/New_York"))
        nextRunTime.hour == 9 // 7 AM + 2 hours (to get past 8 AM)
    }

    def "should return null when next interval exceeds end date"() {
        given: "very close to end date"
        def now = ZonedDateTime.of(2025, 1, 31, 11, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run with end date at 11:30"
        def nextRun = IntervalParser.getNextRun(
                "PT1H",
                "UTC",
                "20250131T100000",
                "20250131T113000",
                epochNow
        )

        then: "should return null because next run would be at 12:00"
        nextRun == null
    }

    @Unroll
    def "should handle various ISO 8601 durations: #interval"() {
        given: "a start time"
        def now = ZonedDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
        def epochNow = now.toInstant().toEpochMilli()

        when: "getting next run"
        def nextRun = IntervalParser.getNextRun(
                interval,
                "UTC",
                "20250115T090000",
                "20251231T235959",
                epochNow
        )

        then: "should calculate next run successfully"
        nextRun != null

        where:
        interval << ["PT30M", "PT1H", "PT2H", "PT6H", "PT12H", "P1D", "P2D", "P1W"]
    }
}
