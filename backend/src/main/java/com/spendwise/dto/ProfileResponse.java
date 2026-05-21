package com.spendwise.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfileResponse {
    private Long id;
    private String name;
    private String email;
    private BigDecimal monthlyIncome;
    private BigDecimal spentThisMonth;
    private BigDecimal remainingBalance;  // income - spentThisMonth
}
