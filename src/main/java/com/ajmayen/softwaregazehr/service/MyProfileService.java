package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.customException.ResourceNotFoundException;
import com.ajmayen.softwaregazehr.dto.DocumentMetaResponse;
import com.ajmayen.softwaregazehr.dto.EmployeeResponse;
import com.ajmayen.softwaregazehr.dto.MyProfileRequest;
import com.ajmayen.softwaregazehr.model.BankAccount;
import com.ajmayen.softwaregazehr.model.Employee;
import com.ajmayen.softwaregazehr.model.EmployeeDocument;
import com.ajmayen.softwaregazehr.model.User;
import com.ajmayen.softwaregazehr.repository.BankAccountRepository;
import com.ajmayen.softwaregazehr.repository.EmployeeDocumentRepository;
import com.ajmayen.softwaregazehr.repository.EmployeeRepository;
import com.ajmayen.softwaregazehr.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class MyProfileService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final BankAccountRepository bankAccountRepository;
    private final EmployeeDocumentRepository documentRepository;
    private final EmployeeDocumentService documentService;
    private final EmployeeMapper employeeMapper;
    private final PasswordEncoder passwordEncoder;

    public MyProfileService(EmployeeRepository employeeRepository, UserRepository userRepository, BankAccountRepository bankAccountRepository, EmployeeDocumentRepository documentRepository, EmployeeDocumentService documentService, EmployeeMapper employeeMapper, PasswordEncoder passwordEncoder) {
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.documentRepository = documentRepository;
        this.documentService = documentService;
        this.employeeMapper = employeeMapper;
        this.passwordEncoder = passwordEncoder;
    }



    @Transactional(readOnly = true)
    public EmployeeResponse getMyProfile() {
        Employee employee = getCurrentEmployee();
        return employeeMapper.toResponse(employee);
    }

    // ── Edit allowed fields only ──────────────────────────────────────────────

    @Transactional
    public EmployeeResponse updateMyProfile(MyProfileRequest request) {
        Employee employee = getCurrentEmployee();

        // Personal info — employee can edit these
        if (request.getGender() != null) {
            employee.setGender(request.getGender());
        }
        if (request.getDateOfBirth() != null) {
            employee.setDateOfBirth(request.getDateOfBirth());
        }
        if (request.getPersonalEmail() != null) {
            employee.setPersonalEmail(request.getPersonalEmail());
        }
        if (request.getPersonalPhone() != null) {
            employee.setPersonalPhone(request.getPersonalPhone());
        }
        if (request.getWorkingPhone() != null) {
            employee.setWorkingPhone(request.getWorkingPhone());
        }
        if (request.getAddress() != null) {
            employee.setAddress(request.getAddress());
        }
        employee.setMarried(request.isMarried());

        // Update bank accounts if provided
        if (request.getBankAccounts() != null && !request.getBankAccounts().isEmpty()) {
            updateBankAccounts(employee, request.getBankAccounts());
        }

        Employee saved = employeeRepository.save(employee);
        log.info("Employee {} updated their own profile", saved.getEmployeeId());
        return employeeMapper.toResponse(saved);
    }

    // ── Change own password ───────────────────────────────────────────────────

    @Transactional
    public void changePassword(String currentPassword, String newPassword) {
        Employee employee = getCurrentEmployee();

        if (employee.getUser() == null) {
            throw new BadRequestException("No login account associated with this employee");
        }

        User user = employee.getUser();

        // Verify current password
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }

        // Validate new password strength
        if (newPassword.length() < 8) {
            throw new BadRequestException("New password must be at least 8 characters");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        log.info("Employee {} changed their password", employee.getEmployeeId());
    }

    // ── Upload own document ───────────────────────────────────────────────────

    @Transactional
    public DocumentMetaResponse uploadMyDocument(String documentType, MultipartFile file) {
        Employee employee = getCurrentEmployee();
        return documentService.uploadDocument(employee.getId(), documentType, file);
    }

    // ── Get own documents ─────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<DocumentMetaResponse> getMyDocuments() {
        Employee employee = getCurrentEmployee();
        return documentService.getDocumentsMeta(employee.getId());
    }

    // ── Download own document ─────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public EmployeeDocument downloadMyDocument(String documentType) {
        Employee employee = getCurrentEmployee();
        return documentService.downloadDocument(employee.getId(), documentType);
    }

    // ── Private Helpers ───────────────────────────────────────────────────────

    /**
     * Gets the currently authenticated employee from SecurityContext.
     * Throws 400 if the logged-in user has no linked employee record (e.g. admin-only accounts).
     */
    private Employee getCurrentEmployee() {
        String email = SecurityContextHolder.getContext()
                .getAuthentication().getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User", "email", email));

        if (user.getEmployee() == null) {
            throw new BadRequestException(
                    "No employee profile linked to this account. " +
                            "Admin-only accounts cannot access employee profile.");
        }

        return user.getEmployee();
    }

    private void updateBankAccounts(Employee employee,
                                    List<MyProfileRequest.BankAccountRequest> requests) {
        // Ensure only one primary account
        long primaryCount = requests.stream()
                .filter(MyProfileRequest.BankAccountRequest::isPrimary).count();
        if (primaryCount > 1) {
            throw new BadRequestException("Only one bank account can be set as primary");
        }

        List<BankAccount> toSave = new ArrayList<>();
        for (MyProfileRequest.BankAccountRequest req : requests) {
            BankAccount account;
            if (req.getId() != null) {
                // Update existing account — must belong to this employee
                account = bankAccountRepository.findById(req.getId())
                        .filter(b -> b.getEmployee().getId().equals(employee.getId()))
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "BankAccount", req.getId()));
            } else {
                // Create new account
                account = new BankAccount();
                account.setEmployee(employee);
            }
            account.setAccountType(req.getAccountType());
            account.setAccountHolderName(req.getAccountHolderName());
            account.setAccountNumber(req.getAccountNumber());
            account.setIfscCode(req.getIfscCode());
            account.setPrimary(req.isPrimary());
            toSave.add(account);
        }

        bankAccountRepository.saveAll(toSave);
    }

}
