package service.scheduler.scheduled

import jakarta.annotation.PreDestroy
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.concurrent.Executors
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

@Component
class Scheduler(
    private val schedulerExecutor: SchedulerExecutor,
) {
    private val threadPool: ThreadPoolExecutor = Executors.newFixedThreadPool(10) as ThreadPoolExecutor

    /**
     * Runs every 1 minute (60,000 milliseconds)
     * Triggered automatically once the application starts
     */
    @Scheduled(fixedRate = 60000)
    fun run() {
        val now = Instant.now()
        println("Scheduler running at: $now")

        val nowMillis = now.toEpochMilli()
        val processedTime = now.plusSeconds(60).toEpochMilli()

        // Execute jobs for each schedule type
        schedulerExecutor.execute("RRULE", nowMillis, processedTime, threadPool)
        schedulerExecutor.execute("CRON", nowMillis, processedTime, threadPool)
        schedulerExecutor.execute("INTERVAL", nowMillis, processedTime, threadPool)
    }

    /**
     * Shutdown thread pool gracefully when application stops
     */
    @PreDestroy
    fun shutdown() {
        println("Shutting down scheduler thread pool...")
        threadPool.shutdown()
        try {
            if (!threadPool.awaitTermination(60, TimeUnit.SECONDS)) {
                threadPool.shutdownNow()
            }
        } catch (e: InterruptedException) {
            threadPool.shutdownNow()
            Thread.currentThread().interrupt()
        }
        println("Scheduler thread pool shut down complete")
    }
}
