package com.swa.recruiterservice.repository;


import com.swa.recruiterservice.domain.Recruiter;
import org.javers.spring.annotation.JaversSpringDataAuditable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;


@Repository
@JaversSpringDataAuditable
public interface RecruiterRepository extends MongoRepository<Recruiter, Long> {

}
