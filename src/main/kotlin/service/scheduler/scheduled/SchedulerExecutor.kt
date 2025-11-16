package service.scheduler.scheduled

import org.springframework.stereotype.Service
import service.scheduler.entity.Job
import service.scheduler.repository.JobRepository
import service.scheduler.utils.CronParser
import service.scheduler.utils.IntervalParser
import service.scheduler.utils.RruleParser
import java.time.Instant
import java.util.concurrent.ThreadPoolExecutor

@Service
class SchedulerExecutor(
    private val jobRepository: JobRepository,
) {
    /**
     * Execute jobs for a specific schedule type
     * Fetches jobs and updates their processed timestamp
     */
    fun execute(
        scheduleType: String,
        now: Long,
        processedTime: Long,
        threadPool: ThreadPoolExecutor,
    ) {
        try {
            // Fetch all jobs that need processing
            val allJobs = jobRepository.findAll()
            val jobs =
                allJobs.filter { job ->
                    job.scheduleType == scheduleType &&
                        (job.nextRun == null || job.nextRun < now) &&
                        job.processed < now
                }.take(1000)

            if (jobs.isEmpty()) {
                return
            }

            println("Found ${jobs.size} jobs of type $scheduleType ready for processing")

            // Update processed time for all fetched jobs
            jobs.forEach { job ->
                try {
                    val updatedJob = job.copy(processed = processedTime)
                    jobRepository.save(updatedJob)
                } catch (e: Exception) {
                    println("Error updating processed time for job ${job.id}: ${e.message}")
                }
            }

            // Submit jobs to thread pool for execution
            jobs.forEach { job ->
                threadPool.submit {
                    try {
                        processJob(job)
                    } catch (e: Exception) {
                        println("Fatal error processing job ${job.id}: ${e.message}")
                        e.printStackTrace()
                    }
                }
            }
        } catch (e: Exception) {
            println("Error executing jobs for scheduleType=$scheduleType: ${e.message}")
            e.printStackTrace()
        }
    }

    /**
     * Process a single job
     * Executes the job and calculates the next run time
     */
    fun processJob(job: Job) {
        try {
            println("Processing job: id=${job.id}, type=${job.type}, scheduleType=${job.scheduleType}")

            // TODO: Implement actual job execution logic here
            // This is where you would execute the actual job task
            // For example: call an HTTP endpoint, run a script, send a notification, etc.

            // Simulate job execution
            Thread.sleep(100)

            // Calculate next run time based on schedule type
            val nextRun = calculateNextRun(job)

            // Update nextRun in database
            val updatedJob = job.copy(nextRun = nextRun)
            jobRepository.save(updatedJob)

            if (nextRun != null) {
                println("Updated nextRun for job ${job.id} to ${Instant.ofEpochMilli(nextRun)}")
            } else {
                println("No more runs for job ${job.id}, nextRun set to null")
            }

            println("Completed job: id=${job.id}")
        } catch (e: Exception) {
            println("Error processing job ${job.id}: ${e.message}")
            e.printStackTrace()
            // Continue to next job - don't re-throw
        }
    }

    /**
     * Calculate the next run time based on schedule type
     */
    private fun calculateNextRun(job: Job): Long? {
        val now = Instant.now().toEpochMilli()

        return when (job.scheduleType) {
            "RRULE" -> {
                RruleParser.getNextRun(
                    rrule = job.schedule,
                    timezone = job.timezone,
                    dtStart = job.dateStart,
                    dtEnd = job.dateEnd,
                    epochNow = now,
                )
            }
            "CRON" -> {
                CronParser.getNextRun(
                    cron = job.schedule,
                    timezone = job.timezone,
                    dtStart = job.dateStart,
                    dtEnd = job.dateEnd,
                    epochNow = now,
                )
            }
            "INTERVAL" -> {
                IntervalParser.getNextRun(
                    interval = job.schedule,
                    timezone = job.timezone,
                    dtStart = job.dateStart,
                    dtEnd = job.dateEnd,
                    epochNow = now,
                )
            }
            else -> {
                println("Unknown schedule type: ${job.scheduleType}")
                null
            }
        }
    }
}
