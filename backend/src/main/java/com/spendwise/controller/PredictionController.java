package com.spendwise.controller;

import com.spendwise.dto.PredictionResponse;
import com.spendwise.exception.BadRequestException;
import com.spendwise.service.PredictionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/prediction")
public class PredictionController {

    @Autowired
    private PredictionService predictionService;

    /**
     * GET /api/prediction?balance=5000
     * Returns how many days the given balance will last
     * based on weighted average daily spending.
     */
    @GetMapping
    public ResponseEntity<PredictionResponse> predict(
            @RequestParam(required = false, defaultValue = "0") BigDecimal balance) {

        if (balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Balance cannot be negative");
        }
        return ResponseEntity.ok(predictionService.predict(balance));
    }
}
