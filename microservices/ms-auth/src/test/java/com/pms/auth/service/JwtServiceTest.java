package com.pms.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pms.auth.model.Role;
import com.pms.auth.model.User;
import io.jsonwebtoken.security.WeakKeyException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

  private static final String SECRET = "a-test-secret-that-is-at-least-32-bytes";

  private final JwtService service = new JwtService(SECRET, 15);

  @Test
  void tokenCarriesUserRolesAndDomainId() {
    var claims = service.validateAndParse(service.generateAccessToken(patient()));

    assertThat(claims.getSubject()).isEqualTo("5");
    assertThat(claims.get("roles", List.class)).containsExactly("ROLE_PATIENT");
    assertThat(claims.get("domainId", Long.class)).isEqualTo(9L);
    assertThat(claims.getExpiration().getTime() - claims.getIssuedAt().getTime())
        .isBetween(899_000L, 901_000L);
  }

  @Test
  void onlyAcceptsItsOwnUnexpiredTokens() {
    var token = service.generateAccessToken(patient());

    assertThat(service.isValid(token)).isTrue();
    assertThat(service.isValid("garbage")).isFalse();
    assertThat(new JwtService("another-secret-that-is-at-least-32-bytes", 15).isValid(token))
        .isFalse();
    assertThat(service.isValid(new JwtService(SECRET, -1).generateAccessToken(patient())))
        .isFalse();
  }

  @Test
  void refusesAShortSecret() {
    assertThatThrownBy(() -> new JwtService("too-short", 15)).isInstanceOf(WeakKeyException.class);
  }

  private static User patient() {
    var role = new Role();
    role.setName("ROLE_PATIENT");
    return User.builder().id(5L).domainId(9L).roles(Set.of(role)).build();
  }
}
