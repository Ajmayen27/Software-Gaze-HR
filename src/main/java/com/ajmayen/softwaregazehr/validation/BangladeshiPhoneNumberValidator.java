package com.ajmayen.softwaregazehr.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class BangladeshiPhoneNumberValidator implements ConstraintValidator<BangladeshiPhoneNumber, String> {

    private static final Pattern BANGLADESH_MOBILE_NUMBER = Pattern.compile("^01[3-9]\\d{8}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }

        return BANGLADESH_MOBILE_NUMBER.matcher(value.trim()).matches();
    }
}
