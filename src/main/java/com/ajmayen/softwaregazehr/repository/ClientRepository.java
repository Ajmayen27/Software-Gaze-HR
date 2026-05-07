package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.Client;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {

    boolean existsByContactEmail(String contactEmail);

    boolean existsByClientId(String clientId);

    Optional<Client> findByContactEmail(String contactEmail);

    Optional<Client> findTopByOrderByIdDesc();

    Page<Client> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Optional<Client> findByUserId(Long userId);
}
