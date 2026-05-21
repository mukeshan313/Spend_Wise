package com.spendwise.service;

import com.spendwise.dto.ProfileRequest;
import com.spendwise.dto.ProfileResponse;
import com.spendwise.entity.User;
import com.spendwise.exception.ResourceNotFoundException;
import com.spendwise.repository.ExpenseRepository;
import com.spendwise.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
public class ProfileService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /** Get current user profile with auto-calculated remaining balance */
    public ProfileResponse getProfile() {
        User user = getCurrentUser();
        return buildResponse(user);
    }

    /** Save/update monthly income */
    @Transactional
    public ProfileResponse updateIncome(ProfileRequest request) {
        User user = getCurrentUser();
        user.setMonthlyIncome(request.getMonthlyIncome());
        userRepository.save(user);
        return buildResponse(user);
    }

    private ProfileResponse buildResponse(User user) {
        String thisMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        BigDecimal spent = expenseRepository.sumByUserIdAndMonth(user.getId(), thisMonth);
        BigDecimal income = user.getMonthlyIncome() != null ? user.getMonthlyIncome() : BigDecimal.ZERO;
        BigDecimal remaining = income.subtract(spent).max(BigDecimal.ZERO);

        return ProfileResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .monthlyIncome(income)
                .spentThisMonth(spent)
                .remainingBalance(remaining)
                .build();
    }
}
