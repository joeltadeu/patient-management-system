package com.pms.auth.controller.exception;

import com.pms.exception.handler.GlobalExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Activates the shared {@link GlobalExceptionHandler} for the auth service. */
@RestControllerAdvice
public class ControllerExceptionHandler extends GlobalExceptionHandler {}
