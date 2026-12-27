package com.pms.login.message;

/**
 * The answer to a {@link LoginCommand}.
 *
 * @param error why it failed, or null when it is done
 */
public record LoginResult(Long commandId, String error) {}
