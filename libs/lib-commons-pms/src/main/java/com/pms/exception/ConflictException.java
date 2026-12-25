package com.pms.exception;

import java.io.Serial;
import lombok.Getter;
import lombok.ToString;
import org.springframework.http.HttpStatus;

/** The record is in a state that does not allow the operation. Maps to HTTP 409. */
@Getter
@ToString
public class ConflictException extends RuntimeException {
  @Serial private static final long serialVersionUID = 136827568356021732L;

  private final HttpStatus status;
  private final String message;

  public ConflictException(String message) {
    this.status = HttpStatus.CONFLICT;
    this.message = message;
  }
}
