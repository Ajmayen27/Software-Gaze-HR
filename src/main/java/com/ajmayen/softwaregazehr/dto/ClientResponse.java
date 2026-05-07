package com.ajmayen.softwaregazehr.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClientResponse {

    private Long id;
    private String clientId;
    private String name;
    private String companyName;
    private String contactEmail;
    private String phone;
    private String address;
    private boolean active;
    private Long userId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
