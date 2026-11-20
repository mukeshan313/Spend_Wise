package com.spendwise.controller;

import com.spendwise.dto.ChatRequest;
import com.spendwise.dto.ChatResponse;
import com.spendwise.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    /** POST /api/chat — ask the assistant a question about your finances */
    @PostMapping
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        return ResponseEntity.ok(chatService.respond(request.getMessage()));
    }
}
