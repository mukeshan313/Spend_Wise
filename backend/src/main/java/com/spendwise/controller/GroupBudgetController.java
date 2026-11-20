package com.spendwise.controller;

import com.spendwise.dto.GroupBudgetRequest;
import com.spendwise.dto.GroupBudgetResponse;
import com.spendwise.service.GroupBudgetService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{id}/budgets")
public class GroupBudgetController {

    @Autowired
    private GroupBudgetService groupBudgetService;

    /** GET /api/groups/{id}/budgets?month=YYYY-MM */
    @GetMapping
    public ResponseEntity<List<GroupBudgetResponse>> list(@PathVariable Long id,
                                                          @RequestParam String month) {
        return ResponseEntity.ok(groupBudgetService.getBudgets(id, month));
    }

    /** POST /api/groups/{id}/budgets — create or update */
    @PostMapping
    public ResponseEntity<GroupBudgetResponse> save(@PathVariable Long id,
                                                    @Valid @RequestBody GroupBudgetRequest request) {
        return ResponseEntity.ok(groupBudgetService.saveBudget(id, request));
    }
}
