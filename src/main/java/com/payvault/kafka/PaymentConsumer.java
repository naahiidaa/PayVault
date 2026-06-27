package com.payvault.kafka;

import com.payvault.entity.Transaction;
import com.payvault.enums.TransactionStatus;
import com.payvault.repository.TransactionRepository;
import com.payvault.service.TransactionService;
import com.payvault.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class PaymentConsumer {

    private final TransactionRepository transactionRepository;
    private final WalletService walletService;
    private final TransactionService transactionService;

    @KafkaListener(
            topics = PaymentProducer.PAYMENT_TOPIC,
            groupId = "payvault-payment-group"
    )
    public void processPayment(String transactionId) {
        log.info("Kafka received transactionId: {}", transactionId);

        // 1. Load transaction from DB
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElse(null);

        if (transaction == null) {
            log.error("Transaction not found in DB: {}", transactionId);
            return;
        }

        // 2. Skip if already processed (safety net against duplicate Kafka delivery)
        if (transaction.getStatus() != TransactionStatus.PENDING) {
            log.warn("Transaction {} already processed with status: {}", transactionId, transaction.getStatus());
            return;
        }

        try {
            // 3. Debit sender
            walletService.debit(transaction.getSenderId(), transaction.getAmount());

            // 4. Credit receiver
            walletService.credit(transaction.getReceiverId(), transaction.getAmount());

            // 5. Mark SUCCESS
            transactionService.updateStatus(transactionId, TransactionStatus.SUCCESS);
            log.info("Transaction {} completed successfully", transactionId);

        } catch (Exception e) {
            // 6. If anything fails, mark FAILED — money is NOT moved partially
            log.error("Transaction {} failed: {}", transactionId, e.getMessage());
            transactionService.updateStatus(transactionId, TransactionStatus.FAILED);
        }
    }
}

