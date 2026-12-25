package com.jmanagement.apigateway.filter;

import static org.assertj.core.api.Assertions.assertThat;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.function.HandlerFilterFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

class JwtValidationGatewayFilterFactoryTest {

  private static final String SECRET = "a-test-secret-that-is-at-least-32-bytes";

  private final JwtValidationGatewayFilterFactory factory =
      new JwtValidationGatewayFilterFactory(SECRET);
  private final AtomicReference<ServerRequest> forwarded = new AtomicReference<>();

  @Test
  void forwardsTheSubjectAndReplacesASpoofedOne() throws Exception {
    assertThat(call(factory.apply())).isEqualTo(HttpStatus.OK);
    assertThat(forwarded.get().headers().header("X-Auth-User")).containsExactly("42");
  }

  @Test
  void requiredRoleLetsMatchingUsersThrough() throws Exception {
    assertThat(call(factory.requireRole("ROLE_DOCTOR"))).isEqualTo(HttpStatus.OK);
  }

  @Test
  void requiredRoleStopsOthers() throws Exception {
    assertThat(call(factory.requireRole("ROLE_HEALTHCARE_ADMIN"))).isEqualTo(HttpStatus.FORBIDDEN);
    assertThat(forwarded.get()).isNull();
  }

  private Object call(HandlerFilterFunction<ServerResponse, ServerResponse> filter)
      throws Exception {
    var request = new MockHttpServletRequest("GET", "/v1/doctors");
    request.addHeader("X-Auth-User", "1");
    request.addHeader(
        "Authorization",
        "Bearer "
            + Jwts.builder()
                .subject("42")
                .claim("roles", List.of("ROLE_DOCTOR"))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact());
    return filter
        .filter(
            ServerRequest.create(request, List.of()),
            next -> {
              forwarded.set(next);
              return ServerResponse.ok().build();
            })
        .statusCode();
  }
}
