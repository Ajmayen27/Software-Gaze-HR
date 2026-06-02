package com.ajmayen.softwaregazehr.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class TicketMessageRequest {

    private String message;

    @Size(max = 3, message = "A message can contain maximum 3 pictures")
    private List<Long> attachmentIds;
}
