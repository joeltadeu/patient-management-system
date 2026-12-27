package com.pms.models.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The new email a doctor or patient logs in with. */
public record ChangeEmailRequest(
    @NotBlank @Email @Size(max = 255) @Schema(example = "dr.john.smith@pms.ie") String email) {}
