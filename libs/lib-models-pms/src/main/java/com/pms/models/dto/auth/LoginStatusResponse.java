package com.pms.models.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;

/** How far the last change of a login is. */
public record LoginStatusResponse(
    @Schema(
            description = "PENDING while the authentication service has not answered",
            example = "FAILED")
        LoginState status,
    @Schema(
            description = "Why it failed. Only with FAILED",
            example = "Another login already uses the email 'john.smith@pms.ie'")
        String error) {}
