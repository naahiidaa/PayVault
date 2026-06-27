package com.payvault.repository;

import com.payvault.entity.Transaction;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends MongoRepository<Transaction, String> {

    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);

    List<Transaction> findBySenderIdOrderByCreatedAtDesc(String senderId);

    List<Transaction> findByReceiverIdOrderByCreatedAtDesc(String receiverId);
}
