package com.pms.login.message;

/** Who a message may be about. Administrators are left out, so that no message can create one. */
public enum PersonRole {
  ROLE_DOCTOR,
  ROLE_PATIENT
}
