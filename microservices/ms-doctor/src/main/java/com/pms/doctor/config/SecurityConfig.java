package com.pms.doctor.config;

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

                    // Create doctor: admin only
                    .requestMatchers(HttpMethod.POST, "/v1/doctors")
                    .hasRole("HEALTHCARE_ADMIN")
                    // Ask for a failed login change again: admin only
                    .requestMatchers(HttpMethod.POST, "/v1/doctors/{id}/login/retry")
                    .hasRole("HEALTHCARE_ADMIN")
                    // State of the own login: doctor or admin
                    .requestMatchers(HttpMethod.GET, "/v1/doctors/{id}/login")
                    .hasAnyRole("DOCTOR", "HEALTHCARE_ADMIN")
                    // Delete doctor: admin only
                    .requestMatchers(HttpMethod.DELETE, "/v1/doctors/{id}")
                    .hasRole("HEALTHCARE_ADMIN")
                    // Update own doctor record: doctor or admin
                    .requestMatchers(HttpMethod.PUT, "/v1/doctors/{id}")
                    .hasAnyRole("DOCTOR", "HEALTHCARE_ADMIN")
                    // Names of the doctors, to choose one: patient or admin
                    .requestMatchers(HttpMethod.GET, "/v1/doctors/names")
                    .hasAnyRole("PATIENT", "HEALTHCARE_ADMIN")
                    // List all doctors: admin only
                    .requestMatchers(HttpMethod.GET, "/v1/doctors")
                    .hasRole("HEALTHCARE_ADMIN")
                    // Get doctor by id: any authenticated user
                    // (needed by appointment enrichment from ms-appointment)
                    .requestMatchers(HttpMethod.GET, "/v1/doctors/**")
                    .authenticated()
                    .anyRequest()
                    .authenticated())
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

    return http.build();
  }
}
