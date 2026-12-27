package com.pms.login.message;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** Names of the queues. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class LoginQueues {

  public static final String COMMANDS = "pms.login.commands";

  /** Commands that failed every attempt, kept for someone to look at. */
  public static final String DEAD_COMMANDS = "pms.login.commands.dead";
}
