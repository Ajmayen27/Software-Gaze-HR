package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.dto.AuthRequest;
import com.ajmayen.softwaregazehr.dto.ApiResponse;

import java.util.List;

public interface AuthService {

    ApiResponse.AuthResponse.TokenPair register(AuthRequest.Register request);
    ApiResponse.AuthResponse.UserInfo registerSupportStaff(AuthRequest.Register request);
    List<ApiResponse.AuthResponse.UserInfo> getSupportStaffUsers();
    ApiResponse.AuthResponse.TokenPair login(AuthRequest.Login request);
    ApiResponse.AuthResponse.TokenPair refreshToken(String refreshToken);
    void logout(String refreshToken);
}
