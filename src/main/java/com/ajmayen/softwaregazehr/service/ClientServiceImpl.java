package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.customException.DuplicateResourceException;
import com.ajmayen.softwaregazehr.customException.ResourceNotFoundException;
import com.ajmayen.softwaregazehr.dto.ClientRequest;
import com.ajmayen.softwaregazehr.dto.ClientResponse;
import com.ajmayen.softwaregazehr.model.Client;
import com.ajmayen.softwaregazehr.model.Role;
import com.ajmayen.softwaregazehr.model.User;
import com.ajmayen.softwaregazehr.repository.ClientRepository;
import com.ajmayen.softwaregazehr.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class
ClientServiceImpl implements ClientService {

    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public ClientResponse createClient(ClientRequest.Create request) {
        if (clientRepository.existsByContactEmail(request.getContactEmail())) {
            throw new DuplicateResourceException(
                    "Client with email already exists: " + request.getContactEmail());
        }
        if (userRepository.existsByEmail(request.getContactEmail())) {
            throw new DuplicateResourceException(
                    "Email already in use: " + request.getContactEmail());
        }

        String clientId = generateNextClientId();

        User user = User.builder()
                .email(request.getContactEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.ROLE_CLIENT)
                .active(true)
                .build();
        user = userRepository.save(user);

        Client client = Client.builder()
                .clientId(clientId)
                .name(request.getName())
                .companyName(request.getCompanyName())
                .contactEmail(request.getContactEmail())
                .phone(request.getPhone())
                .address(request.getAddress())
                .active(true)
                .user(user)
                .build();

        client = clientRepository.save(client);
        log.info("Created client: {} ({})", client.getName(), client.getClientId());
        return toResponse(client);
    }

    @Override
    public Page<ClientResponse> getAllClients(Pageable pageable) {
        return clientRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(this::toResponse);
    }

    @Override
    public ClientResponse getClientById(Long id) {
        return toResponse(findById(id));
    }

    @Override
    @Transactional
    public ClientResponse updateClient(Long id, ClientRequest.Update request) {
        Client client = findById(id);
        client.setName(request.getName());
        client.setContactEmail(request.getContactEmail());
        client.setCompanyName(request.getCompanyName());
        client.setPhone(request.getPhone());
        client.setAddress(request.getAddress());
        return toResponse(clientRepository.save(client));
    }

    @Override
    @Transactional
    public ClientResponse toggleStatus(Long id, boolean active) {
        Client client = findById(id);
        client.setActive(active);
        if (client.getUser() != null) {
            client.getUser().setActive(active);
        }
        return toResponse(clientRepository.save(client));
    }

    @Override
    @Transactional
    public void deleteClient(Long id) {
        Client client = findById(id);
        clientRepository.delete(client);
        log.info("Deleted client: {}", client.getClientId());
    }

    @Override
    public String generateNextClientId() {
        return clientRepository.findTopByOrderByIdDesc()
                .map(last -> {
                    int current = extractClientSequence(last.getClientId());
                    int next = current + 1;
                    return String.format("CLT-%04d", next);
                })
                .orElse("CLT-0001");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Client findById(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found with id: " + id));
    }

    private int extractClientSequence(String clientId) {
        if (clientId == null || !clientId.matches("CLT-\\d+")) {
            log.warn("Unexpected client id format found while generating next client id: {}", clientId);
            return 0;
        }
        return Integer.parseInt(clientId.substring(4));
    }

    private ClientResponse toResponse(Client c) {
        return ClientResponse.builder()
                .id(c.getId())
                .clientId(c.getClientId())
                .name(c.getName())
                .companyName(c.getCompanyName())
                .contactEmail(c.getContactEmail())
                .phone(c.getPhone())
                .address(c.getAddress())
                .active(c.isActive())
                .userId(c.getUser() != null ? c.getUser().getId() : null)
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();
    }
}
