package com.swa.candidateservice.service;

import com.swa.candidateservice.entity.Candidate;
import com.swa.candidateservice.repository.CandidateRepository;
import com.swa.proj3commonmodule.dto.CandidateDTO;
import com.swa.proj3commonmodule.dto.EmailDto;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CandidateServiceTest {

    private Candidate newCandidate;

    @Mock
    private KafkaTemplate<String, CandidateDTO> kafkaTemplate;

    @Mock
    private KafkaTemplate<String, EmailDto> kafkaEmailTemplate;

    @Mock
    private CandidateRepository candidateRepository;

    @InjectMocks
    private CandidateServiceImpl candidateService;

    @BeforeEach
    public void beforeEach() {
        newCandidate= createCandidate();
        ReflectionTestUtils.setField(candidateService, "candidateTopic", "candidate-events-test");
        ReflectionTestUtils.setField(candidateService, "notificationTopic", "notification-events-test");
    }

    private Candidate createCandidate() {
        Candidate candidate = new Candidate();
        candidate.setEmail("testmailswa@gmail.com");
        candidate.setCandidateID("1234");
        candidate.setAddress("1000N 4Th ST Fairfield, IOWA");
        candidate.setSkillDesc("Java, Angular");
        candidate.setFullName("Sanjaya Koju");
        candidate.setSummary("Full Stack Java Developer");
        return candidate;
    }

    @Test
    public void createCandidateProfile() {
        newCandidate.setCandidateID(null);
        Candidate savedCandidate = createCandidate();
        CandidateDTO request = CandidateDTO.builder()
                .fullName(newCandidate.getFullName())
                .email(newCandidate.getEmail())
                .summary(newCandidate.getSummary())
                .skillDesc(newCandidate.getSkillDesc())
                .address(newCandidate.getAddress())
                .build();

        when(candidateRepository.save(any(Candidate.class))).thenReturn(savedCandidate);

        CandidateDTO response = candidateService.registerCandidate(request);

        assertEquals(savedCandidate.getCandidateID(), response.getCandidateID());
        assertEquals(request.getEmail(), response.getEmail());
        verify(candidateRepository).save(any(Candidate.class));
        verify(kafkaTemplate).send(eq("candidate-events-test"), eq(response));
        verify(kafkaEmailTemplate).send(eq("notification-events-test"), argThat(email ->
                "Profile Created".equals(email.getSubject())
                        && request.getEmail().equals(email.getEmail())
        ));
    }

    @Test
    public void findCandidateById() {
        when(candidateRepository.findById(newCandidate.getCandidateID())).thenReturn(Optional.of(newCandidate));

        CandidateDTO candidateDTO = candidateService.findById(newCandidate.getCandidateID());

        assertEquals(newCandidate.getCandidateID(), candidateDTO.getCandidateID());
        assertEquals(newCandidate.getFullName(), candidateDTO.getFullName());
        verify(candidateRepository).findById(newCandidate.getCandidateID());
    }

    @Test
    public void findCandidateByIdThrowsWhenMissing() {
        when(candidateRepository.findById("missing")).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> candidateService.findById("missing"));
    }

    @Test
    public void findAllCandidate() {
        List<Candidate> candidateList = List.of(createCandidate(),
                new Candidate("2121", "Shrawan Adhikari", "abc@gmail.com", "Senior Software Engineer", "Java, Angular, React", "100N 4th ST Fairfield, IOWA"));
        List<CandidateDTO> candidateDTOList = new ArrayList<>();
        when(candidateRepository.findAll()).thenReturn(candidateList);
        for (Candidate candidate: candidateList) {
            CandidateDTO candidateDTO = CandidateDTO.builder()
                    .candidateID(candidate.getCandidateID())
                    .fullName(candidate.getFullName())
                    .email(candidate.getEmail())
                    .summary(candidate.getSummary())
                    .skillDesc(candidate.getSkillDesc())
                    .address(candidate.getAddress())
                    .build();
            candidateDTOList.add(candidateDTO);
        }
        assertEquals(candidateDTOList, candidateService.findAll());
        verify(candidateRepository).findAll();
    }
}
