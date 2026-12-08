package com.samarpan.expensetracker.repository;

import com.samarpan.expensetracker.entity.Category;
import com.samarpan.expensetracker.entity.Expense;
import com.samarpan.expensetracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    // Filtering by user here is what stops one user from reading another user's expense.
    Optional<Expense> findByIdAndUser(Long id, User user);

    /**
     * List a user's expenses. Every filter is optional: a null parameter switches that filter off.
     * "from" is inclusive, "to" is exclusive (first day of the next month).
     */
    @Query("""
            SELECT e FROM Expense e
            WHERE e.user = :user
              AND (:from IS NULL OR e.expenseDate >= :from)
              AND (:to IS NULL OR e.expenseDate < :to)
              AND (:category IS NULL OR e.category = :category)
            ORDER BY e.expenseDate DESC, e.id DESC
            """)
    List<Expense> search(@Param("user") User user,
                         @Param("from") LocalDate from,
                         @Param("to") LocalDate to,
                         @Param("category") Category category);

    /** Total spent per category in a date range, computed by the database with GROUP BY. */
    @Query("""
            SELECT e.category AS category, SUM(e.amount) AS total
            FROM Expense e
            WHERE e.user = :user
              AND e.expenseDate >= :from
              AND e.expenseDate < :to
            GROUP BY e.category
            """)
    List<CategoryTotal> sumByCategory(@Param("user") User user,
                                      @Param("from") LocalDate from,
                                      @Param("to") LocalDate to);
}
