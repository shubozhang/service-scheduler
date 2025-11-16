# Service Scheduler

A Kotlin-based Spring Boot application for managing scheduled jobs with CRUD operations.

## Technologies

- Kotlin 1.9.20
- Spring Boot 3.2.0
- Spring Data JPA
- PostgreSQL
- Gradle

## Prerequisites

- Java 17 or higher
- PostgreSQL database running on port 25432
- Database: `pg12`
- Username: `pg12`
- Password: `pg12`

## Running the Application

```bash
./gradlew bootRun
```

The application will start on `http://localhost:8080`

## API Endpoints

### Base URL
```
http://localhost:8080/api/jobs
```

### 1. Create a Job

**POST** `/api/jobs`

**Note:** The `created`, `modified`, `nextRun`, and `processed` fields are managed by the backend and should NOT be included in the request body. They will be automatically set/updated by the server:
- `nextRun` is calculated automatically based on the schedule type (RRULE, CRON, or INTERVAL)
- `created` and `modified` are set by Hibernate
- `processed` defaults to epoch time

```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "BATCH",
    "timezone": "America/New_York",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "CRON",
    "schedule": "0 0 9 * * ?"
  }'
```

**Response (201 Created):**
```json
{
  "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "type": "BATCH",
  "timezone": "America/New_York",
  "dateStart": "20250101T090000",
  "dateEnd": "20271231T235959",
  "scheduleType": "CRON",
  "schedule": "0 0 9 * * ?",
  "nextRun": 1735729200000,
  "created": "2025-01-15T10:30:00Z",
  "modified": "2025-01-15T10:30:00Z"
}
```

### 2. Get All Jobs

**GET** `/api/jobs`

```bash
curl -X GET http://localhost:8080/api/jobs
```

**Response (200 OK):**
```json
[
  {
    "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
    "type": "BATCH",
    "timezone": "America/New_York",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "CRON",
    "schedule": "0 0 9 * * ?"
  },
  {
    "id": "b2c3d4e5-f6g7-8901-bcde-fg2345678901",
    "type": "REAL_TIME",
    "timezone": "UTC",
    "dateStart": "20250201T100000",
    "dateEnd": "20271231T235959",
    "scheduleType": "INTERVAL",
    "schedule": "PT1H",
    "nextRun": 1738407600000,
    "created": "2025-02-01T10:00:00Z",
    "modified": "2025-02-01T10:00:00Z"
  }
]
```

### 3. Get Job by ID

**GET** `/api/jobs/{id}`

```bash
curl -X GET http://localhost:8080/api/jobs/a1b2c3d4-e5f6-7890-abcd-ef1234567890
```

**Response (200 OK):**
```json
{
  "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "type": "BATCH",
  "timezone": "America/New_York",
  "dateStart": "20250101T090000",
  "dateEnd": "20271231T235959",
  "scheduleType": "CRON",
  "schedule": "0 0 9 * * ?",
  "nextRun": 1735729200000,
  "created": "2025-01-15T10:30:00Z",
  "modified": "2025-01-15T10:30:00Z"
}
```

**Response (404 Not Found):**
```
(empty body)
```

### 4. Update a Job

**PUT** `/api/jobs/{id}`

**Note:** The `created` field cannot be updated. The `modified` and `nextRun` fields will be automatically updated by the server:
- `nextRun` is recalculated based on the updated schedule
- `modified` is updated to current timestamp
Do not include these fields in the request body.

```bash
curl -X PUT http://localhost:8080/api/jobs/a1b2c3d4-e5f6-7890-abcd-ef1234567890 \
  -H "Content-Type: application/json" \
  -d '{
    "type": "BATCH",
    "timezone": "Europe/London",
    "dateStart": "20250115T100000",
    "dateEnd": "20271231T235959",
    "scheduleType": "CRON",
    "schedule": "0 0 10 * * ?"
  }'
```

