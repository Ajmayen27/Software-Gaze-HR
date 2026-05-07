package com.ajmayen.softwaregazehr.dto;

import com.ajmayen.softwaregazehr.model.TicketCategory;
import com.ajmayen.softwaregazehr.model.TicketPriority;
import com.ajmayen.softwaregazehr.model.TicketStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SupportTicketResponse {

    private Long id;
    private String ticketNumber;
    private String title;
    private String description;
    private TicketCategory category;
    private TicketPriority priority;
    private TicketStatus status;
    private ClientInfo client;
    private AssigneeInfo assignedTo;
    private String resolutionNote;
    private String tags;
    private LocalDateTime closedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ClientInfo {
        private Long id;
        private String clientId;
        private String name;
        private String companyName;
        private String contactEmail;
    }

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AssigneeInfo {
        private Long id;
        private String email;
    }
}
