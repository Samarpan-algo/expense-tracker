package com.samarpan.budgetservice.repository;

import com.samarpan.budgetservice.entity.ExpenseRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ExpenseRecordRepository extends JpaRepository<ExpenseRecord, Long> {

    /** Spent per category in a date range ("from" inclusive, "to" exclusive), summed by the database. */
    @Query("""
            SELECT r.category AS category, SUM(r.amount) AS total
            FROM ExpenseRecord r
            WHERE r.userId = :userId
              AND r.expenseDate >= :from
              AND r.expenseDate < :to
            GROUP BY r.category
            """)
    List<CategoryTotal> sumByCategory(@Param("userId") Long userId,
                                      @Param("from") LocalDate from,
                                      @Param("to") LocalDate to);
}
