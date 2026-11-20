package com.spendwise.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {
    /** The bot's reply in plain English */
    private String message;
    /** Suggested follow-up questions the user can tap */
    private List<String> quickReplies;
}
