package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.TicketMessageAttachment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TicketMessageAttachmentRepository extends JpaRepository<TicketMessageAttachment, Long> {

    @EntityGraph(attributePaths = {"ticket", "uploadedBy", "message"})
    List<TicketMessageAttachment> findByIdIn(Collection<Long> ids);

    @EntityGraph(attributePaths = {"ticket", "uploadedBy", "message"})
    Optional<TicketMessageAttachment> findByTicketIdAndId(Long ticketId, Long id);
}
