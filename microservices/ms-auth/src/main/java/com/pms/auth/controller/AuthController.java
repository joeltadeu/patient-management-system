package com.pms.auth.controller;

import com.pms.auth.dto.LoginRequest;
import com.pms.auth.dto.RefreshTokenRequest;
import com.pms.auth.dto.TokenResponse;
import com.pms.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Public endpoints that start, continue and end a session. */
@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication", description = "Login, token refresh and logout")
public class AuthController {

  private final AuthService authService;

  @Operation(summary = "Login — returns access token + refresh token")
  @ApiResponses(
      value = {
        @ApiResponse(responseCode = "200", description = "Logged in"),
        @ApiResponse(responseCode = "400", description = "Email or password is missing"),
        @ApiResponse(responseCode = "401", description = "Wrong email or password"),
        @ApiResponse(responseCode = "429", description = "Too many failed logins for this email")
      })
  @PostMapping("/login")
  public ResponseEntity<TokenResponse> login(@RequestBody @Valid LoginRequest request) {
    log.info("Login attempt for email={}", request.getEmail());
    return ResponseEntity.ok(authService.login(request));
  }

  @Operation(
      summary = "Refresh — exchanges a refresh token for a new pair of tokens",
      description =
          "A refresh token works once. When it is used again, all tokens of its owner are revoked.")
  @ApiResponses(
      value = {
        @ApiResponse(responseCode = "200", description = "A new pair of tokens"),
        @ApiResponse(responseCode = "400", description = "The token is missing"),
        @ApiResponse(responseCode = "401", description = "The token is unknown, used or expired")
      })
  @PostMapping("/refresh")
  public ResponseEntity<TokenResponse> refresh(@RequestBody @Valid RefreshTokenRequest request) {
    return ResponseEntity.ok(authService.refresh(request.refreshToken()));
  }

  @Operation(
      summary = "Logout — revokes the refresh token",
      description = "The access token cannot be revoked. It ends by itself after 15 minutes.")
  @ApiResponses(
      value = {
        @ApiResponse(responseCode = "204", description = "The token no longer works"),
        @ApiResponse(responseCode = "400", description = "The token is missing")
      })
  @PostMapping("/logout")
  public ResponseEntity<Void> logout(@RequestBody @Valid RefreshTokenRequest request) {
    authService.logout(request.refreshToken());
    return ResponseEntity.noContent().build();
  }
}
