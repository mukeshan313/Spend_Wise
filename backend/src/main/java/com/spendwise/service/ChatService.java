package com.spendwise.service;

import com.spendwise.dto.ChatResponse;
import com.spendwise.dto.PredictionResponse;
import com.spendwise.entity.Budget;
import com.spendwise.entity.Expense;
import com.spendwise.entity.Goal;
import com.spendwise.entity.User;
import com.spendwise.exception.ResourceNotFoundException;
import com.spendwise.repository.BudgetRepository;
import com.spendwise.repository.ExpenseRepository;
import com.spendwise.repository.GoalRepository;
import com.spendwise.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rule-based chatbot: detects intent from keywords, fetches real data via the
 * existing repositories/services, and replies in plain English. No external
 * API — the user's data never leaves the app.
 */
@Service
public class ChatService {

    @Autowired private ExpenseRepository expenseRepository;
    @Autowired private BudgetRepository budgetRepository;
    @Autowired private GoalRepository goalRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PredictionService predictionService;

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private static final List<String> QUICK_REPLIES = Arrays.asList(
            "How much did I spend this month?",
            "Can I survive this month?",
            "What are my top categories?",
            "Show my goals",
            "Am I over budget?"
    );

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /** Entry point — parse the message and return a reply */
    public ChatResponse respond(String message) {
        String msg = message == null ? "" : message.trim();
        String lower = msg.toLowerCase();

        User user = getCurrentUser();
        Long userId = user.getId();
        String thisMonth = LocalDate.now().format(MONTH_FMT);
        String lastMonth = LocalDate.now().minusMonths(1).format(MONTH_FMT);
        Map<String, String> catMap = buildCategoryMap(userId);

        // 1. Greeting
        if (lower.isEmpty() || matchesAny(lower, "hi", "hello", "hey", "hii", "hai", "yo")) {
            return reply("Hi " + user.getName() + "! 👋 I'm your CashCompass assistant. Ask me about your spending, budgets, goals, or whether you'll survive the month.");
        }

        // 2. Help
        if (lower.contains("help") || lower.contains("what can you do") || lower.contains("what can i ask")) {
            return helpReply();
        }

        // 3. Prediction / survive the month
        if (lower.contains("survive") || lower.contains("run out") || lower.contains("safe to spend")
                || lower.contains("safe daily") || lower.contains("make it to")
                || lower.contains("will i") || lower.contains("last the month")) {
            return predictionReply();
        }

        // 4. Balance / remaining / how much left
        if (lower.contains("balance") || lower.contains("how much left") || lower.contains("how much is left")
                || (lower.contains("remaining") && !lower.contains("budget"))) {
            return balanceReply(user, userId, thisMonth);
        }

        // 5. Goals
        if (lower.contains("goal") || lower.contains("saving")) {
            return goalsReply(userId, lower, catMap);
        }

        // 6. Budget
        if (lower.contains("budget") || lower.contains("over budget") || lower.contains("limit")) {
            return budgetReply(userId, catMap, lower, thisMonth, lastMonth);
        }

        // 7. Top expense / biggest / highest
        if (lower.contains("top expense") || lower.contains("biggest expense") || lower.contains("largest expense")
                || lower.contains("highest expense") || lower.contains("most expensive")) {
            return topExpenseReply(userId, resolveMonth(lower, thisMonth, lastMonth));
        }

        // 8. Category breakdown / top categories / where did I spend
        if (lower.contains("top categor") || lower.contains("breakdown") || lower.contains("where did i spend")
                || lower.contains("by category") || lower.contains("spending by") || lower.contains("on what")) {
            return categoryBreakdownReply(userId);
        }

        // 9. Count of expenses
        if (lower.contains("how many expense") || lower.contains("number of expense")) {
            return countReply(userId, thisMonth);
        }

        // 10. Spend on <category> [this/last month]
        String cat = findCategory(lower, catMap);
        if (cat != null) {
            return categorySpendReply(userId, cat, lower, thisMonth, lastMonth);
        }

        // 11. Total for a month
        if (lower.contains("last month")) {
            return monthTotalReply(userId, lastMonth, "last month");
        }
        if (lower.contains("this month") || lower.contains("spent") || lower.contains("spend")
                || lower.contains("total") || lower.contains("how much")) {
            return monthTotalReply(userId, thisMonth, "this month");
        }

        // Fallback
        return reply("I'm not sure how to answer that. I can help with your spending totals, spending by category, budgets, savings goals, your remaining balance, and whether you'll survive the month. Try one of the suggestions below 👇");
    }

    // ---------- Intent replies ----------

    private ChatResponse predictionReply() {
        PredictionResponse p = predictionService.predict(null);
        return reply(p.getMessage());
    }

