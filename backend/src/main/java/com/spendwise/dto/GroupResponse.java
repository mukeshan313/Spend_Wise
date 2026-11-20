package com.spendwise.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupResponse {
    private Long id;
    private String name;
    private String createdBy;
    private LocalDateTime createdAt;
    private int memberCount;
    /** Role of the requesting user in this group (OWNER/MEMBER) */
    private String myRole;
    private List<MemberResponse> members;
}
