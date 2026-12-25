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

/** Checks credentials and issues tokens. Every failure gives the same answer. */
@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService {

  private final UserRepository userRepository;
  private final JwtService jwtService;
  private final PasswordEncoder passwordEncoder;

  public TokenResponse login(LoginRequest request) {
    // One message for every failure, so a caller cannot tell which emails have an account
    User user =
        userRepository
            .findByEmail(request.getEmail())
            .filter(User::getEnabled)
            .filter(u -> passwordEncoder.matches(request.getPassword(), u.getPasswordHash()))
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

    return buildTokenResponse(user);
  }

  // ── Helpers ───────────────────────────────────────────────

  private TokenResponse buildTokenResponse(User user) {
    String accessToken = jwtService.generateAccessToken(user);

    return TokenResponse.builder()
        .accessToken(accessToken)
        .tokenType("Bearer")
        .expiresIn(jwtService.getAccessTokenExpiryMs() / 1000)
        .build();
  }
}
