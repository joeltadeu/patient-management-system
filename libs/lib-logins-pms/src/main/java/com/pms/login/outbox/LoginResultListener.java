package com.pms.login.outbox;

import com.pms.login.message.LoginResult;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;

/** Takes the answers of the authentication service. A lost answer comes again after a resend. */
@RequiredArgsConstructor
public class LoginResultListener {

  private final LoginOutbox outbox;

  @RabbitListener(queues = "${pms.login.results-queue}")
  public void receive(LoginResult result) {
    outbox.finish(result);
  }
}
