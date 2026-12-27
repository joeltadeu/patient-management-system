package com.jmanagement.apigateway.config;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.rewritePath;
import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.setPath;
import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;

import com.jmanagement.apigateway.filter.JwtValidationGatewayFilterFactory;
import java.util.Locale;
import java.util.stream.Stream;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

/**
 * Declares every route the gateway exposes, and which of them need a token.
 *
 * <p>The JWT filter comes first, so a rejected request never triggers a service lookup.
 */
@Configuration
public class RouterConfig {

  private static final String ADMIN = "ROLE_HEALTHCARE_ADMIN";

  private final JwtValidationGatewayFilterFactory jwtFilter;

  public RouterConfig(JwtValidationGatewayFilterFactory jwtFilter) {
    this.jwtFilter = jwtFilter;
  }

  // ── Config Server — read-only config inspection (admin JWT) ──
  // GET /config/{service}/{profile}  → returns the raw YAML served to that service.
  // The /config prefix is stripped before forwarding so the Config Server
  // receives /{service}/{profile} (not /config/{service}/{profile}).
  // POST is intentionally excluded: refreshing the Config Server itself has no
  // effect — use the per-service actuator routes below instead.
  @Bean
  public RouterFunction<ServerResponse> configServerRoutes() {
    return route("config-server")
        .route(
            RequestPredicates.path("/config/**").and(RequestPredicates.method(HttpMethod.GET)),
            http())
        .before(rewritePath("/config/(?<remaining>.*)", "/${remaining}"))
        .filter(jwtFilter.requireRole(ADMIN))
        .filter(lb("CONFIG-SERVER"))
        .build();
  }

  // ── Per-service actuator proxy (admin JWT) ──────────────
  //
  // The gateway mounts its OWN actuator at /actuator/**, so any route under
  // that prefix is intercepted by the gateway itself and never reaches these
  // router beans. To avoid that collision the proxy routes put the service
  // name first: /{service}/actuator/**.
  //
  // Usage:
  //   POST /appointment/actuator/refresh  → appointment-service /actuator/refresh
  //   POST /doctor/actuator/refresh       → doctor-service      /actuator/refresh
  //   POST /patient/actuator/refresh      → patient-service     /actuator/refresh
  //   POST /auth/actuator/refresh         → auth-service        /actuator/refresh
  //   GET  /appointment/actuator/health   → appointment-service /actuator/health
  //
  // The /{service} prefix is stripped before forwarding.
  @Bean
  public RouterFunction<ServerResponse> appointmentActuatorRoutes() {
    return route("appointment-service-actuator")
        .route(
            RequestPredicates.path("/appointment/actuator/**")
                .and(RequestPredicates.methods(HttpMethod.GET, HttpMethod.POST)),
            http())
        .before(rewritePath("/appointment/(?<remaining>.*)", "/${remaining}"))
        .filter(jwtFilter.requireRole(ADMIN))
        .filter(lb("APPOINTMENT-SERVICE"))
        .build();
  }

  @Bean
  public RouterFunction<ServerResponse> doctorActuatorRoutes() {
    return route("doctor-service-actuator")
        .route(
            RequestPredicates.path("/doctor/actuator/**")
                .and(RequestPredicates.methods(HttpMethod.GET, HttpMethod.POST)),
            http())
        .before(rewritePath("/doctor/(?<remaining>.*)", "/${remaining}"))
        .filter(jwtFilter.requireRole(ADMIN))
        .filter(lb("DOCTOR-SERVICE"))
        .build();
  }

  @Bean
  public RouterFunction<ServerResponse> patientActuatorRoutes() {
    return route("patient-service-actuator")
        .route(
            RequestPredicates.path("/patient/actuator/**")
                .and(RequestPredicates.methods(HttpMethod.GET, HttpMethod.POST)),
            http())
        .before(rewritePath("/patient/(?<remaining>.*)", "/${remaining}"))
        .filter(jwtFilter.requireRole(ADMIN))
        .filter(lb("PATIENT-SERVICE"))
        .build();
  }

