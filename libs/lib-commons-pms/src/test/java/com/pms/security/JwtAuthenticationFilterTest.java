package com.pms.security;

import static org.assertj.core.api.Assertions.assertThat;

import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTest {

  private static final String SECRET = "a-test-secret-that-is-at-least-32-bytes";

  private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(SECRET);

  @AfterEach
  void clearContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void authenticatesValidTokenWithRolesAndDomainId() throws Exception {
    var auth =
        filter("Bearer " + sign(token().claim("roles", List.of("ROLE_PATIENT")).claim("domainId", 7), SECRET));

    assertThat(auth.getPrincipal()).isEqualTo("42");
    assertThat(auth.getCredentials()).isEqualTo(7L);
    assertThat(auth.getAuthorities())
        .extracting(GrantedAuthority::getAuthority)
        .containsExactly("ROLE_PATIENT");
  }

  @Test
  void tokenWithoutRolesGetsNoAuthorities() throws Exception {
    assertThat(filter("Bearer " + sign(token(), SECRET)).getAuthorities()).isEmpty();
  }

  @Test
  void ignoresRequestsWithoutBearerToken() throws Exception {
    assertThat(filter(null)).isNull();
    assertThat(filter("Basic abc")).isNull();
  }

  @Test
  void rejectsTokenSignedWithAnotherKey() throws Exception {
    assertThat(filter("Bearer " + sign(token(), "another-secret-that-is-at-least-32-bytes"))).isNull();
  }

  @Test
  void rejectsExpiredAndMalformedTokens() throws Exception {
    var expired = token().expiration(Date.from(Instant.now().minusSeconds(60)));

    assertThat(filter("Bearer " + sign(expired, SECRET))).isNull();
    assertThat(filter("Bearer not-a-token")).isNull();
  }

  private Authentication filter(String header) throws Exception {
    var request = new MockHttpServletRequest();
    if (header != null) {
      request.addHeader("Authorization", header);
    }
    var chain = new MockFilterChain();
    filter.doFilter(request, new MockHttpServletResponse(), chain);
    assertThat(chain.getRequest()).as("request always continues down the chain").isNotNull();
    return SecurityContextHolder.getContext().getAuthentication();
  }

  private static JwtBuilder token() {
    return Jwts.builder().subject("42");
  }

  private static String sign(JwtBuilder builder, String secret) {
    return builder.signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
  }
}
