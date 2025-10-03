package com.Semicolon.services.auth;

import com.Semicolon.data.models.TalentUser;
import com.Semicolon.data.models.UserStatus;
import com.Semicolon.data.models.VerificationToken;
import com.Semicolon.data.repositories.TalentUserRepository;
import com.Semicolon.data.repositories.VerificationTokenRepository;
import com.Semicolon.dto.request.VerifyEmailRequest;
import com.Semicolon.dto.response.VerifyEmailResponse;
import com.Semicolon.exceptions.api.TokenExpiredException;
import com.Semicolon.exceptions.api.TokenInvalidException;
import com.Semicolon.exceptions.api.TokenUsedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class VerificationService {
    private final VerificationTokenRepository tokenRepo;
    private final TalentUserRepository userRepo;

    public VerificationService(VerificationTokenRepository tokenRepo,
                               TalentUserRepository userRepo) {
        this.tokenRepo = tokenRepo;
        this.userRepo = userRepo;
    }

    @Transactional
    public VerifyEmailResponse verifyTokenForEmail(String token, String email) {
        VerificationToken verifiedToken = tokenRepo.findByToken(token)
                .orElseThrow(TokenInvalidException::new);

        if (Instant.now().isAfter(verifiedToken.getExpiresAt())) {
            throw new TokenExpiredException();
        }

        if (verifiedToken.isUsed()) {
            throw new TokenUsedException();
        }

        TalentUser user = verifiedToken.getUser();
        if (user == null || !user.getEmail().equalsIgnoreCase(email)) {
            throw new TokenInvalidException();
        }

        verifiedToken.setUsed(true);
        user.setStatus(UserStatus.VERIFIED);

        userRepo.save(user);
        tokenRepo.save(verifiedToken);

        return new VerifyEmailResponse("You can now log in");
    }

}
