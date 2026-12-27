package com.pms.auth.messaging;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.pms.auth.service.LoginCommandService;
import com.pms.exception.BadRequestException;
import com.pms.login.message.LoginAction;
import com.pms.login.message.LoginCommand;
import com.pms.login.message.LoginMessagingAutoConfiguration;
import com.pms.login.message.LoginResult;
import com.pms.login.message.PersonRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitOperations;
import org.springframework.amqp.support.converter.MessageConverter;

@ExtendWith(MockitoExtension.class)
class LoginCommandListenerTest {

  private static final LoginCommand COMMAND =
      new LoginCommand(5L, LoginAction.DISABLE, PersonRole.ROLE_DOCTOR, 3L, null, null);

  @Mock private LoginCommandService service;
  @Mock private RabbitOperations rabbit;

  private final MessageConverter converter =
      new LoginMessagingAutoConfiguration().loginMessageConverter();
  private LoginCommandListener listener;
  private FailedLoginCommandRecoverer recoverer;

  @BeforeEach
  void setUp() {
    listener = new LoginCommandListener(service, rabbit);
    recoverer = new FailedLoginCommandRecoverer(rabbit, converter);
  }

  @Test
  void answersWhenItIsDone() {
    listener.receive(COMMAND, "results");

    verify(service).apply(COMMAND);
    verify(rabbit).convertAndSend("results", new LoginResult(5L, null));
  }

  @Test
  void aWrongValueIsAnsweredAtOnce() {
    doThrow(new BadRequestException("taken")).when(service).apply(COMMAND);

    listener.receive(COMMAND, "results");

    verify(rabbit).convertAndSend("results", new LoginResult(5L, "taken"));
  }

  @Test
  void anUnexpectedErrorIsLeftToTheRetry() {
    doThrow(new IllegalStateException("down")).when(service).apply(COMMAND);

    assertThatThrownBy(() -> listener.receive(COMMAND, "results"))
        .isInstanceOf(IllegalStateException.class);
    verify(rabbit, never()).convertAndSend(anyString(), any(Object.class));
  }

  @Test
  void afterTheLastAttemptTheSenderIsToldWithoutTheCause() {
    var properties = new MessageProperties();
    properties.setReplyTo("results");
    var message = converter.toMessage(COMMAND, properties);

    assertThatThrownBy(() -> recoverer.recover(message, new IllegalStateException("SELECT secret")))
        .isInstanceOf(AmqpRejectAndDontRequeueException.class);
    verify(rabbit)
        .convertAndSend(
            "results",
            new LoginResult(5L, "The login could not be changed because of a technical error"));
  }

  @Test
  void aMessageNobodyCanReadIsRejectedToo() {
    var properties = new MessageProperties();
    converter.toMessage(COMMAND, properties); // the headers of a command
    var message = new Message("{".getBytes(), properties);

    assertThatThrownBy(() -> recoverer.recover(message, new IllegalStateException()))
        .isInstanceOf(AmqpRejectAndDontRequeueException.class);
    verify(rabbit, never()).convertAndSend(anyString(), any(Object.class));
  }
}
