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
public class PredictionResponse {

    /** User-supplied current balance */
    private BigDecimal currentBalance;

    /** Monthly income (from profile) */
    private BigDecimal monthlyIncome;

    /** Amount spent this month */
    private BigDecimal spentThisMonth;

    /** Whether balance was auto-calculated from income */
    private boolean autoCalculated;

    /** Safe amount to spend per day to survive the month */
    private BigDecimal safeDaily;

    /** Projected total spend by month-end at current rate */
    private BigDecimal projectedMonthTotal;

    /** Whether user can survive till month-end at current spending rate */
    private boolean canSurviveMonth;

    /** Weighted average daily spend (recent days weighted more) */
    private BigDecimal avgDailySpend;

    /** Simple average daily spend (last 30 days) */
    private BigDecimal simpleDailyAvg;

    /** Predicted days the balance will last */
    private int daysLeft;

    /** Predicted date balance runs out */
    private String runOutDate;

    /** Days remaining in current month */
    private int daysLeftInMonth;

    /** Whether balance may run out before month-end */
    private boolean warningBeforeMonthEnd;

    /** Spending trend: INCREASING / DECREASING / STABLE */
    private String trend;

    /** Trend percentage change (recent 15d vs prior 15d) */
    private double trendPercent;

    /** Human-readable summary message */
    private String message;

    /** Whether there is enough data to make a prediction */
    private boolean hasData;
}
