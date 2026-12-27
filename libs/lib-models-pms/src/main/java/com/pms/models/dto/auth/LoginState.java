package com.pms.models.dto.auth;

/** Whether the login of a person has every change that was asked for. */
public enum LoginState {
  UP_TO_DATE,
  PENDING,
  FAILED
}
