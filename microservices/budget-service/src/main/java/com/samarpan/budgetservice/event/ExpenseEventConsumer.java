package com.samarpan.budgetservice.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.samarpan.budgetservice.entity.ExpenseRecord;
import com.samarpan.budgetservice.repository.ExpenseRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads expense events from Kafka and keeps the local ExpenseRecord copies up to date.
 *
 * Kafka may deliver the same message more than once (e.g. after a restart).
 * This consumer is "idempotent": handling an event twice gives the same result as once.
 *   CREATED / UPDATED -> upsert (insert or overwrite the row with this expenseId)
 *   DELETED           -> delete the row if it is there
 */
@Component
public class ExpenseEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ExpenseEventConsumer.class);

    private final ExpenseRecordRepository repository;
    private final ObjectMapper objectMapper;

    public ExpenseEventConsumer(ExpenseRecordRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${app.kafka.topic}", groupId = "budget-service")
    @Transactional
    public void onMessage(String json) throws JsonProcessingException {
        ExpenseEvent event = objectMapper.readValue(json, ExpenseEvent.class);
        log.info("Received {} event for expense {}", event.type(), event.expenseId());

        if ("DELETED".equals(event.type())) {
            repository.findById(event.expenseId()).ifPresent(repository::delete);
            return;
        }

        // CREATED or UPDATED: load the existing copy, or start a new one with the same id.
        ExpenseRecord record = repository.findById(event.expenseId()).orElseGet(ExpenseRecord::new);
        record.setExpenseId(event.expenseId());
        record.setUserId(event.userId());
        record.setCategory(event.category());
        record.setAmount(event.amount());
        record.setExpenseDate(event.expenseDate());
        repository.save(record);
    }
}
