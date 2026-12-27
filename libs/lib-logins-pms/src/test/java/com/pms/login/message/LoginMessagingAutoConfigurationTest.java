package com.pms.login.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConversionException;

class LoginMessagingAutoConfigurationTest {

  private final LoginMessagingAutoConfiguration configuration =
      new LoginMessagingAutoConfiguration();

  @Test
  void commandsThatFailGoToTheDeadLetterQueue() {
    assertThat(configuration.loginCommands().getArguments())
        .containsEntry("x-dead-letter-exchange", "")
        .containsEntry("x-dead-letter-routing-key", configuration.deadLoginCommands().getName())
        .containsEntry("x-single-active-consumer", true);
  }

  @Test
  void aCommandSurvivesTheTrip() {
    var command = new LoginCommand(1L, LoginAction.SAVE, PersonRole.ROLE_DOCTOR, 2L, "a@b.ie", "x");
    var converter = configuration.loginMessageConverter();

    var message = converter.toMessage(command, new MessageProperties());

    assertThat(converter.fromMessage(message)).isEqualTo(command);
  }

  @Test
  void noMessageCanMakeAnAdministrator() {
    var converter = configuration.loginMessageConverter();
    var properties = new MessageProperties();
    converter.toMessage(
        new LoginCommand(1L, LoginAction.SAVE, PersonRole.ROLE_DOCTOR, 2L, "a@b.ie", "x"),
        properties);
    var body = "{\"id\":1,\"action\":\"SAVE\",\"role\":\"ROLE_HEALTHCARE_ADMIN\",\"personId\":2}";
    var message = new Message(body.getBytes(StandardCharsets.UTF_8), properties);

    assertThatThrownBy(() -> converter.fromMessage(message))
        .isInstanceOf(MessageConversionException.class);
  }

  @Test
  void thePasswordHashIsNotInTheText() {
    var command =
        new LoginCommand(1L, LoginAction.SAVE, PersonRole.ROLE_DOCTOR, 2L, "a@b.ie", "secret-hash");

    assertThat(command.toString()).contains("personId=2").doesNotContain("secret-hash", "a@b.ie");
  }
}
