package com.pms.login.message;

/**
 * Asks the authentication service to change the login of a person.
 *
 * @param id grows with every command of the same role, so an old or repeated one can be recognised
 * @param passwordHash BCrypt, only for a new person
 */
public record LoginCommand(
    Long id, LoginAction action, PersonRole role, Long personId, String email, String passwordHash) {

  /** BCrypt cost of every password in the system. */
  public static final int PASSWORD_STRENGTH = 12;

  /** Without the hash, because this ends up in logs. */
  @Override
  public String toString() {
    return "LoginCommand[id=%d, action=%s, role=%s, personId=%d]"
        .formatted(id, action, role, personId);
  }
}
