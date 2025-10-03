package com.Semicolon.data.repositories;

import com.Semicolon.data.models.TalentUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TalentUserRepository extends JpaRepository<TalentUser, UUID> {
    Optional<TalentUser> findByEmail(String email);
}
