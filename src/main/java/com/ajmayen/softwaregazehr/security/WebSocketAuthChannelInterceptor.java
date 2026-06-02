package com.ajmayen.softwaregazehr.security;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.customException.ResourceNotFoundException;
import com.ajmayen.softwaregazehr.model.Client;
import com.ajmayen.softwaregazehr.model.Role;
import com.ajmayen.softwaregazehr.model.SupportTicket;
import com.ajmayen.softwaregazehr.model.User;
import com.ajmayen.softwaregazehr.repository.ClientRepository;
import com.ajmayen.softwaregazehr.repository.SupportTicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private static final Pattern TICKET_MESSAGE_TOPIC =
            Pattern.compile("^/topic/support-tickets/(\\d+)/messages$");

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final SupportTicketRepository ticketRepository;
    private final ClientRepository clientRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticate(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            validateSubscription(accessor);
        }

        return message;
    }

    private void authenticate(StompHeaderAccessor accessor) {
        String token = resolveToken(accessor);
        if (token == null || token.isBlank()) {
            throw new BadCredentialsException("Missing WebSocket authentication token");
        }

        String userEmail = jwtService.extractUsername(token);
        UserDetails userDetails = userDetailsService.loadUserByUsername(userEmail);
        if (!jwtService.isTokenValid(token, userDetails)) {
            throw new BadCredentialsException("Invalid WebSocket authentication token");
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );
        accessor.setUser(authentication);
    }

    private String resolveToken(StompHeaderAccessor accessor) {
        String authorization = accessor.getFirstNativeHeader("Authorization");
        String token = accessor.getFirstNativeHeader("token");

        Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
        if (authorization == null && sessionAttributes != null) {
            authorization = (String) sessionAttributes.get("Authorization");
        }
        if (token == null && sessionAttributes != null) {
            token = (String) sessionAttributes.get("token");
        }

        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7);
        }
        return token;
    }

    private void validateSubscription(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null) {
            return;
        }

        Matcher matcher = TICKET_MESSAGE_TOPIC.matcher(destination);
        if (!matcher.matches()) {
            return;
        }

        User currentUser = currentUser(accessor.getUser());
        if (currentUser.getRole() != Role.ROLE_CLIENT) {
            return;
        }

        Long ticketId = Long.valueOf(matcher.group(1));
        SupportTicket ticket = ticketRepository.findWithClientAndAssignedToById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));
        Client client = clientRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new BadRequestException("No client profile found for this user"));

        if (!ticket.getClient().getId().equals(client.getId())) {
            throw new AccessDeniedException("Access denied: this ticket does not belong to you");
        }
    }

    private User currentUser(Principal principal) {
        if (!(principal instanceof Authentication authentication)
                || !(authentication.getPrincipal() instanceof User user)) {
            throw new BadCredentialsException("WebSocket user is not authenticated");
        }
        return user;
    }
}