**Response (200 OK):**
```json
{
  "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "type": "BATCH",
  "timezone": "Europe/London",
  "dateStart": "20250115T100000",
  "dateEnd": "20271231T235959",
  "scheduleType": "CRON",
  "schedule": "0 0 10 * * ?",
  "nextRun": 1737104400000,
  "created": "2025-01-15T10:30:00Z",
  "modified": "2025-01-15T11:00:00Z"
}
```

### 5. Delete a Job

**DELETE** `/api/jobs/{id}`

```bash
curl -X DELETE http://localhost:8080/api/jobs/a1b2c3d4-e5f6-7890-abcd-ef1234567890
```

**Response (204 No Content):**
```
(empty body)
```

**Response (404 Not Found):**
```
(empty body)
```

## Field Validations

### Date Format

The `dateStart` and `dateEnd` fields must follow the format: `yyyyMMddTHHmmss`

**Valid Examples:**
- `20250101T090000` (Jan 1, 2025, 09:00:00)
- `20271231T235959` (Dec 31, 2027, 23:59:59)

**Invalid Examples:**
- `2025-01-01T09:00:00` (contains hyphens and colons)
- `20250101090000` (missing 'T' separator)
- `01/01/2025 09:00:00` (wrong format)

If an invalid format is provided, the API will return a `400 Bad Request` error.

### Schedule Type

The `scheduleType` field must be one of the following values:
- **CRON** - Cron expression format
- **RRULE** - iCalendar recurrence rule (RFC 5545)
- **INTERVAL** - ISO 8601 duration format

**Invalid Example:**
```json
{
  "scheduleType": "DAILY"
}
```
This will return a `400 Bad Request` error with message: "scheduleType must be one of: CRON, RRULE, INTERVAL"

## Schedule Type Examples

### RRULE (iCalendar Recurrence Rule)

RRULE follows the [RFC 5545](https://tools.ietf.org/html/rfc5545) iCalendar format for defining recurring events.

#### Daily Recurrence

Run every day:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "UTC",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=DAILY"
  }'
```

Run every 2 days:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "UTC",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=DAILY;INTERVAL=2"
  }'
```

#### Weekly Recurrence

Run every Monday:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "America/New_York",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=WEEKLY;BYDAY=MO"
  }'
```

Run every Monday, Wednesday, and Friday:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "America/New_York",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=WEEKLY;BYDAY=MO,WE,FR"
  }'
```

Run every weekday (Monday through Friday):
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "UTC",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR"
  }'
```

#### Monthly Recurrence

Run on the 1st of every month:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "UTC",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=MONTHLY;BYMONTHDAY=1"
  }'
```

Run on the 1st and 15th of every month:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "UTC",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=MONTHLY;BYMONTHDAY=1,15"
  }'
```

Run on the first Monday of every month:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "UTC",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=MONTHLY;BYDAY=1MO"
  }'
```

Run on the last day of every month:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "UTC",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=MONTHLY;BYMONTHDAY=-1"
  }'
```

#### Yearly Recurrence

Run every year on January 1st:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "UTC",
    "dateStart": "20250101T000000",
    "dateEnd": "20301231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=YEARLY;BYMONTH=1;BYMONTHDAY=1"
  }'
```

#### Hourly Recurrence

Run every hour:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "UTC",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=HOURLY"
  }'
```

Run every 4 hours:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "UTC",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=HOURLY;INTERVAL=4"
  }'
```

#### Complex RRULE Patterns

Run every weekday at 9 AM, limited to 100 occurrences:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "America/New_York",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR;COUNT=100"
  }'
```

Run every 2 weeks on Monday and Thursday:
```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "RECURRING",
    "timezone": "UTC",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "RRULE",
    "schedule": "FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,TH"
  }'
