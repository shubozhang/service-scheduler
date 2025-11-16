package service.scheduler

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.annotation.Commit
import org.springframework.transaction.annotation.Transactional
import service.scheduler.entity.Job
import service.scheduler.repository.JobRepository
import java.time.Instant
import kotlin.random.Random

@SpringBootTest
@Transactional
@Commit
class JobDataPopulationTest {
    @Autowired
    private lateinit var jobRepository: JobRepository

    @Test
    fun `populate database with 10000 RRULE jobs`() {
        println("Starting to insert 10,000 RRULE jobs...")
        val startTime = System.currentTimeMillis()

        val jobs =
            (1..10000).map { index ->
                createRruleJob(index)
            }

        jobRepository.saveAll(jobs)

        val endTime = System.currentTimeMillis()
        println("Inserted 10,000 RRULE jobs in ${endTime - startTime}ms")
        println("Total jobs in database: ${jobRepository.count()}")
    }

    @Test
    fun `populate database with 10000 CRON jobs`() {
        println("Starting to insert 10,000 CRON jobs...")
        val startTime = System.currentTimeMillis()

        val jobs =
            (1..10000).map { index ->
                createCronJob(index)
            }

        jobRepository.saveAll(jobs)

        val endTime = System.currentTimeMillis()
        println("Inserted 10,000 CRON jobs in ${endTime - startTime}ms")
        println("Total jobs in database: ${jobRepository.count()}")
    }

    @Test
    fun `populate database with 10000 INTERVAL jobs`() {
        println("Starting to insert 10,000 INTERVAL jobs...")
        val startTime = System.currentTimeMillis()

        val jobs =
            (1..10000).map { index ->
                createIntervalJob(index)
            }

        jobRepository.saveAll(jobs)

        val endTime = System.currentTimeMillis()
        println("Inserted 10,000 INTERVAL jobs in ${endTime - startTime}ms")
        println("Total jobs in database: ${jobRepository.count()}")
    }

    @Test
    fun `populate database with all job types - 30000 total`() {
        println("Starting to insert 30,000 jobs (10,000 of each type)...")
        val startTime = System.currentTimeMillis()

        val rruleJobs = (1..10000).map { index -> createRruleJob(index) }
        val cronJobs = (1..10000).map { index -> createCronJob(index) }
        val intervalJobs = (1..10000).map { index -> createIntervalJob(index) }

        val allJobs = rruleJobs + cronJobs + intervalJobs

        jobRepository.saveAll(allJobs)

        val endTime = System.currentTimeMillis()
        println("Inserted 30,000 jobs in ${endTime - startTime}ms")
        println("Total jobs in database: ${jobRepository.count()}")

        // Verify counts by type
        val rruleCount = jobRepository.count() // Would need custom query to count by type
        println("RRULE jobs: ${rruleJobs.size}")
        println("CRON jobs: ${cronJobs.size}")
        println("INTERVAL jobs: ${intervalJobs.size}")
    }

    private fun createRruleJob(index: Int): Job {
        val timezones = listOf("UTC", "America/New_York", "Europe/London", "Asia/Tokyo")
        val types = listOf("BATCH", "REAL_TIME", "RECURRING", "SCHEDULED")

        val rrules =
            listOf(
                "FREQ=DAILY",
                "FREQ=WEEKLY;BYDAY=MO,WE,FR",
                "FREQ=MONTHLY;BYMONTHDAY=1",
                "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR",
                "FREQ=HOURLY;INTERVAL=4",
                "FREQ=DAILY;INTERVAL=2",
            )

        val startDates =
            listOf(
                "20250101T090000",
                "20250115T100000",
                "20250201T080000",
                "20250301T120000",
            )

        return Job(
            type = types.random(),
            timezone = timezones.random(),
            dateStart = startDates.random(),
            dateEnd = "20271231T235959",
            scheduleType = "RRULE",
            schedule = rrules.random(),
            nextRun = calculateRandomNextRun(),
            processed = 0L,
        )
    }

    private fun createCronJob(index: Int): Job {
        val timezones = listOf("UTC", "America/New_York", "Europe/London", "Asia/Tokyo")
        val types = listOf("BATCH", "REAL_TIME", "RECURRING", "SCHEDULED")

        val cronExpressions =
            listOf(
                "0 0 9 * * ?",
                "0 0 */6 * * ?",
                "0 */15 * * * ?",
                "0 0 12 * * MON-FRI",
                "0 30 8 1 * ?",
                "0 0 0 * * ?",
                "0 0 6,12,18 * * ?",
            )

        val startDates =
            listOf(
                "20250101T090000",
                "20250115T100000",
                "20250201T080000",
                "20250301T120000",
            )

        return Job(
            type = types.random(),
            timezone = timezones.random(),
            dateStart = startDates.random(),
            dateEnd = "20271231T235959",
            scheduleType = "CRON",
            schedule = cronExpressions.random(),
            nextRun = calculateRandomNextRun(),
            processed = 0L,
        )
    }

    private fun createIntervalJob(index: Int): Job {
        val timezones = listOf("UTC", "America/New_York", "Europe/London", "Asia/Tokyo")
        val types = listOf("BATCH", "REAL_TIME", "RECURRING", "SCHEDULED")

        val intervals =
            listOf(
                "PT15M",
                "PT30M",
                "PT1H",
                "PT2H",
                "PT4H",
                "PT6H",
                "PT12H",
                "P1D",
                "P1W",
            )

        val startDates =
            listOf(
                "20250101T090000",
                "20250115T100000",
                "20250201T080000",
                "20250301T120000",
            )

        return Job(
            type = types.random(),
            timezone = timezones.random(),
            dateStart = startDates.random(),
            dateEnd = "20271231T235959",
            scheduleType = "INTERVAL",
            schedule = intervals.random(),
            nextRun = calculateRandomNextRun(),
            processed = 0L,
        )
    }

    private fun calculateRandomNextRun(): Long {
        // Generate random nextRun between now and 7 days from now
        val now = Instant.now().toEpochMilli()
        val sevenDaysInMillis = 7L * 24 * 60 * 60 * 1000
        return now + Random.nextLong(sevenDaysInMillis)
    }
}
