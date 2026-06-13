package com.swa.application.controller;

import com.swa.application.dto.ApplicationDto;
import com.swa.application.repository.ApplicationRepository;
import com.swa.application.response.ServerResponse;
import com.swa.application.service.ApplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApplicationControllerTest {

    private ApplicationService applicationService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        applicationService = mock(ApplicationService.class);
        ApplicationController controller = new ApplicationController();
        ReflectionTestUtils.setField(controller, "applicationService", applicationService);
        ReflectionTestUtils.setField(controller, "applicationRepository", mock(ApplicationRepository.class));
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void statusReturnsServiceMessage() throws Exception {
        mockMvc.perform(get("/apply/status"))
                .andExpect(status().isOk())
                .andExpect(content().string(" APPLICATION_SERVICE running ..."));
    }

    @Test
    void saveReturnsServerResponse() throws Exception {
        when(applicationService.save(any(ApplicationDto.class))).thenReturn(ServerResponse.builder()
                .statusCode(201)
                .message("Checking job... Please try later.")
                .build());

        mockMvc.perform(post("/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"candidateId\":\"candidate-1\",\"jobId\":\"job-1\",\"resumeVersion\":1.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(201));
    }

    @Test
    void findAllReturnsApplications() throws Exception {
        when(applicationService.findAll()).thenReturn(List.of(applicationDto("app-1")));

        mockMvc.perform(get("/apply"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("app-1"));
    }

    @Test
    void findByIdReturnsApplication() throws Exception {
        when(applicationService.findById("app-1")).thenReturn(applicationDto("app-1"));

        mockMvc.perform(get("/apply/app-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("app-1"));
    }

    @Test
    void updateReturnsUpdatedApplication() throws Exception {
        when(applicationService.update(any(ApplicationDto.class))).thenReturn(applicationDto("app-1"));

        mockMvc.perform(put("/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"app-1\",\"candidateId\":\"candidate-1\",\"jobId\":\"job-1\",\"resumeVersion\":2.0,\"status\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true));
    }

    private ApplicationDto applicationDto(String id) {
        return ApplicationDto.builder()
                .id(id)
                .candidateId("candidate-1")
                .jobId("job-1")
                .resumeVersion(2.0f)
                .date(LocalDate.of(2026, 1, 15))
                .status(true)
                .build();
    }
}
