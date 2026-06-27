package com.payvault.service;

import com.payvault.dto.TransferRequest;
import com.payvault.kafka.PaymentProducer;
import com.payvault.repository.TransactionRepository;
import com.payvault.repository.UserRepository;
import com.payvault.enums.TransactionType;
import com.payvault.entity.Transaction;
import com.payvault.enums.TransactionStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final PaymentProducer paymentProducer;

    // ── Initiate Transfer ─────────────────────────────────────

    public Transaction initiateTransfer(String senderId, TransferRequest request) {

        // 1. Idempotency check — has this exact request been seen before?
        Optional<Transaction> existing =
                transactionRepository.findByIdempotencyKey(request.getIdempotencyKey());

        if (existing.isPresent()) {
            log.warn("Duplicate transaction detected. IdempotencyKey: {}", request.getIdempotencyKey());
            return existing.get(); // Return original result — don't process again
        }

        // 2. Validate receiver exists
        userRepository.findById(request.getReceiverId())
                .orElseThrow(() -> new RuntimeException("Receiver not found: " + request.getReceiverId()));

        // 3. Create transaction record in PENDING state
        Transaction transaction = new Transaction();
        transaction.setIdempotencyKey(request.getIdempotencyKey());
        transaction.setSenderId(senderId);
        transaction.setReceiverId(request.getReceiverId());
        transaction.setAmount(request.getAmount());
        transaction.setDescription(request.getDescription());
        transaction.setStatus(TransactionStatus.PENDING);
        transaction.setType(TransactionType.TRANSFER);
        Transaction saved = transactionRepository.save(transaction);

        // 4. Push to Kafka — actual debit/credit happens asynchronously
        paymentProducer.sendPaymentEvent(saved.getId());
        log.info("Transaction {} queued to Kafka", saved.getId());

        return saved;
    }

    // ── Get Transaction History ────────────────────────────────

    public List<Transaction> getSentTransactions(String userId) {
        return transactionRepository.findBySenderIdOrderByCreatedAtDesc(userId);
    }

    public List<Transaction> getReceivedTransactions(String userId) {
        return transactionRepository.findByReceiverIdOrderByCreatedAtDesc(userId);
    }

    // ── Update Status (called by Kafka consumer) ──────────────

    public void updateStatus(String transactionId, TransactionStatus status) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found: " + transactionId));
        transaction.setStatus(status);
        transactionRepository.save(transaction);
        log.info("Transaction {} status updated to {}", transactionId, status);
    }
}
