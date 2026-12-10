package com.samarpan.budgetservice.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.samarpan.budgetservice.entity.Category;
import com.samarpan.budgetservice.repository.CategoryTotal;
import com.samarpan.budgetservice.repository.ExpenseRecordRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real JPA repository on an in-memory H2 database (no MySQL, no Kafka).
 * We call the consumer method directly, as Kafka would.
 */
@DataJpaTest
class ExpenseEventConsumerTest {

    private static final String CREATED_450 = """
            {"type":"CREATED","expenseId":5,"userId":1,"category":"FOOD","amount":450.00,"expenseDate":"2026-12-08"}
            """;

    @Autowired ExpenseRecordRepository repository;

    private ExpenseEventConsumer consumer() {
        // findAndRegisterModules() adds Java 8 date support (LocalDate).
        return new ExpenseEventConsumer(repository, new ObjectMapper().findAndRegisterModules());
    }

    @Test
    void sameEventTwiceDoesNotDoubleTheTotal() throws Exception {
        ExpenseEventConsumer consumer = consumer();

        consumer.onMessage(CREATED_450);
        consumer.onMessage(CREATED_450); // duplicate delivery

        List<CategoryTotal> totals = repository.sumByCategory(1L,
                LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));
        assertThat(totals).hasSize(1);
        assertThat(totals.get(0).getCategory()).isEqualTo(Category.FOOD);
        assertThat(totals.get(0).getTotal()).isEqualByComparingTo("450.00");
    }
}
