package com.jmanagement.apigateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Predicate;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.server.mvc.filter.SimpleFilterSupplier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.function.HandlerFilterFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

/**
 * Validates {@code Authorization: Bearer <token>} at the edge, before a request reaches a service.
 *
 * <p>Answers 401 when the token is missing or invalid, and forwards the authenticated subject as
 * {@code X-Auth-User} otherwise. Routes opt in from {@code RouterConfig}.
 */
@Component
public class JwtValidationGatewayFilterFactory extends SimpleFilterSupplier {

  private static final Logger log =
      LoggerFactory.getLogger(JwtValidationGatewayFilterFactory.class);

  private static final String BEARER_PREFIX = "Bearer ";

  private final SecretKey signingKey;

  public JwtValidationGatewayFilterFactory(@Value("${pms.jwt.secret}") String secret) {
    super(JwtValidationGatewayFilterFactory.class);
    this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
  }

  /** Accepts any valid token; the services decide what each role may do. */
  public HandlerFilterFunction<ServerResponse, ServerResponse> apply() {
    return filter(claims -> true);
  }

  /** Accepts only valid tokens that carry the given role, and answers 403 to the others. */
  public HandlerFilterFunction<ServerResponse, ServerResponse> requireRole(String role) {
    return filter(claims -> claims.get("roles") instanceof List<?> roles && roles.contains(role));
  }

  private HandlerFilterFunction<ServerResponse, ServerResponse> filter(Predicate<Claims> allowed) {
    return (request, next) -> {
      String authHeader = request.headers().firstHeader(HttpHeaders.AUTHORIZATION);

      if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
        log.warn("JWT filter: missing/malformed Authorization header — {}", request.uri());
        return ServerResponse.status(HttpStatus.UNAUTHORIZED).build();
      }

      Claims claims;
      try {
        claims =
            Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(authHeader.substring(BEARER_PREFIX.length()))
                .getPayload();
      } catch (JwtException | IllegalArgumentException ex) {
        log.warn("JWT filter: invalid token for {} — {}", request.uri(), ex.getMessage());
        return ServerResponse.status(HttpStatus.UNAUTHORIZED).build();
      }

      if (!allowed.test(claims)) {
        log.warn("JWT filter: user {} may not access {}", claims.getSubject(), request.uri());
        return ServerResponse.status(HttpStatus.FORBIDDEN).build();
      }

      // Replaces any X-Auth-User the client sent, so it cannot be spoofed
      ServerRequest enriched =
          ServerRequest.from(request)
              .headers(headers -> headers.set("X-Auth-User", claims.getSubject()))
              .build();
      return next.handle(enriched);
    };
  }
}
