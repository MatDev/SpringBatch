package com.xanxs.engine_core_job.api.controller;

import com.xanxs.engine_core_job.api.dto.JobRunRequest;
import com.xanxs.engine_core_job.api.dto.JobRunResponse;
import com.xanxs.engine_core_job.api.dto.JobStatusResponse;
import com.xanxs.engine_core_job.api.exception.ResourceNotFoundException;
import com.xanxs.engine_core_job.domain.entity.CoreExecution;
import com.xanxs.engine_core_job.domain.repository.CoreExecutionRepository;
import com.xanxs.engine_core_job.job.factory.JobFactory;
import com.xanxs.engine_core_job.job.registry.BatchJobRegistry;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/jobs")
@RequiredArgsConstructor
public class CoreJobController {

    private final JobFactory jobFactory;
    private final BatchJobRegistry jobRegistry;
    private final CoreExecutionRepository executionRepository;

    @PostMapping("/run")
    public ResponseEntity<JobRunResponse> run(@Valid @RequestBody JobRunRequest request) {
        String executionId = jobFactory.launch(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(JobRunResponse.builder()
                        .coreExecutionId(executionId)
                        .status("RUNNING")
                        .message("Job aceptado para ejecución")
                        .build());
    }

    @GetMapping("/{coreExecutionId}/status")
    public ResponseEntity<JobStatusResponse> getStatus(
            @PathVariable String coreExecutionId) {
        CoreExecution execution = executionRepository.findById(coreExecutionId)
                .orElseThrow(() -> new ResourceNotFoundException("Ejecución", coreExecutionId));
        return ResponseEntity.ok(toStatus(execution));
    }

    @GetMapping("/available")
    public ResponseEntity<List<String>> getAvailableJobs() {
        return ResponseEntity.ok(jobRegistry.getAll().keySet().stream().sorted().toList());
    }

    @GetMapping
    public ResponseEntity<List<JobStatusResponse>> getExecutions() {
        return ResponseEntity.ok(executionRepository.findAll().stream()
                .map(this::toStatus)
                .toList());
    }

    private JobStatusResponse toStatus(CoreExecution execution) {
        return JobStatusResponse.builder()
                .coreExecutionId(execution.getId())
                .jobName(execution.getJobName())
                .status(execution.getStatus())
                .totalRecords(execution.getTotalRecords())
                .successRecords(execution.getSuccessRecords())
                .errorRecords(execution.getErrorRecords())
                .startedAt(execution.getStartedAt())
                .finishedAt(execution.getFinishedAt())
                .build();
    }
}
