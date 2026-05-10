package com.ajmayen.softwaregazehr.controller;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.customException.ResourceNotFoundException;
import com.ajmayen.softwaregazehr.dto.ApiResponse;
import com.ajmayen.softwaregazehr.dto.ClientRequest;
import com.ajmayen.softwaregazehr.dto.ClientResponse;
import com.ajmayen.softwaregazehr.model.Client;
import com.ajmayen.softwaregazehr.model.User;
import com.ajmayen.softwaregazehr.repository.ClientRepository;
import com.ajmayen.softwaregazehr.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/client-profile")
@RequiredArgsConstructor
@Tag(name = "Client Profile", description = "Logged-in client self-service profile")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('CLIENT')")
public class ClientProfileController {

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    @GetMapping
    @Operation(summary = "Get my client profile")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<ClientResponse>> getMyClientProfile() {
        return ResponseEntity.ok(ApiResponse.success(toResponse(currentClient())));
    }

    @PutMapping
    @Operation(summary = "Update my client profile")
    @Transactional
    public ResponseEntity<ApiResponse<ClientResponse>> updateMyClientProfile(
            @Valid @RequestBody ClientRequest.Update request) {
        Client client = currentClient();
        client.setName(request.getName());
        client.setCompanyName(request.getCompanyName());
        client.setPhone(request.getPhone());
        client.setAddress(request.getAddress());
        return ResponseEntity.ok(ApiResponse.success("Client profile updated", toResponse(clientRepository.save(client))));
    }

    private Client currentClient() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        if (user.getClient() == null) {
            throw new BadRequestException("No client profile linked to this account");
        }
        return user.getClient();
    }

    private ClientResponse toResponse(Client client) {
        return ClientResponse.builder()
                .id(client.getId())
                .clientId(client.getClientId())
                .name(client.getName())
                .companyName(client.getCompanyName())
                .contactEmail(client.getContactEmail())
                .phone(client.getPhone())
                .address(client.getAddress())
                .active(client.isActive())
                .userId(client.getUser() != null ? client.getUser().getId() : null)
                .createdAt(client.getCreatedAt())
                .updatedAt(client.getUpdatedAt())
                .build();
    }
}
