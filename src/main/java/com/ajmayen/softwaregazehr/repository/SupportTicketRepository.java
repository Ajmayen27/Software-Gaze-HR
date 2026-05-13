package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.SupportTicket;
import com.ajmayen.softwaregazehr.model.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    Optional<SupportTicket> findTopByOrderByIdDesc();

    boolean existsByTicketNumber(String ticketNumber);

    @EntityGraph(attributePaths = {"client", "assignedTo"})
    Optional<SupportTicket> findWithClientAndAssignedToById(Long id);

    @EntityGraph(attributePaths = {"client", "assignedTo"})
    Page<SupportTicket> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"client", "assignedTo"})
    Page<SupportTicket> findByClientIdOrderByCreatedAtDesc(Long clientId, Pageable pageable);

    @EntityGraph(attributePaths = {"client", "assignedTo"})
    Page<SupportTicket> findByStatusOrderByCreatedAtDesc(TicketStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"client", "assignedTo"})
    Page<SupportTicket> findByClientIdAndStatusOrderByCreatedAtDesc(Long clientId, TicketStatus status, Pageable pageable);
}
