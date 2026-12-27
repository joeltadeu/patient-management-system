package com.pms.login.outbox;

import com.pms.login.message.LoginCommand;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.core.RabbitOperations;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** The outbox, for a service that sets {@code pms.login.role}. It needs the login_outbox table. */
@AutoConfiguration(before = DataJpaRepositoriesAutoConfiguration.class)
@AutoConfigurationPackage // adds the entity and the repository of this package
@ConditionalOnProperty("pms.login.role")
@EnableConfigurationProperties(LoginProperties.class)
@EnableScheduling
public class LoginOutboxAutoConfiguration {

  @Bean
  public Queue loginResults(LoginProperties properties) {
    return QueueBuilder.durable(properties.resultsQueue()).build();
  }

  @Bean
  public LoginOutbox loginOutbox(LoginRequestRepository requests) {
    return new LoginOutbox(requests, new BCryptPasswordEncoder(LoginCommand.PASSWORD_STRENGTH));
  }

  @Bean
  public LoginPublisher loginPublisher(
      LoginRequestRepository requests, RabbitOperations rabbit, LoginProperties properties) {
    return new LoginPublisher(requests, rabbit, properties);
  }

  @Bean
  public LoginResultListener loginResultListener(LoginOutbox outbox) {
    return new LoginResultListener(outbox);
  }
}
