package com.Semicolon.services.profile;

import com.Semicolon.data.models.TalentProfile;
import com.Semicolon.data.models.TalentUser;
import com.Semicolon.data.repositories.TalentProfileRepository;
import com.Semicolon.data.repositories.TalentUserRepository;
import com.Semicolon.dto.request.TalentProfileRequest;
import com.Semicolon.dto.response.TalentProfileResponse;
import com.Semicolon.exceptions.api.UserNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class TalentProfileServiceImpl implements ITalentProfileService {
    private final TalentProfileRepository profileRepo;
    private final TalentUserRepository userRepo;

    public TalentProfileServiceImpl(TalentProfileRepository profileRepo,
                                TalentUserRepository userRepo) {
        this.profileRepo = profileRepo;
        this.userRepo = userRepo;
    }

    @Override
    public TalentProfileResponse viewProfile(UUID userId) {
        Optional<TalentProfile> opt = profileRepo.findByUserId(userId);

        if (opt.isPresent()) {
            return toResponse(opt.get());
        }

        TalentProfileResponse resp = new TalentProfileResponse();
        resp.setUserId(userId);
        resp.setId(null);
        resp.setStatementOfPurpose(null);
        resp.setTranscript(null);
        resp.setCompleteness(0);
        resp.setMissing(List.of("statementOfPurpose", "transcript"));
        resp.setCreatedAt(null);
        resp.setUpdatedAt(null);
        return resp;
    }


    @Override
    @Transactional
    public TalentProfileResponse updateProfile(UUID userId, TalentProfileRequest req) {
        TalentUser user = userRepo.findById(userId)
                .orElseThrow(UserNotFoundException::new);

        TalentProfile profile = profileRepo.findByUser(user).orElseGet(() -> {
            TalentProfile newProfile = new TalentProfile();
            newProfile.setUser(user);

            return newProfile;
        });

        if (req.getStatementOfPurpose() != null) {
            profile.setStatementOfPurpose(req.getStatementOfPurpose().isBlank() ? null : req.getStatementOfPurpose());
        }
        if (req.getTranscript() != null) {
            profile.setTranscript(req.getTranscript().isBlank() ? null : req.getTranscript());
        }

        TalentProfile saved = profileRepo.save(profile);

        return toResponse(saved);
    }

    private TalentProfileResponse toResponse(TalentProfile p) {
        TalentProfileResponse r = new TalentProfileResponse();
        r.setId(p.getId());
        r.setUserId(p.getUser() != null ? p.getUser().getId() : null);
        r.setStatementOfPurpose(p.getStatementOfPurpose());
        r.setTranscript(p.getTranscript());
        r.setCompleteness(p.getCompleteness());
        r.setMissing(p.getMissing());
        r.setCreatedAt(p.getCreatedAt());
        r.setUpdatedAt(p.getUpdatedAt());
        return r;
    }

}
