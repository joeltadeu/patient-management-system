package com.pms.models.dto.doctor;

import io.swagger.v3.oas.annotations.media.Schema;

/** What a patient needs to choose a doctor. It has no email or phone. */
public record DoctorName(
    @Schema(description = "Doctor id", example = "12") Long id,
    @Schema(description = "Doctor first name", example = "John") String firstName,
    @Schema(description = "Doctor last name", example = "Foreman") String lastName,
    @Schema(description = "Doctor title", example = "Dr.") String title,
    @Schema(description = "Doctor speciality", example = "Primary Care") String speciality) {}
