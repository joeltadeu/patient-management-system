package com.pms.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The refresh token of the last login or refresh. */
public record RefreshTokenRequest(
    @NotBlank @Size(max = 100) @Schema(example = "q2h0Vt7m...") String refreshToken) {}
