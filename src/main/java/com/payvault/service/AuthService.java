package com.payvault.service;

import com.payvault.dto.LoginRequest;
import com.payvault.dto.RegisterRequest;
import com.payvault.entity.User;
import com.payvault.entity.Wallet;
import com.payvault.repository.UserRepository;
import com.payvault.repository.WalletRepository;
import com.payvault.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public Map<String, String> register(RegisterRequest request) {

        // Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered: " + request.getEmail());
        }

        // Create and save user
        User user = new User();
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword())); // Never store plain text!
        user.setPhone(request.getPhone());
        User savedUser = userRepository.save(user);

        // Auto-create wallet for new user
        Wallet wallet = new Wallet();
        wallet.setUserId(savedUser.getId());
        walletRepository.save(wallet);

        // Return JWT immediately so user is logged in after register
        String token = jwtUtil.generateToken(savedUser.getEmail());

        Map<String, String> response = new HashMap<>();
        response.put("token", token);
        response.put("userId", savedUser.getId());
        response.put("email", savedUser.getEmail());
        return response;
    }

    public Map<String, String> login(LoginRequest request) {

        // Find user by email
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Invalid email or password"));

        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid email or password");
        }

        // Generate JWT
        String token = jwtUtil.generateToken(user.getEmail());

        Map<String, String> response = new HashMap<>();
        response.put("token", token);
        response.put("userId", user.getId());
        response.put("email", user.getEmail());
        return response;
    }
}
