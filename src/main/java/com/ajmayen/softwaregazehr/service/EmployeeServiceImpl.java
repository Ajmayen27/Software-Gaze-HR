package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.repository.EmployeeSpecification;
import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.customException.DuplicateResourceException;
import com.ajmayen.softwaregazehr.customException.ResourceNotFoundException;
import com.ajmayen.softwaregazehr.dto.ApiResponse;
import com.ajmayen.softwaregazehr.dto.EmployeeListResponse;
import com.ajmayen.softwaregazehr.dto.EmployeeRequest;
import com.ajmayen.softwaregazehr.dto.EmployeeResponse;
import com.ajmayen.softwaregazehr.model.*;
import com.ajmayen.softwaregazehr.repository.*;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final ShiftRepository shiftRepository;
    private final LocationRepository locationRepository;
    private final SalaryGroupRepository salaryGroupRepository;
    private final BankAccountRepository bankAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmployeeMapper employeeMapper;

    // ── Create ────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest req) {
        // Validate unique email
        if (employeeRepository.existsByWorkingEmail(req.getWorkingEmail())) {
            throw new DuplicateResourceException(
                    "Employee with email already exists: " + req.getWorkingEmail());
        }

        // Generate employee ID if not provided
        String empId = (req.getEmployeeId() != null && !req.getEmployeeId().isBlank())
                ? req.getEmployeeId()
                : generateNextEmployeeId();

        if (employeeRepository.existsByEmployeeId(empId)) {
            throw new DuplicateResourceException("Employee ID already exists: " + empId);
        }

        Employee employee = Employee.builder()
                .employeeId(empId)
                .name(req.getName())
                .workingEmail(req.getWorkingEmail())
                .workingPhone(req.getWorkingPhone())
                .profileImageUrl(req.getProfileImageUrl())
                .joiningDate(req.getJoiningDate())
                .status(req.getStatus() != null ? req.getStatus() : EmployeeStatus.ACTIVE)
                .address(req.getAddress())
                // Personal
                .gender(req.getGender())
                .dateOfBirth(req.getDateOfBirth())
                .personalEmail(req.getPersonalEmail())
                .personalPhone(req.getPersonalPhone())
                .married(req.isMarried())
                // Company
                .manager(req.isManager())
                // Work
                .probationStartDate(req.getProbationStartDate())
                .probationEndDate(req.getProbationEndDate())
                .noticeStartDate(req.getNoticeStartDate())
                .noticeEndDate(req.getNoticeEndDate())
                .endDate(req.getEndDate())
                .employeeWorkStatus(req.getEmployeeWorkStatus())
                // Salary
                .annualCtc(req.getAnnualCtc())
                // Documents
                .drivingLicenseNumber(req.getDrivingLicenseNumber())
                .panNumber(req.getPanNumber())
                .aadharSsnNumber(req.getAadharSsnNumber())
                .voterIdNumber(req.getVoterIdNumber())
                .drivingLicenseDocUrl(req.getDrivingLicenseDocUrl())
                .aadharSsnDocUrl(req.getAadharSsnDocUrl())
                .panCardDocUrl(req.getPanCardDocUrl())
                .voterIdDocUrl(req.getVoterIdDocUrl())
                .build();

        // Resolve lookup references
        resolveReferences(employee, req);

        // Create user account if allowLogin
        if (req.isAllowLogin()) {
            if (req.getPassword() == null || req.getPassword().isBlank()) {
                throw new BadRequestException("Password is required when login is enabled");
            }
            if (userRepository.existsByEmail(req.getWorkingEmail())) {
                throw new DuplicateResourceException(
                        "Login account already exists for: " + req.getWorkingEmail());
            }
            User user = User.builder()
                    .email(req.getWorkingEmail())
                    .password(passwordEncoder.encode(req.getPassword()))
                    .role(req.isManager() ? Role.ROLE_MANAGER : Role.ROLE_EMPLOYEE)
                    .active(true)
                    .build();
            employee.setUser(userRepository.save(user));
        }

        Employee saved = employeeRepository.save(employee);

        // Save bank accounts
        if (req.getBankAccounts() != null && !req.getBankAccounts().isEmpty()) {
            saveBankAccounts(saved, req.getBankAccounts());
        }

        log.info("Created employee: {} ({})", saved.getName(), saved.getEmployeeId());
        return employeeMapper.toResponse(saved);
    }

    // ── Read ──────────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        Employee employee = findEmployee(id);
        return employeeMapper.toResponse(employee);
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeByEmployeeId(String employeeId) {
        Employee employee = employeeRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "employeeId", employeeId));
        return employeeMapper.toResponse(employee);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EmployeeListResponse> getAllEmployees(
            EmployeeStatus status, Long locationId, Long departmentId,
            Long designationId, Long shiftId, String search, Pageable pageable) {

        Specification<Employee> spec = EmployeeSpecification.withFilters(
                status, locationId, departmentId, designationId, shiftId, search);

        // findAll(Specification) from JpaSpecificationExecutor - no ambiguity
        List<Employee> allMatched = employeeRepository.findAll((Sort) spec);

        long total = allMatched.size();

        int start = (int) pageable.getOffset();
        int end   = (int) Math.min(start + pageable.getPageSize(), total);

        List<Employee> pageContent = (start >= total)
                ? new ArrayList<>()
                : allMatched.subList(start, end);

        Page<Employee> employeePage = new PageImpl<>(pageContent, pageable, total);

        return employeePage.map(emp -> employeeMapper.toListResponse(emp));
    }

    // ── Update ────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public EmployeeResponse updateEmployee(Long id, EmployeeRequest req) {
        Employee employee = findEmployee(id);

        // Check email uniqueness if changed
        if (!employee.getWorkingEmail().equals(req.getWorkingEmail())
                && employeeRepository.existsByWorkingEmail(req.getWorkingEmail())) {
            throw new DuplicateResourceException(
                    "Email already in use: " + req.getWorkingEmail());
        }

        // Update all fields
        employee.setName(req.getName());
        employee.setWorkingEmail(req.getWorkingEmail());
        employee.setWorkingPhone(req.getWorkingPhone());
        employee.setProfileImageUrl(req.getProfileImageUrl());
        employee.setJoiningDate(req.getJoiningDate());
        employee.setStatus(req.getStatus() != null ? req.getStatus() : employee.getStatus());
        employee.setAddress(req.getAddress());
        // Personal
        employee.setGender(req.getGender());
        employee.setDateOfBirth(req.getDateOfBirth());
        employee.setPersonalEmail(req.getPersonalEmail());
        employee.setPersonalPhone(req.getPersonalPhone());
        employee.setMarried(req.isMarried());
        // Company
        employee.setManager(req.isManager());
        // Work
        employee.setProbationStartDate(req.getProbationStartDate());
        employee.setProbationEndDate(req.getProbationEndDate());
        employee.setNoticeStartDate(req.getNoticeStartDate());
        employee.setNoticeEndDate(req.getNoticeEndDate());
        employee.setEndDate(req.getEndDate());
        employee.setEmployeeWorkStatus(req.getEmployeeWorkStatus());
        // Salary
        employee.setAnnualCtc(req.getAnnualCtc());
        // Documents
        employee.setDrivingLicenseNumber(req.getDrivingLicenseNumber());
        employee.setPanNumber(req.getPanNumber());
        employee.setAadharSsnNumber(req.getAadharSsnNumber());
        employee.setVoterIdNumber(req.getVoterIdNumber());
        employee.setDrivingLicenseDocUrl(req.getDrivingLicenseDocUrl());
        employee.setAadharSsnDocUrl(req.getAadharSsnDocUrl());
        employee.setPanCardDocUrl(req.getPanCardDocUrl());
        employee.setVoterIdDocUrl(req.getVoterIdDocUrl());

        resolveReferences(employee, req);

        // Update bank accounts
        if (req.getBankAccounts() != null) {
            bankAccountRepository.deleteAll(
                    bankAccountRepository.findByEmployeeId(id));
            saveBankAccounts(employee, req.getBankAccounts());
        }

        Employee saved = employeeRepository.save(employee);
        log.info("Updated employee: {}", saved.getEmployeeId());
        return employeeMapper.toResponse(saved);
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void deleteEmployee(Long id) {
        Employee employee = findEmployee(id);
        if (employee.getUser() != null) {
            userRepository.delete(employee.getUser());
        }
        employeeRepository.delete(employee);
        log.info("Deleted employee id: {}", id);
    }

    // ── Status Toggle ─────────────────────────────────────────────────────────

    @Override
    @Transactional
    public EmployeeResponse toggleStatus(Long id, EmployeeStatus status) {
        Employee employee = findEmployee(id);
        employee.setStatus(status);
        if (employee.getUser() != null) {
            employee.getUser().setActive(status == EmployeeStatus.ACTIVE);
            userRepository.save(employee.getUser());
        }
        return employeeMapper.toResponse(employeeRepository.save(employee));
    }

    // ── Document Upload ───────────────────────────────────────────────────────

    @Override
    @Transactional
    public String uploadDocument(Long employeeId, String documentType, MultipartFile file) {
        Employee employee = findEmployee(employeeId);

        // In production: integrate with S3/GCS/local storage
        // Here we store a mock URL pattern
        String fileName = employeeId + "_" + documentType + "_" + file.getOriginalFilename();
        String fileUrl = "/uploads/documents/" + fileName;

        switch (documentType.toLowerCase()) {
            case "driving_license" -> employee.setDrivingLicenseDocUrl(fileUrl);
            case "aadhar_ssn"      -> employee.setAadharSsnDocUrl(fileUrl);
            case "pan_card"        -> employee.setPanCardDocUrl(fileUrl);
            case "voter_id"        -> employee.setVoterIdDocUrl(fileUrl);
            case "profile_image"   -> employee.setProfileImageUrl(fileUrl);
            default -> throw new BadRequestException("Unknown document type: " + documentType);
        }

        employeeRepository.save(employee);
        log.info("Uploaded {} document for employee {}", documentType, employeeId);
        return fileUrl;
    }

    // ── CSV Import ────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public ApiResponse.PageData<EmployeeListResponse> importEmployees(MultipartFile csvFile) {
        List<EmployeeListResponse> imported = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(csvFile.getInputStream()))) {

            String headerLine = reader.readLine(); // skip header
            if (headerLine == null) throw new BadRequestException("CSV file is empty");

            String line;
            int lineNum = 1;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                String[] cols = line.split(",", -1);
                if (cols.length < 4) {
                    log.warn("Skipping malformed CSV line {}", lineNum);
                    continue;
                }

                try {
                    EmployeeRequest req = new EmployeeRequest();
                    req.setName(cols[0].trim());
                    req.setWorkingEmail(cols[1].trim());
                    req.setWorkingPhone(cols[2].trim());
                    req.setJoiningDate(LocalDate.parse(cols[3].trim(), fmt));
                    if (cols.length > 4 && !cols[4].isBlank())
                        req.setGender(Gender.valueOf(cols[4].trim().toUpperCase()));

                    EmployeeResponse created = createEmployee(req);
                    imported.add(employeeMapper.toListResponse(findEmployee(created.getId())));
                } catch (Exception e) {
                    log.warn("Failed to import CSV line {}: {}", lineNum, e.getMessage());
                }
            }
        } catch (Exception e) {
            throw new BadRequestException("Failed to parse CSV: " + e.getMessage());
        }

        log.info("Imported {} employees from CSV", imported.size());

        return ApiResponse.PageData.<EmployeeListResponse>builder()
                .content(imported)
                .totalElements(imported.size())
                .pageNumber(0)
                .pageSize(imported.size())
                .totalPages(1)
                .first(true)
                .last(true)
                .build();
    }

    // ── ID Generation ─────────────────────────────────────────────────────────

    @Override
    public String generateNextEmployeeId() {
        Integer maxSeq = employeeRepository.findMaxEmployeeIdSequence();
        int next = (maxSeq == null ? 0 : maxSeq) + 1;
        return String.format("emp-%04d", next);
    }

    // ── Private Helpers ───────────────────────────────────────────────────────

    private Employee findEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", id));
    }

    private void resolveReferences(Employee employee, EmployeeRequest req) {
        if (req.getLocationId() != null) {
            employee.setLocation(locationRepository.findById(req.getLocationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Location", req.getLocationId())));
        }
        if (req.getShiftId() != null) {
            employee.setShift(shiftRepository.findById(req.getShiftId())
                    .orElseThrow(() -> new ResourceNotFoundException("Shift", req.getShiftId())));
        }
        if (req.getDepartmentId() != null) {
            employee.setDepartment(departmentRepository.findById(req.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department", req.getDepartmentId())));
        }
        if (req.getDesignationId() != null) {
            employee.setDesignation(designationRepository.findById(req.getDesignationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Designation", req.getDesignationId())));
        }
        if (req.getReportToId() != null) {
            employee.setReportTo(employeeRepository.findById(req.getReportToId())
                    .orElseThrow(() -> new ResourceNotFoundException("Employee (reportTo)", req.getReportToId())));
        }
        if (req.getSalaryGroupId() != null) {
            employee.setSalaryGroup(salaryGroupRepository.findById(req.getSalaryGroupId())
                    .orElseThrow(() -> new ResourceNotFoundException("SalaryGroup", req.getSalaryGroupId())));
        }
    }

    private void saveBankAccounts(Employee employee, List<EmployeeRequest.BankAccountRequest> accounts) {
        boolean hasPrimary = accounts.stream().anyMatch(EmployeeRequest.BankAccountRequest::isPrimary);

        List<BankAccount> toSave = new ArrayList<>();
        for (int i = 0; i < accounts.size(); i++) {
            EmployeeRequest.BankAccountRequest a = accounts.get(i);
            boolean isPrimary = hasPrimary ? a.isPrimary() : (i == 0);
            toSave.add(BankAccount.builder()
                    .employee(employee)
                    .accountType(a.getAccountType())
                    .accountHolderName(a.getAccountHolderName())
                    .accountNumber(a.getAccountNumber())
                    .ifscCode(a.getIfscCode())
                    .primary(isPrimary)
                    .build());
        }
        bankAccountRepository.saveAll(toSave);
    }
}