    private ChatResponse balanceReply(User user, Long userId, String month) {
        BigDecimal income = user.getMonthlyIncome() == null ? BigDecimal.ZERO : user.getMonthlyIncome();
        BigDecimal spent = expenseRepository.sumByUserIdAndMonth(userId, month);
        BigDecimal remaining = income.subtract(spent).max(BigDecimal.ZERO);
        return reply(String.format(
                "Your monthly income is %s and you've spent %s this month, so you have %s remaining.",
                money(income), money(spent), money(remaining)));
    }

    private ChatResponse monthTotalReply(Long userId, String month, String label) {
        BigDecimal total = expenseRepository.sumByUserIdAndMonth(userId, month);
        if (total.compareTo(BigDecimal.ZERO) == 0) {
            return reply("You haven't recorded any expenses for " + label + " yet.");
        }
        return reply("You spent " + money(total) + " in " + label + ".");
    }

    private ChatResponse categorySpendReply(Long userId, String category, String lower, String thisMonth, String lastMonth) {
        boolean last = lower.contains("last month");
        String month = last ? lastMonth : thisMonth;
        String label = last ? "last month" : "this month";
        // find the spend for this category in the month
        BigDecimal spent = BigDecimal.ZERO;
        for (Object[] row : expenseRepository.sumByCategoryForMonth(userId, month)) {
            if (((String) row[0]).equalsIgnoreCase(category)) {
                spent = (BigDecimal) row[1];
                break;
            }
        }
        if (spent.compareTo(BigDecimal.ZERO) == 0) {
            return reply("You haven't spent anything on " + category + " " + label + ".");
        }
        return reply("You spent " + money(spent) + " on " + category + " " + label + ".");
    }

    private ChatResponse categoryBreakdownReply(Long userId) {
        List<Object[]> rows = expenseRepository.categoryTotals(userId);
        if (rows.isEmpty()) {
            return reply("You haven't recorded any expenses yet, so there's no breakdown to show.");
        }
        StringBuilder sb = new StringBuilder("Here's your spending by category (all time):\n");
        rows.stream()
                .sorted((a, b) -> ((BigDecimal) b[1]).compareTo((BigDecimal) a[1]))
                .forEach(r -> sb.append("• ").append(r[0]).append(": ").append(money((BigDecimal) r[1])).append("\n"));
        return reply(sb.toString().trim());
    }

    private ChatResponse topExpenseReply(Long userId, String month) {
        List<Expense> expenses = expenseRepository.findByUserIdAndMonthOrderByAmountDesc(userId, month);
        if (expenses.isEmpty()) {
            return reply("You have no expenses recorded for that month.");
        }
        Expense top = expenses.get(0);
        String desc = top.getDescription() == null || top.getDescription().isBlank() ? "(no description)" : top.getDescription();
        return reply("Your biggest expense is " + money(top.getAmount()) + " on " + top.getCategory()
                + " (" + top.getDate() + ") — " + desc + ".");
    }

    private ChatResponse budgetReply(Long userId, Map<String, String> catMap, String lower, String thisMonth, String lastMonth) {
        String month = lower.contains("last month") ? lastMonth : thisMonth;
        List<Budget> budgets = budgetRepository.findByUserIdAndMonth(userId, month);
        if (budgets.isEmpty()) {
            return reply("You haven't set any budgets for " + month + " yet. Set one on the Budgets page.");
        }

        // If they asked about a specific category, answer just that
        String cat = findCategory(lower, catMap);
        if (cat != null) {
            for (Budget b : budgets) {
                if (b.getCategory().equalsIgnoreCase(cat)) {
                    BigDecimal spent = spendForCategory(userId, month, b.getCategory());
                    BigDecimal remaining = b.getLimitAmount().subtract(spent);
                    if (remaining.compareTo(BigDecimal.ZERO) < 0) {
                        return reply("You're OVER budget for " + b.getCategory() + ": limit " + money(b.getLimitAmount())
                                + ", spent " + money(spent) + " (over by " + money(remaining.abs()) + ").");
                    }
                    return reply("Your " + b.getCategory() + " budget is " + money(b.getLimitAmount())
                            + " and you've spent " + money(spent) + " (" + money(remaining) + " left).");
                }
            }
        }

        // Otherwise summarize all budgets, flagging any exceeded
        StringBuilder sb = new StringBuilder("Your budgets for " + month + ":\n");
        boolean anyOver = false;
        for (Budget b : budgets) {
            BigDecimal spent = spendForCategory(userId, month, b.getCategory());
            BigDecimal remaining = b.getLimitAmount().subtract(spent);
            sb.append("• ").append(b.getCategory()).append(": ").append(money(spent))
                    .append(" / ").append(money(b.getLimitAmount()));
            if (remaining.compareTo(BigDecimal.ZERO) < 0) {
                anyOver = true;
                sb.append(" — OVER by ").append(money(remaining.abs()));
            }
            sb.append("\n");
        }
        if (anyOver) sb.append("\n⚠️ You've exceeded at least one budget — consider cutting back.");
        return reply(sb.toString().trim());
    }

