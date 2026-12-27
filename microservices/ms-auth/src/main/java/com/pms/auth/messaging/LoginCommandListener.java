package com.pms.auth.messaging;

import com.pms.auth.service.LoginCommandService;
import com.pms.exception.BadRequestException;
import com.pms.login.message.LoginCommand;
import com.pms.login.message.LoginQueues;
import com.pms.login.message.LoginResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitOperations;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/**
 * Takes the messages of the doctor and patient services, and answers each one. An unexpected error
 * is tried again, see application.yml, and then {@link FailedLoginCommandRecoverer} takes over.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class LoginCommandListener {

  private final LoginCommandService service;
  private final RabbitOperations rabbit;

  @RabbitListener(queues = LoginQueues.COMMANDS)
  public void receive(LoginCommand command, @Header(AmqpHeaders.REPLY_TO) String replyTo) {
    log.info("Received {}", command);
    rabbit.convertAndSend(replyTo, new LoginResult(command.id(), carryOut(command)));
  }

  /** Returns why it failed. A wrong value stays wrong, so there is no point in trying again. */
  private String carryOut(LoginCommand command) {
    try {
      service.apply(command);
      return null;
    } catch (BadRequestException e) {
      return e.getErrorMessage();
    }
  }
}
