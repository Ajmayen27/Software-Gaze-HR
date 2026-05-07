package com.ajmayen.softwaregazehr.dto;

import com.ajmayen.softwaregazehr.model.TicketCategory;
import com.ajmayen.softwaregazehr.model.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

public class SupportTicketRequest {

    @Data
    public static class Create {

        @NotBlank(message = "Title is required")
        private String title;

        private String description;

        @NotNull(message = "Category is required")
        private TicketCategory category;

        private TicketPriority priority;
    }

    @Data
    public static class Assign {
        private Long assignedToId;
        private TicketPriority priority;
    }

    @Data
    public static class Resolve {

        @NotBlank(message = "Resolution note is required")
        private String resolutionNote;

        private String tags;
    }
}
