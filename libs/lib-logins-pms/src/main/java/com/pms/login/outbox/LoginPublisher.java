package com.pms.login.outbox;

import com.pms.login.message.LoginCommand;
import com.pms.login.message.LoginQueues;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitOperations;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Sends the login changes to RabbitMQ. No database transaction is open while it does. A message can
 * be sent twice, for example when this stops before it is marked: the receiver recognises that.
 */
@Slf4j
@RequiredArgsConstructor
public class LoginPublisher {

  private static final Limit BATCH = Limit.of(100);
  private static final Duration CONFIRM_TIMEOUT = Duration.ofSeconds(5);

  private final LoginRequestRepository requests;
  private final RabbitOperations rabbit;
  private final LoginProperties properties;

  @Scheduled(fixedDelayString = "${pms.login.publish-interval:1s}")
  public void publish() {
    var unansweredSince = LocalDateTime.now().minus(properties.resendAfter());
    try {
      for (var request : requests.findDue(unansweredSince, BATCH)) {
        send(request);
        requests.markSent(request.getId(), LocalDateTime.now());
      }
    } catch (AmqpException e) {
      log.warn("RabbitMQ does not take the login changes, they wait: {}", e.getMessage());
    }
  }

  private void send(LoginRequest request) {
    var command =
        new LoginCommand(
            request.getId(),
            request.getAction(),
            properties.role(),
            request.getPersonId(),
            request.getEmail(),
            request.getPasswordHash());
    rabbit.invoke(
        channel -> {
          channel.convertAndSend(
              "",
              LoginQueues.COMMANDS,
              command,
              message -> {
                message.getMessageProperties().setReplyTo(properties.resultsQueue());
                return message;
              });
          channel.waitForConfirmsOrDie(CONFIRM_TIMEOUT.toMillis());
          return null;
        });
  }
}
