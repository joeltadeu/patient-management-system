package com.jmanagement.database.appointment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Creates and seeds the appointment schema: Flyway runs the migrations when this starts. */
@SpringBootApplication
public class AppointmentDatabaseApplication {

  public static void main(String[] args) {
    SpringApplication.run(AppointmentDatabaseApplication.class, args);
  }
}
