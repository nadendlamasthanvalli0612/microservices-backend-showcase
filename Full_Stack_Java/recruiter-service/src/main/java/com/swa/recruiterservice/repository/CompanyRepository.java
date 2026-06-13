package com.swa.recruiterservice.repository;

import com.swa.recruiterservice.domain.Company;
import org.javers.spring.annotation.JaversSpringDataAuditable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;


@Repository
@JaversSpringDataAuditable
public interface CompanyRepository extends MongoRepository<Company, Long> {
    Company findByName(String name);
}
