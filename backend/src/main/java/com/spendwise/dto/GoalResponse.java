package com.spendwise.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoalResponse {
    private Long id;
    private String title;
    private BigDecimal targetAmount;
    private BigDecimal savedAmount;
    private BigDecimal remaining;
    private LocalDate targetDate;
    private String notes;
    private boolean completed;

    /** Progress toward target as a percentage (0–100), capped at 100 */
    private double progressPct;

    /** Days remaining until targetDate (null if no target date set) */
    private Long daysRemaining;

    private LocalDateTime createdAt;
}
