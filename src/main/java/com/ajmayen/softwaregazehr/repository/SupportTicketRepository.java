package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.SupportTicket;
import com.ajmayen.softwaregazehr.model.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    Optional<SupportTicket> findTopByOrderByIdDesc();

    boolean existsByTicketNumber(String ticketNumber);

    Page<SupportTicket> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<SupportTicket> findByClientIdOrderByCreatedAtDesc(Long clientId, Pageable pageable);

    Page<SupportTicket> findByStatusOrderByCreatedAtDesc(TicketStatus status, Pageable pageable);

    Page<SupportTicket> findByClientIdAndStatusOrderByCreatedAtDesc(Long clientId, TicketStatus status, Pageable pageable);
}
