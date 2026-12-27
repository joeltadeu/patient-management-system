package com.pms.doctor.controller;

import com.pms.controller.PmsController;
import com.pms.doctor.service.DoctorService;
import com.pms.models.dto.doctor.SpecialityResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST API for the specialities a doctor can have. */
@RestController
@RequestMapping("/v1/specialities")
@RequiredArgsConstructor
public class SpecialityController implements PmsController {

  private final DoctorService service;

  /** Not paged: the list is short and fixed, and a form needs all of it. */
  @Operation(
      summary = "Retrieve every speciality",
      description = "Sorted by name, for everyone who is logged in.",
      security = @SecurityRequirement(name = AUTHORIZATION))
  @ApiResponses(
      value = {
        @ApiResponse(responseCode = HTTP_STATUS_CODE_OK, description = "Return the specialities"),
        @ApiResponse(responseCode = HTTP_STATUS_CODE_UNAUTHORIZED, description = "Unauthorized")
      })
  @GetMapping
  public List<SpecialityResponse> listAll() {
    return service.findSpecialities().stream()
        .map(speciality -> new SpecialityResponse(speciality.getId(), speciality.getDescription()))
        .toList();
  }
}
