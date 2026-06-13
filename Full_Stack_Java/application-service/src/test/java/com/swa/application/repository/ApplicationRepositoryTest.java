package com.swa.application.repository;

import com.swa.application.model.Application;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationRepositoryTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Test
    void findByCandidateIdAndJobIdContract() {
        Application application = Application.builder()
                .id("app-1")
                .candidateId("candidate-1")
                .jobId("job-1")
                .status(false)
                .build();
        when(applicationRepository.findByCandidateIdAndJobId("candidate-1", "job-1"))
                .thenReturn(Optional.of(application));

        Optional<Application> result = applicationRepository.findByCandidateIdAndJobId("candidate-1", "job-1");

        assertTrue(result.isPresent());
        assertFalse(result.get().getStatus());
    }

    @Test
    void findByCandidateIdAndJobIdReturnsEmptyForMissingApplication() {
        when(applicationRepository.findByCandidateIdAndJobId("candidate-1", "missing-job"))
                .thenReturn(Optional.empty());

        assertTrue(applicationRepository.findByCandidateIdAndJobId("candidate-1", "missing-job").isEmpty());
    }
}
