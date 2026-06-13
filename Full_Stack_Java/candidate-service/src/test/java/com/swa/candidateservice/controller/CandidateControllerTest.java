package com.swa.candidateservice.controller;

import com.swa.candidateservice.service.CandidateService;
import com.swa.proj3commonmodule.dto.CandidateDTO;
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

class CandidateControllerTest {

    private CandidateService candidateService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        candidateService = mock(CandidateService.class);
        CandidateController controller = new CandidateController();
        ReflectionTestUtils.setField(controller, "candidateService", candidateService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void createCandidateProfileReturnsCandidate() throws Exception {
        CandidateDTO candidate = candidate("candidate-1");
        when(candidateService.registerCandidate(any(CandidateDTO.class))).thenReturn(candidate);

        mockMvc.perform(post("/create-candidate-profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Ada Lovelace\",\"email\":\"ada@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidateID").value("candidate-1"))
                .andExpect(jsonPath("$.fullName").value("Ada Lovelace"));
    }

    @Test
    void getByIdReturnsCandidate() throws Exception {
        when(candidateService.findById("candidate-1")).thenReturn(candidate("candidate-1"));

        mockMvc.perform(get("/candidate-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidateID").value("candidate-1"));
    }

    @Test
    void getAllCandidateReturnsList() throws Exception {
        when(candidateService.findAll()).thenReturn(List.of(candidate("candidate-1")));

        mockMvc.perform(get("/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].candidateID").value("candidate-1"));
    }

    private CandidateDTO candidate(String id) {
        return CandidateDTO.builder()
                .candidateID(id)
                .fullName("Ada Lovelace")
                .email("ada@example.com")
                .summary("Engineer")
                .skillDesc("Java")
                .address("Fairfield")
                .build();
    }
}
