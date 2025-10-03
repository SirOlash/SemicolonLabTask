package com.Semicolon.services.auth;

import com.Semicolon.data.models.TalentUser;
import com.Semicolon.data.models.UserStatus;
import com.Semicolon.data.models.VerificationToken;
import com.Semicolon.data.repositories.TalentUserRepository;
import com.Semicolon.data.repositories.VerificationTokenRepository;
import com.Semicolon.dto.request.TalentRegistrationRequest;
import com.Semicolon.dto.response.TalentRegistrationResponse;
import com.Semicolon.exceptions.api.EmailInUseException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
public class RegistrationService {

    private final TalentUserRepository userRepo;
    private final VerificationTokenRepository tokenRepo;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public RegistrationService(TalentUserRepository userRepo,
                               VerificationTokenRepository tokenRepo) {
        this.userRepo = userRepo;
        this.tokenRepo = tokenRepo;
    }

    @Transactional
    public TalentRegistrationResponse register(TalentRegistrationRequest request) {
        Optional<TalentUser> existingUser = userRepo.findByEmail(request.getEmail());

        if (existingUser.isPresent()) {
            TalentUser existing = existingUser.get();

            if (existing.getStatus() == UserStatus.VERIFIED) {
                throw new EmailInUseException();

            } else {
                String token = UUID.randomUUID().toString();
                Instant expires = Instant.now().plus(24, ChronoUnit.HOURS);
                VerificationToken vt = new VerificationToken(token, existing, expires);
                tokenRepo.save(vt);
                return new TalentRegistrationResponse("VERIFICATION_RESENT", token);

            }
        }

        String hashed = passwordEncoder.encode(request.getPassword());
        TalentUser user = new TalentUser(request.getEmail(), hashed);
        userRepo.save(user);

        String token = UUID.randomUUID().toString();
        Instant expires = Instant.now().plus(24, ChronoUnit.HOURS);
        VerificationToken vt = new VerificationToken(token, user, expires);
        tokenRepo.save(vt);

        return new TalentRegistrationResponse("Registration successful. Please verify your email.", token);
    }


}
