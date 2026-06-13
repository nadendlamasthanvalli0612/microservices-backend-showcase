package com.swa.jobservice.service;

import com.swa.jobservice.entity.Job;
import com.swa.jobservice.repository.JobRepository;
import com.swa.proj3commonmodule.dto.EmailDto;
import com.swa.proj3commonmodule.dto.JobDTO;
import com.swa.proj3commonmodule.dto.JobRequest;
import com.swa.proj3commonmodule.response.ApplicationResponse;
import org.springframework.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobServiceImplTest {

    @Mock
    JobRepository jobRepository;

    @Mock
    private KafkaTemplate<String, EmailDto> kafkaEmailTemplate;

    @Mock
    private KafkaTemplate<String, ApplicationResponse> kafkaTemplate;

    @Mock
    private KafkaTemplate<String, JobDTO> kafkaJobTemplate;

    @InjectMocks
    JobServiceImpl jobService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(jobService, "jobTopic", "job-events-test");
        ReflectionTestUtils.setField(jobService, "notificationTopic", "notification-events-test");
        ReflectionTestUtils.setField(jobService, "applicationResponseTopic", "application-response-events-test");
    }

    @Test
    void createJob() {

        Job jobToSave = getJob();

        when(jobRepository.save(any())).thenReturn(jobToSave);

        JobDTO jobDTO = JobDTO.builder().title(jobToSave.getTitle()).description(jobToSave.getDescription()).build();

        JobDTO savedJob = jobService.createJob(jobDTO);

        assertNotNull(savedJob);
        assertEquals(savedJob.getTitle(), jobToSave.getTitle());
        verify(kafkaJobTemplate).send(eq("job-events-test"), eq(savedJob));
        verify(kafkaEmailTemplate).send(eq("notification-events-test"), argThat(emailDto ->
                "New Job Created".equals(emailDto.getSubject())
        ));
    }

    private Job getJob() {
        return Job.builder().title("Job Title").description("Job Title Description").build();
    }

    @Test
    void findById() {
        String id = "someid";

        Optional<Job> job = Optional.ofNullable(Job.builder().jobId(id).build());

        when(jobRepository.findById(any())).thenReturn(job);

        JobDTO jobFound =  jobService.findById(id);

        assertEquals(id, jobFound.getJobId());

        verify(jobRepository).findById(anyString());

    }

    @Test
    void findByIdThrowsWhenJobIsMissing() {
        when(jobRepository.findById("missing")).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> jobService.findById("missing"));
    }

    @Test
    void findAll() {

        List<Job> jobs = new ArrayList<>();
        jobs.add(Job.builder().title("Job Title").build());

        when(jobRepository.findAll()).thenReturn(jobs);

        List<JobDTO> returnList = jobService.findAll();

        assertEquals(returnList.size(), 1);

        verify(jobRepository, times(1)).findAll();
    }

    @Test
    void existJobPublishesApplicationResponseToDedicatedTopic() {
        String jobId = "job-1";
        String candidateId = "candidate-1";

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(Job.builder().jobId(jobId).build()));

        HttpStatus status = jobService.existJob(JobRequest.builder()
                .jobId(jobId)
                .candidateId(candidateId)
                .build());

        assertEquals(HttpStatus.FOUND, status);
        verify(kafkaTemplate).send(eq("application-response-events-test"), argThat(response ->
                jobId.equals(response.getJobId())
                        && candidateId.equals(response.getCandidateId())
                        && response.getHttpStatus() == HttpStatus.FOUND
        ));
    }

    @Test
    void existJobPublishesNotFoundResponse() {
        String jobId = "missing-job";
        String candidateId = "candidate-1";
        when(jobRepository.findById(jobId)).thenReturn(Optional.empty());

        HttpStatus status = jobService.existJob(JobRequest.builder()
                .jobId(jobId)
                .candidateId(candidateId)
                .build());

        assertEquals(HttpStatus.NOT_FOUND, status);
        verify(kafkaTemplate).send(eq("application-response-events-test"), argThat(response ->
                jobId.equals(response.getJobId())
                        && candidateId.equals(response.getCandidateId())
                        && response.getHttpStatus() == HttpStatus.NOT_FOUND
                        && "This job is not available.".equals(response.getMessage())
        ));
    }

}
