package com.ajmayen.softwaregazehr.controller;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.dto.ApiResponse;
import com.ajmayen.softwaregazehr.dto.TicketAttachmentResponse;
import com.ajmayen.softwaregazehr.model.TicketMessageAttachment;
import com.ajmayen.softwaregazehr.model.User;
import com.ajmayen.softwaregazehr.repository.UserRepository;
import com.ajmayen.softwaregazehr.service.TicketAttachmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/support-tickets")
@RequiredArgsConstructor
@Tag(name = "Support Ticket Attachments", description = "Upload and download support message pictures")
@SecurityRequirement(name = "bearerAuth")
public class SupportTicketAttachmentController {

    private final TicketAttachmentService attachmentService;
    private final UserRepository userRepository;

    @PostMapping(value = "/{ticketId}/message-attachments",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload up to 3 pictures before sending a support message")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'SUPPORT_STAFF', 'CLIENT')")
    public ResponseEntity<ApiResponse<List<TicketAttachmentResponse>>> uploadMessageAttachments(
            @PathVariable Long ticketId,
            @RequestParam("files") List<MultipartFile> files) {

        List<TicketAttachmentResponse> uploaded =
                attachmentService.uploadAttachments(ticketId, files, currentUser());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Pictures uploaded successfully", uploaded));
    }

    @GetMapping("/{ticketId}/attachments/{attachmentId}/download")
    @Operation(summary = "Download or view a support message picture")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'SUPPORT_STAFF', 'CLIENT')")
    public ResponseEntity<byte[]> downloadAttachment(
            @PathVariable Long ticketId,
            @PathVariable Long attachmentId) {

        TicketMessageAttachment attachment =
                attachmentService.downloadAttachment(ticketId, attachmentId, currentUser());

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(attachment.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + attachment.getFileName() + "\"")
                .header(HttpHeaders.CONTENT_LENGTH,
                        String.valueOf(attachment.getFileSize()))
                .body(attachment.getFileData());
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("Authenticated user not found"));
    }
}
