package com.swa.recruiterservice.service;

import com.swa.recruiterservice.domain.Company;
import com.swa.recruiterservice.domain.Recruiter;
import com.swa.recruiterservice.mappers.Mapper;
import com.swa.recruiterservice.model.RecruiterDto;
import com.swa.recruiterservice.repository.CompanyRepository;
import com.swa.recruiterservice.repository.RecruiterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecruiterServiceImplTest {

    @Mock
    RecruiterRepository recruiterRepository;

    @Mock
    CompanyRepository companyRepository;

    Mapper mapper;

    RecruiterServiceImpl recruiterService;


    @BeforeEach()
    public void setUp() {
        mapper = new Mapper();
        recruiterService = new RecruiterServiceImpl(recruiterRepository, companyRepository, mapper);
    }

    @Test
    void findAllRecruiters() {
        List<Recruiter> recs = getRecruiters();

        when(recruiterRepository.findAll()).thenReturn(recs);

        List<Recruiter> recruiterList = recruiterService.findAllRecruiters();

        assertEquals(1, recruiterList.size());

        verify(recruiterRepository, times(1)).findAll();
    }


    @Test
    void findByName() {

        Company returnCompany = getCompany();

        when(companyRepository.findByName(any())).thenReturn(returnCompany);

        Company companya =  companyRepository.findByName("CompanyA");

        assertEquals("CompanyA", companya.getName());

        verify(companyRepository).findByName(any());

    }

    @Test
    void findAllCompanies() {
        List<Recruiter> recruiters = getRecruiters();
        recruiters.forEach(recruiter -> recruiter.getCompanies().add(getCompany()));

        when(recruiterRepository.findAll()).thenReturn(recruiters);

        List<Company> companies = recruiterService.findAllCompanies();

        assertEquals(companies.size(), 1);

        verify(recruiterRepository, times(1)).findAll();

    }

    @Test
    void createRecruiter() {
        Company company = new Company("acme");
        RecruiterDto dto = RecruiterDto.builder()
                .name("Jane Recruiter")
                .email("jane@example.com")
                .phone("555-1000")
                .recruiterCompany("Acme")
                .companies(List.of(company))
                .build();
        Recruiter savedRecruiter = Recruiter.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .phone(dto.getPhone())
                .recruiterCompany(dto.getRecruiterCompany())
                .companies(List.of(company))
                .build();

        when(companyRepository.findByName("acme")).thenReturn(null, company);
        when(companyRepository.save(any(Company.class))).thenReturn(company);
        when(recruiterRepository.save(any(Recruiter.class))).thenReturn(savedRecruiter);

        RecruiterDto savedDto = recruiterService.createRecruiter(dto);

        assertNotNull(savedDto);
        assertEquals("Jane Recruiter", savedDto.getName());
        assertEquals(1, savedDto.getCompanies().size());
        verify(companyRepository).save(argThat(savedCompany -> "acme".equals(savedCompany.getName())));
        verify(recruiterRepository).save(argThat(recruiter ->
                "Jane Recruiter".equals(recruiter.getName())
                        && recruiter.getCompanies().contains(company)
        ));
    }

    private Company getCompany() {
        return Company.builder().companyId("abc").name("CompanyA").build();
    }

    private List<Recruiter> getRecruiters() {
        Recruiter recruiter1 = new Recruiter();
        List<Recruiter> recs = new ArrayList<>();
        recs.add(recruiter1);
        return recs;
    }

    private List<Company> getCompanies() {
        Company company = new Company();
        company.setName("companya");

        List<Company> list = new ArrayList<>();
        list.add(company);
        return list;
    }
}
