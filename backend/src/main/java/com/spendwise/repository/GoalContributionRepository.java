package com.spendwise.repository;

import com.spendwise.entity.GoalContribution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface GoalContributionRepository extends JpaRepository<GoalContribution, Long> {

    List<GoalContribution> findByGoalIdOrderByCreatedAtDesc(Long goalId);

    /** Net saved = sum(ADD amounts) − sum(WITHDRAW amounts) for a goal */
    @Query("SELECT COALESCE(SUM(" +
           "CASE WHEN c.type = 'ADD' THEN c.amount ELSE -c.amount END), 0) " +
           "FROM GoalContribution c WHERE c.goal.id = :goalId")
    BigDecimal netSavedForGoal(@Param("goalId") Long goalId);
}
