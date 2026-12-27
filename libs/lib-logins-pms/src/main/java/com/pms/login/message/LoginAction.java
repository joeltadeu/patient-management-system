package com.pms.login.message;

/** What must happen to the login of a person. */
public enum LoginAction {
  /** The person must have a login with this email. It is created when there is none. */
  SAVE,
  /** The person was deleted. */
  DISABLE
}
