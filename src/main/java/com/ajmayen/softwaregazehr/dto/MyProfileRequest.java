package com.ajmayen.softwaregazehr.dto;

import com.ajmayen.softwaregazehr.model.Gender;
import com.ajmayen.softwaregazehr.validation.BangladeshiPhoneNumber;
import jakarta.validation.constraints.Email;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class MyProfileRequest {

    private Gender gender;
    private LocalDate dateOfBirth;

    @Email(message = "Invalid personal email format")
    private String personalEmail;

    @BangladeshiPhoneNumber
    private String personalPhone;

    private boolean married;
    private String address;

    // Working phone (employee can update their own)
    @BangladeshiPhoneNumber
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
