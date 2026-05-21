package com.ajmayen.softwaregazehr.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = BangladeshiPhoneNumberValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface BangladeshiPhoneNumber {

    String message() default "Phone number must be exactly 11 digits and must be a valid Bangladeshi SIM operator number ";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
