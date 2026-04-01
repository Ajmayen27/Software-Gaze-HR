package com.ajmayen.softwaregazehr.dto;

import com.ajmayen.softwaregazehr.model.EmployeeStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class EmployeeListResponse {

    private Long id;
    private String employeeId;
    private String name;
    private String designation;
    private String location;
    private String workingEmail;
    private String department;
    private String reportTo;
    private LocalDate joiningDate;
    private EmployeeStatus status;
    private String profileImageUrl;
    private boolean manager;
}
