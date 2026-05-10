package com.ajmayen.softwaregazehr.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;
    private String message;
    private T data;
    private LocalDateTime timestamp;

    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> success(String message, T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> error(String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }

    // ── Page wrapper ──────────────────────────────────────────────────────────

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PageData<T> {
        private List<T> content;
        private int pageNumber;
        private int pageSize;
        private long totalElements;
        private int totalPages;
        private boolean last;
        private boolean first;

        public static <T> PageData<T> of(Page<T> page) {
            return PageData.<T>builder()
                    .content(page.getContent())
                    .pageNumber(page.getNumber())
                    .pageSize(page.getSize())
                    .totalElements(page.getTotalElements())
                    .totalPages(page.getTotalPages())
                    .last(page.isLast())
                    .first(page.isFirst())
                    .build();
        }
    }

    public static class AuthResponse {

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class TokenPair {
            private String accessToken;
            private String refreshToken;
            private String tokenType;
            private long expiresIn;
            private UserInfo user;
        }

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class UserInfo {
            private Long id;
            private String email;
            private String role;
            private Long employeeId;
            private String employeeName;
            private Long clientDbId;
            private String clientId;
            private String clientName;
            private String companyName;
        }
    }

    public static class LookUpResponse {

        @Data
        public static class DepartmentRequest {
            @NotBlank(message = "Department name is required")
            private String name;
            private String description;
        }

        @Data
        public static class DesignationRequest {
            @NotBlank(message = "Designation name is required")
            private String name;
            private String description;
            private Long departmentId;
        }

        @Data
        public static class ShiftRequest {
            @NotBlank(message = "Shift name is required")
            private String name;
            private LocalTime startTime;
            private LocalTime endTime;
            private String description;
        }

        @Data
        public static class LocationRequest {
            @NotBlank(message = "Location name is required")
            private String name;
            private String address;
            private String city;
            private String country;
        }

        @Data
        public static class SalaryGroupRequest {
            @NotBlank(message = "Salary group name is required")
            private String name;
            private String description;
            @NotNull
            private Double basicSalaryPercentage;
        }
    }
}
