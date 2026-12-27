package com.pms.auth.config;

import java.time.Duration;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Settings under {@code pms.login}: how many wrong passwords one email may have, and for how long. */
@Data
@Component
@ConfigurationProperties(prefix = "pms.login")
public class LoginProperties {

  private int maxFailures = 5;
  private Duration failureWindow = Duration.ofMinutes(15);
}
