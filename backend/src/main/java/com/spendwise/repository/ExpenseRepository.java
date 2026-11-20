package com.spendwise.repository;

import com.spendwise.entity.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    // Paginated list for a user with optional search/filter
    @Query("SELECT e FROM Expense e WHERE e.user.id = :userId " +
           "AND (:category IS NULL OR e.category = :category) " +
           "AND (:search IS NULL OR LOWER(e.description) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:startDate IS NULL OR e.date >= :startDate) " +
           "AND (:endDate IS NULL OR e.date <= :endDate) " +
           "ORDER BY e.date DESC")
    Page<Expense> findByUserIdWithFilters(
            @Param("userId") Long userId,
            @Param("category") String category,
            @Param("search") String search,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable);

    // All expenses for a user (for CSV export)
    List<Expense> findByUserIdOrderByDateDesc(Long userId);

    // Total spending for a user in a given month
    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e " +
           "WHERE e.user.id = :userId AND FUNCTION('DATE_FORMAT', e.date, '%Y-%m') = :month")
    BigDecimal sumByUserIdAndMonth(@Param("userId") Long userId, @Param("month") String month);

    // Category-wise totals for a user in a given month
    @Query("SELECT e.category, COALESCE(SUM(e.amount), 0) FROM Expense e " +
           "WHERE e.user.id = :userId AND FUNCTION('DATE_FORMAT', e.date, '%Y-%m') = :month " +
           "GROUP BY e.category")
    List<Object[]> sumByCategoryForMonth(@Param("userId") Long userId, @Param("month") String month);

    // Monthly totals for the last N months (for trend chart)
    @Query("SELECT FUNCTION('DATE_FORMAT', e.date, '%Y-%m') as month, COALESCE(SUM(e.amount), 0) " +
           "FROM Expense e WHERE e.user.id = :userId AND e.date >= :since " +
           "GROUP BY FUNCTION('DATE_FORMAT', e.date, '%Y-%m') " +
           "ORDER BY month ASC")
    List<Object[]> monthlyTotals(@Param("userId") Long userId, @Param("since") LocalDate since);

    // Category totals for all time (for pie chart)
    @Query("SELECT e.category, COALESCE(SUM(e.amount), 0) FROM Expense e " +
           "WHERE e.user.id = :userId GROUP BY e.category")
    List<Object[]> categoryTotals(@Param("userId") Long userId);

    // Daily totals within a date range (for prediction engine)
    @Query("SELECT e.date, COALESCE(SUM(e.amount), 0) FROM Expense e " +
           "WHERE e.user.id = :userId AND e.date >= :since " +
           "GROUP BY e.date ORDER BY e.date ASC")
    List<Object[]> dailyTotals(@Param("userId") Long userId, @Param("since") LocalDate since);

    // All expenses in a given month, ordered by amount desc (for monthly report)
    @Query("SELECT e FROM Expense e WHERE e.user.id = :userId " +
           "AND FUNCTION('DATE_FORMAT', e.date, '%Y-%m') = :month " +
           "ORDER BY e.amount DESC")
    List<Expense> findByUserIdAndMonthOrderByAmountDesc(@Param("userId") Long userId,
                                                        @Param("month") String month);
}
