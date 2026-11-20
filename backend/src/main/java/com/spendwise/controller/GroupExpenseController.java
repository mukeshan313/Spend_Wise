package com.spendwise.controller;

import com.spendwise.dto.GroupExpenseRequest;
import com.spendwise.dto.GroupExpenseResponse;
import com.spendwise.service.GroupExpenseService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{id}/expenses")
public class GroupExpenseController {

    @Autowired
    private GroupExpenseService groupExpenseService;

    @GetMapping
    public ResponseEntity<List<GroupExpenseResponse>> list(@PathVariable Long id) {
        return ResponseEntity.ok(groupExpenseService.getExpenses(id));
    }

    @PostMapping
    public ResponseEntity<GroupExpenseResponse> add(@PathVariable Long id,
                                                    @Valid @RequestBody GroupExpenseRequest request) {
        return ResponseEntity.ok(groupExpenseService.addExpense(id, request));
    }

    @DeleteMapping("/{expenseId}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @PathVariable Long expenseId) {
        groupExpenseService.deleteExpense(id, expenseId);
        return ResponseEntity.noContent().build();
    }
}
