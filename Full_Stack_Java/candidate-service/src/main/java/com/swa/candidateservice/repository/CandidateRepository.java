package com.swa.candidateservice.repository;

import com.swa.candidateservice.entity.Candidate;
import org.javers.spring.annotation.JaversSpringDataAuditable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
@JaversSpringDataAuditable
public interface CandidateRepository extends MongoRepository<Candidate, String> {

}
