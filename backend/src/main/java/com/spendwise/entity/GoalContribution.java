package com.spendwise.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Records every deposit (ADD) or withdrawal (WITHDRAW) toward a goal.
 * kept so the user can see contribution history. The goal's savedAmount
 * is always re-derived from the sum of these rows to stay consistent.
 */
@Entity
@Table(name = "goal_contributions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GoalContribution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    /** "ADD" or "WITHDRAW" */
    @Column(nullable = false, length = 10)
    private String type;

    @Column(length = 500)
    private String note;

    @Column(name = "created_at")
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "goal_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Goal goal;
}
