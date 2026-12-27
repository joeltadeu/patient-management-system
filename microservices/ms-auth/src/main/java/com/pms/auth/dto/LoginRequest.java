package com.pms.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Email and password of a login attempt. */
@Data
public class LoginRequest {

  @NotBlank
  @Email
  @Size(max = 255)
  @Schema(example = "dr.smith@pms.ie")
  private String email;

  @NotBlank
  @Schema(example = "Doctor@1234!")
  private String password;
}
