package com.payvault.controller;

import com.payvault.dto.ApiResponse;
import com.payvault.dto.LoginRequest;
import com.payvault.dto.RegisterRequest;
import com.payvault.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Map<String, String>>> register(
            @Valid @RequestBody RegisterRequest request) {
        Map<String, String> result = authService.register(request);
        return ResponseEntity.ok(ApiResponse.success("User registered successfully", result));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<Map<String, String>>> login(
            @Valid @RequestBody LoginRequest request) {
        Map<String, String> result = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", result));
    }
}

