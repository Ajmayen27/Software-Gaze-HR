package com.ajmayen.softwaregazehr.controller;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title       = "SoftwareGaze HR Management API",
                version     = "1.0.0",
                description = "Backend API for SoftwareGaze — covers Authentication, Employees, " +
                        "Departments, Designations, Shifts, Locations, and Salary Groups.",
                contact     = @Contact(name = "SoftwareGaze Team", email = "info@softwaregaze.com")
        ),
        servers = {
                @Server(url = "/api/v1", description = "Default server")
        }
)
@SecurityScheme(
        name         = "bearerAuth",
        description  = "JWT Bearer token. Obtain via POST /api/v1/auth/login",
        scheme       = "bearer",
        type         = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        in           = SecuritySchemeIn.HEADER
)
public class OpenApiConfig {
}
