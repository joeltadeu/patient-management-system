package com.jmanagement.configserver;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.config.server.environment.EnvironmentRepository;

/** Serves the real config-repo folder, so a broken file fails the build. */
@SpringBootTest(
    properties = {"eureka.client.enabled=false", "CONFIG_FOLDER=file:../../config-repo"})
class ConfigServerApplicationTests {

  private static final String PROFILE = "docker";

  @Autowired private EnvironmentRepository repository;

  @ParameterizedTest
  @CsvSource({
    "appointment-service, pms.appointment.duration-minutes",
    "auth-service, pms.jwt.access-token-expiry-minutes",
    "auth-service, pms.jwt.refresh-token-expiry-days"
  })
  void servesTheConfigurationOfAService(String service, String property) {
    var environment = repository.findOne(service, PROFILE, null);

    assertThat(environment.getPropertySources())
        .singleElement()
        .satisfies(source -> assertThat(source.getSource().get(property)).isNotNull());
  }

  @Test
  void servesNothingForAServiceWithoutAFile() {
    var environment = repository.findOne("doctor-service", PROFILE, null);

    assertThat(environment.getPropertySources()).isEmpty();
  }
}
