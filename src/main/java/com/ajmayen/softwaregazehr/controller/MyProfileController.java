package com.ajmayen.softwaregazehr.controller;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.dto.*;
import com.ajmayen.softwaregazehr.model.EmployeeDocument;
import com.ajmayen.softwaregazehr.service.MyProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/my-profile")
@Tag(name = "My Profile", description = "Logged-in employee can view and edit their own profile")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
public class MyProfileController {

    private final MyProfileService myProfileService;

    public MyProfileController(MyProfileService myProfileService) {
        this.myProfileService = myProfileService;
    }

    @GetMapping
    @Operation(
            summary = "Get my profile",
            description = "Returns the full profile of the currently logged-in employee."
    )
    public ResponseEntity<ApiResponse<EmployeeResponse>> getMyProfile() {
        return ResponseEntity.ok(
                ApiResponse.success(myProfileService.getMyProfile()));
    }

    // ── Edit my profile ───────────────────────────────────────────────────────

    @PutMapping
    @Operation(
            summary = "Update my profile",
            description = """
            Employee can update only the following fields:
            - `gender`, `dateOfBirth`
            - `personalEmail`, `personalPhone`, `workingPhone`
            - `address`, `married`
            - `bankAccounts`
 
            **Cannot be changed by employee:**
            name, employeeId, workingEmail, department, designation,
            salary, status, location, shift, joining date.
            """
    )
    public ResponseEntity<ApiResponse<EmployeeResponse>> updateMyProfile(
            @Valid @RequestBody MyProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Profile updated successfully",
                myProfileService.updateMyProfile(request)));
    }

    // ── Change password ───────────────────────────────────────────────────────

    @PatchMapping("/change-password")
    @Operation(
            summary = "Change my password",
            description = "Provide current password for verification, then set a new password."
    )
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request) {

        // Confirm password check
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException(
                    "New password and confirm password do not match");
        }

        myProfileService.changePassword(
                request.getCurrentPassword(),
                request.getNewPassword());

        return ResponseEntity.ok(
                ApiResponse.success("Password changed successfully", null));
    }

    // ── Upload my document ────────────────────────────────────────────────────

    @PostMapping(value = "/documents/{documentType}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Upload my document",
            description = """
            **documentType** (case-insensitive):
            `PROFILE_IMAGE` | `DRIVING_LICENSE` | `AADHAR_SSN` | `PAN_CARD` | `VOTER_ID`
 
            Allowed formats: JPEG, PNG, WEBP, PDF (max 5MB).
            Uploading again **replaces** existing document of same type.
            """
    )
    public ResponseEntity<ApiResponse<DocumentMetaResponse>> uploadMyDocument(
            @PathVariable String documentType,
            @RequestParam("file") MultipartFile file) {

        DocumentMetaResponse response =
                myProfileService.uploadMyDocument(documentType, file);
        return ResponseEntity.ok(
                ApiResponse.success("Document uploaded successfully", response));
    }

    // ── List my documents ─────────────────────────────────────────────────────

    @GetMapping("/documents")
    @Operation(
            summary = "List my uploaded documents",
            description = "Returns metadata for all documents. " +
                    "Use `downloadUrl` to view/download each file."
    )
    public ResponseEntity<ApiResponse<List<DocumentMetaResponse>>> getMyDocuments() {
        return ResponseEntity.ok(
                ApiResponse.success(myProfileService.getMyDocuments()));
    }

    // ── Download my document ──────────────────────────────────────────────────

    @GetMapping("/documents/{documentType}/download")
    @Operation(
            summary = "Download / view my document",
            description = "Returns raw file bytes. Images render in browser, PDFs open inline."
    )
    public ResponseEntity<byte[]> downloadMyDocument(
            @PathVariable String documentType) {

        EmployeeDocument document =
                myProfileService.downloadMyDocument(documentType);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + document.getFileName() + "\"")
                .header(HttpHeaders.CONTENT_LENGTH,
                        String.valueOf(document.getFileSize()))
                .body(document.getFileData());
    }
}
