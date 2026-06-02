package com.ajmayen.softwaregazehr.controller;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.dto.TicketMessageRequest;
import com.ajmayen.softwaregazehr.model.User;
import com.ajmayen.softwaregazehr.repository.UserRepository;
import com.ajmayen.softwaregazehr.service.SupportTicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class SupportTicketWebSocketController {

    private final SupportTicketService ticketService;
    private final UserRepository userRepository;

    @MessageMapping("/support-tickets/{ticketId}/messages")
    public void sendMessage(@DestinationVariable Long ticketId,
                            @Valid @Payload TicketMessageRequest request,
                            Principal principal) {
        ticketService.addMessage(ticketId, request, currentUser(principal));
    }

    private User currentUser(Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new BadCredentialsException("WebSocket user is not authenticated");
        }
        return userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new BadRequestException("Authenticated user not found"));
    }
}
