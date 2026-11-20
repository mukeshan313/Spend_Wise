package com.spendwise.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.spendwise.entity.Budget;
import com.spendwise.entity.Expense;
import com.spendwise.entity.Goal;
import com.spendwise.entity.User;
import com.spendwise.exception.BadRequestException;
import com.spendwise.repository.BudgetRepository;
import com.spendwise.repository.ExpenseRepository;
import com.spendwise.repository.GoalRepository;
import com.spendwise.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    @Autowired private ExpenseRepository expenseRepository;
    @Autowired private BudgetRepository budgetRepository;
    @Autowired private GoalRepository goalRepository;
    @Autowired private UserRepository userRepository;

    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMMM yyyy");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    /** Generate the monthly spending report as a PDF byte array */
    public byte[] generateMonthlyReport(String monthInput) {
        // Resolve + validate month
        String month = (monthInput == null || monthInput.isBlank())
                ? LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
                : monthInput.trim();

        YearMonth ym;
        try {
            ym = YearMonth.parse(month);
        } catch (Exception e) {
            throw new BadRequestException("Invalid month format. Expected YYYY-MM, got: " + monthInput);
        }
        String monthLabel = ym.format(MONTH_LABEL);
        String prevMonth = ym.minusMonths(1).format(DateTimeFormatter.ofPattern("yyyy-MM"));

        User user = getCurrentUser();
        Long userId = user.getId();

        // ---- Gather data ----
        BigDecimal totalSpent = expenseRepository.sumByUserIdAndMonth(userId, month);
        BigDecimal lastMonthSpent = expenseRepository.sumByUserIdAndMonth(userId, prevMonth);

        List<Budget> budgets = budgetRepository.findByUserIdAndMonth(userId, month);
        BigDecimal totalBudget = budgets.stream()
                .map(Budget::getLimitAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Category spent this month
        Map<String, BigDecimal> spentByCat = new HashMap<>();
        for (Object[] row : expenseRepository.sumByCategoryForMonth(userId, month)) {
            spentByCat.put((String) row[0], (BigDecimal) row[1]);
        }

        // Budget per category (uppercased to match expense categories)
        Map<String, BigDecimal> budgetByCat = new HashMap<>();
        for (Budget b : budgets) {
            budgetByCat.put(b.getCategory().toUpperCase(), b.getLimitAmount());
        }

        // Top 5 expenses this month
        List<Expense> topExpenses = expenseRepository.findByUserIdAndMonthOrderByAmountDesc(userId, month);
        if (topExpenses.size() > 5) topExpenses = topExpenses.subList(0, 5);

        // Savings goals
        List<Goal> goals = goalRepository.findByUserIdOrderByCreatedAtDesc(userId);

        // ---- Build PDF ----
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            Document doc = new Document(PageSize.A4, 36, 36, 48, 48);
            PdfWriter.getInstance(doc, out);
            doc.open();

            // Title block
            Paragraph brand = new Paragraph("CashCompass",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, new Color(37, 99, 235)));
            doc.add(brand);
            doc.add(new Paragraph("Monthly Spending Report",
                    FontFactory.getFont(FontFactory.HELVETICA, 14, new Color(100, 116, 139))));
            doc.add(Chunk.NEWLINE);

            // Meta line
            Font meta = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(107, 114, 128));
            doc.add(new Paragraph("User: " + user.getName() + " (" + user.getEmail() + ")", meta));
            doc.add(new Paragraph("Report period: " + monthLabel, meta));
            BigDecimal income = user.getMonthlyIncome() == null ? BigDecimal.ZERO : user.getMonthlyIncome();
            doc.add(new Paragraph("Monthly income: Rs. " + income.toPlainString(), meta));
            doc.add(Chunk.NEWLINE);

            // --- Summary cards table ---
            doc.add(sectionHeading("Summary"));
            PdfPTable summary = new PdfPTable(new float[]{3f, 3f, 3f, 3f});
            summary.setWidthPercentage(100);
            addSummaryCell(summary, "Total Spent", "Rs. " + totalSpent.toPlainString(), new Color(37, 99, 235));
            addSummaryCell(summary, "Total Budget", "Rs. " + totalBudget.toPlainString(), new Color(100, 116, 139));
            BigDecimal diff = totalBudget.subtract(totalSpent);
            String diffLabel = diff.compareTo(BigDecimal.ZERO) >= 0
                    ? "Rs. " + diff.toPlainString() + " left"
                    : "Rs. " + diff.abs().toPlainString() + " over";
            addSummaryCell(summary, "vs Budget", diffLabel,
                    diff.compareTo(BigDecimal.ZERO) >= 0 ? new Color(22, 163, 74) : new Color(220, 38, 38));

            BigDecimal momChange = lastMonthSpent.compareTo(BigDecimal.ZERO) == 0
                    ? null : totalSpent.subtract(lastMonthSpent);
            String momLabel = (momChange == null)
                    ? "N/A"
                    : (momChange.compareTo(BigDecimal.ZERO) >= 0 ? "+" : "") + "Rs. " + momChange.toPlainString();
            addSummaryCell(summary, "vs Last Month", momLabel,
                    momChange == null ? new Color(100, 116, 139)
                    : momChange.compareTo(BigDecimal.ZERO) <= 0 ? new Color(22, 163, 74) : new Color(220, 38, 38));
            doc.add(summary);
            doc.add(Chunk.NEWLINE);

            // --- Category breakdown ---
            doc.add(sectionHeading("Spending by Category"));
            if (spentByCat.isEmpty()) {
                doc.add(new Paragraph("No expenses recorded for this month.",
                        FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 11, new Color(150, 150, 150))));
            } else {
                PdfPTable cat = new PdfPTable(new float[]{3f, 2f, 2f, 2.5f});
                cat.setWidthPercentage(100);
                addHeaderRow(cat, "Category", "Spent", "Budget", "Status");
                for (Map.Entry<String, BigDecimal> e : spentByCat.entrySet()) {
                    BigDecimal bgt = budgetByCat.getOrDefault(e.getKey(), BigDecimal.ZERO);
                    boolean hasBudget = bgt.compareTo(BigDecimal.ZERO) > 0;
                    boolean exceeded = hasBudget && e.getValue().compareTo(bgt) > 0;
                    cat.addCell(cell(e.getKey(), bodyFont()));
                    cat.addCell(cell("Rs. " + e.getValue().toPlainString(), bodyFont()));
                    cat.addCell(cell(hasBudget ? "Rs. " + bgt.toPlainString() : "—", bodyFont()));
                    cat.addCell(cell(hasBudget
                            ? (exceeded ? "Over by Rs. " + e.getValue().subtract(bgt).toPlainString() : "Within limit")
                            : "No budget", bodyFont(exceeded ? new Color(220, 38, 38) : new Color(22, 163, 74))));
                }
                doc.add(cat);
            }
            doc.add(Chunk.NEWLINE);

            // --- Top expenses ---
            doc.add(sectionHeading("Top Expenses"));
            if (topExpenses.isEmpty()) {
                doc.add(new Paragraph("No expenses recorded for this month.",
                        FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 11, new Color(150, 150, 150))));
            } else {
                PdfPTable top = new PdfPTable(new float[]{2f, 2.5f, 2f, 4.5f});
                top.setWidthPercentage(100);
                addHeaderRow(top, "Date", "Category", "Amount", "Description");
                for (Expense ex : topExpenses) {
                    top.addCell(cell(ex.getDate().format(DATE_FMT), bodyFont()));
                    top.addCell(cell(ex.getCategory(), bodyFont()));
                    top.addCell(cell("Rs. " + ex.getAmount().toPlainString(), bodyFont()));
                    top.addCell(cell(ex.getDescription() == null ? "" : ex.getDescription(), bodyFont()));
                }
                doc.add(top);
            }
            doc.add(Chunk.NEWLINE);

            // --- Savings goals ---
            doc.add(sectionHeading("Savings Goals"));
            if (goals.isEmpty()) {
                doc.add(new Paragraph("No savings goals set.",
                        FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 11, new Color(150, 150, 150))));
            } else {
                PdfPTable gt = new PdfPTable(new float[]{3f, 2f, 2f, 1.5f, 2f});
                gt.setWidthPercentage(100);
                addHeaderRow(gt, "Goal", "Saved", "Target", "Progress", "Status");
                for (Goal g : goals) {
                    BigDecimal saved = g.getSavedAmount() == null ? BigDecimal.ZERO : g.getSavedAmount();
                    BigDecimal target = g.getTargetAmount() == null ? BigDecimal.ZERO : g.getTargetAmount();
                    double pct = target.compareTo(BigDecimal.ZERO) > 0
                            ? Math.min(saved.divide(target, 4, java.math.RoundingMode.HALF_UP)
                                    .doubleValue() * 100, 100.0) : 0.0;
                    gt.addCell(cell(g.getTitle(), bodyFont()));
                    gt.addCell(cell("Rs. " + saved.toPlainString(), bodyFont()));
                    gt.addCell(cell("Rs. " + target.toPlainString(), bodyFont()));
                    gt.addCell(cell(String.format("%.0f%%", pct), bodyFont()));
                    gt.addCell(cell(g.isCompleted() ? "Achieved" : "In progress",
                            bodyFont(g.isCompleted() ? new Color(22, 163, 74) : new Color(37, 99, 235))));
                }
                doc.add(gt);
            }

            // Footer
            doc.add(Chunk.NEWLINE);
            Paragraph footer = new Paragraph(
                    "Generated by CashCompass on " + LocalDate.now().format(DATE_FMT),
                    FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, new Color(150, 150, 150)));
            footer.setAlignment(Element.ALIGN_CENTER);
            doc.add(footer);

            doc.close();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF report: " + e.getMessage(), e);
        }

        return out.toByteArray();
    }

    // ---------- PDF helpers ----------

    private Paragraph sectionHeading(String text) {
        return new Paragraph(text,
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(31, 41, 55)));
    }

    private Font bodyFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(55, 65, 81));
    }

    private Font bodyFont(Color color) {
        return FontFactory.getFont(FontFactory.HELVETICA, 10, color);
    }

    private PdfPCell cell(String text, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(text == null ? "" : text, font));
        c.setPadding(6);
        c.setBorderColor(new Color(229, 231, 235));
        return c;
    }

    private void addHeaderRow(PdfPTable t, String... headers) {
        Font hf = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
        for (String h : headers) {
            PdfPCell c = new PdfPCell(new Phrase(h, hf));
            c.setBackgroundColor(new Color(37, 99, 235));
            c.setPadding(6);
            c.setBorderColor(new Color(37, 99, 235));
            t.addCell(c);
        }
    }

    private void addSummaryCell(PdfPTable t, String label, String value, Color color) {
        PdfPCell cell = new PdfPCell();
        cell.setPadding(10);
        cell.setBorderColor(new Color(229, 231, 235));
        cell.setBackgroundColor(new Color(248, 250, 252));
        Paragraph l = new Paragraph(label,
                FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(100, 116, 139)));
        Paragraph v = new Paragraph(value,
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, color));
        cell.addElement(l);
        cell.addElement(v);
        t.addCell(cell);
    }
}
