package com.Semicolon.data.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "talent_profiles",
        uniqueConstraints = @UniqueConstraint(columnNames = "user_id"))
public class TalentProfile {
    @Id
    @GeneratedValue
    private UUID id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private TalentUser user;

    @Column(name = "statement_of_purpose", length = 2000)
    private String statementOfPurpose;

    @Column(length = 1024)
    private String transcript;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    @Transient
    public int getCompleteness() {
        int filled = 0;
        if (statementOfPurpose != null && !statementOfPurpose.isBlank()) filled++;
        if (transcript != null && !transcript.isBlank()) filled++;
        return (filled == 2) ? 100 : (filled == 1 ? 50 : 0);
    }

    @Transient
    public List<String> getMissing() {
        List<String> missing = new ArrayList<>();
        if (statementOfPurpose == null || statementOfPurpose.isBlank()) missing.add("statementOfPurpose");
        if (transcript == null || transcript.isBlank()) missing.add("transcript");
        return missing;
    }
}
