package com.pms.models.dto.appointment;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Reason for cancelling an appointment. */
@Data
public class CancelAppointmentRequest {
  @Schema(description = "Cancellation reason", name = "reason", example = "Patient emergency")
  @Size(max = 100, message = "Cancellation reason cannot exceed 100 characters")
  private String reason;
}
