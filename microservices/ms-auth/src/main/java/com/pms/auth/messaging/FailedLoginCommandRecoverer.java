package com.pms.auth.messaging;

import com.pms.login.message.LoginCommand;
import com.pms.login.message.LoginResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitOperations;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.stereotype.Component;

/** After the last attempt: tells the sender, and lets the message go to the dead-letter queue. */
@Component
@Slf4j
@RequiredArgsConstructor
public class FailedLoginCommandRecoverer implements MessageRecoverer {

  private static final String REASON = "The login could not be changed because of a technical error";

  private final RabbitOperations rabbit;
  private final MessageConverter converter;

  @Override
  public void recover(Message message, Throwable cause) {
    log.error("Login command goes to the dead-letter queue", cause);
    try {
      if (converter.fromMessage(message) instanceof LoginCommand command) {
        rabbit.convertAndSend(
            message.getMessageProperties().getReplyTo(), new LoginResult(command.id(), REASON));
      }
    } catch (MessageConversionException e) {
      log.error("The message is not a login command, so nobody is told", e);
    }
    throw new AmqpRejectAndDontRequeueException("Every attempt failed", cause);
  }
}
