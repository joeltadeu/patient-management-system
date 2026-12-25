package com.jmanagement.configserver;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.config.server.environment.EnvironmentRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Serves configuration from a folder instead of Git, so the test needs no repository. */
@SpringBootTest(properties = "eureka.client.enabled=false")
@ActiveProfiles("native")
class ConfigServerApplicationTests {

  @TempDir static Path configFolder;

  @Autowired private EnvironmentRepository repository;

  @DynamicPropertySource
  static void configFolder(DynamicPropertyRegistry registry) throws Exception {
    Files.writeString(
        configFolder.resolve("appointment-service.yml"), "pms.appointment.duration-minutes: 45");
    registry.add(
        "spring.cloud.config.server.native.search-locations", () -> configFolder.toUri().toString());
  }

  @Test
  void servesTheConfigurationOfAService() {
    var environment = repository.findOne("appointment-service", "docker", null);

    assertThat(environment.getPropertySources())
        .singleElement()
        .satisfies(
            source ->
                assertThat(source.getSource().get("pms.appointment.duration-minutes"))
                    .hasToString("45"));
  }
}
