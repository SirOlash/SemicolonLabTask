package com.Semicolon.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TalentProfileResponse {
    private UUID id;
    private UUID userId;
    private String statementOfPurpose;
    private String transcript;
    private int completeness;
    private List<String> missing;
    private Instant createdAt;
    private Instant updatedAt;
}
