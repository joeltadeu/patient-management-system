package com.pms.exception;

import java.io.Serial;

/** The caller must wait before trying again. Maps to HTTP 429. */
public class TooManyRequestsException extends RuntimeException {
  @Serial private static final long serialVersionUID = 1L;

  public TooManyRequestsException(String message) {
    super(message);
  }
}
