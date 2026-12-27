package com.pms.auth.service;

import com.pms.auth.model.RefreshToken;
import com.pms.auth.model.User;
import com.pms.auth.repository.RefreshTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gives out refresh tokens. Each one works once, and is replaced by a new one. */
@Service
@Slf4j
public class RefreshTokenService {

  private static final int TOKEN_BYTES = 32;

  private final RefreshTokenRepository repository;
  private final int expiryDays;
  private final SecureRandom random = new SecureRandom();

  public RefreshTokenService(
      RefreshTokenRepository repository,
      @Value("${pms.jwt.refresh-token-expiry-days:7}") int expiryDays) {
    this.repository = repository;
    this.expiryDays = expiryDays;
  }

  @Transactional
  public String issue(User user) {
    var now = LocalDateTime.now();
    repository.deleteExpired(user.getId(), now);

    var bytes = new byte[TOKEN_BYTES];
    random.nextBytes(bytes);
    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    repository.save(
        RefreshToken.builder()
            .user(user)
            .tokenHash(hash(token))
            .issuedAt(now)
            .expiresAt(now.plusDays(expiryDays))
            .build());
    return token;
  }

  /**
   * Uses the token up and returns its owner. A token that comes back after it was used may have been
   * stolen, so all tokens of that user stop working. That must be saved although this fails.
   */
  @Transactional(noRollbackFor = BadCredentialsException.class)
  public User use(String token) {
    var saved =
        repository.findByTokenHash(hash(token)).orElseThrow(RefreshTokenService::notAccepted);
    var user = saved.getUser();

    if (repository.revoke(saved.getTokenHash()) == 0) {
      log.warn("Refresh token of user {} was used twice. All their tokens are revoked", user.getId());
      repository.revokeAllOf(user.getId());
      throw notAccepted();
    }
    if (saved.getExpiresAt().isBefore(LocalDateTime.now()) || !user.getEnabled()) {
      throw notAccepted();
    }
    return user;
  }

  /** An unknown token is ignored: the caller wanted it gone, and it is. */
  @Transactional
  public void revoke(String token) {
    repository.revoke(hash(token));
  }

  private static BadCredentialsException notAccepted() {
    return new BadCredentialsException("Your session has ended. Log in again.");
  }

  static String hash(String token) {
    try {
      var digest = MessageDigest.getInstance("SHA-256");
      return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("Every Java has SHA-256", e);
    }
  }
}
