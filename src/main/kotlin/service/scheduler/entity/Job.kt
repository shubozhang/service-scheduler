package service.scheduler.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import jakarta.validation.constraints.Pattern
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "jobs",
    indexes = [
        Index(name = "idx_next_run", columnList = "next_run"),
        Index(name = "idx_schedule_type", columnList = "schedule_type"),
        Index(name = "idx_processed", columnList = "processed"),
    ],
)
data class Job(
    @Id
    val id: String = UUID.randomUUID().toString(),
    @Column(nullable = false)
    val type: String,
    @Column(nullable = false)
    val timezone: String,
    @Column(nullable = false)
    @field:Pattern(
        regexp = "^\\d{8}T\\d{6}$",
        message = "dateStart must be in format yyyyMMddTHHmmss (e.g., 20231225T143000)",
    )
    val dateStart: String,
    @Column(nullable = false)
    @field:Pattern(
        regexp = "^\\d{8}T\\d{6}$",
        message = "dateEnd must be in format yyyyMMddTHHmmss (e.g., 20231225T143000)",
    )
    val dateEnd: String,
    @Column(nullable = false)
    @field:Pattern(
        regexp = "^(CRON|RRULE|INTERVAL)$",
        message = "scheduleType must be one of: CRON, RRULE, INTERVAL",
    )
    val scheduleType: String,
    @Column(nullable = false)
    val schedule: String,
    @Column(name = "next_run")
    val nextRun: Long? = null,
    @CreationTimestamp
    @Column(name = "created", nullable = false, updatable = false)
    val created: Instant? = null,
    @UpdateTimestamp
    @Column(name = "modified", nullable = false)
    val modified: Instant? = null,
    @Column(name = "processed", nullable = false)
    val processed: Long = 0L,
)
