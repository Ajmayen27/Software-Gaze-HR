package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.dto.ClientRequest;
import com.ajmayen.softwaregazehr.dto.ClientResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ClientService {

    ClientResponse createClient(ClientRequest.Create request);

    Page<ClientResponse> getAllClients(Pageable pageable);

    ClientResponse getClientById(Long id);

    ClientResponse updateClient(Long id, ClientRequest.Update request);

    ClientResponse toggleStatus(Long id, boolean active);

    void deleteClient(Long id);

    String generateNextClientId();
}
