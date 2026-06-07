package com.ajmayen.softwaregazehr.controller;

import com.ajmayen.softwaregazehr.dto.ApiResponse;
import com.ajmayen.softwaregazehr.dto.ClientRequest;
import com.ajmayen.softwaregazehr.dto.ClientResponse;
import com.ajmayen.softwaregazehr.service.ClientService;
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
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/clients")
@RequiredArgsConstructor
@Tag(name = "Clients", description = "Client profile management for Admin and Support Staff")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT_STAFF')")
public class ClientController {

    private final ClientService clientService;

    @PostMapping
    @Operation(summary = "Create a new client profile and user account")
    public ResponseEntity<ApiResponse<ClientResponse>> createClient(
            @Valid @RequestBody ClientRequest.Create request) {
        ClientResponse created = clientService.createClient(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Client created successfully", created));
    }

    @GetMapping
    @Operation(summary = "Get all clients with pagination")
    public ResponseEntity<ApiResponse<ApiResponse.PageData<ClientResponse>>> getAllClients(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ClientResponse> result = clientService.getAllClients(pageable);
        return ResponseEntity.ok(ApiResponse.success(ApiResponse.PageData.of(result)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get client by ID")
    public ResponseEntity<ApiResponse<ClientResponse>> getClientById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(clientService.getClientById(id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update client profile")
    public ResponseEntity<ApiResponse<ClientResponse>> updateClient(
            @PathVariable Long id,
            @Valid @RequestBody ClientRequest.Update request) {
        return ResponseEntity.ok(
                ApiResponse.success("Client updated successfully",
                        clientService.updateClient(id, request)));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate a client")
    public ResponseEntity<ApiResponse<ClientResponse>> toggleStatus(
            @PathVariable Long id,
            @RequestParam boolean active) {
        return ResponseEntity.ok(
                ApiResponse.success("Client status updated",
                        clientService.toggleStatus(id, active)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a client and their user account")
    public ResponseEntity<ApiResponse<Void>> deleteClient(@PathVariable Long id) {
        clientService.deleteClient(id);
        return ResponseEntity.ok(ApiResponse.success("Client deleted successfully", null));
    }

    @GetMapping("/next-client-id")
    @Operation(summary = "Get the next auto-generated client ID")
    public ResponseEntity<ApiResponse<String>> getNextClientId() {
        return ResponseEntity.ok(ApiResponse.success(clientService.generateNextClientId()));
    }
}
