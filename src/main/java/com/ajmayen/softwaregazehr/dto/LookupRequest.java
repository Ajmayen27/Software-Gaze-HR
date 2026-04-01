package com.ajmayen.softwaregazehr.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalTime;

public class LookupRequest {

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
