package com.pms.models.dto.doctor;

import com.pms.models.dto.PmsFilter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** Finds a doctor to choose. */
@EqualsAndHashCode(callSuper = true)
@Data
public class DoctorNameFilter extends PmsFilter {

  @Size(max = 100)
  @Schema(
      description = "Each word must be in the title, a name or the speciality",
      example = "mary cardio")
  private String search;
}
