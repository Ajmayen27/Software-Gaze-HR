package com.ajmayen.softwaregazehr.dto;

import com.ajmayen.softwaregazehr.model.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class MyProfileRequest {

    private Gender gender;
    private LocalDate dateOfBirth;

    @Email(message = "Invalid personal email format")
    private String personalEmail;

    @Pattern(regexp = "^[+]?[0-9\\s\\-]{7,15}$",
            message = "Invalid phone number format")
    private String personalPhone;

    private boolean married;
    private String address;

    // Working phone (employee can update their own)
    @Pattern(regexp = "^[+]?[0-9\\s\\-]{7,15}$",
            message = "Invalid phone number format")
    private String workingPhone;

    // Bank accounts
    private List<BankAccountRequest> bankAccounts;

    @Data
    public static class BankAccountRequest {
        private Long id;            // null = new, non-null = update existing
        private String accountType;
        private String accountHolderName;
        private String accountNumber;
        private String ifscCode;
        private boolean primary;
    }
}
