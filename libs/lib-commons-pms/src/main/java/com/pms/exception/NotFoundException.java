package com.pms.exception;

/** The requested record does not exist. Maps to HTTP 404. */
public class NotFoundException extends RuntimeException {

  public NotFoundException(String message) {
    super(message);
  }
}
