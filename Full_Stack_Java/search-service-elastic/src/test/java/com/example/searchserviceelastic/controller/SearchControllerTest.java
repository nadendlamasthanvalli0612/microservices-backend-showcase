package com.example.searchserviceelastic.controller;

import com.example.searchserviceelastic.entity.CandidateEntity;
import com.example.searchserviceelastic.entity.JobEntity;
import com.example.searchserviceelastic.service.CandidateService;
import com.example.searchserviceelastic.service.JobService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SearchControllerTest {

    private JobService jobService;
    private CandidateService candidateService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        jobService = mock(JobService.class);
        candidateService = mock(CandidateService.class);
        SearchController controller = new SearchController();
        ReflectionTestUtils.setField(controller, "jobService", jobService);
        ReflectionTestUtils.setField(controller, "candidateService", candidateService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void jobDataResponseSearchesByTitle() throws Exception {
        JobEntity job = new JobEntity();
        job.setJobId("job-1");
        job.setTitle("Java Developer");
        when(jobService.findAllByTitle("Java")).thenReturn(List.of(job));

        mockMvc.perform(get("/job/all").param("title", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].jobId").value("job-1"));
    }

    @Test
    void getJobByIdReturnsJob() throws Exception {
        JobEntity job = new JobEntity();
        job.setJobId("job-1");
        when(jobService.findOne("job-1")).thenReturn(job);

        mockMvc.perform(get("/job/job-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").value("job-1"));
    }

    @Test
    void candidateDataResponseSearchesByName() throws Exception {
        CandidateEntity candidate = new CandidateEntity();
        candidate.setCandidateId("candidate-1");
        candidate.setFullName("Ada Lovelace");
        when(candidateService.findAllByName("Ada")).thenReturn(List.of(candidate));

        mockMvc.perform(get("/candidate/all").param("fullName", "Ada"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].candidateId").value("candidate-1"));
    }

    @Test
    void getCandidateByIdReturnsCandidate() throws Exception {
        CandidateEntity candidate = new CandidateEntity();
        candidate.setCandidateId("candidate-1");
        when(candidateService.findOne("candidate-1")).thenReturn(candidate);

        mockMvc.perform(get("/candidate/candidate-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidateId").value("candidate-1"));
    }
}
