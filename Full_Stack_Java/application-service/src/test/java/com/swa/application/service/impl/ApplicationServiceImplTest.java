package com.swa.application.service.impl;

import com.swa.application.dto.ApplicationDto;
import com.swa.application.dto.mapper.ApplicationMapper;
import com.swa.application.model.Application;
import com.swa.application.repository.ApplicationRepository;
import com.swa.application.response.ServerResponse;
import com.swa.proj3commonmodule.dto.JobRequest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceImplTest {
    @Mock
    ApplicationRepository applicationRepository;

    @Mock
    KafkaTemplate<String, JobRequest> kafkaTemplate;

    @Mock
    ApplicationMapper applicationMapper;

    @InjectMocks
    ApplicationServiceImpl applicationService;


    ApplicationDto applicationDto ;
    Application application;

    @BeforeEach
    void setUp() {
        applicationDto = setApplicationDto();
        application = setApplication();
        ReflectionTestUtils.setField(applicationService, "applicationTopic", "application-events-test");
    }

    @Test
    public void testSave(){
        when(applicationRepository.findByCandidateIdAndJobId(applicationDto.getCandidateId(), applicationDto.getJobId()))
                .thenReturn(Optional.empty());
        when(applicationMapper.mapToApplication(applicationDto)).thenReturn(application);
        when(applicationRepository.save(application)).thenReturn(application);
        when(applicationMapper.mapToDto(application)).thenReturn(applicationDto);

        ServerResponse serverResponse =  applicationService.save(applicationDto);

        assertEquals(201, serverResponse.getStatusCode());
        verify(kafkaTemplate).send(eq("application-events-test"), argThat(jobRequest ->
                applicationDto.getCandidateId().equals(jobRequest.getCandidateId())
                        && applicationDto.getJobId().equals(jobRequest.getJobId())
        ));
    }

    @Test
    public void testSaveReturnsAlreadyAppliedWhenExistingStatusIsTrue() {
        when(applicationRepository.findByCandidateIdAndJobId(applicationDto.getCandidateId(), applicationDto.getJobId()))
                .thenReturn(Optional.of(application));

        ServerResponse serverResponse = applicationService.save(applicationDto);

        assertEquals(200, serverResponse.getStatusCode());
        assertEquals("You have already applied in this job.", serverResponse.getMessage());
        verify(applicationRepository, never()).save(any(Application.class));
        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    public void testSaveActivatesExistingPendingApplication() {
        application.setStatus(false);
        when(applicationRepository.findByCandidateIdAndJobId(applicationDto.getCandidateId(), applicationDto.getJobId()))
                .thenReturn(Optional.of(application));

        ServerResponse serverResponse = applicationService.save(applicationDto);

        assertEquals(200, serverResponse.getStatusCode());
        assertEquals("Job has been applied.", serverResponse.getMessage());
        Assertions.assertTrue(application.getStatus());
        verify(applicationRepository).save(application);
        verifyNoInteractions(kafkaTemplate);
    }


    @Test
    public void test_findAll(){
        List<Application> applications = getApplications();
        when(applicationRepository.findAll()).thenReturn(applications); //Mocking
        assertEquals(2,applicationService.findAll().size());
    }

    @Test
    public void findById(){
        when(applicationRepository.findById("500")).thenReturn(Optional.of(application));
        when(applicationMapper.mapToDto(application)).thenReturn(applicationDto);

        Assertions.assertEquals(applicationDto, applicationService.findById("500"));
        verify(applicationRepository, times(1)).findById("500");
    }

    @Test
    public void findByIdReturnsNullWhenMissing(){
        when(applicationRepository.findById("missing")).thenReturn(Optional.empty());

        Assertions.assertNull(applicationService.findById("missing"));
    }

    @Test
    public void update(){
        when(applicationRepository.findById(applicationDto.getId())).thenReturn(Optional.of(application));
        when(applicationRepository.save(any(Application.class))).thenReturn(application);
        when(applicationMapper.mapToDto(application)).thenReturn(applicationDto);
        Assertions.assertNotNull(applicationService.update(applicationDto));
        verify(applicationRepository).save(application);
    }

    @Test
    public void updateReturnsNullWhenApplicationIsMissing(){
        when(applicationRepository.findById(applicationDto.getId())).thenReturn(Optional.empty());

        Assertions.assertNull(applicationService.update(applicationDto));
        verify(applicationRepository, never()).save(any(Application.class));
    }

    public ApplicationDto setApplicationDto(){
        return ApplicationDto.builder()
                .id("100")
                .resumeVersion(3.0f)
                .candidateId("500")
                .jobId("600")
                .date(LocalDate.of(2011,11,11))
                .status(true)
                .build();
    }

    public Application setApplication(){
        return Application.builder()
                .id("100")
                .resumeVersion(3.0f)
                .candidateId("500")
                .jobId("600")
                .date(LocalDate.of(2011,11,11))
                .status(true)
                .build();
    }

    public List<Application> getApplications(){
        return Arrays.asList(
                Application.builder()
                        .id("100")
                        .resumeVersion(3.0f)
                        .candidateId("500")
                        .jobId("600")
                        .date(LocalDate.of(2010,01,10))
                        .build(),

                Application.builder()
                        .id("101")
                        .resumeVersion(3.01f)
                        .candidateId("501")
                        .jobId("601")
                        .date(LocalDate.of(2010,01,11))
                        .build()

        );
    }
}
