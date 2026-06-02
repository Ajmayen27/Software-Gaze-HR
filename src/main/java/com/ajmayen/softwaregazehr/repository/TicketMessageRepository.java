package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.TicketMessage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TicketMessageRepository extends JpaRepository<TicketMessage, Long> {

    @EntityGraph(attributePaths = {"sender", "attachments"})
    List<TicketMessage> findByTicketIdOrderByCreatedAtAsc(Long ticketId);
}
