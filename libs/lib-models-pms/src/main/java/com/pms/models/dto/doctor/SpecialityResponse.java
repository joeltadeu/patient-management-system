package com.pms.models.dto.doctor;

import io.swagger.v3.oas.annotations.media.Schema;

/** A medical speciality a doctor can have. */
public record SpecialityResponse(
    @Schema(description = "Speciality id", example = "1") Long id,
    @Schema(description = "Speciality name", example = "Primary Care") String name) {}
