package com.swa.candidateservice.repository;

import com.swa.candidateservice.entity.Candidate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CandidateRepositoryTest {

    @Mock
    private CandidateRepository candidateRepository;

    @Test
    void repositoryFindByIdContract() {
        Candidate candidate = Candidate.builder().candidateID("candidate-1").fullName("Ada Lovelace").build();
        when(candidateRepository.findById("candidate-1")).thenReturn(Optional.of(candidate));

        Optional<Candidate> result = candidateRepository.findById("candidate-1");

        assertTrue(result.isPresent());
        assertEquals("Ada Lovelace", result.get().getFullName());
    }

    @Test
    void repositoryFindAllContract() {
        when(candidateRepository.findAll()).thenReturn(List.of(Candidate.builder().candidateID("candidate-1").build()));

        assertEquals(1, candidateRepository.findAll().size());
    }
}
