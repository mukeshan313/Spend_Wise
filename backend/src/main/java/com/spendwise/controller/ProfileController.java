package com.spendwise.controller;

import com.spendwise.dto.ProfileRequest;
import com.spendwise.dto.ProfileResponse;
import com.spendwise.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    @Autowired
    private ProfileService profileService;

    /** GET /api/profile — returns income, spent, remaining */
    @GetMapping
    public ResponseEntity<ProfileResponse> getProfile() {
        return ResponseEntity.ok(profileService.getProfile());
    }

    /** PUT /api/profile/income — set monthly income */
    @PutMapping("/income")
    public ResponseEntity<ProfileResponse> updateIncome(@Valid @RequestBody ProfileRequest request) {
        return ResponseEntity.ok(profileService.updateIncome(request));
    }
}
