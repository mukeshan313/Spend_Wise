package com.spendwise.repository;

import com.spendwise.entity.GroupBudget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GroupBudgetRepository extends JpaRepository<GroupBudget, Long> {

    List<GroupBudget> findByGroup_IdAndMonth(Long groupId, String month);

    Optional<GroupBudget> findByGroup_IdAndCategoryAndMonth(Long groupId, String category, String month);
}
