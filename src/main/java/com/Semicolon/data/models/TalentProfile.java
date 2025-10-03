package com.Semicolon.data.models;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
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

    private String transcript;
    private String statementOfPurpose;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant updatedAt;

    @PrePersist
    void onCreate() { this.createdAt = Instant.now(); }

    @PreUpdate
    void onUpdate() { this.updatedAt = Instant.now(); }

    @Transient
    public int getCompletenessPercent() {
        boolean t = transcript != null && !transcript.isBlank();
        boolean s = statementOfPurpose != null && !statementOfPurpose.isBlank();
        if (t && s) return 100;
        if (t || s) return 50;
        return 0;
    }

    @Transient
    public List<String> getMissingFields() {
        List<String> missing = new ArrayList<>();
        if (transcript == null || transcript.isBlank()) missing.add("transcript");
        if (statementOfPurpose == null || statementOfPurpose.isBlank())
            missing.add("statementOfPurpose");
        return missing;
    }
}
