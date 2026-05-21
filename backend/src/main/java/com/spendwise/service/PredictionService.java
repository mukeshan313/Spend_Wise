package com.spendwise.service;

import com.spendwise.dto.PredictionResponse;
import com.spendwise.entity.User;
import com.spendwise.exception.ResourceNotFoundException;
import com.spendwise.repository.ExpenseRepository;
import com.spendwise.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PredictionService {

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private UserRepository userRepository;

    private static final DateTimeFormatter DATE_FMT   = DateTimeFormatter.ofPattern("MMM dd, yyyy");
    private static final DateTimeFormatter MONTH_FMT  = DateTimeFormatter.ofPattern("yyyy-MM");

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /**
     * Predict survival within the CURRENT MONTH only.
     *
     * Core logic:
     *  1. remaining = monthlyIncome - spentThisMonth  (auto-calculated)
     *  2. daysElapsed = days from month start to today
     *  3. avgDailySpend (weighted) = based on THIS month's daily spending only
     *     recent days get higher weight so the prediction adapts quickly
     *  4. projectedTotalSpend = spentThisMonth + (avgDailySpend * daysLeftInMonth)
     *  5. canSurvive = projectedTotalSpend <= monthlyIncome
     *  6. safeDaily = remaining / daysLeftInMonth  (how much you CAN spend per day)
     *  7. daysLeft is CAPPED at daysLeftInMonth — never goes beyond this month
     */
    public PredictionResponse predict(BigDecimal ignoredBalance) {
        User user = getCurrentUser();
        Long userId = user.getId();

        LocalDate today      = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd   = today.withDayOfMonth(today.lengthOfMonth());
        String    thisMonth  = today.format(MONTH_FMT);

        // --- Income & spending ---
        BigDecimal monthlyIncome  = user.getMonthlyIncome() != null ? user.getMonthlyIncome() : BigDecimal.ZERO;
        BigDecimal spentThisMonth = expenseRepository.sumByUserIdAndMonth(userId, thisMonth);
        BigDecimal remaining      = monthlyIncome.subtract(spentThisMonth).max(BigDecimal.ZERO);

        // Days context
        int daysElapsed      = (int) ChronoUnit.DAYS.between(monthStart, today) + 1; // days spent so far incl. today
        int daysLeftInMonth  = (int) ChronoUnit.DAYS.between(today, monthEnd);        // days AFTER today till month-end
        int totalDaysInMonth = today.lengthOfMonth();

        // --- Fetch THIS month's daily spending only ---
        List<Object[]> rows = expenseRepository.dailyTotals(userId, monthStart);

        Map<LocalDate, BigDecimal> dailyMap = new HashMap<>();
        for (Object[] row : rows) {
            dailyMap.put((LocalDate) row[0], (BigDecimal) row[1]);
        }

        // Build array for days elapsed so far this month
        BigDecimal[] daily = new BigDecimal[daysElapsed];
        for (int i = 0; i < daysElapsed; i++) {
            LocalDate d = monthStart.plusDays(i);
            daily[i] = dailyMap.getOrDefault(d, BigDecimal.ZERO);
        }

        long activeDays = dailyMap.size();

        // --- No spending this month yet ---
        if (activeDays == 0 || spentThisMonth.compareTo(BigDecimal.ZERO) == 0) {
            boolean incomeSet = monthlyIncome.compareTo(BigDecimal.ZERO) > 0;
            String msg = incomeSet
                ? String.format("No spending recorded yet this month. You have $%.2f for %d remaining days. Safe daily limit: $%.2f",
                    remaining, daysLeftInMonth,
                    daysLeftInMonth > 0 ? remaining.divide(BigDecimal.valueOf(daysLeftInMonth), 2, RoundingMode.HALF_UP).doubleValue() : 0)
                : "No spending recorded this month. Set your monthly income to get a full prediction.";

            BigDecimal safeDaily = (daysLeftInMonth > 0 && incomeSet)
                ? remaining.divide(BigDecimal.valueOf(daysLeftInMonth), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

            return PredictionResponse.builder()
                    .currentBalance(remaining)
                    .monthlyIncome(monthlyIncome)
                    .spentThisMonth(spentThisMonth)
                    .autoCalculated(true)
                    .avgDailySpend(BigDecimal.ZERO)
                    .simpleDailyAvg(BigDecimal.ZERO)
                    .safeDaily(safeDaily)
                    .projectedMonthTotal(BigDecimal.ZERO)
                    .daysLeft(daysLeftInMonth)
                    .daysLeftInMonth(daysLeftInMonth)
                    .runOutDate(monthEnd.format(DATE_FMT))
                    .warningBeforeMonthEnd(false)
                    .canSurviveMonth(true)
                    .trend("STABLE")
                    .trendPercent(0.0)
                    .message(msg)
                    .hasData(false)
                    .build();
        }

        // --- Weighted average daily spend (this month only) ---
        // weight(i) = i+1, so most recent day has highest weight
        BigDecimal weightedSum = BigDecimal.ZERO;
        BigDecimal totalWeight = BigDecimal.ZERO;
        for (int i = 0; i < daysElapsed; i++) {
            BigDecimal weight = BigDecimal.valueOf(i + 1);
            weightedSum = weightedSum.add(daily[i].multiply(weight));
            totalWeight = totalWeight.add(weight);
        }
        BigDecimal weightedAvg = totalWeight.compareTo(BigDecimal.ZERO) > 0
            ? weightedSum.divide(totalWeight, 4, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        // Simple avg = total spent / days elapsed
        BigDecimal simpleAvg = spentThisMonth.divide(BigDecimal.valueOf(daysElapsed), 2, RoundingMode.HALF_UP);

        // Use weighted avg; fallback to simple if weighted rounds to zero
        if (weightedAvg.compareTo(BigDecimal.ZERO) == 0) weightedAvg = simpleAvg;

        // --- Trend: first half vs second half of elapsed days ---
        String trend = "STABLE";
        double trendPercent = 0.0;
        if (daysElapsed >= 4) {
            int half = daysElapsed / 2;
            BigDecimal firstHalf = BigDecimal.ZERO, secondHalf = BigDecimal.ZERO;
            for (int i = 0; i < half; i++)           firstHalf  = firstHalf.add(daily[i]);
            for (int i = half; i < daysElapsed; i++) secondHalf = secondHalf.add(daily[i]);

            if (firstHalf.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal change = secondHalf.subtract(firstHalf);
                trendPercent = change.divide(firstHalf, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100)).doubleValue();
                if      (trendPercent >  10) trend = "INCREASING";
                else if (trendPercent < -10) trend = "DECREASING";
            } else if (secondHalf.compareTo(BigDecimal.ZERO) > 0) {
                trend = "INCREASING";
            }
        }

        // --- Projected total spend for the full month ---
        // = already spent + (weighted daily avg * days remaining after today)
        BigDecimal projectedExtra = weightedAvg.multiply(BigDecimal.valueOf(daysLeftInMonth));
        BigDecimal projectedTotal = spentThisMonth.add(projectedExtra);

        // --- Can survive the month? ---
        boolean canSurvive = monthlyIncome.compareTo(BigDecimal.ZERO) == 0
            || projectedTotal.compareTo(monthlyIncome) <= 0;

        // --- Safe daily budget = remaining / days left ---
        BigDecimal safeDaily = daysLeftInMonth > 0
            ? remaining.divide(BigDecimal.valueOf(daysLeftInMonth), 2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        // --- Days left CAPPED to this month ---
        // How many days can remaining cover at current avg — but never beyond month-end
        int rawDaysLeft;
        if (weightedAvg.compareTo(BigDecimal.ZERO) == 0) {
            rawDaysLeft = daysLeftInMonth;
        } else {
            rawDaysLeft = remaining.divide(weightedAvg, 0, RoundingMode.FLOOR).intValue();
        }
        int daysLeft = Math.min(rawDaysLeft, daysLeftInMonth); // HARD CAP at month-end

        // Run-out date (within this month)
        LocalDate runOutDate = today.plusDays(daysLeft);
        if (runOutDate.isAfter(monthEnd)) runOutDate = monthEnd;
        boolean warning = daysLeft < daysLeftInMonth;

        // --- Build message ---
        String message = buildMessage(
            daysLeft, daysLeftInMonth, runOutDate, canSurvive,
            trend, trendPercent, weightedAvg, safeDaily,
            remaining, projectedTotal, monthlyIncome, monthEnd
        );

        return PredictionResponse.builder()
                .currentBalance(remaining)
                .monthlyIncome(monthlyIncome)
                .spentThisMonth(spentThisMonth)
                .autoCalculated(true)
                .avgDailySpend(weightedAvg.setScale(2, RoundingMode.HALF_UP))
                .simpleDailyAvg(simpleAvg)
                .safeDaily(safeDaily)
                .projectedMonthTotal(projectedTotal.setScale(2, RoundingMode.HALF_UP))
                .daysLeft(daysLeft)
                .daysLeftInMonth(daysLeftInMonth)
                .runOutDate(runOutDate.format(DATE_FMT))
                .warningBeforeMonthEnd(warning)
                .canSurviveMonth(canSurvive)
                .trend(trend)
                .trendPercent(Math.round(trendPercent * 10.0) / 10.0)
                .message(message)
                .hasData(true)
                .build();
    }

    private String buildMessage(
            int daysLeft, int daysLeftInMonth, LocalDate runOutDate,
            boolean canSurvive, String trend, double trendPercent,
            BigDecimal avgDaily, BigDecimal safeDaily,
            BigDecimal remaining, BigDecimal projectedTotal,
            BigDecimal income, LocalDate monthEnd) {

        StringBuilder sb = new StringBuilder();

        if (canSurvive || income.compareTo(BigDecimal.ZERO) == 0) {
            sb.append(String.format(
                "✅ You can survive this month! Remaining $%.2f covers all %d days left.",
                remaining, daysLeftInMonth));
        } else {
            int shortfall = daysLeftInMonth - daysLeft;
            sb.append(String.format(
                "🚨 At current spending, your balance runs out %d day%s before month-end (%s).",
                shortfall, shortfall == 1 ? "" : "s", runOutDate.format(DATE_FMT)));
        }

        // Safe daily budget advice
        if (safeDaily.compareTo(BigDecimal.ZERO) > 0) {
            sb.append(String.format(" To last the full month, keep daily spending under $%.2f.", safeDaily));
        }

        // Trend note
        if ("INCREASING".equals(trend)) {
            sb.append(String.format(" ⚠️ Spending up %.1f%% — cut back to stay safe.", Math.abs(trendPercent)));
        } else if ("DECREASING".equals(trend)) {
            sb.append(String.format(" 📉 Spending down %.1f%% — great discipline!", Math.abs(trendPercent)));
        }

        return sb.toString();
    }
}
