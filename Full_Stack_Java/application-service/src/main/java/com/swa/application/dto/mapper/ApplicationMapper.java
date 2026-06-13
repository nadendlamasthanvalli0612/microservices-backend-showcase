package com.swa.application.dto.mapper;

import com.swa.application.dto.ApplicationDto;
import com.swa.application.model.Application;
import org.springframework.stereotype.Component;

@Component
public class ApplicationMapper {

    public Application mapToApplication(ApplicationDto applicationDto){
        return Application.builder()
                .id(applicationDto.getId())
                .resumeVersion(applicationDto.getResumeVersion())
                .candidateId(applicationDto.getCandidateId())
                .jobId(applicationDto.getJobId())
                .date(applicationDto.getDate())
                .status(applicationDto.getStatus())
                .build();
    }

    public ApplicationDto mapToDto(Application application){
        return ApplicationDto.builder()
                .id(application.getId())
                .resumeVersion(application.getResumeVersion())
                .candidateId(application.getCandidateId())
                .jobId(application.getJobId())
                .date(application.getDate())
                .status(application.getStatus())
                .build();
    }

}
