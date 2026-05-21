package com.spendwise.service;

import com.spendwise.dto.BudgetRequest;
import com.spendwise.dto.BudgetResponse;
import com.spendwise.entity.Budget;
import com.spendwise.entity.User;
import com.spendwise.exception.ResourceNotFoundException;
import com.spendwise.repository.BudgetRepository;
import com.spendwise.repository.ExpenseRepository;
import com.spendwise.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class BudgetService {

    @Autowired
    private BudgetRepository budgetRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private UserRepository userRepository;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /** Get all budgets for the current user with spent amounts */
    public List<BudgetResponse> getBudgets(String month) {
        User user = getCurrentUser();
        List<Budget> budgets = (month != null && !month.isBlank())
                ? budgetRepository.findByUserIdAndMonth(user.getId(), month)
                : budgetRepository.findByUserId(user.getId());

        return budgets.stream().map(b -> toResponse(b, user.getId())).collect(Collectors.toList());
    }

    /** Create or update a budget (upsert by category + month) */
    @Transactional
    public BudgetResponse saveBudget(BudgetRequest request) {
        User user = getCurrentUser();

        Optional<Budget> existing = budgetRepository.findByUserIdAndCategoryAndMonth(
                user.getId(), request.getCategory().toUpperCase(), request.getMonth());

        Budget budget;
        if (existing.isPresent()) {
            budget = existing.get();
            budget.setLimitAmount(request.getLimitAmount());
        } else {
            budget = Budget.builder()
                    .category(request.getCategory().toUpperCase())
                    .limitAmount(request.getLimitAmount())
                    .month(request.getMonth())
                    .user(user)
                    .build();
        }

        return toResponse(budgetRepository.save(budget), user.getId());
    }

    /** Map entity to response DTO, including spent amount */
    private BudgetResponse toResponse(Budget budget, Long userId) {
        BigDecimal spent = expenseRepository.sumByUserIdAndMonth(userId, budget.getMonth());
        // Filter spent to this category only
        BigDecimal categorySpent = expenseRepository
                .sumByCategoryForMonth(userId, budget.getMonth())
                .stream()
                .filter(row -> row[0].equals(budget.getCategory()))
                .map(row -> (BigDecimal) row[1])
                .findFirst()
                .orElse(BigDecimal.ZERO);

        return BudgetResponse.builder()
                .id(budget.getId())
                .category(budget.getCategory())
                .limitAmount(budget.getLimitAmount())
                .spent(categorySpent)
                .month(budget.getMonth())
                .exceeded(categorySpent.compareTo(budget.getLimitAmount()) > 0)
                .build();
    }
}
