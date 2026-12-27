package com.pms.login.message;

import java.time.Duration;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * The queue of the commands and its dead-letter queue. Every service declares both, so it does not
 * matter which one starts first.
 */
@AutoConfiguration
public class LoginMessagingAutoConfiguration {

  /** They hold password hashes, so they do not stay for ever. */
  private static final Duration DEAD_COMMANDS_KEPT = Duration.ofDays(7);

  /** One consumer at a time, also with more instances, so commands are handled in order. */
  @Bean
  public Queue loginCommands() {
    return QueueBuilder.durable(LoginQueues.COMMANDS)
        .singleActiveConsumer()
        .deadLetterExchange("")
        .deadLetterRoutingKey(LoginQueues.DEAD_COMMANDS)
        .build();
  }

  @Bean
  public Queue deadLoginCommands() {
    return QueueBuilder.durable(LoginQueues.DEAD_COMMANDS)
        .ttl(Math.toIntExact(DEAD_COMMANDS_KEPT.toMillis()))
        .build();
  }

  @Bean
  public MessageConverter loginMessageConverter() {
    return new JacksonJsonMessageConverter(LoginCommand.class.getPackageName());
  }
}
