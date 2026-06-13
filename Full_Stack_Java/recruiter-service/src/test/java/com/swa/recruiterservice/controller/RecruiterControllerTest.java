package com.swa.recruiterservice.controller;

import com.swa.recruiterservice.domain.Company;
import com.swa.recruiterservice.domain.Recruiter;
import com.swa.recruiterservice.model.RecruiterDto;
import com.swa.recruiterservice.service.RecruiterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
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

class RecruiterControllerTest {

    private RecruiterService recruiterService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        recruiterService = mock(RecruiterService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new RecruiterController(recruiterService)).build();
    }

    @Test
    void listRecruiterReturnsRecruiters() throws Exception {
        Recruiter recruiter = Recruiter.builder().name("Jane Recruiter").build();
        when(recruiterService.findAllRecruiters()).thenReturn(List.of(recruiter));

        mockMvc.perform(get("/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Jane Recruiter"));
    }

    @Test
    void listCompaniesReturnsCompanies() throws Exception {
        when(recruiterService.findAllCompanies()).thenReturn(List.of(new Company("acme")));

        mockMvc.perform(get("/companies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("acme"));
    }

    @Test
    void createRecruiterReturnsCreatedDto() throws Exception {
        RecruiterDto dto = RecruiterDto.builder()
                .name("Jane Recruiter")
                .email("jane@example.com")
                .companies(List.of(new Company("acme")))
                .build();
        when(recruiterService.createRecruiter(any(RecruiterDto.class))).thenReturn(dto);

        mockMvc.perform(post("/create-recruiter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Jane Recruiter\",\"email\":\"jane@example.com\",\"companies\":[{\"name\":\"acme\"}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Jane Recruiter"));
    }
}
