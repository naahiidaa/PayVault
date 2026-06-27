package com.payvault.controller;

import com.payvault.dto.ApiResponse;
import com.payvault.entity.Wallet;
import com.payvault.repository.UserRepository;
import com.payvault.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;
    private final UserRepository userRepository;


    @GetMapping("/balance")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getBalance(
            @AuthenticationPrincipal UserDetails userDetails) {

        String userId = resolveUserId(userDetails.getUsername());
        BigDecimal balance = walletService.getBalance(userId);

        return ResponseEntity.ok(ApiResponse.success("Balance fetched",
                Map.of("userId", userId, "balance", balance, "currency", "INR")));
    }



    @PostMapping("/topup")
    public ResponseEntity<ApiResponse<Wallet>> topUp(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam BigDecimal amount) {

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Amount must be greater than 0"));
        }

        String userId = resolveUserId(userDetails.getUsername());
        Wallet wallet = walletService.credit(userId, amount);
        return ResponseEntity.ok(ApiResponse.success("Wallet topped up successfully", wallet));
    }

    private String resolveUserId(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"))
                .getId();
    }
}