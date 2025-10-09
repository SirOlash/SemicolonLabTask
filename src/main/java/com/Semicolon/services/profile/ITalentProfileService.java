package com.Semicolon.services.profile;

import com.Semicolon.dto.request.TalentProfileRequest;
import com.Semicolon.dto.response.TalentProfileResponse;

import java.util.UUID;

public interface ITalentProfileService {
    TalentProfileResponse viewProfile(UUID userId);
    TalentProfileResponse updateProfile(UUID userId, TalentProfileRequest talentProfileRequest);
}
