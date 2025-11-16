package service.scheduler.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import service.scheduler.entity.Job

@Repository
interface JobRepository : JpaRepository<Job, String> {
    /**
     * Fetch and lock jobs ready for processing
     * Uses FOR UPDATE SKIP LOCKED to avoid lock contention
     */
    @Query(
        value = """
            SELECT * FROM jobs
            WHERE schedule_type = :scheduleType
            AND (next_run < :now OR next_run is NULL)
            AND (processed < :now OR processed is NULL)
            ORDER BY next_run ASC
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
        """,
        nativeQuery = true,
    )
    fun fetchJobsForProcessing(
        @Param("scheduleType") scheduleType: String,
        @Param("now") now: Long,
        @Param("limit") limit: Int,
    ): List<Job>

    /**
     * Update processed timestamp for a job
     */
    @Modifying
    @Query("UPDATE Job j SET j.processed = :processed WHERE j.id = :id")
    fun updateProcessedTime(
        @Param("id") id: String,
        @Param("processed") processed: Long,
    ): Int

    /**
     * Update nextRun timestamp for a job
     */
    @Modifying
    @Query("UPDATE Job j SET j.nextRun = :nextRun WHERE j.id = :id")
    fun updateNextRun(
        @Param("id") id: String,
        @Param("nextRun") nextRun: Long?,
    ): Int
}
