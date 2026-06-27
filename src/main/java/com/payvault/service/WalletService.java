package com.payvault.service;

import com.payvault.entity.Wallet;
import com.payvault.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final RedisTemplate<String, String> redisTemplate;

    private static final String BALANCE_KEY_PREFIX = "wallet:balance:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    // ── Get Balance (Redis-first) ──────────────────────────────

    public BigDecimal getBalance(String userId) {
        String cacheKey = BALANCE_KEY_PREFIX + userId;

        // 1. Try Redis first
        String cachedBalance = redisTemplate.opsForValue().get(cacheKey);
        if (cachedBalance != null) {
            log.debug("Cache HIT for userId: {}", userId);
            return new BigDecimal(cachedBalance);
        }

        // 2. Cache miss → fetch from MongoDB
        log.debug("Cache MISS for userId: {}", userId);
        Wallet wallet = getWalletByUserId(userId);

        // 3. Store in Redis for next time
        redisTemplate.opsForValue().set(cacheKey, wallet.getBalance().toString(), CACHE_TTL);

        return wallet.getBalance();
    }

    // ── Credit (add money to wallet) ──────────────────────────

    public Wallet credit(String userId, BigDecimal amount) {
        Wallet wallet = getWalletByUserId(userId);
        wallet.setBalance(wallet.getBalance().add(amount));
        Wallet saved = walletRepository.save(wallet);

        // Invalidate Redis cache so next read fetches fresh balance
        evictCache(userId);
        log.info("Credited {} to userId: {}. New balance: {}", amount, userId, saved.getBalance());
        return saved;
    }

    // ── Debit (deduct money from wallet) ──────────────────────

    public Wallet debit(String userId, BigDecimal amount) {
        Wallet wallet = getWalletByUserId(userId);

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient balance");
        }

        wallet.setBalance(wallet.getBalance().subtract(amount));
        Wallet saved = walletRepository.save(wallet);

        evictCache(userId);
        log.info("Debited {} from userId: {}. New balance: {}", amount, userId, saved.getBalance());
        return saved;
    }

    // ── Helpers ───────────────────────────────────────────────

    public Wallet getWalletByUserId(String userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Wallet not found for userId: " + userId));
    }

    private void evictCache(String userId) {
        redisTemplate.delete(BALANCE_KEY_PREFIX + userId);
    }
}