  @Bean
  public RouterFunction<ServerResponse> authActuatorRoutes() {
    return route("auth-service-actuator")
        .route(
            RequestPredicates.path("/auth/actuator/**")
                .and(RequestPredicates.methods(HttpMethod.GET, HttpMethod.POST)),
            http())
        .before(rewritePath("/auth/(?<remaining>.*)", "/${remaining}"))
        .filter(jwtFilter.requireRole(ADMIN))
        .filter(lb("AUTH-SERVICE"))
        .build();
  }

  // ── API documentation of each service — no JWT ───────────────────────────
  //
  // The gateway shows all of them on one page, /swagger-ui.html. The list is in application.yml.
  @Bean
  public RouterFunction<ServerResponse> apiDocsRoutes() {
    return Stream.of("auth", "patient", "doctor", "appointment")
        .map(RouterConfig::apiDocs)
        .reduce(RouterFunction::and)
        .orElseThrow();
  }

  private static RouterFunction<ServerResponse> apiDocs(String name) {
    return route(name + "-api-docs")
        .GET("/" + name + "/api-docs", http())
        .before(setPath("/api-docs"))
        .filter(lb(name.toUpperCase(Locale.ROOT) + "-SERVICE"))
        .build();
  }

  // ── Auth service — public (no JWT required) ──────────────────────────────
  @Bean
  public RouterFunction<ServerResponse> authPublicRoutes() {
    return route("auth-service-public")
        .route(RequestPredicates.path("/v1/auth/**"), http())
        .filter(lb("AUTH-SERVICE"))
        .build();
  }

  // ── Auth service — user management (JWT required) ────────────────────────
  @Bean
  public RouterFunction<ServerResponse> authUserRoutes() {
    return route("auth-service-users")
        .route(
            RequestPredicates.path("/v1/users")
                .or(RequestPredicates.path("/v1/users/domain/{domainId}")),
            http())
        .filter(jwtFilter.apply())
        .filter(lb("AUTH-SERVICE"))
        .build();
  }

  // ── Appointment service — before the patient and doctor routes (more specific) ──
  @Bean
  public RouterFunction<ServerResponse> appointmentRoutes() {
    return route("appointment-service")
        .route(
            RequestPredicates.path("/v1/patients/*/appointments/**")
                .or(RequestPredicates.path("/v1/doctors/*/appointments")),
            http())
        .filter(jwtFilter.apply())
        .filter(lb("APPOINTMENT-SERVICE"))
        .build();
  }

  // ── Appointment service — admin only, list all appointments ──────────────
  @Bean
  public RouterFunction<ServerResponse> appointmentAdminRoutes() {
    return route("appointment-service-admin")
        .route(RequestPredicates.path("/v1/appointments/**"), http())
        .filter(jwtFilter.apply())
        .filter(lb("APPOINTMENT-SERVICE"))
        .build();
  }

  // ── Doctor service ────────────────────────────────────────────────────────
  @Bean
  public RouterFunction<ServerResponse> doctorRoutes() {
    return route("doctor-service")
        .route(
            RequestPredicates.path("/v1/doctors/**").or(RequestPredicates.path("/v1/specialities")),
            http())
        .filter(jwtFilter.apply())
        .filter(lb("DOCTOR-SERVICE"))
        .build();
  }

  // ── Patient service — after appointment routes (less specific) ───────────
  // /v1/patients/{id}/name has no route on purpose: only the appointment service calls it
  @Bean
  public RouterFunction<ServerResponse> patientRoutes() {
    return route("patient-service")
        .route(
            RequestPredicates.path("/v1/patients")
                .or(RequestPredicates.path("/v1/patients/{id}"))
                .or(RequestPredicates.path("/v1/patients/{id}/login/**")),
            http())
        .filter(jwtFilter.apply())
        .filter(lb("PATIENT-SERVICE"))
        .build();
  }
}
