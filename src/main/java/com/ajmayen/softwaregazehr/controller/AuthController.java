package com.ajmayen.softwaregazehr.controller;

import com.ajmayen.softwaregazehr.dto.ApiResponse;
import com.ajmayen.softwaregazehr.dto.AuthRequest;
import com.ajmayen.softwaregazehr.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Register, login, token refresh and logout")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new admin user")
    public ResponseEntity<ApiResponse<ApiResponse.AuthResponse.TokenPair>> register(
            @Valid @RequestBody AuthRequest.Register request) {
        ApiResponse.AuthResponse.TokenPair tokenPair = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Admin registered successfully", tokenPair));
    }

    @PostMapping("/support-staff/register")
    @Operation(summary = "Register a new support staff user (Admin only)")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ApiResponse.AuthResponse.UserInfo>> registerSupportStaff(
            @Valid @RequestBody AuthRequest.Register request) {
        ApiResponse.AuthResponse.UserInfo user = authService.registerSupportStaff(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Support staff registered successfully", user));
    }

    @GetMapping("/support-staff")
    @Operation(summary = "List all support staff users (Admin only)")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<ApiResponse.AuthResponse.UserInfo>>> getSupportStaffUsers() {
        return ResponseEntity.ok(ApiResponse.success(authService.getSupportStaffUsers()));
    }

    @PostMapping("/login")
    @Operation(summary = "Login with email and password")
    public ResponseEntity<ApiResponse<ApiResponse.AuthResponse.TokenPair>> login(
            @Valid @RequestBody AuthRequest.Login request) {
        ApiResponse.AuthResponse.TokenPair tokenPair = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", tokenPair));
    }

    @PostMapping("/refresh-token")
    @Operation(summary = "Get a new access token using a refresh token")
    public ResponseEntity<ApiResponse<ApiResponse.AuthResponse.TokenPair>> refreshToken(
            @Valid @RequestBody AuthRequest.RefreshToken request) {
        ApiResponse.AuthResponse.TokenPair tokenPair = authService.refreshToken(request.getRefreshToken());
        return ResponseEntity.ok(ApiResponse.success("Token refreshed", tokenPair));
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout and invalidate refresh token")
    public ResponseEntity<ApiResponse<Void>> logout(
            @Valid @RequestBody AuthRequest.RefreshToken request) {
        authService.logout(request.getRefreshToken());
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully", null));
    }
}
