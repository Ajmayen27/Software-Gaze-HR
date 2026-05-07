package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.dto.*;
import com.ajmayen.softwaregazehr.model.TicketStatus;
import com.ajmayen.softwaregazehr.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface SupportTicketService {

    SupportTicketResponse createTicket(SupportTicketRequest.Create request, User currentUser);

    Page<SupportTicketResponse> getAllTickets(TicketStatus status, Pageable pageable, User currentUser);

    SupportTicketResponse getTicketById(Long id, User currentUser);

    SupportTicketResponse assignTicket(Long id, SupportTicketRequest.Assign request, User currentUser);

    SupportTicketResponse resolveTicket(Long id, SupportTicketRequest.Resolve request, User currentUser);

    SupportTicketResponse closeTicket(Long id, User currentUser);

    SupportTicketResponse reopenTicket(Long id, User currentUser);

    TicketMessageResponse addMessage(Long ticketId, TicketMessageRequest request, User currentUser);

    List<TicketMessageResponse> getMessages(Long ticketId, User currentUser);
}
