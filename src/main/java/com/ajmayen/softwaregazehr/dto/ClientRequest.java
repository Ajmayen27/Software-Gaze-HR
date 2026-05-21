package com.ajmayen.softwaregazehr.dto;

import com.ajmayen.softwaregazehr.validation.BangladeshiPhoneNumber;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

public class ClientRequest {

    @Data
    public static class Create {

        @NotBlank(message = "Client name is required")
        private String name;

        private String companyName;

        @NotBlank(message = "Contact email is required")
        @Email(message = "Invalid email format")
        private String contactEmail;

        @BangladeshiPhoneNumber
        private String phone;

        private String address;

        @NotBlank(message = "Password is required")
        @Size(min = 6, message = "Password must be at least 6 characters")
        private String password;
    }

    @Data
    public static class Update {

        @NotBlank(message = "Client name is required")
        private String name;

        private String companyName;

        @BangladeshiPhoneNumber
        private String phone;

        private String address;

        private String password;

        private String contactEmail;
    }
}
