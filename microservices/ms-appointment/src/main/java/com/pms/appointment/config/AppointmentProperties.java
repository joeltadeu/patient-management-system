package com.pms.appointment.config;

import java.time.ZoneId;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Settings under {@code pms.appointment}, which the Config Server can change without a restart. */
@Data
@Component
@ConfigurationProperties(prefix = "pms.appointment")
public class AppointmentProperties {

  private int durationMinutes = 60;

  /** Where the clinic is. The times of appointments are local times there. */
  private ZoneId timeZone = ZoneId.of("Europe/Dublin");
}
