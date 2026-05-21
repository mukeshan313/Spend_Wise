package com.spendwise.controller;

import com.spendwise.dto.BudgetRequest;
import com.spendwise.dto.BudgetResponse;
import com.spendwise.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    @Autowired
    private BudgetService budgetService;

    /** GET /api/budgets?month=2024-01 */
    @GetMapping
    public ResponseEntity<List<BudgetResponse>> getBudgets(
            @RequestParam(required = false) String month) {
        return ResponseEntity.ok(budgetService.getBudgets(month));
    }

    /** POST /api/budgets - create or update budget */
    @PostMapping
    public ResponseEntity<BudgetResponse> saveBudget(@Valid @RequestBody BudgetRequest request) {
        return ResponseEntity.ok(budgetService.saveBudget(request));
    }
}
