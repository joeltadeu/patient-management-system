package com.pms.patient.config;

import com.pms.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Stateless JWT security: which roles may call each endpoint. Ownership is checked in the
 * controller.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

  @Bean
  public JwtAuthenticationFilter jwtAuthenticationFilter(
      @Value("${pms.jwt.secret}") String secret) {
    return new JwtAuthenticationFilter(secret);
  }

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter)
      throws Exception {

    http.csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(
            ex ->
                ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                    // The default forwards to /error, which has no token and would answer 401
                    .accessDeniedHandler(
                        (request, response, denied) ->
                            response.setStatus(HttpStatus.FORBIDDEN.value())))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers(
                        "/actuator/health/**", "/actuator/info", "/actuator/prometheus")
                    .permitAll()
                    // Everything else, such as refresh, changes or reveals configuration
                    .requestMatchers("/actuator/**")
                    .hasRole("HEALTHCARE_ADMIN")
                    .requestMatchers(
                        "/api-docs/**",
                        "/scalar/**",
                        "/swagger-ui",
                        "/swagger-ui.html",
                        "/swagger-ui/**",
                        "/webjars/**")
                    .permitAll()

                    // ── Specific rules first — Spring Security is first-match-wins ──

                    // List all patients: admin only
                    .requestMatchers(HttpMethod.GET, "/v1/patients")
                    .hasRole("HEALTHCARE_ADMIN")
                    // Create patient: admin only
                    .requestMatchers(HttpMethod.POST, "/v1/patients")
                    .hasRole("HEALTHCARE_ADMIN")
                    // Ask for a failed login change again: admin only
                    .requestMatchers(HttpMethod.POST, "/v1/patients/{id}/login/retry")
                    .hasRole("HEALTHCARE_ADMIN")
                    // State of the own login: patient or admin
                    .requestMatchers(HttpMethod.GET, "/v1/patients/{id}/login")
                    .hasAnyRole("PATIENT", "HEALTHCARE_ADMIN")
                    // Delete patient: admin only
                    .requestMatchers(HttpMethod.DELETE, "/v1/patients/{id}")
                    .hasRole("HEALTHCARE_ADMIN")
                    // Update own patient record: patient or admin
                    .requestMatchers(HttpMethod.PUT, "/v1/patients/{id}")
                    .hasAnyRole("PATIENT", "HEALTHCARE_ADMIN")
                    // Name of a patient, for the appointments of a doctor
                    .requestMatchers(HttpMethod.GET, "/v1/patients/{id}/name")
                    .hasAnyRole("DOCTOR", "HEALTHCARE_ADMIN")
                    // Get patient by id: any authenticated user
                    // (needed by appointment enrichment from ms-appointment)
                    .requestMatchers(HttpMethod.GET, "/v1/patients/**")
                    .authenticated()
                    .anyRequest()
                    .authenticated())
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

    return http.build();
  }
}
