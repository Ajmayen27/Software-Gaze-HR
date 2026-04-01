package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.dto.ApiResponse;
import com.ajmayen.softwaregazehr.dto.EmployeeListResponse;
import com.ajmayen.softwaregazehr.dto.EmployeeRequest;
import com.ajmayen.softwaregazehr.dto.EmployeeResponse;
import com.ajmayen.softwaregazehr.model.EmployeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface EmployeeService {

    EmployeeResponse createEmployee(EmployeeRequest request);

    EmployeeResponse getEmployeeById(Long id);

    EmployeeResponse getEmployeeByEmployeeId(String employeeId);

    Page<EmployeeListResponse> getAllEmployees(
            EmployeeStatus status,
            Long locationId,
            Long departmentId,
            Long designationId,
            Long shiftId,
            String search,
            Pageable pageable
    );

    EmployeeResponse updateEmployee(Long id, EmployeeRequest request);

    void deleteEmployee(Long id);

    EmployeeResponse toggleStatus(Long id, EmployeeStatus status);

    String uploadDocument(Long employeeId, String documentType, MultipartFile file);

    ApiResponse.PageData<EmployeeListResponse> importEmployees(MultipartFile csvFile);

    String generateNextEmployeeId();
}
