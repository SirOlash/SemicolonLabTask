package com.Semicolon.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TalentProfileRequest {
    @Size(max = 2000, message = "statementOfPurpose too long")
    private String statementOfPurpose;

    @Size(max = 1024, message = "transcript reference too long")
    private String transcript;
}
