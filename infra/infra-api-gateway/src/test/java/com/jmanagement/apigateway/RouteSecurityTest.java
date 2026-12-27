package com.jmanagement.apigateway;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** Which routes need a token. Rejections happen in the gateway, so no service has to be running. */
@SpringBootTest
@AutoConfigureMockMvc
class RouteSecurityTest {

  @Autowired private MockMvc mvc;

  @Value("${pms.jwt.secret}")
  private String secret;

  @ParameterizedTest
  @ValueSource(
      strings = {
        "/v1/users",
        "/v1/doctors",
        "/v1/patients",
        "/v1/patients/1",
        "/v1/patients/1/appointments",
        "/v1/appointments",
        "/v1/doctors/names",
        "/v1/doctors/1/appointments",
        "/v1/specialities",
        "/v1/users/domain/1",
        "/config/doctor-service/docker",
        "/auth/actuator/health",
        "/doctor/actuator/health",
        "/patient/actuator/health",
        "/appointment/actuator/health"
      })
  void protectedRoutesRejectMissingAndForgedTokens(String path) throws Exception {
    mvc.perform(get(path)).andExpect(status().isUnauthorized());
    mvc.perform(get(path).header("Authorization", "Bearer " + token("a-secret-the-gateway-does-not-know!!", "ROLE_HEALTHCARE_ADMIN")))
        .andExpect(status().isUnauthorized());
  }

  @ParameterizedTest
  @ValueSource(strings = {"/config/doctor-service/docker", "/doctor/actuator/env"})
  void operationsRoutesAreForAdminsOnly(String path) throws Exception {
    mvc.perform(get(path).header("Authorization", "Bearer " + token(secret, "ROLE_PATIENT")))
        .andExpect(status().isForbidden());
  }

  /** Services call these paths of each other. From outside they do not exist, not even for admins. */
  @Test
  void internalPathsHaveNoRoute() throws Exception {
    var admin = "Bearer " + token(secret, "ROLE_HEALTHCARE_ADMIN");

    mvc.perform(get("/v1/patients/1/name").header("Authorization", admin))
        .andExpect(status().isNotFound());
    mvc.perform(put("/v1/users/domain/1/email").header("Authorization", admin))
        .andExpect(status().isNotFound());
  }

  @Test
  void onePageShowsTheApiOfEveryService() throws Exception {
    mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
    mvc.perform(get("/v3/api-docs/swagger-config"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.urls.length()").value(4));
  }

  @Test
  void refreshIsForAdminsOnly() throws Exception {
    mvc.perform(
            post("/patient/actuator/refresh")
                .header("Authorization", "Bearer " + token(secret, "ROLE_DOCTOR")))
        .andExpect(status().isForbidden());
  }

  private static String token(String key, String role) {
    return Jwts.builder()
        .subject("1")
        .claim("roles", List.of(role))
        .signWith(Keys.hmacShaKeyFor(key.getBytes(StandardCharsets.UTF_8)))
        .compact();
  }
}