    private ChatResponse goalsReply(Long userId, String lower, Map<String, String> catMap) {
        List<Goal> goals = goalRepository.findByUserIdOrderByCreatedAtDesc(userId);
        if (goals.isEmpty()) {
            return reply("You don't have any savings goals yet. Create one on the Goals page!");
        }
        // If they asked about a specific goal by name
        String named = findGoalByName(lower, goals);
        if (named != null) {
            for (Goal g : goals) {
                if (g.getTitle().equalsIgnoreCase(named)) {
                    BigDecimal saved = g.getSavedAmount() == null ? BigDecimal.ZERO : g.getSavedAmount();
                    return reply("Goal \"" + g.getTitle() + "\": saved " + money(saved) + " of "
                            + money(g.getTargetAmount()) + " ("
                            + progressPct(saved, g.getTargetAmount()) + "%)."
                            + (g.isCompleted() ? " ✅ Achieved!" : ""));
                }
            }
        }
        StringBuilder sb = new StringBuilder("Your savings goals:\n");
        for (Goal g : goals) {
            BigDecimal saved = g.getSavedAmount() == null ? BigDecimal.ZERO : g.getSavedAmount();
            sb.append("• ").append(g.getTitle()).append(": ").append(money(saved)).append(" / ")
                    .append(money(g.getTargetAmount())).append(" (").append(progressPct(saved, g.getTargetAmount()))
                    .append("%)").append(g.isCompleted() ? " ✅" : "").append("\n");
        }
        return reply(sb.toString().trim());
    }

    private ChatResponse countReply(Long userId, String month) {
        List<Expense> expenses = expenseRepository.findByUserIdAndMonthOrderByAmountDesc(userId, month);
        return reply("You have " + expenses.size() + " expense(s) recorded this month.");
    }

    private ChatResponse helpReply() {
        return reply("I can answer questions like:\n" +
                "• \"How much did I spend this month / last month?\"\n" +
                "• \"How much did I spend on food?\"\n" +
                "• \"What are my top categories?\" / \"What's my biggest expense?\"\n" +
                "• \"What's my budget for travel?\" / \"Am I over budget?\"\n" +
                "• \"Can I survive this month?\"\n" +
                "• \"What's my remaining balance?\"\n" +
                "• \"Show my goals\" / \"How much have I saved for <goal>?\"");
    }

    // ---------- helpers ----------

    private ChatResponse reply(String message) {
        return ChatResponse.builder().message(message).quickReplies(QUICK_REPLIES).build();
    }

    private BigDecimal spendForCategory(Long userId, String month, String category) {
        for (Object[] row : expenseRepository.sumByCategoryForMonth(userId, month)) {
            if (((String) row[0]).equalsIgnoreCase(category)) return (BigDecimal) row[1];
        }
        return BigDecimal.ZERO;
    }

    /** Map lowercase category -> actual stored category, from expenses + current budgets */
    private Map<String, String> buildCategoryMap(Long userId) {
        Map<String, String> map = new HashMap<>();
        for (Object[] row : expenseRepository.categoryTotals(userId)) {
            map.put(((String) row[0]).toLowerCase(), (String) row[0]);
        }
        String thisMonth = LocalDate.now().format(MONTH_FMT);
        for (Budget b : budgetRepository.findByUserIdAndMonth(userId, thisMonth)) {
            map.putIfAbsent(b.getCategory().toLowerCase(), b.getCategory());
        }
        return map;
    }

    /** Return the user's category if the message mentions it, else null */
    private String findCategory(String lower, Map<String, String> catMap) {
        for (Map.Entry<String, String> e : catMap.entrySet()) {
            if (lower.contains(e.getKey())) return e.getValue();
        }
        return null;
    }

    /** Return a goal title if the message mentions it, else null */
    private String findGoalByName(String lower, List<Goal> goals) {
        for (Goal g : goals) {
            if (g.getTitle() != null && lower.contains(g.getTitle().toLowerCase())) return g.getTitle();
        }
        return null;
    }

    private String resolveMonth(String lower, String thisMonth, String lastMonth) {
        return lower.contains("last month") ? lastMonth : thisMonth;
    }

    private boolean matchesAny(String lower, String... words) {
        for (String w : words) {
            if (lower.equals(w) || lower.startsWith(w + " ") || lower.startsWith(w + "!") || lower.startsWith(w + "."))
                return true;
        }
        return false;
    }

    private String money(BigDecimal v) {
        if (v == null) v = BigDecimal.ZERO;
        return "₹" + v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private int progressPct(BigDecimal saved, BigDecimal target) {
        if (target == null || target.compareTo(BigDecimal.ZERO) <= 0) return 0;
        double pct = saved.divide(target, 4, RoundingMode.HALF_UP).doubleValue() * 100;
        return (int) Math.min(pct, 100);
    }
}
