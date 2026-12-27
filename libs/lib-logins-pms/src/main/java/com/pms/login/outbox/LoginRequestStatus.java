package com.pms.login.outbox;

/** How far a {@link LoginRequest} is. One that is done is deleted. */
public enum LoginRequestStatus {
  PENDING,
  FAILED
}