```

### RRULE Components

Common RRULE components:
- `FREQ`: Frequency (SECONDLY, MINUTELY, HOURLY, DAILY, WEEKLY, MONTHLY, YEARLY)
- `INTERVAL`: Interval between recurrences (e.g., INTERVAL=2 for every 2 days/weeks/months)
- `COUNT`: Maximum number of occurrences
- `UNTIL`: End date for recurrence (alternative to COUNT)
- `BYDAY`: Days of the week (MO, TU, WE, TH, FR, SA, SU)
- `BYMONTHDAY`: Day of the month (1-31, or -1 for last day)
- `BYMONTH`: Month of the year (1-12)
- `BYHOUR`: Hour of the day (0-23)
- `BYMINUTE`: Minute of the hour (0-59)

### Other Schedule Types

#### CRON Expression

```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "BATCH",
    "timezone": "America/New_York",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "CRON",
    "schedule": "0 0 9 * * ?"
  }'
```

#### ISO 8601 Duration (INTERVAL)

```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "REAL_TIME",
    "timezone": "UTC",
    "dateStart": "20250101T090000",
    "dateEnd": "20271231T235959",
    "scheduleType": "INTERVAL",
    "schedule": "PT1H"
  }'
```

Common ISO 8601 durations:
- `PT30M` - Every 30 minutes
- `PT1H` - Every hour
- `PT2H` - Every 2 hours
- `P1D` - Every day
- `P1W` - Every week

## Error Responses

### Validation Error (400 Bad Request)
```json
{
  "timestamp": "2025-01-15T10:30:00.000+00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "dateStart must be in format yyyyMMddTHHmmss (e.g., 20231225T143000)",
  "path": "/api/jobs"
}
```

## Auto-Managed Fields

The following fields are automatically managed by the backend and should **NOT** be included in POST or PUT request bodies:

- **created** (Instant): Automatically set when a job is created. Cannot be updated.
- **modified** (Instant): Automatically set when a job is created and updated whenever the job is modified.
- **nextRun** (Long): Managed by the scheduling service to track the next execution time in epoch milliseconds.
- **processed** (Instant): Timestamp indicating when the job was last processed by the scheduler. Used to prevent duplicate processing.

**Behavior:**
- **On Create (POST)**: Both `created` and `modified` are set to the current timestamp
- **On Update (PUT)**: Only `modified` is updated to the current timestamp; `created` remains unchanged

## Database Schema

The application uses Hibernate with `ddl-auto: update`, which will automatically create the `jobs` table:

```sql
CREATE TABLE jobs (
    id VARCHAR(255) PRIMARY KEY,
    type VARCHAR(255) NOT NULL,
    timezone VARCHAR(255) NOT NULL,
    date_start VARCHAR(255) NOT NULL,
    date_end VARCHAR(255) NOT NULL,
    schedule_type VARCHAR(255) NOT NULL,
    schedule VARCHAR(255) NOT NULL,
    next_run BIGINT,
    created TIMESTAMP NOT NULL,
    modified TIMESTAMP NOT NULL,
    processed TIMESTAMP NOT NULL DEFAULT '1970-01-01 00:00:00'
);

CREATE INDEX idx_next_run ON jobs(next_run);
CREATE INDEX idx_schedule_type ON jobs(schedule_type);
CREATE INDEX idx_processed ON jobs(processed);
```

## Configuration

Database configuration is in `src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:25432/pg12
    username: pg12
    password: pg12
```

To use a different database, update the `application.yml` file accordingly.

## Build

```bash
# Build the project
./gradlew build

# Run tests
./gradlew test

# Clean build
./gradlew clean build
```

## Project Structure

```
src/
├── main/
│   ├── kotlin/
│   │   └── service/
│   │       └── scheduler/
│   │           ├── Main.kt                    # Spring Boot application entry point
│   │           ├── controller/
│   │           │   └── JobController.kt       # REST API endpoints
│   │           ├── service/
│   │           │   └── JobService.kt          # Business logic
│   │           ├── repository/
│   │           │   └── JobRepository.kt       # Data access layer
│   │           └── entity/
│   │               └── Job.kt                 # JPA entity
│   └── resources/
│       └── application.yml                    # Application configuration
└── test/
    └── kotlin/
```
