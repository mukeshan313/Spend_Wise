package com.spendwise.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberResponse {
    private Long id;
    private Long userId;
    private String name;
    private String email;
    /** OWNER or MEMBER */
    private String role;
    /** PENDING / ACCEPTED / DECLINED */
    private String status;
    private Long groupId;
    private String groupName;
    private LocalDateTime invitedAt;
    private LocalDateTime joinedAt;
}
