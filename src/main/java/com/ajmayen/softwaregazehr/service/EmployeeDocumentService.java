package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.customException.ResourceNotFoundException;
import com.ajmayen.softwaregazehr.dto.DocumentMetaResponse;
import com.ajmayen.softwaregazehr.model.Employee;
import com.ajmayen.softwaregazehr.model.EmployeeDocument;
import com.ajmayen.softwaregazehr.repository.EmployeeDocumentRepository;
import com.ajmayen.softwaregazehr.repository.EmployeeRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;


@Service
@Slf4j
public class EmployeeDocumentService {

    private final EmployeeDocumentRepository documentRepository;
    private final EmployeeRepository employeeRepository;

    // Allowed document types
    public static final Set<String> ALLOWED_TYPES = Set.of(
            "PROFILE_IMAGE", "DRIVING_LICENSE", "PAN_CARD", "VOTER_ID"
    );

    // Allowed MIME types
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "application/pdf"
    );

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB

    public EmployeeDocumentService(EmployeeDocumentRepository documentRepository, EmployeeRepository employeeRepository) {
        this.documentRepository = documentRepository;
        this.employeeRepository = employeeRepository;
    }

    // ── Upload ────────────────────────────────────────────────────────────────

    @Transactional
    public DocumentMetaResponse uploadDocument(Long employeeId,
                                               String documentType,
                                               MultipartFile file) {
        // Validate document type
        String upperType = documentType.toUpperCase();
        if (!ALLOWED_TYPES.contains(upperType)) {
            throw new BadRequestException(
                    "Invalid document type. Allowed: " + ALLOWED_TYPES);
        }

        // Validate file
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File cannot be empty");
        }
        String contentType = file.getContentType();

        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException(
                    "Invalid file type '" + contentType +
                            "'. Allowed: JPEG, PNG, WEBP, PDF");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BadRequestException(
                    "File size " + (file.getSize() / 1024) + "KB exceeds 5MB limit");
        }

        // Find employee
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", employeeId));

        // Delete existing document of same type if exists
        if (documentRepository.existsByEmployeeIdAndDocumentType(employeeId, upperType)) {
            documentRepository.deleteByEmployeeIdAndDocumentType(employeeId, upperType);
            documentRepository.flush();
        }

        // Read file bytes
        byte[] fileData;
        try {
            fileData = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Failed to read uploaded file: " + e.getMessage());
        }

        // Save document
        EmployeeDocument document = EmployeeDocument.builder()
                .employee(employee)
                .documentType(upperType)
                .fileName(file.getOriginalFilename() != null
                        ? file.getOriginalFilename() : upperType + "_doc")
                .contentType(contentType)
                .fileSize(file.getSize())
                .fileData(fileData)
                .build();

        EmployeeDocument saved = documentRepository.save(document);
        log.info("Saved {} document for employee {} — size: {} bytes",
                upperType, employeeId, fileData.length);

        return toMeta(saved, employeeId);
    }


    // ── Get all document metadata for an employee ─────────────────────────────

    @Transactional(readOnly = true)
    public List<DocumentMetaResponse> getDocumentsMeta(Long employeeId) {
        if (!employeeRepository.existsById(employeeId)) {
            throw new ResourceNotFoundException("Employee", employeeId);
        }
        return documentRepository
                .findByEmployeeIdOrderByDocumentType(employeeId)
                .stream()
                .map(doc -> toMeta(doc, employeeId))
                .collect(Collectors.toList());
    }

    // ── Download ──────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public EmployeeDocument downloadDocument(Long employeeId, String documentType) {
        return documentRepository
                .findByEmployeeIdAndDocumentType(employeeId, documentType.toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Document", "type", documentType));
    }


    // ── Delete a document ─────────────────────────────────────────────────────

    @Transactional
    public void deleteDocument(Long employeeId, String documentType) {
        String upperType = documentType.toUpperCase();
        if (!documentRepository.existsByEmployeeIdAndDocumentType(employeeId, upperType)) {
            throw new ResourceNotFoundException("Document", "type", documentType);
        }
        documentRepository.deleteByEmployeeIdAndDocumentType(employeeId, upperType);
        log.info("Deleted {} document for employee {}", upperType, employeeId);
    }


    // ── Helper ────────────────────────────────────────────────────────────────

    public DocumentMetaResponse toMeta(EmployeeDocument doc, Long employeeId) {
        DocumentMetaResponse response = new DocumentMetaResponse(
                doc.getId(),
                doc.getDocumentType(),
                doc.getFileName(),
                doc.getContentType(),
                doc.getFileSize(),
                doc.getCreatedAt()
        );
        response.setDownloadUrl(
                "/api/v1/employees/" + employeeId
                        + "/documents/" + doc.getDocumentType() + "/download");
        return response;
    }
}
