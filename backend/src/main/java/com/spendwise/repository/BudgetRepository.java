package com.spendwise.repository;

import com.spendwise.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface BudgetRepository extends JpaRepository<Budget, Long> {

    List<Budget> findByUserIdAndMonth(Long userId, String month);

    List<Budget> findByUserId(Long userId);

    Optional<Budget> findByUserIdAndCategoryAndMonth(Long userId, String category, String month);

    /** Sum of all category limits per month for a user (for trend chart) */
    @Query("SELECT b.month, COALESCE(SUM(b.limitAmount), 0) FROM Budget b " +
           "WHERE b.user.id = :userId GROUP BY b.month ORDER BY b.month ASC")
    List<Object[]> monthlyBudgetTotals(@Param("userId") Long userId);
}
