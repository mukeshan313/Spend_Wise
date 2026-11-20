package com.spendwise.controller;

import com.spendwise.dto.ContributionRequest;
import com.spendwise.dto.ContributionResponse;
import com.spendwise.dto.GoalRequest;
import com.spendwise.dto.GoalResponse;
import com.spendwise.service.GoalService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    @Autowired
    private GoalService goalService;

    /** GET /api/goals — list all goals for the current user */
    @GetMapping
    public ResponseEntity<List<GoalResponse>> getGoals() {
        return ResponseEntity.ok(goalService.getGoals());
    }

    /** GET /api/goals/{id} — single goal */
    @GetMapping("/{id}")
    public ResponseEntity<GoalResponse> getGoal(@PathVariable Long id) {
        return ResponseEntity.ok(goalService.getGoal(id));
    }

    /** POST /api/goals — create a new goal */
    @PostMapping
    public ResponseEntity<GoalResponse> createGoal(@Valid @RequestBody GoalRequest request) {
        return ResponseEntity.ok(goalService.createGoal(request));
    }

    /** PUT /api/goals/{id} — update goal details */
    @PutMapping("/{id}")
    public ResponseEntity<GoalResponse> updateGoal(@PathVariable Long id,
                                                  @Valid @RequestBody GoalRequest request) {
        return ResponseEntity.ok(goalService.updateGoal(id, request));
    }

    /** DELETE /api/goals/{id} */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGoal(@PathVariable Long id) {
        goalService.deleteGoal(id);
        return ResponseEntity.noContent().build();
    }

    /** POST /api/goals/{id}/contributions — add or withdraw money */
    @PostMapping("/{id}/contributions")
    public ResponseEntity<GoalResponse> contribute(@PathVariable Long id,
                                                   @Valid @RequestBody ContributionRequest request) {
        return ResponseEntity.ok(goalService.contribute(id, request));
    }

    /** GET /api/goals/{id}/contributions — contribution history */
    @GetMapping("/{id}/contributions")
    public ResponseEntity<List<ContributionResponse>> getContributions(@PathVariable Long id) {
        return ResponseEntity.ok(goalService.getContributions(id));
    }
}
