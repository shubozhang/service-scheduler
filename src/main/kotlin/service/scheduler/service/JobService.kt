package service.scheduler.service

import org.springframework.stereotype.Service
import service.scheduler.entity.Job
import service.scheduler.repository.JobRepository
import service.scheduler.utils.CronParser
import service.scheduler.utils.IntervalParser
import service.scheduler.utils.RruleParser
import java.time.Instant

@Service
class JobService(private val jobRepository: JobRepository) {
    fun createJob(job: Job): Job {
        // Calculate nextRun based on schedule type
        val nextRun = calculateNextRun(job)

        // Create job with calculated nextRun
        val jobWithNextRun = job.copy(nextRun = nextRun)

        return jobRepository.save(jobWithNextRun)
    }

    fun getAllJobs(): List<Job> {
        return jobRepository.findAll()
    }

    fun getJobById(id: String): Job? {
        return jobRepository.findById(id).orElse(null)
    }

    fun updateJob(
        id: String,
        updatedJob: Job,
    ): Job? {
        return if (jobRepository.existsById(id)) {
            // Recalculate nextRun when updating
            val nextRun = calculateNextRun(updatedJob)
            jobRepository.save(updatedJob.copy(id = id, nextRun = nextRun))
        } else {
            null
        }
    }

    fun deleteJob(id: String): Boolean {
        return if (jobRepository.existsById(id)) {
            jobRepository.deleteById(id)
            true
        } else {
            false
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
