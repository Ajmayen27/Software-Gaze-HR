package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.customException.BadRequestException;
import com.ajmayen.softwaregazehr.customException.DuplicateResourceException;
import com.ajmayen.softwaregazehr.dto.AuthRequest;
import com.ajmayen.softwaregazehr.model.Client;
import com.ajmayen.softwaregazehr.model.Employee;
import com.ajmayen.softwaregazehr.model.RefreshToken;
import com.ajmayen.softwaregazehr.model.Role;
import com.ajmayen.softwaregazehr.model.User;
import com.ajmayen.softwaregazehr.repository.ClientRepository;
import com.ajmayen.softwaregazehr.repository.UserRepository;
import com.ajmayen.softwaregazehr.dto.ApiResponse;
import com.ajmayen.softwaregazehr.security.JwtService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService{

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;
    private final ClientRepository clientRepository;

    @Override
    @Transactional
    public ApiResponse.AuthResponse.TokenPair register(AuthRequest.Register request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException(
                    "Email already registered: " + request.getEmail());
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build();

        user = userRepository.save(user);
        log.info("Registered new admin user: {}", user.getEmail());

        return buildTokenPair(user);
    }

    @Override
    @Transactional
    public ApiResponse.AuthResponse.UserInfo registerSupportStaff(AuthRequest.Register request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException(
                    "Email already registered: " + request.getEmail());
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.ROLE_SUPPORT_STAFF)
                .active(true)
                .build();

        user = userRepository.save(user);
        log.info("Registered new support staff user: {}", user.getEmail());

        return buildUserInfo(user);
    }

    @Override
    @Transactional
    public List<ApiResponse.AuthResponse.UserInfo> getSupportStaffUsers() {
        return userRepository.findByRoleOrderByCreatedAtDesc(Role.ROLE_SUPPORT_STAFF)
                .stream()
                .map(this::buildUserInfo)
                .toList();
    }

    @Override
    public ApiResponse.AuthResponse.TokenPair login(AuthRequest.Login request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadRequestException("User not found"));

        log.info("User logged in: {}", user.getEmail());
        return buildTokenPair(user);
    }

    @Override
    @Transactional
    public ApiResponse.AuthResponse.TokenPair refreshToken(String refreshTokenStr) {
        RefreshToken refreshToken = refreshTokenService.findByToken(refreshTokenStr);
        refreshTokenService.verifyExpiration(refreshToken);

        User user = refreshToken.getUser();
        String accessToken = jwtService.generateToken(user);
        RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(user);

        return buildTokenResponse(user, accessToken, newRefreshToken.getToken());
    }

    @Override
    @Transactional
    public void logout(String refreshTokenStr) {
        RefreshToken refreshToken = refreshTokenService.findByToken(refreshTokenStr);
        refreshTokenService.deleteByUser(refreshToken.getUser());
        log.info("User logged out successfully");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private ApiResponse.AuthResponse.TokenPair buildTokenPair(User user) {
        String accessToken = jwtService.generateToken(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);
        return buildTokenResponse(user, accessToken, refreshToken.getToken());
    }

    private ApiResponse.AuthResponse.TokenPair buildTokenResponse(User user, String accessToken, String refreshToken) {
        ApiResponse.AuthResponse.UserInfo userInfo = buildUserInfo(user);

        return ApiResponse.AuthResponse.TokenPair.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getExpirationTime())
                .user(userInfo)
                .build();
    }

    private ApiResponse.AuthResponse.UserInfo buildUserInfo(User user) {
        Employee employee = user.getEmployee();
        Client client = user.getRole() == Role.ROLE_CLIENT
                ? clientRepository.findByUserId(user.getId()).orElse(null)
                : null;

        return ApiResponse.AuthResponse.UserInfo.builder()
                .id(user.getId())
                .email(user.getEmail())
                .role(user.getRole().name())
                .employeeId(employee != null ? employee.getId() : null)
                .employeeName(employee != null ? employee.getName() : null)
                .clientDbId(client != null ? client.getId() : null)
                .clientId(client != null ? client.getClientId() : null)
                .clientName(client != null ? client.getName() : null)
                .companyName(client != null ? client.getCompanyName() : null)
                .build();
    }

}
