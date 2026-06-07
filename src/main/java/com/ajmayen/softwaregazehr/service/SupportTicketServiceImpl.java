package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.customException.ResourceNotFoundException;
import com.ajmayen.softwaregazehr.dto.*;
import com.ajmayen.softwaregazehr.model.*;
import com.ajmayen.softwaregazehr.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SupportTicketServiceImpl implements SupportTicketService {

    private final SupportTicketRepository ticketRepository;
    private final TicketMessageRepository messageRepository;
    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final EmailNotificationService emailService;
    private final TicketMessageAttachmentRepository attachmentRepository;
    private final TicketAttachmentService attachmentService;
    private final SimpMessagingTemplate messagingTemplate;

    // ── Create ────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public SupportTicketResponse createTicket(SupportTicketRequest.Create request, User currentUser) {
        Client client = clientRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new BadRequestException("No client profile found for this user"));

        String ticketNumber = generateNextTicketNumber();

        SupportTicket ticket = SupportTicket.builder()
                .ticketNumber(ticketNumber)
                .title(request.getTitle())
                .description(request.getDescription())
                .category(request.getCategory())
                .priority(request.getPriority() != null ? request.getPriority() : TicketPriority.MEDIUM)
                .status(TicketStatus.OPEN)
                .client(client)
                .build();

        ticket = ticketRepository.save(ticket);
        log.info("Ticket {} created by client {}", ticketNumber, client.getClientId());

        emailService.sendTicketCreatedToAdmin(ticket);
        return toResponse(ticket);
    }

    // ── List ──────────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public Page<SupportTicketResponse> getAllTickets(TicketStatus status, Pageable pageable, User currentUser) {
        if (currentUser.getRole() == Role.ROLE_CLIENT) {
            Client client = clientRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new BadRequestException("No client profile found for this user"));
            if (status != null) {
                return ticketRepository.findByClientIdAndStatusOrderByCreatedAtDesc(client.getId(), status, pageable)
                        .map(this::toResponse);
            }
            return ticketRepository.findByClientIdOrderByCreatedAtDesc(client.getId(), pageable)
                    .map(this::toResponse);
        }

        if (status != null) {
            return ticketRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                    .map(this::toResponse);
        }
        return ticketRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(this::toResponse);
    }

    // ── Get one ───────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public SupportTicketResponse getTicketById(Long id, User currentUser) {
        SupportTicket ticket = findById(id);
        assertAccess(ticket, currentUser);
        return toResponse(ticket);
    }

    // ── Assign (Admin) ────────────────────────────────────────────────────────

    @Override
    @Transactional
    public SupportTicketResponse assignTicket(Long id, SupportTicketRequest.Assign request, User currentUser) {
        SupportTicket ticket = findById(id);

        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new BadRequestException("Cannot assign a closed ticket");
        }

        if (request.getAssignedToId() != null) {
            User assignee = userRepository.findById(request.getAssignedToId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.getAssignedToId()));
            ticket.setAssignedTo(assignee);
        }

        if (request.getPriority() != null) {
            ticket.setPriority(request.getPriority());
        }

        ticket.setStatus(TicketStatus.IN_PROGRESS);
        return toResponse(ticketRepository.save(ticket));
    }

    // ── Resolve (Admin) ───────────────────────────────────────────────────────

    @Override
    @Transactional
    public SupportTicketResponse resolveTicket(Long id, SupportTicketRequest.Resolve request, User currentUser) {
        SupportTicket ticket = findById(id);

        if (ticket.getStatus() == TicketStatus.CLOSED || ticket.getStatus() == TicketStatus.RESOLVED) {
            throw new BadRequestException("Ticket is already " + ticket.getStatus().name().toLowerCase());
        }

        ticket.setResolutionNote(request.getResolutionNote());
        ticket.setTags(request.getTags());
        ticket.setStatus(TicketStatus.RESOLVED);

        ticket = ticketRepository.save(ticket);
        log.info("Ticket {} resolved", ticket.getTicketNumber());

        emailService.sendTicketResolvedToClient(ticket);
        return toResponse(ticket);
    }

    // ── Close (Client) ────────────────────────────────────────────────────────

    @Override
    @Transactional
    public SupportTicketResponse closeTicket(Long id, User currentUser) {
        SupportTicket ticket = findById(id);
        assertClientOwns(ticket, currentUser);

        if (ticket.getStatus() != TicketStatus.RESOLVED) {
            throw new BadRequestException("You can only close a RESOLVED ticket");
        }

        ticket.setStatus(TicketStatus.CLOSED);
        ticket.setClosedAt(LocalDateTime.now());
        return toResponse(ticketRepository.save(ticket));
    }

    // ── Reopen (Client) ───────────────────────────────────────────────────────

    @Override
    @Transactional
    public SupportTicketResponse reopenTicket(Long id, User currentUser) {
        SupportTicket ticket = findById(id);
        assertClientOwns(ticket, currentUser);

        if (ticket.getStatus() != TicketStatus.RESOLVED && ticket.getStatus() != TicketStatus.CLOSED) {
            throw new BadRequestException("You can only reopen a RESOLVED or CLOSED ticket");
        }

        ticket.setStatus(TicketStatus.REOPENED);
        ticket.setClosedAt(null);
        return toResponse(ticketRepository.save(ticket));
    }

    // ── Message ───────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public TicketMessageResponse addMessage(Long ticketId, TicketMessageRequest request, User currentUser) {
        SupportTicket ticket = findById(ticketId);
        assertAccess(ticket, currentUser);

        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new BadRequestException("Cannot message on a closed ticket");
        }

        List<Long> attachmentIds = normalizeAttachmentIds(request.getAttachmentIds());
        String messageText = normalizeMessage(request.getMessage());
        validateMessagePayload(messageText, attachmentIds);
        List<TicketMessageAttachment> attachments =
                resolvePendingAttachments(ticket, attachmentIds, currentUser);

        TicketMessage msg = TicketMessage.builder()
                .ticket(ticket)
                .sender(currentUser)
                .senderRole(currentUser.getRole())
                .message(messageText)
                .build();

        msg = messageRepository.save(msg);
        for (TicketMessageAttachment attachment : attachments) {
            attachment.setMessage(msg);
        }
        if (!attachments.isEmpty()) {
            attachmentRepository.saveAll(attachments);
            msg.setAttachments(attachments);
        }

        // Admin replying → notify client and set to WAITING_FOR_CLIENT
        if (currentUser.getRole() == Role.ROLE_ADMIN
                || currentUser.getRole() == Role.ROLE_MANAGER
                || currentUser.getRole() == Role.ROLE_SUPPORT_STAFF) {
            ticket.setStatus(TicketStatus.WAITING_FOR_CLIENT);
            ticketRepository.save(ticket);
            emailService.sendNewMessageNotificationToClient(ticket);
        }
        // Client replying → move back to IN_PROGRESS if it was waiting
        else if (currentUser.getRole() == Role.ROLE_CLIENT
                && ticket.getStatus() == TicketStatus.WAITING_FOR_CLIENT) {
            ticket.setStatus(TicketStatus.IN_PROGRESS);
            ticketRepository.save(ticket);
        }

        TicketMessageResponse response = toMessageResponse(msg, ticketId);
        broadcastMessage(ticketId, response);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketMessageResponse> getMessages(Long ticketId, User currentUser) {
        SupportTicket ticket = findById(ticketId);
        assertAccess(ticket, currentUser);
        return messageRepository.findByTicketIdOrderByCreatedAtAsc(ticketId)
                .stream().map(message -> toMessageResponse(message, ticketId)).toList();
    }

    private List<Long> normalizeAttachmentIds(List<Long> attachmentIds) {
        if (attachmentIds == null || attachmentIds.isEmpty()) {
            return Collections.emptyList();
        }
        return new LinkedHashSet<>(attachmentIds).stream().toList();
    }

    private String normalizeMessage(String message) {
        return message == null ? "" : message.trim();
    }

    private void validateMessagePayload(String message, List<Long> attachmentIds) {
        attachmentService.validateImageCount(attachmentIds);
        if (message.isBlank() && attachmentIds.isEmpty()) {
            throw new BadRequestException("Message text or at least one picture is required");
        }
    }

    private List<TicketMessageAttachment> resolvePendingAttachments(SupportTicket ticket,
                                                                    List<Long> attachmentIds,
                                                                    User currentUser) {
        if (attachmentIds.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, TicketMessageAttachment> attachmentsById = attachmentRepository.findByIdIn(attachmentIds)
                .stream()
                .collect(Collectors.toMap(TicketMessageAttachment::getId, Function.identity()));

        return attachmentIds.stream()
                .map(id -> {
                    TicketMessageAttachment attachment = attachmentsById.get(id);
                    if (attachment == null) {
                        throw new ResourceNotFoundException("Attachment not found with id: " + id);
                    }
                    validateAttachmentOwnership(ticket, attachment, currentUser);
                    return attachment;
                })
                .toList();
    }

    private void validateAttachmentOwnership(SupportTicket ticket,
                                             TicketMessageAttachment attachment,
                                             User currentUser) {
        if (!attachment.getTicket().getId().equals(ticket.getId())) {
            throw new BadRequestException("Attachment does not belong to this ticket");
        }
        if (!attachment.getUploadedBy().getId().equals(currentUser.getId())) {
            throw new BadRequestException("Attachment was uploaded by another user");
        }
        if (attachment.getMessage() != null) {
            throw new BadRequestException("Attachment is already linked to another message");
        }
    }

    private void broadcastMessage(Long ticketId, TicketMessageResponse response) {
        messagingTemplate.convertAndSend("/topic/support-tickets/" + ticketId + "/messages", response);
    }

    // ── Ticket number generator ───────────────────────────────────────────────

    private String generateNextTicketNumber() {
        return ticketRepository.findTopByOrderByIdDesc()
                .map(last -> {
                    int current = extractTicketSequence(last.getTicketNumber());
                    int next = current + 1;
                    return String.format("TKT-%04d", next);
                })
                .orElse("TKT-0001");
    }

    private int extractTicketSequence(String ticketNumber) {
        if (ticketNumber == null || !ticketNumber.matches("TKT-\\d+")) {
            log.warn("Unexpected ticket number format found while generating next ticket number: {}", ticketNumber);
            return 0;
        }
        return Integer.parseInt(ticketNumber.substring(4));
    }

    // ── Access guards ─────────────────────────────────────────────────────────

    private void assertAccess(SupportTicket ticket, User currentUser) {
        if (currentUser.getRole() == Role.ROLE_CLIENT) {
            assertClientOwns(ticket, currentUser);
        }
    }

    private void assertClientOwns(SupportTicket ticket, User currentUser) {
        Client client = clientRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new BadRequestException("No client profile found for this user"));
        if (!ticket.getClient().getId().equals(client.getId())) {
            throw new BadRequestException("Access denied: this ticket does not belong to you");
        }
    }

    private SupportTicket findById(Long id) {
        return ticketRepository.findWithClientAndAssignedToById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));
    }

    // ── Mappers ───────────────────────────────────────────────────────────────

    private SupportTicketResponse toResponse(SupportTicket t) {
        SupportTicketResponse.ClientInfo clientInfo = null;
        if (t.getClient() != null) {
            clientInfo = SupportTicketResponse.ClientInfo.builder()
                    .id(t.getClient().getId())
                    .clientId(t.getClient().getClientId())
                    .name(t.getClient().getName())
                    .companyName(t.getClient().getCompanyName())
                    .contactEmail(t.getClient().getContactEmail())
                    .build();
        }

        SupportTicketResponse.AssigneeInfo assigneeInfo = null;
        if (t.getAssignedTo() != null) {
            assigneeInfo = SupportTicketResponse.AssigneeInfo.builder()
                    .id(t.getAssignedTo().getId())
                    .email(t.getAssignedTo().getEmail())
                    .build();
        }

        return SupportTicketResponse.builder()
                .id(t.getId())
                .ticketNumber(t.getTicketNumber())
                .title(t.getTitle())
                .description(t.getDescription())
                .category(t.getCategory())
                .priority(t.getPriority())
                .status(t.getStatus())
                .client(clientInfo)
                .assignedTo(assigneeInfo)
                .resolutionNote(t.getResolutionNote())
                .tags(t.getTags())
                .closedAt(t.getClosedAt())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }

    private TicketMessageResponse toMessageResponse(TicketMessage m, Long ticketId) {
        return TicketMessageResponse.builder()
                .id(m.getId())
                .message(m.getMessage())
                .senderRole(m.getSenderRole())
                .sender(TicketMessageResponse.SenderInfo.builder()
                        .id(m.getSender().getId())
                        .email(m.getSender().getEmail())
                        .build())
                .attachments(m.getAttachments() == null ? List.of() : m.getAttachments().stream()
                        .map(attachment -> attachmentService.toResponse(attachment, ticketId))
                        .toList())
                .createdAt(m.getCreatedAt())
                .build();
    }
}
