package com.pms.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pms.auth.model.RefreshToken;
import com.pms.auth.model.User;
import com.pms.auth.repository.RefreshTokenRepository;
import com.pms.auth.repository.UserRepository;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Without a transaction around each test, to see what is really saved when a call fails. */
@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import(RefreshTokenService.class)
class RefreshTokenServiceTest {

  @Autowired private RefreshTokenService service;
  @Autowired private RefreshTokenRepository tokens;
  @Autowired private UserRepository users;
  private User user;

  @BeforeEach
  void setUp() {
    user = users.save(User.builder().email("ann@pms.ie").passwordHash("hash").build());
  }

  @AfterEach
  void tearDown() {
    tokens.deleteAll();
    users.deleteAll();
  }

  @Test
  void onlyTheHashIsStored() {
    var token = service.issue(user);

    var saved = tokens.findAll().getFirst();
    assertThat(saved.getTokenHash()).hasSize(64).isNotEqualTo(token);
    assertThat(saved.getExpiresAt()).isAfter(LocalDateTime.now().plusDays(6));
  }

  @Test
  void aTokenWorksOnce() {
    var token = service.issue(user);

    assertThat(service.use(token).getId()).isEqualTo(user.getId());
    assertRejected(token);
  }

  @Test
  void usingATokenTwiceEndsEverySessionOfItsOwner() {
    var stolen = service.issue(user);
    service.use(stolen);
    var next = service.issue(user);

    assertRejected(stolen);
    assertRejected(next);
  }

  @Test
  void unknownExpiredAndRevokedTokensAreRejected() {
    assertRejected("unknown");

    tokens.save(
        RefreshToken.builder()
            .user(user)
            .tokenHash(RefreshTokenService.hash("expired"))
            .issuedAt(LocalDateTime.now().minusDays(8))
            .expiresAt(LocalDateTime.now().minusDays(1))
            .build());
    assertRejected("expired");

    var token = service.issue(user);
    service.revoke(token);
    service.revoke("unknown"); // nothing to do
    assertRejected(token);
  }

  @Test
  void aDisabledUserCannotContinue() {
    var token = service.issue(user);
    user.setEnabled(false);
    users.save(user);

    assertRejected(token);
  }

  @Test
  void expiredTokensAreDeletedWithTheNextLogin() {
    tokens.save(
        RefreshToken.builder()
            .user(user)
            .tokenHash("old")
            .issuedAt(LocalDateTime.now().minusDays(8))
            .expiresAt(LocalDateTime.now().minusDays(1))
            .build());

    service.issue(user);

    assertThat(tokens.findByTokenHash("old")).isEmpty();
  }

  private void assertRejected(String token) {
    assertThatThrownBy(() -> service.use(token)).isInstanceOf(BadCredentialsException.class);
  }
}
