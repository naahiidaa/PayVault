package com.payvault.controller;

import com.payvault.dto.ApiResponse;
import com.payvault.dto.TransferRequest;
import com.payvault.repository.UserRepository;
import com.payvault.service.TransactionService;
import com.payvault.entity.Transaction;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;
    private final UserRepository userRepository;


    @PostMapping("/transfer")
    public ResponseEntity<ApiResponse<Transaction>> transfer(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody TransferRequest request) {

        String senderId = resolveUserId(userDetails.getUsername());
        Transaction transaction = transactionService.initiateTransfer(senderId, request);
        return ResponseEntity.ok(ApiResponse.success(
                "Transfer initiated. Processing asynchronously.", transaction));
    }


    @GetMapping("/sent")
    public ResponseEntity<ApiResponse<List<Transaction>>> getSent(
            @AuthenticationPrincipal UserDetails userDetails) {

        String userId = resolveUserId(userDetails.getUsername());
        List<Transaction> transactions = transactionService.getSentTransactions(userId);
        return ResponseEntity.ok(ApiResponse.success("Sent transactions fetched", transactions));
    }


    @GetMapping("/received")
    public ResponseEntity<ApiResponse<List<Transaction>>> getReceived(
            @AuthenticationPrincipal UserDetails userDetails) {

        String userId = resolveUserId(userDetails.getUsername());
        List<Transaction> transactions = transactionService.getReceivedTransactions(userId);
        return ResponseEntity.ok(ApiResponse.success("Received transactions fetched", transactions));
    }

    private String resolveUserId(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"))
                .getId();
    }
}