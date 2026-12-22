package com.expensemanagement.controller;

import com.expensemanagement.dto.request.LoginRequest;
import com.expensemanagement.dto.request.RegisterRequest;
import com.expensemanagement.dto.response.ApiResponse;
import com.expensemanagement.dto.response.AppConfigResponse;
import com.expensemanagement.dto.response.AuthResponse;
import com.expensemanagement.dto.response.ManagerOptionResponse;
import com.expensemanagement.dto.response.UserResponse;
import com.expensemanagement.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Value("${app.branding.name:TeamExpense}")
    private String brandName;

    @Value("${app.branding.tagline:Sign in to manage submissions, approvals, and budgets}")
    private String brandTagline;

    @Value("${app.branding.default-currency:USD}")
    private String defaultCurrency;

    @GetMapping("/config")
    public ResponseEntity<ApiResponse<AppConfigResponse>> getPublicAppConfig() {
        AppConfigResponse config = AppConfigResponse.builder()
                .brandName(brandName)
                .tagline(brandTagline)
                .defaultCurrency(defaultCurrency)
                .supportedCurrencies(List.of("USD", "INR", "EUR", "GBP"))
                .build();
        return ResponseEntity.ok(ApiResponse.ok(config));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Login successful"));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, "User registered successfully"));
    }

    @GetMapping("/managers")
    public ResponseEntity<ApiResponse<List<ManagerOptionResponse>>> getPublicManagers() {
        List<ManagerOptionResponse> managers = authService.getPublicManagerOptions();
        return ResponseEntity.ok(ApiResponse.ok(managers));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser() {
        UserResponse response = authService.getCurrentUserProfile();
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
