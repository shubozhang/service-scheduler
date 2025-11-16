# Integration Tests - Database Population

This directory contains integration tests for populating the database with test data.

## Overview

The `JobDataPopulationTest` class provides tests to populate the database with jobs:
- 10,000 RRULE jobs
- 10,000 CRON jobs
- 10,000 INTERVAL jobs
- Or all 30,000 jobs at once

## Prerequisites

1. **PostgreSQL must be running** on port 25432
2. **Database `pg12` must exist**
3. **Application configuration** in `application.yml` must be correct

## Running Application at Local
```bash
./gradlew clean ktlintFormat build bootRun
```

## Running Integration Tests

### Run all 30,000 jobs at once
```bash
./gradlew integratedTest --tests "*populate database with all job types*"
```

### Run specific schedule type tests

**RRULE only (10,000 jobs):**
```bash
./gradlew integratedTest --tests "*populate database with 10000 RRULE jobs*"
```

**CRON only (10,000 jobs):**
```bash
./gradlew integratedTest --tests "*populate database with 10000 CRON jobs*"
```

**INTERVAL only (10,000 jobs):**
```bash
./gradlew integratedTest --tests "*populate database with 10000 INTERVAL jobs*"
```

### Run all integration tests
```bash
./gradlew integratedTest
```

## Job Variety

Each test creates diverse jobs with random combinations of:

### RRULE Jobs
- **RRULEs**: `FREQ=DAILY`, `FREQ=WEEKLY;BYDAY=MO,WE,FR`, `FREQ=MONTHLY;BYMONTHDAY=1`, etc.
- **Timezones**: UTC, America/New_York, Europe/London, Asia/Tokyo
- **Types**: BATCH, REAL_TIME, RECURRING, SCHEDULED
- **Start dates**: Various dates in 2025
- **Next run**: Random times within next 7 days

### CRON Jobs
- **Expressions**: `0 0 9 * * ?`, `0 */15 * * * ?`, `0 0 12 * * MON-FRI`, etc.
- **Patterns**: Daily, hourly, every 15 minutes, weekdays, monthly
- **Timezones**: UTC, America/New_York, Europe/London, Asia/Tokyo
- **Types**: BATCH, REAL_TIME, RECURRING, SCHEDULED

### INTERVAL Jobs
- **Intervals**: PT15M, PT1H, PT4H, P1D, P1W, etc.
- **Durations**: 15 minutes to 1 week
- **Timezones**: UTC, America/New_York, Europe/London, Asia/Tokyo
- **Types**: BATCH, REAL_TIME, RECURRING, SCHEDULED

## Expected Output

```
Starting to insert 30,000 jobs (10,000 of each type)...
Inserted 30,000 jobs in 5234ms
Total jobs in database: 30000
RRULE jobs: 10000
CRON jobs: 10000
INTERVAL jobs: 10000
```

## Performance

Typical insertion times (depends on hardware):
- 10,000 jobs: ~1-2 seconds
- 30,000 jobs: ~3-6 seconds

## Cleanup

To clean up the database after testing:

```sql
DELETE FROM jobs;
```

Or truncate:
```sql
TRUNCATE TABLE jobs;
```

## Notes

- Jobs are created with random `nextRun` times within the next 7 days
- `processed` is set to epoch time (1970-01-01)
- Each job gets a unique UUID as its ID
- Jobs span multiple timezones for realistic testing
- All jobs have end date set to 2027-12-31
- **Data persists permanently**: Tests use `@Commit` annotation to ensure data is committed to the database and not rolled back
