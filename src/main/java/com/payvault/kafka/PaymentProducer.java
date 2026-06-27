package com.payvault.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;

    public static final String PAYMENT_TOPIC = "payvault.payments";

    public void sendPaymentEvent(String transactionId) {
        kafkaTemplate.send(PAYMENT_TOPIC, transactionId)
                .addCallback(
                        result -> {
                            log.info("Transaction {} sent to Kafka topic '{}', partition {}, offset {}",
                                    transactionId,
                                    result.getRecordMetadata().topic(),
                                    result.getRecordMetadata().partition(),
                                    result.getRecordMetadata().offset());
                        },
                        ex -> {
                            log.error("Failed to send transaction {} to Kafka: {}", transactionId, ex.getMessage());
                        }
                );
    }
}

