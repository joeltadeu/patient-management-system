package com.pms.auth.service;

import com.pms.auth.dto.LoginRequest;
import com.pms.auth.dto.TokenResponse;
import com.pms.auth.model.User;
import com.pms.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Checks credentials and issues tokens. Every wrong login gives the same answer. */
@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService {

  private final UserRepository userRepository;
  private final JwtService jwtService;
  private final PasswordEncoder passwordEncoder;
  private final LoginAttemptService loginAttempts;
  private final RefreshTokenService refreshTokens;

  public TokenResponse login(LoginRequest request) {
    String email = request.getEmail();
    loginAttempts.checkAllowed(email);

    // One message for every failure, so a caller cannot tell which emails have an account
    var user =
        userRepository
            .findByEmail(email)
            .filter(User::getEnabled)
            .filter(u -> passwordEncoder.matches(request.getPassword(), u.getPasswordHash()));
    if (user.isEmpty()) {
      log.warn("Login failed for email={}", email);
      loginAttempts.recordFailure(email);
      throw new BadCredentialsException("Invalid credentials");
    }

    loginAttempts.forgetFailures(email);
    return buildTokenResponse(user.get());
  }

  /** Exchanges a refresh token for a new pair. The old one stops working. */
  public TokenResponse refresh(String refreshToken) {
    return buildTokenResponse(refreshTokens.use(refreshToken));
  }

  public void logout(String refreshToken) {
    refreshTokens.revoke(refreshToken);
  }

  // ── Helpers ───────────────────────────────────────────────

  private TokenResponse buildTokenResponse(User user) {
    String accessToken = jwtService.generateAccessToken(user);

    return TokenResponse.builder()
        .accessToken(accessToken)
        .refreshToken(refreshTokens.issue(user))
        .tokenType("Bearer")
        .expiresIn(jwtService.getAccessTokenExpiryMs() / 1000)
        .build();
  }
}
