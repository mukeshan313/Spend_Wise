package com.spendwise.service;

import com.spendwise.dto.ExpenseRequest;
import com.spendwise.dto.ExpenseResponse;
import com.spendwise.dto.PagedResponse;
import com.spendwise.entity.Expense;
import com.spendwise.entity.User;
import com.spendwise.exception.ResourceNotFoundException;
import com.spendwise.repository.ExpenseRepository;
import com.spendwise.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ExpenseService {

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private UserRepository userRepository;

    /** Get current authenticated user */
    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /** Get paginated expenses with optional filters */
    public PagedResponse<ExpenseResponse> getExpenses(int page, int size,
                                                       String category, String search,
                                                       LocalDate startDate, LocalDate endDate) {
        User user = getCurrentUser();
        Pageable pageable = PageRequest.of(page, size);

        Page<Expense> expensePage = expenseRepository.findByUserIdWithFilters(
                user.getId(), category, search, startDate, endDate, pageable);

        List<ExpenseResponse> content = expensePage.getContent()
                .stream().map(this::toResponse).collect(Collectors.toList());

        return PagedResponse.<ExpenseResponse>builder()
                .content(content)
                .page(expensePage.getNumber())
                .size(expensePage.getSize())
                .totalElements(expensePage.getTotalElements())
                .totalPages(expensePage.getTotalPages())
                .last(expensePage.isLast())
                .build();
    }

    /** Create a new expense */
    @Transactional
    public ExpenseResponse createExpense(ExpenseRequest request) {
        User user = getCurrentUser();

        Expense expense = Expense.builder()
                .amount(request.getAmount())
                .category(request.getCategory().toUpperCase())
                .date(request.getDate())
                .description(request.getDescription())
                .user(user)
                .build();

        return toResponse(expenseRepository.save(expense));
    }

    /** Update an existing expense */
    @Transactional
    public ExpenseResponse updateExpense(Long id, ExpenseRequest request) {
        User user = getCurrentUser();

        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with id: " + id));

        // Ensure the expense belongs to the current user
        if (!expense.getUser().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Expense not found with id: " + id);
        }

        expense.setAmount(request.getAmount());
        expense.setCategory(request.getCategory().toUpperCase());
        expense.setDate(request.getDate());
        expense.setDescription(request.getDescription());

        return toResponse(expenseRepository.save(expense));
    }

    /** Delete an expense */
    @Transactional
    public void deleteExpense(Long id) {
        User user = getCurrentUser();

        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with id: " + id));

        if (!expense.getUser().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Expense not found with id: " + id);
        }

        expenseRepository.delete(expense);
    }

    /** Get all expenses for CSV export */
    public List<ExpenseResponse> getAllExpensesForExport() {
        User user = getCurrentUser();
        return expenseRepository.findByUserIdOrderByDateDesc(user.getId())
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Map entity to response DTO */
    private ExpenseResponse toResponse(Expense expense) {
        return ExpenseResponse.builder()
                .id(expense.getId())
                .amount(expense.getAmount())
                .category(expense.getCategory())
                .date(expense.getDate())
                .description(expense.getDescription())
                .createdAt(expense.getCreatedAt())
                .build();
    }
}
