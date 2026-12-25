package com.pms.appointment.controller.exception;

import com.pms.exception.handler.GlobalExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Applies the shared error handling to the controllers of this service. */
@RestControllerAdvice
public class ControllerExceptionHandler extends GlobalExceptionHandler {
}
