package com.ajmayen.softwaregazehr.dto;

import com.ajmayen.softwaregazehr.model.Role;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TicketMessageResponse {

    private Long id;
    private String message;
    private Role senderRole;
    private SenderInfo sender;
    private List<TicketAttachmentResponse> attachments;
    private LocalDateTime createdAt;

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SenderInfo {
        private Long id;
        private String email;
    }
}
