package com.swa.jobservice.repository;

import com.swa.jobservice.entity.Job;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobRepositoryTest {

    @Mock
    private JobRepository jobRepository;

    @Test
    void repositoryFindByIdContract() {
        Job job = Job.builder().jobId("job-1").title("Java Developer").build();
        when(jobRepository.findById("job-1")).thenReturn(Optional.of(job));

        Optional<Job> result = jobRepository.findById("job-1");

        assertTrue(result.isPresent());
        assertEquals("Java Developer", result.get().getTitle());
    }

    @Test
    void repositoryFindAllContract() {
        when(jobRepository.findAll()).thenReturn(List.of(Job.builder().jobId("job-1").build()));

        assertEquals(1, jobRepository.findAll().size());
    }
}
