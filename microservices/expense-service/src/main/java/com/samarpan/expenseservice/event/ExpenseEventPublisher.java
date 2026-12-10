package com.samarpan.expenseservice.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends expense events to Kafka.
 *
 * AFTER_COMMIT: this runs only after the database transaction has committed.
 * So budget-service never hears about an expense that was rolled back.
 *
 * If Kafka is down, the expense is already saved; we only log the error.
 * Known limitation: that event is lost (the "outbox pattern" would fix this).
 */
@Component
public class ExpenseEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ExpenseEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public ExpenseEventPublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
                                 @Value("${app.kafka.topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(ExpenseEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            // Key = expenseId: all events of one expense go to the same partition, so they stay in order.
            kafkaTemplate.send(topic, String.valueOf(event.expenseId()), json)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Could not send {} event for expense {}: {}",
                                    event.type(), event.expenseId(), ex.getMessage());
                        }
                    });
        } catch (JsonProcessingException | RuntimeException ex) {
            // e.g. Kafka unreachable for longer than max.block.ms. Never fail the HTTP request for this.
            log.error("Could not send {} event for expense {}: {}", event.type(), event.expenseId(), ex.getMessage());
        }
    }
}
