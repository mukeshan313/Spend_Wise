package com.spendwise.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class GroupBudgetRequest {
    @NotBlank(message = "Category is required")
    private String category;

    @NotNull(message = "Limit is required")
    @Positive(message = "Limit must be positive")
    private BigDecimal limitAmount;

    @NotBlank(message = "Month is required")
    private String month;
}
