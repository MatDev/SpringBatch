package com.xanxs.engine_core_job.api.controller;

import com.xanxs.engine_core_job.domain.entity.CoreExecution;
import com.xanxs.engine_core_job.domain.repository.CoreExecutionRepository;
import com.xanxs.engine_core_job.job.factory.JobFactory;
import com.xanxs.engine_core_job.job.registry.BatchJobRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CoreJobController.class)
class CoreJobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JobFactory jobFactory;

    @MockitoBean
    private BatchJobRegistry jobRegistry;

    @MockitoBean
    private CoreExecutionRepository executionRepository;

    @Test
    void acceptsValidJobRunRequest() throws Exception {
        when(jobFactory.launch(any())).thenReturn("execution-123");

        mockMvc.perform(post("/api/v1/jobs/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"jobName":"genericFileJob","templateId":1,"filePath":"/data/input.txt"}
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.coreExecutionId").value("execution-123"))
                .andExpect(jsonPath("$.status").value("RUNNING"));
    }

    @Test
    void returnsBadRequestForInvalidJobRunRequest() throws Exception {
        mockMvc.perform(post("/api/v1/jobs/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"jobName":"","templateId":null,"filePath":""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsPersistedExecutionStatus() throws Exception {
        when(executionRepository.findById("execution-123"))
                .thenReturn(Optional.of(CoreExecution.builder()
                        .id("execution-123")
                        .jobName("genericFileJob")
                        .templateId(1L)
                        .filePath("/data/input.txt")
                        .status("COMPLETED")
                        .totalRecords(10)
                        .successRecords(9)
                        .errorRecords(1)
                        .startedAt(LocalDateTime.of(2026, 12, 18, 12, 0))
                        .finishedAt(LocalDateTime.of(2026, 12, 18, 12, 1))
                        .build()));

        mockMvc.perform(get("/api/v1/jobs/execution-123/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.totalRecords").value(10))
                .andExpect(jsonPath("$.errorRecords").value(1));
    }

    @Test
    void returnsNotFoundForUnknownExecution() throws Exception {
        when(executionRepository.findById("missing")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/jobs/missing/status"))
                .andExpect(status().isNotFound());
    }
}
