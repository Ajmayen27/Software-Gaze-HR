package com.ajmayen.softwaregazehr.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TicketMessageRequest {

    @NotBlank(message = "Message cannot be blank")
    private String message;
}
