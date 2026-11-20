package com.spendwise.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A shared monthly spending limit for one category, owned by a group. */
@Entity
@Table(name = "group_budgets",
       uniqueConstraints = @UniqueConstraint(columnNames = {"group_id", "category", "month"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroupBudget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String category;

    @NotNull
    @Positive
    @Column(name = "limit_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal limitAmount;

    /** Format YYYY-MM */
    @NotBlank
    @Column(nullable = false, length = 7)
    private String month;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Group group;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
