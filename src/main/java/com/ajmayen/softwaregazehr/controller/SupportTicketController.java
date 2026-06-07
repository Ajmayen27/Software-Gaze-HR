package com.ajmayen.softwaregazehr.controller;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.dto.*;
import com.ajmayen.softwaregazehr.model.TicketStatus;
import com.ajmayen.softwaregazehr.model.User;
import com.ajmayen.softwaregazehr.repository.UserRepository;
import com.ajmayen.softwaregazehr.service.SupportTicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/support-tickets")
@RequiredArgsConstructor
@Tag(name = "Support Tickets", description = "Client support ticket workflow")
@SecurityRequirement(name = "bearerAuth")
public class SupportTicketController {

    private final SupportTicketService ticketService;
    private final UserRepository userRepository;

    // ── Client creates ticket ─────────────────────────────────────────────────

    @PostMapping
    @Operation(summary = "Create a new support ticket (Client only)")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<ApiResponse<SupportTicketResponse>> createTicket(
            @Valid @RequestBody SupportTicketRequest.Create request) {
        SupportTicketResponse created = ticketService.createTicket(request, currentUser());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Ticket created successfully", created));
    }

    // ── List tickets ──────────────────────────────────────────────────────────

    @GetMapping
    @Operation(summary = "List tickets - Admin/Manager/Support Staff see all, Client sees own")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'SUPPORT_STAFF', 'CLIENT')")
    public ResponseEntity<ApiResponse<ApiResponse.PageData<SupportTicketResponse>>> getAllTickets(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<SupportTicketResponse> result = ticketService.getAllTickets(status, pageable, currentUser());
        return ResponseEntity.ok(ApiResponse.success(ApiResponse.PageData.of(result)));
    }

    // ── Get one ───────────────────────────────────────────────────────────────

    @GetMapping("/{id}")
    @Operation(summary = "Get ticket detail")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'SUPPORT_STAFF', 'CLIENT')")
    public ResponseEntity<ApiResponse<SupportTicketResponse>> getTicketById(@PathVariable Long id) {
        return ResponseEntity.ok(
                ApiResponse.success(ticketService.getTicketById(id, currentUser())));
    }

    // ── Admin assigns ─────────────────────────────────────────────────────────

    @PatchMapping("/{id}/assign")
    @Operation(summary = "Assign ticket and set priority - moves status to IN_PROGRESS (Admin/Manager/Support Staff)")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'SUPPORT_STAFF')")
    public ResponseEntity<ApiResponse<SupportTicketResponse>> assignTicket(
            @PathVariable Long id,
            @RequestBody SupportTicketRequest.Assign request) {
        return ResponseEntity.ok(
                ApiResponse.success("Ticket assigned",
                        ticketService.assignTicket(id, request, currentUser())));
    }

    // ── Admin resolves ────────────────────────────────────────────────────────

    @PatchMapping("/{id}/resolve")
    @Operation(summary = "Resolve a ticket - moves status to RESOLVED and emails client (Admin/Manager/Support Staff)")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'SUPPORT_STAFF')")
    public ResponseEntity<ApiResponse<SupportTicketResponse>> resolveTicket(
            @PathVariable Long id,
            @Valid @RequestBody SupportTicketRequest.Resolve request) {
        return ResponseEntity.ok(
                ApiResponse.success("Ticket resolved",
                        ticketService.resolveTicket(id, request, currentUser())));
    }

    // ── Client closes ─────────────────────────────────────────────────────────

    @PatchMapping("/{id}/close")
    @Operation(summary = "Close a resolved ticket (Client only)")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<ApiResponse<SupportTicketResponse>> closeTicket(@PathVariable Long id) {
        return ResponseEntity.ok(
                ApiResponse.success("Ticket closed",
                        ticketService.closeTicket(id, currentUser())));
    }

    // ── Client reopens ────────────────────────────────────────────────────────

    @PatchMapping("/{id}/reopen")
    @Operation(summary = "Reopen a resolved or closed ticket (Client only)")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<ApiResponse<SupportTicketResponse>> reopenTicket(@PathVariable Long id) {
        return ResponseEntity.ok(
                ApiResponse.success("Ticket reopened",
                        ticketService.reopenTicket(id, currentUser())));
    }

    // ── Messages ──────────────────────────────────────────────────────────────

    @PostMapping("/{id}/messages")
    @Operation(summary = "Post a message on a ticket (Admin/Manager/Support Staff/Client)")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'SUPPORT_STAFF', 'CLIENT')")
    public ResponseEntity<ApiResponse<TicketMessageResponse>> addMessage(
            @PathVariable Long id,
            @Valid @RequestBody TicketMessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Message sent",
                        ticketService.addMessage(id, request, currentUser())));
    }

    @GetMapping("/{id}/messages")
    @Operation(summary = "Get all messages on a ticket")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'SUPPORT_STAFF', 'CLIENT')")
    public ResponseEntity<ApiResponse<List<TicketMessageResponse>>> getMessages(@PathVariable Long id) {
        return ResponseEntity.ok(
                ApiResponse.success(ticketService.getMessages(id, currentUser())));
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("Authenticated user not found"));
    }
}
