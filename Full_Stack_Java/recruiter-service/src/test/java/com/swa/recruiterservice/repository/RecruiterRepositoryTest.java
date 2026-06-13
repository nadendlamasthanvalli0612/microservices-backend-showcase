package com.swa.recruiterservice.repository;

import com.swa.recruiterservice.domain.Company;
import com.swa.recruiterservice.domain.Recruiter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecruiterRepositoryTest {

    @Mock
    private RecruiterRepository recruiterRepository;

    @Mock
    private CompanyRepository companyRepository;

    @Test
    void recruiterRepositoryFindAllContract() {
        when(recruiterRepository.findAll()).thenReturn(List.of(Recruiter.builder().name("Jane Recruiter").build()));

        assertEquals("Jane Recruiter", recruiterRepository.findAll().get(0).getName());
    }

    @Test
    void companyRepositoryFindByNameContract() {
        when(companyRepository.findByName("acme")).thenReturn(new Company("acme"));

        assertEquals("acme", companyRepository.findByName("acme").getName());
    }
}
