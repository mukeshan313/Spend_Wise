package com.spendwise.service;

import com.spendwise.dto.DashboardSummary;
import com.spendwise.entity.User;
import com.spendwise.exception.ResourceNotFoundException;
import com.spendwise.repository.BudgetRepository;
import com.spendwise.repository.ExpenseRepository;
import com.spendwise.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private BudgetRepository budgetRepository;

    @Autowired
    private UserRepository userRepository;

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /** Build full dashboard summary */
    public DashboardSummary getSummary() {
        User user = getCurrentUser();
        Long userId = user.getId();

        String thisMonth = LocalDate.now().format(MONTH_FMT);
        String lastMonth = LocalDate.now().minusMonths(1).format(MONTH_FMT);

        // Monthly totals
        BigDecimal totalThisMonth = expenseRepository.sumByUserIdAndMonth(userId, thisMonth);
        BigDecimal totalLastMonth = expenseRepository.sumByUserIdAndMonth(userId, lastMonth);

        // All-time total
        BigDecimal totalAllTime = expenseRepository.findByUserIdOrderByDateDesc(userId)
                .stream()
                .map(e -> e.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Expense count this month
        int countThisMonth = expenseRepository.findByUserIdWithFilters(
                userId, null, null, null, null,
                org.springframework.data.domain.PageRequest.of(0, Integer.MAX_VALUE)
        ).getNumberOfElements();

        // Category breakdown (all time)
        Map<String, BigDecimal> categoryBreakdown = new LinkedHashMap<>();
        expenseRepository.categoryTotals(userId).forEach(row -> {
            categoryBreakdown.put((String) row[0], (BigDecimal) row[1]);
        });

        // Monthly trend — last 6 months of expenses
        LocalDate since = LocalDate.now().minusMonths(5).withDayOfMonth(1);
        Map<String, BigDecimal> spentByMonth = expenseRepository
                .monthlyTotals(userId, since)
                .stream()
                .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> (BigDecimal) row[1]
                ));

        // Budget totals per month (all months that have budgets)
        Map<String, BigDecimal> budgetByMonth = budgetRepository
                .monthlyBudgetTotals(userId)
                .stream()
                .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> (BigDecimal) row[1]
                ));

        // Build trend list — include all months from last 6 that have either expenses or budgets
        List<String> months = LocalDate.now()
                .minusMonths(5)
                .datesUntil(LocalDate.now().plusMonths(1), java.time.Period.ofMonths(1))
                .map(d -> d.format(MONTH_FMT))
                .collect(Collectors.toList());

        List<DashboardSummary.MonthlyTrend> trend = months.stream()
                .map(m -> new DashboardSummary.MonthlyTrend(
                        m,
                        spentByMonth.getOrDefault(m, BigDecimal.ZERO),
                        budgetByMonth.getOrDefault(m, BigDecimal.ZERO)
                ))
                .collect(Collectors.toList());

        return DashboardSummary.builder()
                .totalThisMonth(totalThisMonth)
                .totalLastMonth(totalLastMonth)
                .totalAllTime(totalAllTime)
                .expenseCountThisMonth(countThisMonth)
                .categoryBreakdown(categoryBreakdown)
                .monthlyTrend(trend)
                .build();
    }
}
