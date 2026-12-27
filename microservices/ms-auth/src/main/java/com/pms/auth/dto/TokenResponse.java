package com.pms.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

/** The tokens given after a successful login or refresh. */
@Data
@Builder
public class TokenResponse {

  @Schema(description = "Short-lived JWT access token (15 min by default)")
  private String accessToken;

  @Schema(description = "Gets a new pair of tokens, once (7 days by default)")
  private String refreshToken;

  @Schema(example = "Bearer")
  private String tokenType;

  @Schema(description = "Access token lifetime in seconds", example = "900")
  private long expiresIn;
}
