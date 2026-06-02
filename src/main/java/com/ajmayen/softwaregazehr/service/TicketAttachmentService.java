package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.customException.ResourceNotFoundException;
import com.ajmayen.softwaregazehr.dto.TicketAttachmentResponse;
import com.ajmayen.softwaregazehr.model.Client;
import com.ajmayen.softwaregazehr.model.Role;
import com.ajmayen.softwaregazehr.model.SupportTicket;
import com.ajmayen.softwaregazehr.model.TicketMessageAttachment;
import com.ajmayen.softwaregazehr.model.TicketStatus;
import com.ajmayen.softwaregazehr.model.User;
import com.ajmayen.softwaregazehr.repository.ClientRepository;
import com.ajmayen.softwaregazehr.repository.SupportTicketRepository;
import com.ajmayen.softwaregazehr.repository.TicketMessageAttachmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TicketAttachmentService {

    public static final int MAX_IMAGES_PER_MESSAGE = 3;

    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024;
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp"
    );

    private final SupportTicketRepository ticketRepository;
    private final TicketMessageAttachmentRepository attachmentRepository;
    private final ClientRepository clientRepository;

    @Transactional
    public List<TicketAttachmentResponse> uploadAttachments(Long ticketId,
                                                            List<MultipartFile> files,
                                                            User currentUser) {
        SupportTicket ticket = findTicket(ticketId);
        assertAccess(ticket, currentUser);

        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new BadRequestException("Cannot upload pictures on a closed ticket");
        }
        if (files == null || files.isEmpty()) {
            throw new BadRequestException("At least one picture is required");
        }
        if (files.size() > MAX_IMAGES_PER_MESSAGE) {
            throw new BadRequestException("You can upload maximum 3 pictures per message");
        }

        return files.stream()
                .map(file -> saveAttachment(ticket, file, currentUser))
                .map(attachment -> toResponse(attachment, ticketId))
                .toList();
    }

    @Transactional(readOnly = true)
    public TicketMessageAttachment downloadAttachment(Long ticketId, Long attachmentId, User currentUser) {
        SupportTicket ticket = findTicket(ticketId);
        assertAccess(ticket, currentUser);
        return attachmentRepository.findByTicketIdAndId(ticketId, attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found with id: " + attachmentId));
    }

    public TicketAttachmentResponse toResponse(TicketMessageAttachment attachment, Long ticketId) {
        return TicketAttachmentResponse.builder()
                .id(attachment.getId())
                .fileName(attachment.getFileName())
                .contentType(attachment.getContentType())
                .fileSize(attachment.getFileSize())
                .downloadUrl("/api/v1/support-tickets/" + ticketId
                        + "/attachments/" + attachment.getId() + "/download")
                .createdAt(attachment.getCreatedAt())
                .build();
    }

    public void validateImageCount(Collection<Long> attachmentIds) {
        if (attachmentIds != null && attachmentIds.size() > MAX_IMAGES_PER_MESSAGE) {
            throw new BadRequestException("A message can contain maximum 3 pictures");
        }
    }

    private TicketMessageAttachment saveAttachment(SupportTicket ticket, MultipartFile file, User currentUser) {
        validateFile(file);

        byte[] fileData;
        try {
            fileData = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Failed to read uploaded picture: " + e.getMessage());
        }

        return attachmentRepository.save(TicketMessageAttachment.builder()
                .ticket(ticket)
                .uploadedBy(currentUser)
                .fileName(file.getOriginalFilename() != null
                        ? file.getOriginalFilename() : "ticket-picture")
                .contentType(file.getContentType())
                .fileSize(file.getSize())
                .fileData(fileData)
                .build());
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Picture cannot be empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Invalid picture type '" + contentType
                    + "'. Allowed: JPEG, PNG, WEBP");
        }

        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BadRequestException("Picture size " + (file.getSize() / 1024)
                    + "KB exceeds 5MB limit");
        }
    }

    private SupportTicket findTicket(Long ticketId) {
        return ticketRepository.findWithClientAndAssignedToById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));
    }

    private void assertAccess(SupportTicket ticket, User currentUser) {
        if (currentUser.getRole() == Role.ROLE_CLIENT) {
            Client client = clientRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new BadRequestException("No client profile found for this user"));
            if (!ticket.getClient().getId().equals(client.getId())) {
                throw new BadRequestException("Access denied: this ticket does not belong to you");
            }
        }
    }
}
