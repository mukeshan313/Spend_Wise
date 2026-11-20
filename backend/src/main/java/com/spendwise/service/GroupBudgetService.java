package com.spendwise.service;

import com.spendwise.dto.GroupBudgetRequest;
import com.spendwise.dto.GroupBudgetResponse;
import com.spendwise.entity.GroupBudget;
import com.spendwise.exception.ResourceNotFoundException;
import com.spendwise.repository.GroupBudgetRepository;
import com.spendwise.repository.GroupExpenseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class GroupBudgetService {

    @Autowired private GroupBudgetRepository budgetRepository;
    @Autowired private GroupExpenseRepository expenseRepository;
    @Autowired private GroupService groupService;

    public List<GroupBudgetResponse> getBudgets(Long groupId, String month) {
        groupService.getAccessibleGroup(groupId);

        List<GroupBudget> budgets = budgetRepository.findByGroup_IdAndMonth(groupId, month);
        // Spent per category this month
        Map<String, BigDecimal> spentByCat = expenseRepository
                .sumByCategoryForGroupAndMonth(groupId, month)
                .stream()
                .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> (BigDecimal) row[1]));

        return budgets.stream().map(b -> toResponse(b,
                spentByCat.getOrDefault(b.getCategory(), BigDecimal.ZERO))).collect(Collectors.toList());
    }

    /** Create or update a shared budget (upsert per category+month) */
    @Transactional
    public GroupBudgetResponse saveBudget(Long groupId, GroupBudgetRequest request) {
        com.spendwise.entity.Group group = groupService.getAccessibleGroup(groupId);

        String category = request.getCategory().toUpperCase();
        GroupBudget budget = budgetRepository
                .findByGroup_IdAndCategoryAndMonth(groupId, category, request.getMonth())
                .orElse(GroupBudget.builder()
                        .group(group)
                        .category(category)
                        .month(request.getMonth())
                        .build());

        budget.setLimitAmount(request.getLimitAmount());

        BigDecimal spent = expenseRepository.sumByCategoryForGroupAndMonth(groupId, request.getMonth())
                .stream()
                .filter(row -> category.equals(row[0]))
                .map(row -> (BigDecimal) row[1])
                .findFirst().orElse(BigDecimal.ZERO);

        budget = budgetRepository.save(budget);
        return toResponse(budget, spent);
    }

    private GroupBudgetResponse toResponse(GroupBudget b, BigDecimal spent) {
        return GroupBudgetResponse.builder()
                .id(b.getId())
                .category(b.getCategory())
                .limitAmount(b.getLimitAmount())
                .spent(spent)
                .remaining(b.getLimitAmount().subtract(spent))
                .exceeded(spent.compareTo(b.getLimitAmount()) > 0)
                .month(b.getMonth())
                .build();
    }
}
