package com.spendwise.service;

import com.spendwise.dto.ContributionRequest;
import com.spendwise.dto.ContributionResponse;
import com.spendwise.dto.GoalRequest;
import com.spendwise.dto.GoalResponse;
import com.spendwise.entity.Goal;
import com.spendwise.entity.GoalContribution;
import com.spendwise.entity.User;
import com.spendwise.exception.BadRequestException;
import com.spendwise.exception.ResourceNotFoundException;
import com.spendwise.repository.GoalContributionRepository;
import com.spendwise.repository.GoalRepository;
import com.spendwise.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class GoalService {

    @Autowired
    private GoalRepository goalRepository;

    @Autowired
    private GoalContributionRepository contributionRepository;

    @Autowired
    private UserRepository userRepository;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /** List all goals for the current user, newest first */
    public List<GoalResponse> getGoals() {
        User user = getCurrentUser();
        return goalRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Get a single goal */
    public GoalResponse getGoal(Long id) {
        User user = getCurrentUser();
        Goal goal = goalRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found with id: " + id));
        return toResponse(goal);
    }

    /** Create a new goal */
    @Transactional
    public GoalResponse createGoal(GoalRequest request) {
        User user = getCurrentUser();

        Goal goal = Goal.builder()
                .title(request.getTitle())
                .targetAmount(request.getTargetAmount())
                .savedAmount(BigDecimal.ZERO)
                .targetDate(request.getTargetDate())
                .notes(request.getNotes())
                .completed(false)
                .user(user)
                .build();

        return toResponse(goalRepository.save(goal));
    }

    /** Update goal details (title, target, date, notes) */
    @Transactional
    public GoalResponse updateGoal(Long id, GoalRequest request) {
        User user = getCurrentUser();
        Goal goal = goalRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found with id: " + id));

        goal.setTitle(request.getTitle());
        goal.setTargetAmount(request.getTargetAmount());
        goal.setTargetDate(request.getTargetDate());
        goal.setNotes(request.getNotes());

        // Recompute completed flag based on current saved amount
        recompute(goal);

        return toResponse(goalRepository.save(goal));
    }

    /** Delete a goal (cascades to its contributions) */
    @Transactional
    public void deleteGoal(Long id) {
        User user = getCurrentUser();
        Goal goal = goalRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found with id: " + id));
        goalRepository.delete(goal);
    }

    /** Add money to or withdraw money from a goal, logging a contribution */
    @Transactional
    public GoalResponse contribute(Long goalId, ContributionRequest request) {
        User user = getCurrentUser();
        Goal goal = goalRepository.findByIdAndUserId(goalId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found with id: " + goalId));

        String type = request.getType() == null ? "" : request.getType().toUpperCase();
        if (!type.equals("ADD") && !type.equals("WITHDRAW")) {
            throw new BadRequestException("Type must be ADD or WITHDRAW");
        }

        // Don't allow withdrawing more than has been saved
        if (type.equals("WITHDRAW")) {
            BigDecimal net = contributionRepository.netSavedForGoal(goalId);
            if (net == null) net = BigDecimal.ZERO;
            if (request.getAmount().compareTo(net) > 0) {
                throw new BadRequestException("Cannot withdraw more than saved ($" + net + ")");
            }
        }

        GoalContribution contribution = GoalContribution.builder()
                .goal(goal)
                .amount(request.getAmount())
                .type(type)
                .note(request.getNote())
                .build();
        contributionRepository.save(contribution);

        // Re-derive saved amount from contribution history
        recompute(goal);
        goalRepository.save(goal);

        return toResponse(goal);
    }

    /** Contribution history for a goal */
    public List<ContributionResponse> getContributions(Long goalId) {
        User user = getCurrentUser();
        // Ensure goal belongs to user
        goalRepository.findByIdAndUserId(goalId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found with id: " + goalId));

        return contributionRepository.findByGoalIdOrderByCreatedAtDesc(goalId)
                .stream().map(this::toContributionResponse).collect(Collectors.toList());
    }

    // ---------- helpers ----------

    /** Recompute savedAmount + completed from the contribution history */
    private void recompute(Goal goal) {
        BigDecimal net = contributionRepository.netSavedForGoal(goal.getId());
        if (net == null) net = BigDecimal.ZERO;
        if (net.compareTo(BigDecimal.ZERO) < 0) net = BigDecimal.ZERO;
        goal.setSavedAmount(net);
        goal.setCompleted(net.compareTo(goal.getTargetAmount()) >= 0);
    }

    private GoalResponse toResponse(Goal goal) {
        BigDecimal target = goal.getTargetAmount() == null ? BigDecimal.ZERO : goal.getTargetAmount();
        BigDecimal saved = goal.getSavedAmount() == null ? BigDecimal.ZERO : goal.getSavedAmount();

        double progress = target.compareTo(BigDecimal.ZERO) > 0
                ? Math.min(saved.divide(target, 4, java.math.RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100)).doubleValue(), 100.0)
                : 0.0;

        Long daysRemaining = null;
        if (goal.getTargetDate() != null) {
            daysRemaining = ChronoUnit.DAYS.between(LocalDate.now(), goal.getTargetDate());
        }

        return GoalResponse.builder()
                .id(goal.getId())
                .title(goal.getTitle())
                .targetAmount(target)
                .savedAmount(saved)
                .remaining(target.subtract(saved).max(BigDecimal.ZERO))
                .targetDate(goal.getTargetDate())
                .notes(goal.getNotes())
                .completed(goal.isCompleted())
                .progressPct(progress)
                .daysRemaining(daysRemaining)
                .createdAt(goal.getCreatedAt())
                .build();
    }

    private ContributionResponse toContributionResponse(GoalContribution c) {
        return ContributionResponse.builder()
                .id(c.getId())
                .amount(c.getAmount())
                .type(c.getType())
                .note(c.getNote())
                .createdAt(c.getCreatedAt())
                .build();
    }
}
