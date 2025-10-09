package com.Semicolon.controllers;

import com.Semicolon.dto.request.TalentProfileRequest;
import com.Semicolon.dto.response.TalentProfileResponse;
import com.Semicolon.services.profile.ITalentProfileService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/v1/profile")
public class ProfileController {

    private final ITalentProfileService profileService;

    public ProfileController(ITalentProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/me")
    public ResponseEntity<TalentProfileResponse> viewProfile(@AuthenticationPrincipal UUID userId) {
        if (userId == null) return ResponseEntity.status(401).build();
        TalentProfileResponse resp = profileService.viewProfile(userId);
        return ResponseEntity.ok(resp);
    }

    @PatchMapping("/update-profile")
    public ResponseEntity<TalentProfileResponse> updateProfile(@AuthenticationPrincipal UUID userId, TalentProfileRequest request) {
        if (userId == null) return ResponseEntity.status(401).build();
        TalentProfileResponse resp = profileService.updateProfile(userId, request);
        return ResponseEntity.ok(resp);
    }
}
