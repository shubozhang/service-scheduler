package service.scheduler.controller

import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import service.scheduler.entity.Job
import service.scheduler.service.JobService

@RestController
@RequestMapping("/api/jobs")
class JobController(private val jobService: JobService) {
    @PostMapping
    fun createJob(
        @Valid @RequestBody job: Job,
    ): ResponseEntity<Job> {
        val createdJob = jobService.createJob(job)
        return ResponseEntity.status(HttpStatus.CREATED).body(createdJob)
    }

    @GetMapping
    fun getAllJobs(): ResponseEntity<List<Job>> {
        val jobs = jobService.getAllJobs()
        return ResponseEntity.ok(jobs)
    }

    @GetMapping("/{id}")
    fun getJobById(
        @PathVariable id: String,
    ): ResponseEntity<Job> {
        val job = jobService.getJobById(id)
        return if (job != null) {
            ResponseEntity.ok(job)
        } else {
            ResponseEntity.notFound().build()
        }
    }

    @PutMapping("/{id}")
    fun updateJob(
        @PathVariable id: String,
        @Valid @RequestBody job: Job,
    ): ResponseEntity<Job> {
        val updatedJob = jobService.updateJob(id, job)
        return if (updatedJob != null) {
            ResponseEntity.ok(updatedJob)
        } else {
            ResponseEntity.notFound().build()
        }
    }

    @DeleteMapping("/{id}")
    fun deleteJob(
        @PathVariable id: String,
    ): ResponseEntity<Void> {
        val deleted = jobService.deleteJob(id)
        return if (deleted) {
            ResponseEntity.noContent().build()
        } else {
            ResponseEntity.notFound().build()
        }
    }
}
