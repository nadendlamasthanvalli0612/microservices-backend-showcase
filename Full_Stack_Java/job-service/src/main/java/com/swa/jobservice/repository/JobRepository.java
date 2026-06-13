package com.swa.jobservice.repository;

import com.swa.jobservice.entity.Job;
import org.javers.spring.annotation.JaversSpringDataAuditable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
@JaversSpringDataAuditable
public interface JobRepository extends MongoRepository<Job, String> {
}
