package com.spendwise.service;

import com.spendwise.dto.GroupExpenseRequest;
import com.spendwise.dto.GroupExpenseResponse;
import com.spendwise.entity.Group;
import com.spendwise.entity.GroupExpense;
import com.spendwise.entity.User;
import com.spendwise.exception.BadRequestException;
import com.spendwise.exception.ResourceNotFoundException;
import com.spendwise.repository.GroupExpenseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class GroupExpenseService {

    @Autowired private GroupExpenseRepository expenseRepository;
    @Autowired private GroupService groupService;

    public List<GroupExpenseResponse> getExpenses(Long groupId) {
        groupService.getAccessibleGroup(groupId); // membership check
        return expenseRepository.findByGroup_IdOrderByDateDesc(groupId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public GroupExpenseResponse addExpense(Long groupId, GroupExpenseRequest request) {
        Group group = groupService.getAccessibleGroup(groupId);
        User user = groupService.getCurrentUserEntity();

        GroupExpense expense = GroupExpense.builder()
                .amount(request.getAmount())
                .category(request.getCategory().toUpperCase())
                .date(request.getDate())
                .description(request.getDescription())
                .paidBy(user)
                .group(group)
                .build();
        return toResponse(expenseRepository.save(expense));
    }

    @Transactional
    public void deleteExpense(Long groupId, Long expenseId) {
        Group group = groupService.getAccessibleGroup(groupId);
        User user = groupService.getCurrentUserEntity();

        GroupExpense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found with id: " + expenseId));
        if (!expense.getGroup().getId().equals(groupId)) {
            throw new ResourceNotFoundException("Expense not found with id: " + expenseId);
        }
        // Allow deletion by the person who paid it, or by the group owner
        boolean isPayer = expense.getPaidBy().getId().equals(user.getId());
        boolean isOwner = groupService.getGroup(groupId).getMyRole() != null
                && "OWNER".equals(groupService.getGroup(groupId).getMyRole());
        if (!isPayer && !isOwner) {
            throw new BadRequestException("You can only delete expenses you paid, or be the group owner");
        }
        expenseRepository.delete(expense);
    }

    private GroupExpenseResponse toResponse(GroupExpense e) {
        return GroupExpenseResponse.builder()
                .id(e.getId())
                .amount(e.getAmount())
                .category(e.getCategory())
                .date(e.getDate())
                .description(e.getDescription())
                .paidById(e.getPaidBy().getId())
                .paidByName(e.getPaidBy().getName())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
