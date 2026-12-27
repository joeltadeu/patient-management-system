package com.pms.models.dto.patient;

import io.swagger.v3.oas.annotations.media.Schema;

/** What a doctor sees of a patient in an appointment. It has no address, email or date of birth. */
public record PatientName(
    @Schema(description = "Patient id", example = "12") Long id,
    @Schema(description = "Patient first name", example = "John") String firstName,
    @Schema(description = "Patient last name", example = "Foreman") String lastName) {}
