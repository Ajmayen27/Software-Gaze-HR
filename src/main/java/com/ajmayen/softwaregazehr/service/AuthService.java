package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.dto.AuthRequest;
import com.ajmayen.softwaregazehr.dto.ApiResponse;

public interface AuthService {

    ApiResponse.AuthResponse.TokenPair register(AuthRequest.Register request);
    ApiResponse.AuthResponse.TokenPair login(AuthRequest.Login request);
    ApiResponse.AuthResponse.TokenPair refreshToken(String refreshToken);
    void logout(String refreshToken);
}
