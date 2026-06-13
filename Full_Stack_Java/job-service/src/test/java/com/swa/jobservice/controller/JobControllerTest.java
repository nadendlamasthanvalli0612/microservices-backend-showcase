package com.swa.jobservice.controller;

import com.swa.jobservice.service.JobService;
import com.swa.proj3commonmodule.dto.JobDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class JobControllerTest {

    private JobService jobService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        jobService = mock(JobService.class);
        JobController controller = new JobController();
        ReflectionTestUtils.setField(controller, "jobService", jobService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void createReturnsCreatedJob() throws Exception {
        when(jobService.createJob(any(JobDTO.class))).thenReturn(job("job-1"));

        mockMvc.perform(post("/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Java Developer\",\"description\":\"Build APIs\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.jobId").value("job-1"));
    }

    @Test
    void getByIdReturnsJob() throws Exception {
        when(jobService.findById("job-1")).thenReturn(job("job-1"));

        mockMvc.perform(get("/job-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java Developer"));
    }

    @Test
    void getAllJobReturnsJobs() throws Exception {
        when(jobService.findAll()).thenReturn(List.of(job("job-1")));

        mockMvc.perform(get("/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].jobId").value("job-1"));
    }

    private JobDTO job(String id) {
        return JobDTO.builder()
                .jobId(id)
                .title("Java Developer")
                .description("Build APIs")
                .position("Senior")
                .category("Engineering")
                .skills(List.of("Java", "Spring"))
                .build();
    }
}
