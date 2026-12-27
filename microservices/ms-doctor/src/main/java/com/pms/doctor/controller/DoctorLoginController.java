package com.pms.doctor.controller;

import com.pms.controller.PmsController;
import com.pms.doctor.service.DoctorService;
import com.pms.login.outbox.LoginOutbox;
import com.pms.models.dto.auth.LoginStatusResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST API for the state of the login of a doctor, which changes a moment after the doctor. */
@RestController
@RequestMapping("/v1/doctors/{id}/login")
@RequiredArgsConstructor
public class DoctorLoginController implements PmsController {

  private static final String OWNS_DOCTOR =
      "hasRole('HEALTHCARE_ADMIN') or "
          + "(hasRole('DOCTOR') and authentication.credentials == #id)";

  private final DoctorService service;
  private final LoginOutbox logins;

  @Operation(
      summary = "Show whether the login of a doctor is up to date",
      description =
          "A new doctor, or a new email, reaches the login a moment later. For that doctor and "
              + "administrators.",
      security = @SecurityRequirement(name = AUTHORIZATION))
  @ApiResponses(
      value = {
        @ApiResponse(responseCode = HTTP_STATUS_CODE_OK, description = "Return the state"),
        @ApiResponse(responseCode = HTTP_STATUS_CODE_UNAUTHORIZED, description = "Unauthorized"),
        @ApiResponse(responseCode = HTTP_STATUS_CODE_FORBIDDEN, description = "Not your own login"),
        @ApiResponse(responseCode = HTTP_STATUS_CODE_NOT_FOUND, description = "Doctor not found")
      })
  @GetMapping
  @PreAuthorize(OWNS_DOCTOR)
  public LoginStatusResponse status(@PathVariable Long id) {
    service.findById(id);
    return logins.status(id);
  }

  @Operation(
      summary = "Try a failed change of a login again",
      description = "For administrators.",
      security = @SecurityRequirement(name = AUTHORIZATION))
  @ApiResponses(
      value = {
        @ApiResponse(responseCode = HTTP_STATUS_CODE_ACCEPTED, description = "It is sent again"),
        @ApiResponse(responseCode = HTTP_STATUS_CODE_UNAUTHORIZED, description = "Unauthorized"),
        @ApiResponse(
            responseCode = HTTP_STATUS_CODE_FORBIDDEN,
            description = "Not an administrator"),
        @ApiResponse(
            responseCode = HTTP_STATUS_CODE_CONFLICT,
            description = "No change of this login has failed")
      })
  @PostMapping("/retry")
  public ResponseEntity<Void> retry(@PathVariable Long id) {
    logins.retry(id);
    return ResponseEntity.accepted().build();
  }
}
