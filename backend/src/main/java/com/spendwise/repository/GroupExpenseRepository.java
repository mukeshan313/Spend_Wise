package com.spendwise.repository;

import com.spendwise.entity.GroupExpense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface GroupExpenseRepository extends JpaRepository<GroupExpense, Long> {

    List<GroupExpense> findByGroup_IdOrderByDateDesc(Long groupId);

    /** Total spending by a group in a given month */
    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM GroupExpense e " +
           "WHERE e.group.id = :groupId AND FUNCTION('DATE_FORMAT', e.date, '%Y-%m') = :month")
    BigDecimal sumByGroupAndMonth(@Param("groupId") Long groupId, @Param("month") String month);

    /** Category-wise totals for a group in a given month */
    @Query("SELECT e.category, COALESCE(SUM(e.amount), 0) FROM GroupExpense e " +
           "WHERE e.group.id = :groupId AND FUNCTION('DATE_FORMAT', e.date, '%Y-%m') = :month " +
           "GROUP BY e.category")
    List<Object[]> sumByCategoryForGroupAndMonth(@Param("groupId") Long groupId, @Param("month") String month);
}
